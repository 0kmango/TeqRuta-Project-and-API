"""Fábrica de la aplicación Flask TeqRuta.

Estructura basada en Blueprints (Auth, Viajes, Reportes, Mantenedores y Admin)
según el requisito de mantenibilidad de la ERS.
"""

from __future__ import annotations

import os
import secrets as secrets_lib

import click
from flask import Flask, request
from werkzeug.middleware.proxy_fix import ProxyFix

from .config import Config
from .db_bootstrap import ensure_postgres_database
from .errors import register_error_handlers
from .extensions import cors, db
from .observability import init_sentry
from .seed import seed_database

# Valores de ejemplo o débiles que nunca deben usarse en producción.
_SECRETOS_DE_EJEMPLO = {
    "",
    "dev-secret-teqruta-cambiar",
    "cambia-esta-clave-en-produccion",
    "cambia-este-secreto-jwt-en-produccion",
    "testing-secret",
}
_LONGITUD_MINIMA_SECRETO = 32


def _validar_secretos(app: Flask) -> None:
    """Garantiza secretos fuertes en producción y aleatorios en desarrollo.

    - ``production``: falla al arrancar si ``SECRET_KEY`` o ``JWT_SECRET_KEY``
      faltan, son valores de ejemplo, miden menos de 32 caracteres o son iguales.
    - ``development``: si faltan o son débiles se generan secretos aleatorios
      efímeros para ese proceso (nunca se usan claves conocidas).
    - ``testing``: usa los valores de ``TestingConfig``.
    """

    env = str(app.config.get("APP_ENV") or "development").strip().lower()

    if env == "testing":
        return

    if env == "production":
        problemas: list[str] = []
        for clave in ("SECRET_KEY", "JWT_SECRET_KEY"):
            valor = str(app.config.get(clave) or "").strip()
            if valor in _SECRETOS_DE_EJEMPLO:
                problemas.append(f"{clave} no está definida o usa un valor de ejemplo")
            elif len(valor) < _LONGITUD_MINIMA_SECRETO:
                problemas.append(
                    f"{clave} debe tener al menos {_LONGITUD_MINIMA_SECRETO} caracteres"
                )
        if not problemas and app.config.get("SECRET_KEY") == app.config.get("JWT_SECRET_KEY"):
            problemas.append("SECRET_KEY y JWT_SECRET_KEY deben ser distintas")
        if problemas:
            detalle = "\n  - ".join(problemas)
            raise RuntimeError(
                "Configuración de producción insegura:\n  - "
                f"{detalle}\n"
                "Genera secretos aleatorios con: python3 scripts/preparar_env_produccion.py"
            )
        return

    # Desarrollo / otros entornos locales: nunca dejar claves conocidas.
    for clave in ("SECRET_KEY", "JWT_SECRET_KEY"):
        valor = str(app.config.get(clave) or "").strip()
        if valor in _SECRETOS_DE_EJEMPLO:
            app.config[clave] = secrets_lib.token_urlsafe(48)
            app.logger.warning(
                "%s no definida o débil: se generó un secreto aleatorio efímero para este proceso. "
                "Define una clave estable en .env (make setup la genera).",
                clave,
            )


def create_app(config_object=None) -> Flask:
    app = Flask(__name__, instance_relative_config=True)
    app.config.from_object(config_object or Config)

    try:
        os.makedirs(app.instance_path, exist_ok=True)
    except OSError:
        pass

    _validar_secretos(app)

    # Ngrok/Nginx terminan TLS y reenvían X-Forwarded-Proto/Host/For. Sin esto
    # Flask generaría URLs http:// y vería 127.0.0.1 como cliente.
    if app.config.get("TRUST_PROXY", True):
        app.wsgi_app = ProxyFix(
            app.wsgi_app, x_for=1, x_proto=1, x_host=1, x_port=1, x_prefix=1
        )

    app.json.sort_keys = False
    init_sentry(app)
    db.init_app(app)
    cors.init_app(
        app,
        origins=app.config.get("CORS_ORIGINS") or [],
        methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=["Content-Type", "Authorization", "Accept"],
        max_age=600,
    )

    register_error_handlers(app)
    register_blueprints(app)
    register_cli(app)

    @app.after_request
    def _cabeceras_seguridad(response):
        response.headers.setdefault("X-Content-Type-Options", "nosniff")
        response.headers.setdefault("X-Frame-Options", "DENY")
        response.headers.setdefault("Referrer-Policy", "no-referrer")
        response.headers.setdefault("X-Permitted-Cross-Domain-Policies", "none")
        response.headers.setdefault(
            "Permissions-Policy", "geolocation=(), microphone=(), camera=()"
        )
        # Las respuestas de la API con datos personales no deben quedar en cachés.
        if request.path.startswith("/api/"):
            response.headers.setdefault("Cache-Control", "no-store")
        if request.is_secure:
            response.headers.setdefault(
                "Strict-Transport-Security", "max-age=31536000; includeSubDomains"
            )
        return response

    with app.app_context():
        if app.config.get("AUTO_CREATE_DB", True):
            _inicializar_base(app)

    return app


def _inicializar_base(app: Flask) -> None:
    """Crea la base PostgreSQL (si falta) y las tablas; siembra los datos base."""

    database_url = app.config["SQLALCHEMY_DATABASE_URI"]
    try:
        ensure_postgres_database(database_url)
        db.create_all()
    except Exception as exc:  # noqa: BLE001 - se re-lanza con una guía accionable
        raise RuntimeError(
            "No se pudo preparar la base de datos al iniciar la API.\n"
            f"  DATABASE_URL = {database_url}\n"
            "  Revisa que PostgreSQL esté corriendo y que usuario/clave/puerto existan.\n"
            "  Sugerencia: `make db-postgres` levanta uno local en el puerto 5433."
        ) from exc

    if (
        app.config.get("SEED_DEMO_USERS")
        or app.config.get("SEED_DEMO_CATALOGOS")
        or app.config.get("SEED_DEFAULT_DESTINATIONS")
    ):
        seed_database(app)


def register_blueprints(app: Flask) -> None:
    from .admin.routes import bp as admin_bp
    from .api import bp as api_bp
    from .auth.routes import bp as auth_bp
    from .mantenedores.routes import bp as mantenedores_bp
    from .reportes.routes import bp as reportes_bp
    from .viajes.routes import bp as viajes_bp

    app.register_blueprint(api_bp)
    app.register_blueprint(auth_bp, url_prefix="/api/auth")
    app.register_blueprint(viajes_bp, url_prefix="/api/viajes")
    app.register_blueprint(reportes_bp, url_prefix="/api/reportes")
    app.register_blueprint(mantenedores_bp, url_prefix="/api/mantenedores")
    app.register_blueprint(admin_bp, url_prefix="/admin")


def register_cli(app: Flask) -> None:
    """Comandos para preparar una base PostgreSQL sin datos demo."""

    @app.cli.command("init-db")
    def init_db_command() -> None:
        """Crea la base (PostgreSQL) y las tablas; carga demo si está activo."""

        ensure_postgres_database(app.config["SQLALCHEMY_DATABASE_URI"])
        db.create_all()
        if (
            app.config.get("SEED_DEMO_USERS")
            or app.config.get("SEED_DEMO_CATALOGOS")
            or app.config.get("SEED_DEFAULT_DESTINATIONS")
        ):
            seed_database(app)
            click.echo("Tablas creadas y datos base cargados.")
        else:
            click.echo("Tablas creadas (sin datos demo).")

    @app.cli.command("create-admin")
    @click.option("--email", prompt="Email", help="Correo del administrador")
    @click.option(
        "--password",
        prompt=True,
        hide_input=True,
        confirmation_prompt=True,
        help="Contraseña (mínimo 8 caracteres)",
    )
    @click.option("--nombre", prompt="Nombre", help="Nombre visible")
    def create_admin_command(email: str, password: str, nombre: str) -> None:
        """Crea un usuario administrador en una base existente."""

        from .models import User
        from .security import hash_password

        email = email.strip().lower()
        nombre = nombre.strip()
        if not email or not nombre:
            raise click.ClickException("Email y nombre son obligatorios")
        if len(password) < 8:
            raise click.ClickException("La contraseña debe tener al menos 8 caracteres")
        if User.query.filter_by(email=email).first():
            raise click.ClickException(f"El email {email} ya está registrado")

        db.session.add(
            User(
                email=email,
                password_hash=hash_password(password),
                nombre=nombre,
                rol="admin",
                cargo="Administrador del Sistema",
                activo=True,
            )
        )
        db.session.commit()
        click.echo(f"Administrador {email} creado.")
