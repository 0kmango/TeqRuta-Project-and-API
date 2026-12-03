"""Creación automática de la base de datos PostgreSQL al iniciar la API.

``db.create_all()`` de SQLAlchemy crea las **tablas** dentro de una base que ya
debe existir. Este módulo hace el paso previo: si el motor es PostgreSQL y la
base indicada en ``DATABASE_URL`` no existe, la crea conectándose a la base de
mantenimiento (``postgres``). Para SQLite u otros motores no hace nada.
"""

from __future__ import annotations

import logging
import os

from sqlalchemy.engine import URL, make_url

logger = logging.getLogger(__name__)


def _is_postgres(url: URL) -> bool:
    return (url.get_backend_name() or "").startswith("postgres")


def ensure_postgres_database(
    database_url: str, *, maintenance_db: str | None = None
) -> bool:
    """Garantiza que la base de datos exista.

    Devuelve ``True`` si la creó en esta llamada, ``False`` si ya existía o si no
    aplica (SQLite, URL vacía o driver ausente).
    """

    if not database_url or not str(database_url).strip():
        return False

    try:
        url = make_url(database_url)
    except Exception:  # URL inválida: se deja que SQLAlchemy reporte el error real
        logger.warning("DATABASE_URL no es una URL válida: %r", database_url)
        return False

    if not _is_postgres(url):
        # SQLite y otros motores crean su almacenamiento por sí solos.
        return False

    database = url.database
    if not database:
        return False

    try:
        import psycopg
        from psycopg import sql as psql
        from psycopg.errors import DuplicateDatabase
    except ImportError:  # pragma: no cover - solo si falta el driver
        logger.warning(
            "psycopg no está instalado; no se pudo verificar/crear la base '%s'.",
            database,
        )
        return False

    maintenance = maintenance_db or os.getenv("POSTGRES_MAINTENANCE_DB", "postgres")
    try:
        connect_timeout = int(os.getenv("DB_CONNECT_TIMEOUT", "5") or "5")
    except ValueError:
        connect_timeout = 5
    conexion = {
        "host": url.host or "127.0.0.1",
        "port": url.port or 5432,
        "user": url.username or "postgres",
        "password": url.password or "",
        "dbname": maintenance,
        "connect_timeout": connect_timeout,
    }

    with psycopg.connect(**conexion) as conn:
        conn.autocommit = True
        with conn.cursor() as cursor:
            cursor.execute("SELECT 1 FROM pg_database WHERE datname = %s", (database,))
            if cursor.fetchone() is not None:
                return False
            try:
                cursor.execute(
                    psql.SQL("CREATE DATABASE {}").format(psql.Identifier(database))
                )
            except DuplicateDatabase:  # otra instancia la creó en paralelo
                return False

    logger.info("Base de datos PostgreSQL '%s' creada automáticamente.", database)
    return True
