"""Pruebas del arranque automático de PostgreSQL (sin red real)."""

from __future__ import annotations

import pytest

from app import db_autostart


def test_servidor_disponible_detecta_puerto_cerrado():
    # Puerto 1 casi nunca tiene un servicio escuchando.
    assert db_autostart.servidor_disponible("127.0.0.1", 1, timeout=0.3) is False


def test_asegurar_postgres_usa_servidor_existente(monkeypatch):
    monkeypatch.setattr(db_autostart, "servidor_disponible", lambda *a, **k: True)

    url = db_autostart.asegurar_postgres(
        "postgresql+psycopg://u:p@127.0.0.1:5433/teqruta"
    )

    assert url == "postgresql+psycopg://u:p@127.0.0.1:5433/teqruta"


def test_asegurar_postgres_ignora_sqlite():
    url = db_autostart.asegurar_postgres("sqlite:///teqruta.db")
    assert url == "sqlite:///teqruta.db"


def test_asegurar_postgres_levanta_portable(monkeypatch, tmp_path):
    # Servidor caído al inicio.
    monkeypatch.setattr(db_autostart, "servidor_disponible", lambda *a, **k: False)
    # Evita descargar/ejecutar nada real.
    monkeypatch.setattr(db_autostart.pg_portable, "ensure_binaries", lambda *a, **k: tmp_path / "bin")
    monkeypatch.setattr(db_autostart.pg_portable, "inicializar", lambda *a, **k: None)
    monkeypatch.setattr(db_autostart.pg_portable, "esta_corriendo", lambda *a, **k: False)
    monkeypatch.setattr(db_autostart.pg_portable, "iniciar", lambda *a, **k: None)
    monkeypatch.setattr(db_autostart, "_esperar", lambda *a, **k: True)

    url = db_autostart.asegurar_postgres(
        "postgresql+psycopg://u:p@127.0.0.1:5433/teqruta",
        project_root=tmp_path,
        log=lambda *_: None,
    )

    assert url == "postgresql+psycopg://u:p@127.0.0.1:5433/teqruta"


def test_asegurar_postgres_falla_con_mensaje_claro(monkeypatch, tmp_path):
    monkeypatch.setattr(db_autostart, "servidor_disponible", lambda *a, **k: False)
    monkeypatch.setattr(
        db_autostart.pg_portable,
        "ensure_binaries",
        lambda *a, **k: (_ for _ in ()).throw(RuntimeError("sin internet")),
    )
    monkeypatch.setattr(db_autostart, "_docker_disponible", lambda: False)

    with pytest.raises(RuntimeError) as excinfo:
        db_autostart.asegurar_postgres(
            "postgresql+psycopg://u:p@127.0.0.1:5433/teqruta",
            project_root=tmp_path,
            log=lambda *_: None,
        )

    assert "make db-postgres" in str(excinfo.value)