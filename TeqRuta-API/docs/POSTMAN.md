# TeqRuta API · Guía de Postman (cuerpos de petición)

Documento de apoyo para probar la API TeqRuta con **Postman** (o Insomnia/curl).
Incluye el `body` exacto de cada endpoint de escritura, ejemplos de respuesta y
notas de base de datos y sincronización.

- **Stack:** API Flask + SQLAlchemy.
- **Base de datos:** **PostgreSQL** (motor por defecto, puerto **5433**), cuya base
  se crea automáticamente al iniciar la API. *No* usa H2 (H2 es de Java; este
  backend es Python/Flask, así que H2 no aplica). Ver sección 1.
- **Base URL local:** `http://127.0.0.1:5000`
- **Con Ngrok:** `https://<tu-dominio>.ngrok-free.dev`

> Todos los endpoints (excepto `login`, `config`, `/` y `/api/health`; `register`
> solo si `ALLOW_PUBLIC_REGISTER=true`, deshabilitado por defecto) requieren los headers:
>
> ```http
> Authorization: Bearer <access_token>
> Content-Type: application/json
> ```

---

## 0. Preparación en Postman

1. Crea una **Collection** llamada `TeqRuta`.
2. Variables de entorno recomendadas:

   | Variable | Valor inicial | Descripción |
   |---|---|---|
   | `baseUrl` | `http://127.0.0.1:5000` | URL base (sin `/` final) |
   | `token` | *(vacío)* | Se llena con el login |

3. En cada request usa `{{baseUrl}}/api/...` y el header
   `Authorization: Bearer {{token}}`.
4. Para capturar el token automáticamente, en la pestaña **Tests** del request de
   login agrega:

   ```javascript
   const json = pm.response.json();
   pm.environment.set("token", json.data.access_token);
   ```

---

## 1. Base de datos

| Aspecto | Valor |
|---|---|
| ORM | SQLAlchemy 2.x (`app/models.py`) |
| Motor | **PostgreSQL** (por defecto) |
| Puertos | API en **5433** por defecto (`POSTGRES_PORT`); en Docker el host publica `5433 -> 5432` |
| Default (local) | `DATABASE_URL=postgresql+psycopg://teqruta:teqruta@127.0.0.1:5433/teqruta` |
| Creación | La base (si falta) y las tablas se crean al iniciar (`AUTO_CREATE_DB=true`) |
| Driver | `psycopg[binary]` (en `requirements.txt`) |
| H2 | **No aplica** (H2 es una base embebida de Java; esta API es Python/Flask) |
| Verificación | `GET /api/health` → `{"status":"ok","database":"ok"}` |

La API **levanta PostgreSQL sola al iniciar** (modo portable, sin Docker ni
instalación). Alternativas: `make db-portable` o `make db-postgres` (Docker).

**Datos iniciales:** las cuentas base (`tecnico@teqmed.cl`, `jefe@teqmed.cl`,
`gerencia@teqmed.cl`, `admin@teqmed.cl`) se crean al arrancar la API con
`SEED_DEMO_USERS=true` si faltan, con contraseñas base fijas por rol:
`tecnico123`, `jefe123`, `gerencia123` y `admin123` respectivamente. Si defines
`SEED_DEMO_PASSWORD` (mínimo 8 caracteres), reemplaza a todas ellas. También
puedes crear un administrador con `flask --app wsgi create-admin` y el resto de
cuentas desde `/admin/usuarios` o `POST /api/mantenedores/usuarios` (contraseña
mínimo 8 caracteres). El registro público está deshabilitado por defecto.
La flota, los destinos y la tarifa base arrancan **vacíos** para cargarlos
manualmente (app Android o panel `/admin`). Para sembrar el catálogo demo define
`SEED_DEMO_CATALOGOS=true`.

---

## 2. Autenticación

### 2.1 Login

`POST {{baseUrl}}/api/auth/login`

```json
{
  "email": "tecnico@teqmed.cl",
  "password": "<contraseña-de-la-cuenta-minimo-8>"
}
```

Respuesta (200):

```json
{
  "data": {
    "access_token": "eyJhbGciOiJIUzI1NiIs...",
    "token_type": "Bearer",
    "expires_in": 28800,
    "user": {
      "email": "tecnico@teqmed.cl",
      "nombre": "Técnico de Servicio",
      "rol": "tecnico",
      "cargo": "Técnico de Servicio",
      "vehiculoAsignado": null,
      "activo": true
    }
  },
  "message": "Inicio de sesión correcto"
}
```

### 2.2 Registro de técnico (opcional, deshabilitado por defecto)

`POST {{baseUrl}}/api/auth/register`

Con `ALLOW_PUBLIC_REGISTER=false` (valor por defecto) responde `403` con
`{"error":{"code":"registration_disabled",...}}`. Solo se habilita de forma explícita
(por ejemplo, en pruebas). La contraseña debe tener al menos 8 caracteres
(`PASSWORD_MIN_LENGTH`). Normalmente la cuenta la crea un administrador
(`POST /api/mantenedores/usuarios` o `/admin/usuarios`).

```json
{
  "email": "nuevo.tecnico@teqmed.cl",
  "password": "clave-segura-123",
  "nombre": "Nuevo Técnico",
  "cargo": "Técnico de Servicio",
  "vehiculoAsignado": "AB-1234"
}
```

### 2.3 Perfil, logout y config

- `GET {{baseUrl}}/api/auth/me` → perfil del token. **Sin body.**
- `POST {{baseUrl}}/api/auth/logout` → cierre stateless. **Body `{}` o sin body.**
- `GET {{baseUrl}}/api/auth/config` → umbral/combustible de referencia (público). **Sin body.**

---

## 3. Viajes

### 3.1 Sincronización (offline-first)

`POST {{baseUrl}}/api/viajes/sync`

El endpoint es **flexible**: acepta las tres formas de cuerpo siguientes.

**Forma A — recomendada (`viajes` como array):**

```json
{
  "viajes": [
    {
      "uuid": "11111111-1111-4111-8111-111111111111",
      "rutaSeleccionada": "Sede Concepción - Clínica RedSalud Concepción",
      "odometroInicio": 1000,
      "odometroFin": 1023,
      "fotoOdometroInicio": "odometro_inicio.jpg",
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
      "sincronizado": false,
      "estadoAprobacion": "PENDIENTE"
    }
  ]
}
```

**Forma B — array directo de viajes:**

```json
[
  {
    "uuid": "22222222-2222-4222-8222-222222222222",
    "rutaSeleccionada": "Sede Concepción - Clínica RedSalud Concepción",
    "odometroInicio": 1000,
    "odometroFin": 1023,
    "totalMontoPeajes": 0,
    "horaInicio": 1763500000000,
    "horaFin": 1763503600000,
    "tecnicoEmail": "tecnico@teqmed.cl",
    "vehiculoPatente": "CD-1101"
  }
]
```

**Forma C — un único viaje como objeto:**

```json
{
  "uuid": "33333333-3333-4333-8333-333333333333",
  "rutaSeleccionada": "Sede Concepción - Clínica RedSalud Concepción",
  "odometroInicio": 1000,
  "odometroFin": 1023,
  "totalMontoPeajes": 500,
  "horaInicio": 1763500000000,
  "horaFin": 1763503600000,
  "tecnicoEmail": "tecnico@teqmed.cl",
  "vehiculoPatente": "CD-1101"
}
```

Campos obligatorios por viaje: `uuid` (UUID válido), `rutaSeleccionada`,
`odometroInicio`, `odometroFin`, `horaInicio`, `horaFin`, `tecnicoEmail` y
`vehiculoPatente`. El servidor **ignora** `sincronizado` y `estadoAprobacion`;
siempre guarda `sincronizado=true` y `estadoAprobacion=PENDIENTE`.

Respuesta (200 si todo ok, **207** si hay rechazos):

```json
{
  "data": {
    "resumen": { "recibidos": 1, "insertados": 1, "duplicados": 0, "rechazados": 0 },
    "rechazados": [],
    "viajes": [{ "uuid": "11111111-1111-4111-8111-111111111111", "estado": "insertado" }]
  },
  "message": "Sincronización finalizada"
}
```

> **Idempotencia:** un UUID repetido no se reinserta; se cuenta en `duplicados`
> y se devuelve el viaje existente. Un lote con **cualquier** rechazo responde
> `207` e incluye `rechazados: [{ "indice": n, "errores": ["..."] }]`.
>
> **Efecto en la flota:** al insertar un viaje, si la patente existe como
> vehículo y `odometroFin` es mayor que su kilometraje actual, el servidor
> **adelanta el odómetro del vehículo**. Así `GET /api/mantenedores/vehiculos`
> refleja la cantidad actualizada tras sincronizar.

### 3.2 Crear un viaje (uno solo)

`POST {{baseUrl}}/api/viajes` — mismo `body` que la **Forma C** de `/sync`.

### 3.3 Listar / consultar

- `GET {{baseUrl}}/api/viajes?estado=PENDIENTE&per_page=20` — **sin body.**
  Filtros: `estado`, `cliente`, `tecnicoEmail`, `vehiculoPatente`, `desde`,
  `hasta`, `soloAlertas`, `page`, `per_page`.
- `GET {{baseUrl}}/api/viajes/<uuid>` — **sin body.**

### 3.4 Aprobación (jefe/admin)

`PATCH {{baseUrl}}/api/viajes/<uuid>/aprobacion`

```json
{ "estado": "APROBADO" }
```

Observar (rechazar):

```json
{
  "estado": "OBSERVADO",
  "observacionJefe": "Distancia superior a la oficial"
}
```

> `RECHAZADO` se normaliza a `OBSERVADO`.

### 3.5 Eliminar (admin)

`DELETE {{baseUrl}}/api/viajes/<uuid>` — **sin body.**

---

## 4. Mantenedores

### 4.1 Vehículos (flota)

`POST {{baseUrl}}/api/mantenedores/vehiculos` *(solo admin)*

```json
{
  "patente": "CD-1101",
  "modelo": "Toyota Hilux 2.8",
  "rendimiento": 11.5,
  "kilometrajeActual": 84210,
  "tecnicoEmail": "tecnico@teqmed.cl",
  "activo": true
}
```

- `patente` y `modelo` son obligatorios; `rendimiento` debe ser numérico y `> 0`
  (se acepta `rendimiento` o `rendimientoKmL`).
- `GET {{baseUrl}}/api/mantenedores/vehiculos` → lista (lectura: autenticado).
- `GET {{baseUrl}}/api/mantenedores/vehiculos/<patente>` → detalle.
- `PUT {{baseUrl}}/api/mantenedores/vehiculos/<patente>` *(admin)*:

  ```json
  {
    "modelo": "Toyota Hilux 2.8 SR",
    "rendimientoKmL": 12.0,
    "kilometrajeActual": 84500,
    "tecnicoEmail": "tecnico@teqmed.cl",
    "activo": true
  }
  ```

- `DELETE {{baseUrl}}/api/mantenedores/vehiculos/<patente>` *(admin)* — **sin body.**

### 4.2 Destinos / clínicas

`POST {{baseUrl}}/api/mantenedores/destinos` *(solo admin)*

```json
{
  "nombre": "Clínica RedSalud Concepción",
  "region": "Biobío",
  "comuna": "Concepción",
  "distanciaOficialKm": 12.5,
  "latitud": -36.827,
  "longitud": -73.048,
  "activo": true
}
```

- `nombre` obligatorio; `distanciaOficialKm` numérico `> 0`.
- `GET {{baseUrl}}/api/mantenedores/destinos` → lista (lectura: autenticado).
- `GET/PUT/DELETE {{baseUrl}}/api/mantenedores/destinos/<id>` *(PUT/DELETE: admin)*.

### 4.3 Usuarios (solo admin)

`POST {{baseUrl}}/api/mantenedores/usuarios`

```json
{
  "email": "nuevo.tecnico@teqmed.cl",
  "password": "clave-segura-123",
  "nombre": "Nuevo Técnico",
  "rol": "tecnico",
  "cargo": "Técnico de Servicio",
  "vehiculoAsignado": "CD-1101",
  "activo": true
}
```

> `rol` ∈ `tecnico`, `jefe`, `gerencia`, `admin`. La contraseña es obligatoria y debe
> tener al menos `PASSWORD_MIN_LENGTH` (8) caracteres; en `PUT` es opcional y, si se
> envía, también se valida el mínimo.

- `GET {{baseUrl}}/api/mantenedores/usuarios` → lista.
- `GET/PUT/DELETE {{baseUrl}}/api/mantenedores/usuarios/<id>`.

### 4.4 Tarifas de combustible

- `GET {{baseUrl}}/api/mantenedores/tarifas` → historial. **Sin body.**
- `GET {{baseUrl}}/api/mantenedores/tarifas/vigente?combustible=93` → tarifa activa. **Sin body.**
- `POST {{baseUrl}}/api/mantenedores/tarifas/actualizar` *(admin)* — refresco
  externo (CNE/AhorraHogar). **Sin body.**
- `PUT {{baseUrl}}/api/mantenedores/tarifas/93` *(admin)* — sobreescritura manual:

  ```json
  { "precioLitro": 1600, "fuente": "Overwrite manual (administrador)" }
  ```

---

## 5. Reportes (jefe / gerencia / admin)

- `GET {{baseUrl}}/api/reportes/mensual?anio=2026&mes=5` — **sin body.**
- `GET {{baseUrl}}/api/reportes/mensual.csv?anio=2026&mes=5` — **sin body.**
- `GET {{baseUrl}}/api/reportes/desviaciones?cliente=Clínica` — **sin body.**

---

## 6. Salud e índice

- `GET {{baseUrl}}/api/health` → `{"status":"ok","database":"ok"}` — **sin body.**
- `GET {{baseUrl}}/` → índice con la lista de endpoints — **sin body.**

---

## 7. Códigos de respuesta

| Código | Significado |
|---|---|
| 200 | OK |
| 201 | Recurso creado |
| 207 | Multi-Status: la sincronización incluye viajes rechazados |
| 400 | Body/parámetros inválidos (`validation_error`, `invalid_json`) |
| 401 | Token ausente, inválido o expirado |
| 403 | Rol sin permisos para la operación, o registro público deshabilitado (`registration_disabled`) |
| 404 | Recurso no encontrado |
| 409 | Conflicto (patente/nombre/email duplicado) |
| 413 | Lote de sincronización > 500 viajes |
| 422 | Viaje inválido en `POST /api/viajes` |

Formato de error uniforme:

```json
{ "error": { "code": "validation_error", "message": "descripción" } }
```

---

## 8. Flujo rápido de prueba (Orden sugerido)

1. `POST /api/auth/login` (admin) → captura `token`.
2. `POST /api/mantenedores/vehiculos` → crea la patente usada por los viajes.
3. `POST /api/mantenedores/destinos` → crea la ruta con distancia oficial.
4. `POST /api/auth/login` (técnico) → captura su `token`.
5. `POST /api/viajes/sync` → sincroniza un viaje.
6. `GET /api/mantenedores/vehiculos/CD-1101` → verifica el odómetro actualizado.
7. `GET /api/viajes?estado=PENDIENTE` → confirma que el viaje quedó registrado.
8. `PATCH /api/viajes/<uuid>/aprobacion` (jefe/admin) → aprueba u observa.
