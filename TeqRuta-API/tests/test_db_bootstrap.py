"""Pruebas de la URL por defecto (PostgreSQL) y de la creación automática de la base."""

from __future__ import annotations

import psycopg

from app.config import DEFAULT_DATABASE_URL, build_database_url
from app.db_bootstrap import ensure_postgres_database


class _FakeCursor:
    def __init__(self, existe: bool) -> None:
        self._existe = existe
        self.ejecutados: list[str] = []

    def execute(self, query, params=None) -> None:
        self.ejecutados.append(str(query))

    def fetchone(self):
        return (1,) if self._existe else None

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False


class _FakeConn:
    def __init__(self, existe: bool) -> None:
        self.autocommit = False
        self.cursor_obj = _FakeCursor(existe)

    def cursor(self):
        return self.cursor_obj

    def __enter__(self):
        return self

    def __exit__(self, *args):
        return False


def test_ensure_postgres_database_crea_la_base_si_falta(monkeypatch):
    capturado: dict = {}

    def fake_connect(**kwargs):
        capturado.update(kwargs)
        return _FakeConn(existe=False)

    monkeypatch.setattr(psycopg, "connect", fake_connect)

    creada = ensure_postgres_database(
        "postgresql+psycopg://teqruta:secreto@db.local:5433/teqruta"
    )

    assert creada is True
    assert capturado["host"] == "db.local"
    assert capturado["port"] == 5433
    assert capturado["user"] == "teqruta"
    assert capturado["password"] == "secreto"
    # Se conecta a la base de mantenimiento, no a la base a crear.
    assert capturado["dbname"] == "postgres"


def test_ensure_postgres_database_no_crea_si_ya_existe(monkeypatch):
    monkeypatch.setattr(psycopg, "connect", lambda **kwargs: _FakeConn(existe=True))

    assert ensure_postgres_database("postgresql+psycopg://u:p@host:5433/teqruta") is False


def test_create_app_falla_con_mensaje_claro_si_la_base_no_responde(monkeypatch):
    import pytest

    from app import create_app
    from app.config import Config

    class BrokenConfig(Config):
        SQLALCHEMY_DATABASE_URI = "postgresql+psycopg://u:p@127.0.0.1:5999/nope"
        AUTO_CREATE_DB = True
        SEED_DEMO_USERS = False

    def falla(**kwargs):
        raise psycopg.OperationalError("connection refused")

    monkeypatch.setattr(psycopg, "connect", falla)

    with pytest.raises(RuntimeError) as excinfo:
        create_app(BrokenConfig)

    assert "make db-postgres" in str(excinfo.value)


def test_url_por_defecto_es_postgresql_en_puerto_5433(monkeypatch):
    monkeypatch.delenv("DATABASE_URL", raising=False)
    monkeypatch.delenv("POSTGRES_PORT", raising=False)
    monkeypatch.delenv("DB_PORT", raising=False)

    url = build_database_url()

    assert url.startswith("postgresql+psycopg://")
    assert ":5433/" in url
    assert url == DEFAULT_DATABASE_URL


def test_postgres_port_cambia_solo_el_puerto(monkeypatch):
    monkeypatch.setenv("DATABASE_URL", "postgresql+psycopg://u:p@host:5433/db")
    monkeypatch.setenv("POSTGRES_PORT", "6543")

    assert build_database_url() == "postgresql+psycopg://u:p@host:6543/db"


def test_postgres_port_no_afecta_sqlite(monkeypatch):
    monkeypatch.setenv("DATABASE_URL", "sqlite:///teqruta.db")
    monkeypatch.setenv("POSTGRES_PORT", "6543")

    assert build_database_url() == "sqlite:///teqruta.db"


def test_ensure_postgres_database_ignora_sqlite_y_url_vacia():
    # No se conecta a ningún servidor: solo comprueba que no aplica.
    assert ensure_postgres_database("") is False
    assert ensure_postgres_database("   ") is False
    assert ensure_postgres_database("sqlite:///teqruta.db") is False
