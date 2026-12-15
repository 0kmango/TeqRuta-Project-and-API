"""PostgreSQL **portable**: descarga y ejecuta el motor sin instalarlo ni usar Docker.

Usa los binarios oficiales empaquetados por `embedded-postgres-binaries` (build del
proyecto PostgreSQL distribuido en Maven Central bajo la licencia PostgreSQL). Se
descargan una sola vez en `.tools/pg/<version>/` y se ejecutan como el usuario local
(`initdb` + `pg_ctl`), sin necesidad de permisos de administrador.

Funciona en Linux, macOS y Windows (amd64 y arm64 donde existan los binarios).
Solo depende de la biblioteca estándar de Python.
"""

from __future__ import annotations

import io
import os
import platform
import subprocess
import tarfile
import urllib.request
import zipfile
from pathlib import Path

# Versión del motor empaquetado. Se puede sobreescribir con PG_PORTABLE_VERSION.
PG_VERSION = os.getenv("PG_PORTABLE_VERSION", "16.9.0")

_MAVEN = "https://repo1.maven.org/maven2/io/zonky/test/postgres"


def plataforma() -> tuple[str, str]:
    """Devuelve ``(os_tag, arch)`` según el sistema operativo y la arquitectura."""

    sistema = platform.system().lower()
    maquina = platform.machine().lower()
    es_arm = maquina in {"arm64", "aarch64"}

    if sistema.startswith("win"):
        return "windows", "amd64"
    if sistema == "darwin":
        return "darwin", ("arm64v8" if es_arm else "amd64")
    return "linux", ("arm64v8" if es_arm else "amd64")


def artifact_name(version: str = PG_VERSION) -> str:
    os_tag, arch = plataforma()
    return f"embedded-postgres-binaries-{os_tag}-{arch}"


def artifact_url(version: str = PG_VERSION) -> str:
    art = artifact_name(version)
    return f"{_MAVEN}/{art}/{version}/{art}-{version}.jar"


def install_dir(root: Path, version: str = PG_VERSION) -> Path:
    """Carpeta donde se extraen los binarios (`bin`, `lib`, `share`)."""

    return Path(root) / ".tools" / "pg" / version


def bin_dir(root: Path, version: str = PG_VERSION) -> Path:
    return install_dir(root, version) / "bin"


def _executable(bindir: Path, name: str) -> str:
    exe = Path(bindir) / (name + (".exe" if os.name == "nt" else ""))
    return str(exe)


def _entorno(bindir: Path) -> dict:
    """Entorno con la carpeta `lib/` del paquete para encontrar las DLL/.so."""

    env = os.environ.copy()
    lib = str(Path(bindir).parent / "lib")
    if os.name == "nt":
        env["PATH"] = lib + os.pathsep + env.get("PATH", "")
    else:
        previo = env.get("LD_LIBRARY_PATH", "")
        env["LD_LIBRARY_PATH"] = lib + (os.pathsep + previo if previo else "")
    return env


def ensure_binaries(root: Path, version: str = PG_VERSION, log=print) -> Path:
    """Descarga y extrae los binarios si faltan. Devuelve la carpeta `bin/`."""

    destino = install_dir(root, version)
    bindir = destino / "bin"
    marcador = destino / ".listo"
    if marcador.exists() and bindir.exists():
        return bindir

    destino.mkdir(parents=True, exist_ok=True)
    url = artifact_url(version)
    log(f"[pg] Descargando PostgreSQL portable {version} (una sola vez)...")
    with urllib.request.urlopen(url, timeout=180) as respuesta:  # noqa: S310
        jar_bytes = respuesta.read()

    with zipfile.ZipFile(io.BytesIO(jar_bytes)) as z:
        internos = [n for n in z.namelist() if n.endswith((".txz", ".tar.xz"))]
        if not internos:
            raise RuntimeError("El paquete descargado no contiene un comprimido .txz")
        txz = z.read(internos[0])

    with tarfile.open(fileobj=io.BytesIO(txz), mode="r:xz") as tar:
        tar.extractall(destino)  # noqa: S202 - contenido confiable (build oficial)

    if not bindir.exists():
        raise RuntimeError("No se encontró la carpeta bin/ tras extraer PostgreSQL")

    for exe in bindir.iterdir():
        try:
            exe.chmod(exe.stat().st_mode | 0o111)
        except OSError:  # pragma: no cover - sistemas sin permisos POSIX
            pass

    marcador.write_text(version, encoding="utf-8")
    log(f"[pg] Binarios listos en {destino}")
    return bindir


def inicializar(bindir: Path, data_dir: Path, usuario: str = "teqruta", log=print) -> None:
    """Ejecuta ``initdb`` si el directorio de datos aún no existe."""

    data_dir = Path(data_dir)
    if (data_dir / "PG_VERSION").exists():
        return
    data_dir.mkdir(parents=True, exist_ok=True)
    log(f"[pg] Inicializando el clúster de datos en {data_dir}")
    resultado = subprocess.run(
        [
            _executable(bindir, "initdb"),
            "-D",
            str(data_dir),
            "-U",
            usuario,
            "--auth=trust",  # solo escucha en loopback (uso local de desarrollo)
            "-E",
            "UTF8",
        ],
        capture_output=True,
        text=True,
        env=_entorno(bindir),
    )
    if resultado.returncode != 0:
        raise RuntimeError(
            "No se pudo inicializar el clúster de PostgreSQL:\n"
            f"{resultado.stdout}\n{resultado.stderr}"
        )


def esta_corriendo(bindir: Path, data_dir: Path) -> bool:
    """``True`` si el servidor del directorio de datos está en ejecución."""

    if not (Path(data_dir) / "PG_VERSION").exists():
        return False
    resultado = subprocess.run(
        [_executable(bindir, "pg_ctl"), "-D", str(data_dir), "status"],
        capture_output=True,
        env=_entorno(bindir),
    )
    return resultado.returncode == 0


def iniciar(bindir: Path, data_dir: Path, puerto: int, log_file: Path, log=print) -> None:
    """Arranca el servidor en el puerto indicado (queda corriendo en segundo plano)."""

    Path(log_file).parent.mkdir(parents=True, exist_ok=True)
    log(f"[pg] Arrancando PostgreSQL en 127.0.0.1:{puerto}")
    # Sin tuberías capturadas: si el proceso hijo (postgres) heredara los pipes,
    # `subprocess.run` esperaría a que el servidor termine y bloquearía la API.
    # La salida de diagnóstico queda en `log_file`.
    resultado = subprocess.run(
        [
            _executable(bindir, "pg_ctl"),
            "-D",
            str(data_dir),
            "-o",
            f"-p {puerto}",
            "-l",
            str(log_file),
            "start",
        ],
        stdin=subprocess.DEVNULL,
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        env=_entorno(bindir),
    )
    if resultado.returncode != 0:
        detalle = ""
        try:
            detalle = Path(log_file).read_text(encoding="utf-8", errors="replace")[-1500:]
        except OSError:
            pass
        raise RuntimeError(
            "No se pudo iniciar PostgreSQL.\n"
            f"Revisa el log {log_file}:\n{detalle}"
        )


def detener(bindir: Path, data_dir: Path) -> None:
    """Detiene el servidor si está corriendo."""

    if not esta_corriendo(bindir, data_dir):
        return
    subprocess.run(
        [_executable(bindir, "pg_ctl"), "-D", str(data_dir), "-m", "fast", "stop"],
        capture_output=True,
        env=_entorno(bindir),
    )


def detener_proyecto(root: Path, log=print) -> bool:
    """Detiene el PostgreSQL portable del proyecto. Devuelve ``True`` si actuó."""

    bindir = bin_dir(root)
    data_dir = Path(root) / "instance" / "pgdata"
    if not bindir.exists() or not (data_dir / "PG_VERSION").exists():
        return False
    detener(bindir, data_dir)
    log("[pg] PostgreSQL portable detenido.")
    return True
