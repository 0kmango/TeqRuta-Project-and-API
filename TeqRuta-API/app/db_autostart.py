"""Levanta PostgreSQL automáticamente para desarrollo (Windows, Linux y macOS).

Orden de intentos al iniciar la API:

1. Si ya hay un servidor escuchando en el host/puerto de `DATABASE_URL`, se usa.
2. Si no, se levanta un **PostgreSQL portable** (descarga única, sin Docker ni
   instalación; ver `app.pg_portable`).
3. Si lo anterior falla y hay **Docker**, se levanta un contenedor.
4. Si nada funciona, se lanza un error claro con instrucciones.

No depende de nada preinstalado: solo de Python y (la primera vez) de internet
para descargar los binarios portables.
"""

from __future__ import annotations

import os
import shutil
import socket
import subprocess
import time
from pathlib import Path

from sqlalchemy.engine import make_url

from . import pg_portable
from .config import DEFAULT_DATABASE_URL, normalize_database_url

RAIZ_PROYECTO = Path(__file__).resolve().parent.parent
NOMBRE_CONTENEDOR = "teqruta-postgres"


def servidor_disponible(host: str, port: int, timeout: float = 1.0) -> bool:
    """``True`` si hay algo escuchando en `host:port`."""

    try:
        with socket.create_connection((host, port), timeout=timeout):
            return True
    except OSError:
        return False


def _con_puerto(url, host: str, port: int) -> str:
    return url.set(host=host, port=port).render_as_string(hide_password=False)


def _esperar(host: str, port: int, intentos: int = 60, pausa: float = 0.5) -> bool:
    for _ in range(intentos):
        if servidor_disponible(host, port):
            return True
        time.sleep(pausa)
    return servidor_disponible(host, port)


def _docker_disponible() -> bool:
    if not shutil.which("docker"):
        return False
    try:
        return subprocess.run(["docker", "info"], capture_output=True).returncode == 0
    except OSError:  # pragma: no cover - docker ausente
        return False


def _docker_levantar(port: int, usuario: str, password: str, db: str, log=print) -> None:
    subprocess.run(["docker", "rm", "-f", NOMBRE_CONTENEDOR], capture_output=True)
    resultado = subprocess.run(
        [
            "docker",
            "run",
            "-d",
            "--name",
            NOMBRE_CONTENEDOR,
            "-e",
            f"POSTGRES_USER={usuario}",
            "-e",
            f"POSTGRES_PASSWORD={password}",
            "-e",
            f"POSTGRES_DB={db}",
            "-p",
            f"{port}:5432",
            "postgres:16-alpine",
        ],
        capture_output=True,
        text=True,
    )
    if resultado.returncode != 0:
        raise RuntimeError(resultado.stderr.strip() or "docker run falló")
    log(f"[pg] Contenedor Docker '{NOMBRE_CONTENEDOR}' levantado en 127.0.0.1:{port}")


def asegurar_postgres(
    database_url: str | None = None,
    *,
    project_root: Path | None = None,
    log=print,
) -> str:
    """Garantiza un PostgreSQL accesible y devuelve la URL a usar."""

    root = Path(project_root or RAIZ_PROYECTO)
    url_texto = normalize_database_url(
        database_url or os.getenv("DATABASE_URL") or DEFAULT_DATABASE_URL
    )
    url = make_url(url_texto)

    if not (url.get_backend_name() or "").startswith("postgres"):
        return url_texto  # SQLite u otro motor: no aplica.

    host = url.host or "127.0.0.1"
    port = url.port or 5433
    usuario = url.username or "teqruta"
    password = url.password or "teqruta"
    db = url.database or "teqruta"

    if servidor_disponible(host, port):
        return url_texto

    # 1) PostgreSQL portable (sin Docker ni instalación).
    try:
        bindir = pg_portable.ensure_binaries(root, log=log)
        data_dir = root / "instance" / "pgdata"
        pg_portable.inicializar(bindir, data_dir, usuario, log=log)
        if not pg_portable.esta_corriendo(bindir, data_dir):
            pg_portable.iniciar(bindir, data_dir, port, root / "instance" / "pg.log", log=log)
        if _esperar(host, port):
            log(f"[pg] PostgreSQL portable listo en {host}:{port}")
            return _con_puerto(url, host, port)
        log("[pg] El PostgreSQL portable no respondió; se intenta con Docker.")
    except Exception as exc:  # noqa: BLE001 - se intenta la siguiente estrategia
        log(f"[pg] No se pudo usar PostgreSQL portable: {exc}")

    # 2) Docker.
    if _docker_disponible():
        try:
            _docker_levantar(port, usuario, password, db, log=log)
            if _esperar(host, port):
                return _con_puerto(url, "127.0.0.1", port)
        except Exception as exc:  # noqa: BLE001
            log(f"[pg] No se pudo usar Docker: {exc}")

    raise RuntimeError(
        "No hay PostgreSQL disponible y no se pudo levantar uno automáticamente.\n"
        f"  DATABASE_URL = {url_texto}\n"
        "  La primera vez se descargan los binarios portables: revisa tu conexión a internet.\n"
        "  Alternativa: levanta uno con `make db-postgres` y define DATABASE_URL/POSTGRES_PORT."
    )


if __name__ == "__main__":  # pragma: no cover - utilidad de línea de comandos
    print(asegurar_postgres())
