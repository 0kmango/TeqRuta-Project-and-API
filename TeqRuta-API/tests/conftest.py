import secrets

import pytest

from app import create_app
from app.config import TestingConfig
from app.extensions import db
from app.models import User
from app.security import hash_password

# Usuarios de prueba con contraseñas aleatorias por ejecución: no hay
# credenciales conocidas ni en el código de producción ni en los tests.
TEST_USERS = (
    ("tecnico@teqmed.cl", "tecnico", "Técnico de Servicio", "Técnico de Servicio"),
    ("jefe@teqmed.cl", "jefe", "Jefatura de Servicio Técnico", "Jefe de Servicio Técnico"),
    ("gerencia@teqmed.cl", "gerencia", "Gerencia y Finanzas", "Gerencia y Finanzas"),
    ("admin@teqmed.cl", "admin", "Administrador TeqMed", "Administrador del Sistema"),
)


def _crear_usuarios_de_prueba(app) -> None:
    passwords: dict[str, str] = {}
    for email, rol, nombre, cargo in TEST_USERS:
        password = secrets.token_urlsafe(18)
        passwords[email] = password
        db.session.add(
            User(
                email=email,
                password_hash=hash_password(password),
                nombre=nombre,
                rol=rol,
                cargo=cargo,
                activo=True,
            )
        )
    db.session.commit()
    app.config["TEST_USER_PASSWORDS"] = passwords


@pytest.fixture()
def app():
    application = create_app(TestingConfig)
    application.config.update(TESTING=True)
    with application.app_context():
        _crear_usuarios_de_prueba(application)
        yield application
        db.session.remove()
        db.drop_all()


@pytest.fixture()
def client(app):
    return app.test_client()


def test_password(app, email: str) -> str:
    return app.config["TEST_USER_PASSWORDS"][email]


@pytest.fixture()
def tokens(client, app):
    def login(email: str, password: str) -> str:
        response = client.post(
            "/api/auth/login", json={"email": email, "password": password}
        )
        assert response.status_code == 200, response.get_data(as_text=True)
        return response.get_json()["data"]["access_token"]

    return {
        "tecnico": login("tecnico@teqmed.cl", test_password(app, "tecnico@teqmed.cl")),
        "jefe": login("jefe@teqmed.cl", test_password(app, "jefe@teqmed.cl")),
        "gerencia": login("gerencia@teqmed.cl", test_password(app, "gerencia@teqmed.cl")),
        "admin": login("admin@teqmed.cl", test_password(app, "admin@teqmed.cl")),
    }


def auth(token: str) -> dict:
    return {"Authorization": f"Bearer {token}"}


def make_viaje(
    uuid_value: str = "11111111-1111-4111-8111-111111111111",
    **overrides,
) -> dict:
    viaje = {
        "uuid": uuid_value,
        "rutaSeleccionada": "Sede Concepción - Clínica RedSalud Concepción",
        "odometroInicio": 1000,
        "odometroFin": 1023,
        "fotoOdometroInicio": "odometro_ini.jpg",
        "fotoOdometroFin": "odometro_fin.jpg",
        "totalMontoPeajes": 500,
        "fotosPeajes": "1 comprobante(s)",
        "horaInicio": 1763500000000,
        "horaFin": 1763503600000,
        "eventosExtra": "Tráfico normal",
        "latitudInicio": -36.82,
        "longitudInicio": -73.06,
        "latitudFin": -36.83,
        "longitudFin": -73.05,
        "tecnicoEmail": "tecnico@teqmed.cl",
        "vehiculoPatente": "CD-1101",
        "sincronizado": False,
        "estadoAprobacion": "PENDIENTE",
        "observacionJefe": "",
        "costoCombustibleEstimado": 0.0,
    }
    viaje.update(overrides)
    return viaje
