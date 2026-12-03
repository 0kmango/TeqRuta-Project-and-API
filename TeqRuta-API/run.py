"""Servidor de desarrollo con **arranque automático de PostgreSQL**.

    python run.py

Antes de crear la aplicación garantiza que haya PostgreSQL disponible:
usa el que ya escuche en `DATABASE_URL`, o levanta uno **portable** (descarga
única, sin Docker ni instalación) y, si no, uno con **Docker**. Así no hay que
preparar la base a mano, ni en Windows ni en Linux.

Para desactivarlo: ``DB_AUTOSTART=false``.

Por defecto escucha solo en 127.0.0.1 para que el puerto interno no quede
expuesto. La salida pública se gestiona con Ngrok (`scripts/tunel.py iniciar`).
Si necesitas exponer el puerto en la LAN usa HOST=0.0.0.0 y TRUST_PROXY=false.
"""

from __future__ import annotations

import os


def _autostart_habilitado() -> bool:
    return os.getenv("DB_AUTOSTART", "true").strip().lower() not in {
        "0",
        "false",
        "no",
        "off",
    }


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


if __name__ == "__main__":
    app = create_application()
    debug = os.getenv("FLASK_DEBUG", "true").strip().lower() in {"1", "true", "yes", "on"}
    app.run(
        host=app.config.get("HOST", "127.0.0.1"),
        port=int(app.config.get("PORT", 5000)),
        debug=debug,
    )
