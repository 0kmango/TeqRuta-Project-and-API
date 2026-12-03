"""Pruebas del selector de binarios portables (sin descargar nada)."""

from __future__ import annotations

from app import pg_portable


def _simular(monkeypatch, sistema: str, maquina: str) -> None:
    monkeypatch.setattr(pg_portable.platform, "system", lambda: sistema)
    monkeypatch.setattr(pg_portable.platform, "machine", lambda: maquina)


def test_artifact_windows(monkeypatch):
    _simular(monkeypatch, "Windows", "AMD64")
    assert pg_portable.artifact_name("16.9.0") == "embedded-postgres-binaries-windows-amd64"


def test_artifact_linux_amd64(monkeypatch):
    _simular(monkeypatch, "Linux", "x86_64")
    assert pg_portable.artifact_name("16.9.0") == "embedded-postgres-binaries-linux-amd64"


def test_artifact_linux_arm(monkeypatch):
    _simular(monkeypatch, "Linux", "aarch64")
    assert pg_portable.artifact_name("16.9.0") == "embedded-postgres-binaries-linux-arm64v8"


def test_artifact_darwin_arm(monkeypatch):
    _simular(monkeypatch, "Darwin", "arm64")
    assert pg_portable.artifact_name("16.9.0") == "embedded-postgres-binaries-darwin-arm64v8"


def test_artifact_url_apunta_a_maven(monkeypatch):
    _simular(monkeypatch, "Linux", "x86_64")
    url = pg_portable.artifact_url("16.9.0")
    assert url.startswith("https://repo1.maven.org/maven2/io/zonky/test/postgres/")
    assert url.endswith(
        "embedded-postgres-binaries-linux-amd64/16.9.0/"
        "embedded-postgres-binaries-linux-amd64-16.9.0.jar"
    )


def test_bin_dir_estructura(tmp_path):
    assert pg_portable.bin_dir(tmp_path, "16.9.0") == (
        tmp_path / ".tools" / "pg" / "16.9.0" / "bin"
    )