"""Pruebas del sembrado de destinos base por defecto."""

from __future__ import annotations

from app import create_app
from app.config import TestingConfig
from app.extensions import db
from app.models import Destination, Tariff, Vehicle
from app.seed import DEMO_DESTINATIONS, seed_database


class _SeedSinCatalogosConfig(TestingConfig):
    SQLALCHEMY_DATABASE_URI = "sqlite:///:memory:"
    SEED_DEMO_USERS = False
    SEED_DEMO_CATALOGOS = False
    SEED_DEFAULT_DESTINATIONS = True


def test_destinos_base_se_siembran_por_defecto():
    app = create_app(_SeedSinCatalogosConfig)

    with app.app_context():
        try:
            nombres = {item.nombre for item in Destination.query.all()}
            assert nombres == {item["nombre"] for item in DEMO_DESTINATIONS}
            assert Vehicle.query.count() == 0
            assert Tariff.query.count() == 0

            # Volver a sembrar no duplica destinos ni modifica los existentes.
            seed_database(app)
            assert Destination.query.count() == len(DEMO_DESTINATIONS)
        finally:
            db.session.remove()
            db.drop_all()


def test_destinos_base_se_pueden_desactivar():
    class _SinDestinosConfig(_SeedSinCatalogosConfig):
        SEED_DEFAULT_DESTINATIONS = False

    app = create_app(_SinDestinosConfig)

    with app.app_context():
        try:
            assert Destination.query.count() == 0
        finally:
            db.session.remove()
            db.drop_all()
