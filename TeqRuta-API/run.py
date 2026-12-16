"""Servidor de desarrollo con **arranque automático de PostgreSQL y Ngrok**.

    python run.py

Antes de crear la aplicación garantiza que haya PostgreSQL disponible:
usa el que ya escuche en `DATABASE_URL`, o levanta uno **portable** (descarga
única, sin Docker ni instalación) y, si no, uno con **Docker**. Así no hay que
preparar la base a mano, ni en Windows ni en Linux.

Para desactivar PostgreSQL automático: ``DB_AUTOSTART=false``.

Por defecto escucha solo en 127.0.0.1 para que el puerto interno no quede
expuesto. Si ``NGROK_AUTHTOKEN`` está definido en ``.env``, también levanta el
túnel HTTPS de Ngrok, actualiza ``TeqRuta/local.properties`` y muestra tanto la
URL local como el dominio público. Para desactivar el túnel automático:
``TEQRUTA_NGROK_AUTOSTART=false`` (lo usa ``scripts/tunel.py iniciar`` para
gestionar el túnel por su cuenta). Si necesitas exponer el puerto en la LAN usa
HOST=0.0.0.0 y TRUST_PROXY=false.
"""

from __future__ import annotations

import os
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def _cargar_env() -> None:
    """Carga `.env` sin sobrescribir variables ya definidas en el shell."""

    try:
        from dotenv import load_dotenv

        load_dotenv(ROOT / ".env", override=False)
        return
    except ImportError:
        pass
    env_file = ROOT / ".env"
    if not env_file.exists():
        return
    for raw in env_file.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        os.environ.setdefault(key.strip(), value.strip().strip('"').strip("'"))


def _autostart_habilitado() -> bool:
    return os.getenv("DB_AUTOSTART", "true").strip().lower() not in {
        "0",
        "false",
        "no",
        "off",
    }


def _ngrok_autostart_habilitado() -> bool:
    if os.getenv("TEQRUTA_NGROK_AUTOSTART", "true").strip().lower() in {
        "0",
        "false",
        "no",
        "off",
    }:
        return False
    return bool(os.getenv("NGROK_AUTHTOKEN", "").strip())


def _preparar_base() -> None:
    """Asegura un PostgreSQL accesible y exporta su URL a ``DATABASE_URL``."""

    if not _autostart_habilitado():
        return
    from app.db_autostart import asegurar_postgres

    os.environ["DATABASE_URL"] = asegurar_postgres()


def create_application():
    """Crea la app Flask, preparando antes la base de datos."""

    _preparar_base()
    from app import create_app

    return create_app()


def _iniciar_tunel(port: int) -> tuple[str, Path | None]:
    """Levanta Ngrok, registra la URL pública y actualiza el proyecto Android."""

    from scripts import tunel

    tunel.cargar_env()
    if tunel._leer_pid(tunel.NGROK_PID):
        tunel.detener_pid(tunel.NGROK_PID)

    dominio = os.getenv("NGROK_DOMAIN", "").strip()
    tunel.iniciar_ngrok(port, dominio)
    url_publica = tunel.leer_url_publica(timeout=5)
    if not url_publica:
        tunel.detener_pid(tunel.NGROK_PID)
        raise RuntimeError("Ngrok no devolvió una URL pública.")

    tunel.URL_FILE.write_text(url_publica + "\n", encoding="utf-8")
    tunel.PORT_FILE.write_text(f"{port}\n", encoding="utf-8")
    local_props = tunel.actualizar_local_properties(url_publica)
    return url_publica, local_props


def _verificar_salud_publica(url_publica: str) -> None:
    """Comprueba en segundo plano que Flask ya responda a través del túnel."""

    from scripts import tunel

    ok, detalle = tunel.esperar_health(url_publica, timeout=30)
    if ok:
        print(f"[ngrok] Salud pública OK: {url_publica}/api/health ({detalle})", flush=True)
    else:
        print(
            f"[ngrok] AVISO: {url_publica}/api/health no respondió: {detalle}",
            file=sys.stderr,
            flush=True,
        )


def _detener_tunel() -> None:
    from scripts import tunel

    tunel.detener_pid(tunel.NGROK_PID)
    tunel.URL_FILE.unlink(missing_ok=True)
    tunel.PORT_FILE.unlink(missing_ok=True)


if __name__ == "__main__":
    _cargar_env()
    app = create_application()
    debug = os.getenv("FLASK_DEBUG", "true").strip().lower() in {"1", "true", "yes", "on"}
    host = app.config.get("HOST", "127.0.0.1")
    port = int(app.config.get("PORT", 5000))

    # Con el reloader de Flask el proceso padre solo vigila; el hijo atiende.
    proceso_servidor = (not debug) or os.environ.get("WERKZEUG_RUN_MAIN") == "true"

    url_publica: str | None = None
    local_props: Path | None = None
    error_tunel: str | None = None
    if proceso_servidor and _ngrok_autostart_habilitado():
        try:
            url_publica, local_props = _iniciar_tunel(port)
        except Exception as exc:  # noqa: BLE001 - el API local debe seguir disponible
            error_tunel = str(exc)
            print(f"[ngrok] No se pudo iniciar el túnel: {error_tunel}", file=sys.stderr, flush=True)

    if proceso_servidor:
        print()
        print("=" * 68)
        print("  TeqRuta API en ejecución")
        print("=" * 68)
        print(f"  API local   : http://{host}:{port}")
        if url_publica:
            print(f"  Ngrok       : {url_publica}")
            print(f"  Health      : {url_publica}/api/health")
            if local_props:
                print(f"  Android     : {local_props}")
            else:
                print("  Android     : no se encontró el proyecto TeqRuta hermano")
        elif error_tunel:
            print("  Ngrok       : no disponible (ver mensaje arriba)")
        elif os.getenv("TEQRUTA_NGROK_AUTOSTART", "true").strip().lower() in {
            "0",
            "false",
            "no",
            "off",
        }:
            print("  Ngrok       : gestionado por scripts/tunel.py")
        else:
            print("  Ngrok       : no iniciado (falta NGROK_AUTHTOKEN en .env)")
        print("=" * 68)
        print(flush=True)

    if url_publica:
        threading.Thread(
            target=_verificar_salud_publica,
            args=(url_publica,),
            daemon=True,
        ).start()

    try:
        app.run(host=host, port=port, debug=debug)
    finally:
        if url_publica:
            _detener_tunel()
