"""Datos iniciales para desarrollo y demostración académica.

Las **cuentas base** (técnico, jefe, gerencia y admin) se crean siempre que
falten al arrancar la API (``SEED_DEMO_USERS=true`` por defecto). La contraseña
se toma de ``SEED_DEMO_PASSWORD`` si tiene al menos 8 caracteres; si no está
definida, se genera una contraseña aleatoria temporal y se muestra una sola vez
en la consola del primer arranque. No hay contraseñas escritas en el código.

La flota, los destinos y la tarifa base quedan **vacíos** para cargarlos
manualmente desde la app Android o el panel ``/admin`` (requisito del proyecto:
empezar sin datos de catálogo).

Si necesitas el catálogo demo para alguna demostración, define
``SEED_DEMO_CATALOGOS=true`` en el entorno.
"""

from __future__ import annotations

import secrets
from datetime import datetime

from .extensions import db
from .models import Destination, Tariff, User, Vehicle
from .security import hash_password

# Usuarios base de desarrollo. La contraseña se toma de SEED_DEMO_PASSWORD; nunca
# se almacena en este archivo ni se versiona en el repositorio.
DEMO_USERS = [
    {
        "email": "tecnico@teqmed.cl",
        "nombre": "Técnico de Servicio",
        "rol": "tecnico",
        "cargo": "Técnico de Servicio",
        "vehiculo_asignado": None,
    },
    {
        "email": "jefe@teqmed.cl",
        "nombre": "Jefatura de Servicio Técnico",
        "rol": "jefe",
        "cargo": "Jefe de Servicio Técnico",
        "vehiculo_asignado": None,
    },
    {
        "email": "gerencia@teqmed.cl",
        "nombre": "Gerencia y Finanzas",
        "rol": "gerencia",
        "cargo": "Gerencia y Finanzas",
        "vehiculo_asignado": None,
    },
    {
        "email": "admin@teqmed.cl",
        "nombre": "Administrador TeqMed",
        "rol": "admin",
        "cargo": "Administrador del Sistema",
        "vehiculo_asignado": None,
    },
]

DEMO_VEHICLES = [
    {
        "patente": "CD-1101",
        "modelo": "Toyota Hilux 2.8",
        "rendimiento_km_l": 11.5,
        "kilometraje_actual": 84210,
        "tecnico_email": "tecnico@teqmed.cl",
    },
    {
        "patente": "CD-1102",
        "modelo": "Chevrolet D-Max",
        "rendimiento_km_l": 10.2,
        "kilometraje_actual": 61780,
        "tecnico_email": None,
    },
]

DEMO_DESTINATIONS = [
    {
        "nombre": "Clínica RedSalud Concepción",
        "region": "Biobío",
        "comuna": "Concepción",
        "distancia_oficial_km": 12.5,
        "latitud": -36.827,
        "longitud": -73.048,
    },
    {
        "nombre": "Clínica RedSalud Rancagua",
        "region": "O'Higgins",
        "comuna": "Rancagua",
        "distancia_oficial_km": 87.0,
        "latitud": -34.169,
        "longitud": -70.744,
    },
    {
        "nombre": "Hospital Regional de Chillán",
        "region": "Ñuble",
        "comuna": "Chillán",
        "distancia_oficial_km": 315.0,
        "latitud": -36.606,
        "longitud": -72.104,
    },
    {
        "nombre": "Centro de Diálisis Los Ángeles",
        "region": "Biobío",
        "comuna": "Los Ángeles",
        "distancia_oficial_km": 185.0,
        "latitud": -37.469,
        "longitud": -72.354,
    },
    {
        "nombre": "Hospital Regional de Temuco",
        "region": "Araucanía",
        "comuna": "Temuco",
        "distancia_oficial_km": 470.0,
        "latitud": -38.735,
        "longitud": -72.590,
    },
]


def seed_database(app) -> None:
    """Crea las cuentas base y, opcionalmente, el catálogo demo si no existen.

    - Usuarios base: con ``SEED_DEMO_USERS`` activo (por defecto) se crean
      siempre que falten, sin modificar los que ya existen. Usan
      ``SEED_DEMO_PASSWORD`` si tiene al menos 8 caracteres; si falta o es más
      corta, se genera una contraseña aleatoria temporal y se muestra una sola
      vez en la consola.
    - Catálogo: solo si ``SEED_DEMO_CATALOGOS`` está activo.
    """

    with app.app_context():
        changed = False

        if app.config.get("SEED_DEMO_USERS"):
            password = str(app.config.get("SEED_DEMO_PASSWORD") or "").strip()
            password_configurada = len(password) >= 8

            faltantes = [
                item
                for item in DEMO_USERS
                if User.query.filter_by(email=item["email"]).first() is None
            ]

            if faltantes:
                if not password_configurada:
                    if password:
                        app.logger.warning(
                            "SEED_DEMO_PASSWORD tiene menos de 8 caracteres; se ignora "
                            "y se genera una contraseña aleatoria temporal."
                        )
                    password = secrets.token_urlsafe(18)

                for item in faltantes:
                    db.session.add(
                        User(
                            email=item["email"],
                            password_hash=hash_password(password),
                            nombre=item["nombre"],
                            rol=item["rol"],
                            cargo=item["cargo"],
                            vehiculo_asignado=item["vehiculo_asignado"],
                            activo=True,
                        )
                    )
                    changed = True

                if not password_configurada:
                    emails = ", ".join(item["email"] for item in faltantes)
                    app.logger.warning(
                        "Cuentas base creadas con contraseña temporal generada: %s. "
                        "Correos: %s. Esta contraseña se muestra solo ahora; para "
                        "elegirla en instalaciones nuevas define SEED_DEMO_PASSWORD "
                        "(mínimo 8 caracteres) antes de arrancar la API.",
                        password,
                        emails,
                    )

        if app.config.get("SEED_DEMO_CATALOGOS"):
            for item in DEMO_VEHICLES:
                if Vehicle.query.filter_by(patente=item["patente"]).first() is None:
                    db.session.add(Vehicle(**item, activo=True))
                    changed = True

            for item in DEMO_DESTINATIONS:
                if Destination.query.filter_by(nombre=item["nombre"]).first() is None:
                    db.session.add(Destination(**item, activo=True))
                    changed = True

            combustible = app.config["COSTO_COMBUSTIBLE_TIPO"]
            if Tariff.query.filter_by(combustible=combustible, activa=True).first() is None:
                # Marca una fecha antigua para que el servicio externo la refresque
                # en el primer cálculo (RF12), manteniendo un valor válido offline.
                db.session.add(
                    Tariff(
                        combustible=combustible,
                        precio_litro=app.config["FUEL_DEFAULT_PRICE"],
                        moneda="CLP",
                        origen="FALLBACK",
                        fuente="Valor inicial (sin conexión)",
                        vigente_desde=datetime(2000, 1, 1),
                        activa=True,
                        detalle="Tarifa base hasta la primera consulta a la fuente pública",
                    )
                )
                changed = True

        if changed:
            db.session.commit()
