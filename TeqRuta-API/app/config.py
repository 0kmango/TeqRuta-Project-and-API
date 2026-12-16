"""Configuración centralizada de la API TeqRuta.

Todos los valores podemos sobreescribirlos mediante variables de entorno,
lo que permite usar la misma base de código en local, con Ngrok o en producción.
"""

from __future__ import annotations

import os
from datetime import timedelta
from pathlib import Path

from sqlalchemy.engine import make_url

try:  # python-dotenv es parte de requirements; el fallback mantiene el API usable sin él.
    from dotenv import load_dotenv

    load_dotenv(Path(__file__).resolve().parent.parent / ".env")
except ImportError:  # pragma: no cover - solo si se omite python-dotenv
    pass


def _bool(name: str, default: bool = False) -> bool:
    return os.getenv(name, str(default)).strip().lower() in {"1", "true", "yes", "on"}


def _origenes_cors(valor: str | None) -> list[str] | str:
    """Convierte ``CORS_ORIGINS`` en una lista de orígenes permitidos.

    Por defecto queda vacío: la app Android no envía ``Origin`` y el panel web
    es del mismo origen, así que no se necesita CORS abierto. Usa ``*`` solo si
    realmente se publica la API para un frontend de otro dominio.
    """

    texto = (valor or "").strip()
    if not texto:
        return []
    if texto == "*":
        return "*"
    return [origen.strip().rstrip("/") for origen in texto.split(",") if origen.strip()]


def normalize_database_url(url: str) -> str:
    """Normaliza URLs de PostgreSQL para usar el driver psycopg 3.

    Railway, Heroku y otros proveedores entregan `postgres://`; SQLAlchemy 2.x
    necesita un driver explícito. Las URLs SQLite se dejan intactas.
    """

    value = (url or "").strip()
    if value.startswith("postgres://"):
        return "postgresql+psycopg://" + value.removeprefix("postgres://")
    if value.startswith("postgresql://"):
        return "postgresql+psycopg://" + value.removeprefix("postgresql://")
    return value


# Base de datos por defecto: **PostgreSQL** en el puerto **5433** (no el 5432
# estándar) para evitar conflictos con una instancia local y con redes
# académicas donde algunos puertos están restringidos.
DEFAULT_DATABASE_URL = "postgresql+psycopg://teqruta:teqruta@127.0.0.1:5433/teqruta"


def build_database_url() -> str:
    """Resuelve la URL de la base de datos.

    Prioridad: ``DATABASE_URL``; si no existe, ``DEFAULT_DATABASE_URL``
    (PostgreSQL en el puerto 5433). La variable ``POSTGRES_PORT`` (o
    ``DB_PORT``) permite cambiar solo el puerto sin reescribir toda la URL.
    """

    url = normalize_database_url(os.getenv("DATABASE_URL") or DEFAULT_DATABASE_URL)
    port = (os.getenv("POSTGRES_PORT") or os.getenv("DB_PORT") or "").strip()
    if port and url.startswith("postgresql"):
        try:
            return make_url(url).set(port=int(port)).render_as_string(hide_password=False)
        except (ValueError, TypeError):
            return url
    return url


def _engine_options(database_url: str) -> dict:
    """Opciones de pool adecuadas para SQLite o PostgreSQL."""

    if database_url.startswith("sqlite:"):
        return {"connect_args": {"check_same_thread": False}}
    return {
        "pool_pre_ping": True,
        "pool_recycle": int(os.getenv("DB_POOL_RECYCLE", "280")),
        "pool_size": int(os.getenv("DB_POOL_SIZE", "5")),
        "max_overflow": int(os.getenv("DB_MAX_OVERFLOW", "10")),
    }


class Config:
    """Configuración base."""

    APP_ENV = os.getenv("APP_ENV", "development").strip().lower()

    # Servidor: por defecto solo loopback. Ngrok se conecta a 127.0.0.1 y es el
    # único punto de entrada público; el puerto interno nunca se expone en la LAN.
    HOST = os.getenv("HOST", "127.0.0.1")
    PORT = int(os.getenv("PORT", "5000"))
    # Confiar en X-Forwarded-* solo tiene sentido si el puerto está en loopback
    # (Ngrok, Nginx o proxy local). Si se expone en LAN, se desactiva por defecto.
    TRUST_PROXY = _bool("TRUST_PROXY", HOST in {"127.0.0.1", "localhost", "::1"})
    PUBLIC_BASE_URL = os.getenv("PUBLIC_BASE_URL", "").rstrip("/")

    # Los secretos NO tienen valor por defecto en el código. En desarrollo,
    # `create_app` genera secretos aleatorios efímeros; en producción la API
    # se niega a arrancar si faltan o son débiles (ver app/__init__.py).
    SECRET_KEY = os.getenv("SECRET_KEY", "").strip()
    JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY", "").strip()
    JWT_ACCESS_TOKEN_EXPIRES = timedelta(hours=int(os.getenv("JWT_EXPIRE_HOURS", "8")))
    PASSWORD_MIN_LENGTH = int(os.getenv("PASSWORD_MIN_LENGTH", "8"))
    # El auto-registro público queda deshabilitado por defecto: las cuentas
    # las crea un administrador desde /admin o con `flask create-admin`.
    ALLOW_PUBLIC_REGISTER = _bool("ALLOW_PUBLIC_REGISTER", False)

    # Sesión del dashboard web (independiente del JWT de la app móvil).
    SESSION_COOKIE_NAME = "teqruta_admin"
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = "Lax"
    SESSION_COOKIE_SECURE = _bool("SESSION_COOKIE_SECURE", APP_ENV == "production")
    PERMANENT_SESSION_LIFETIME = timedelta(hours=int(os.getenv("SESSION_HOURS", "8")))

    # Límite de cuerpo: suficiente para fotos comprimidas o cargas administrativas.
    MAX_CONTENT_LENGTH = int(os.getenv("MAX_CONTENT_LENGTH_MB", "16")) * 1024 * 1024

    # PostgreSQL por defecto (puerto 5433). Al iniciar, `create_app` verifica que
    # la base exista y la crea si falta (ver `ensure_postgres_database`).
    SQLALCHEMY_DATABASE_URI = build_database_url()
    POSTGRES_PORT = int(
        (os.getenv("POSTGRES_PORT") or os.getenv("DB_PORT") or "5433").strip() or "5433"
    )
    SQLALCHEMY_TRACK_MODIFICATIONS = False
    SQLALCHEMY_ENGINE_OPTIONS = _engine_options(SQLALCHEMY_DATABASE_URI)
    AUTO_CREATE_DB = _bool("AUTO_CREATE_DB", True)
    # Crea las cuentas base (técnico/jefe/gerencia/admin) con contraseñas base
    # fijas por rol; SEED_DEMO_PASSWORD (mínimo 8 caracteres), si se define,
    # reemplaza a todas ellas.
    SEED_DEMO_USERS = _bool("SEED_DEMO_USERS", True)
    SEED_DEMO_PASSWORD = os.getenv("SEED_DEMO_PASSWORD", "")
    # Los destinos base (clínicas) se siembran por defecto si faltan; la app
    # Android los necesita para cachear el catálogo sin conexión.
    SEED_DEFAULT_DESTINATIONS = _bool("SEED_DEFAULT_DESTINATIONS", True)
    # La flota y la tarifa base NO se siembran por defecto: la idea es que la API
    # arranque con esos datos vacíos y se carguen manualmente (app Android o panel
    # /admin). Define SEED_DEMO_CATALOGOS=true para demo (incluye también destinos).
    SEED_DEMO_CATALOGOS = _bool("SEED_DEMO_CATALOGOS", False)

    # Vacío por defecto: la app móvil no envía Origin. Acepta lista separada por comas.
    CORS_ORIGINS = _origenes_cors(os.getenv("CORS_ORIGINS"))
    PREFERRED_URL_SCHEME = os.getenv("PREFERRED_URL_SCHEME", "https")

    # Observabilidad: si SENTRY_DSN está vacío, el SDK no se inicializa.
    SENTRY_DSN = os.getenv("SENTRY_DSN", "").strip()
    SENTRY_ENVIRONMENT = os.getenv("SENTRY_ENVIRONMENT", APP_ENV)
    SENTRY_RELEASE = os.getenv("SENTRY_RELEASE", "teqruta-api@1.0.0")
    SENTRY_TRACES_SAMPLE_RATE = max(
        0.0, min(1.0, float(os.getenv("SENTRY_TRACES_SAMPLE_RATE", "0.0")))
    )
    SENTRY_SEND_DEFAULT_PII = _bool("SENTRY_SEND_DEFAULT_PII", False)

    # Fuente pública de precios de combustible.
    FUEL_PRICE_URL = os.getenv("FUEL_PRICE_URL", "https://ahorrahogar.cl/datos/datos.json")
    FUEL_PRICE_TIMEOUT = float(os.getenv("FUEL_PRICE_TIMEOUT", "5"))
    FUEL_PRICE_CACHE_HOURS = int(os.getenv("FUEL_PRICE_CACHE_HOURS", "24"))
    FUEL_REGION_CODE = os.getenv("FUEL_REGION_CODE", "8")  # 8 = Biobío
    FUEL_DEFAULT_PRICE = float(os.getenv("FUEL_DEFAULT_PRICE", "1597"))
    COSTO_COMBUSTIBLE_TIPO = os.getenv("COSTO_COMBUSTIBLE_TIPO", "93")

    # Motor de cálculo centralizado.
    DEFAULT_RENDIMIENTO_KM_L = float(os.getenv("DEFAULT_RENDIMIENTO_KM_L", "10"))
    DESVIACION_UMBRAL_PCT = float(os.getenv("DESVIACION_UMBRAL_PCT", "10"))


class TestingConfig(Config):
    """Configuración usada por pytest: sin red y con BD en memoria o PostgreSQL.

    Define `TEST_DATABASE_URL` para ejecutar la misma suite contra PostgreSQL
    (lo hace el pipeline de CI y `make test-postgres`).
    """

    TESTING = True
    APP_ENV = "testing"
    HOST = "127.0.0.1"
    PORT = 5000
    TRUST_PROXY = True
    SQLALCHEMY_DATABASE_URI = normalize_database_url(
        os.getenv("TEST_DATABASE_URL", "sqlite:///:memory:")
    )
    SQLALCHEMY_ENGINE_OPTIONS = (
        {} if SQLALCHEMY_DATABASE_URI.startswith("sqlite:") else _engine_options(
            SQLALCHEMY_DATABASE_URI
        )
    )
    FUEL_PRICE_URL = ""
    # Las pruebas crean sus propios usuarios con contraseñas aleatorias (conftest.py);
    # no se siembran usuarios demo con credenciales conocidas.
    SEED_DEMO_USERS = False
    SEED_DEMO_PASSWORD = ""
    # Las pruebas dependen del catálogo demo (flota y destinos) para verificar el
    # motor de cálculo y el listado de destinos; aquí sí se siembra.
    SEED_DEFAULT_DESTINATIONS = True
    SEED_DEMO_CATALOGOS = True
    AUTO_CREATE_DB = True
    ALLOW_PUBLIC_REGISTER = True
    JWT_SECRET_KEY = "testing-jwt-secret-sufficiently-long-1234567890"
    SECRET_KEY = "testing-secret-para-pruebas-1234567890abcd"
    SESSION_COOKIE_SECURE = False
    SENTRY_DSN = ""
    CORS_ORIGINS = []
