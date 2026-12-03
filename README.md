# TeqRuta — Proyecto completo (App Android + API)

Repositorio único que reúne la **aplicación Android TeqRuta** y la **API Flask TeqRuta-API**,
desarrolladas para **TEQMED SpA** como proyecto académico del ramo **DSY1105 —
Desarrollo de Aplicaciones Móviles** de **Duoc UC**.

> **Aviso académico y de derechos**
>
> Este es un proyecto académico realizado por **tres estudiantes**:
> **Hans Morales**, **Martina Norambuena** y **Williams Contreras**.
>
> **© 2026 — Todos los derechos reservados.**
> El código se publica únicamente con fines académicos, de evaluación y de portafolio.
> No se concede licencia para su uso comercial, redistribución o modificación sin
> autorización expresa de los autores. “TeqRuta” y el material asociado pertenecen a
> sus autores y a TEQMED SpA en el contexto del proyecto.

---

## 1. ¿Qué es TeqRuta?

TeqRuta es una solución compuesta por dos aplicaciones que trabajan juntas:

```text
┌──────────────────────────┐        HTTP/HTTPS        ┌──────────────────────────┐
│ App Android              │  ──────────────────────> │ API Flask                │
│ Kotlin + Jetpack Compose │  <────────────────────── │ SQLAlchemy + JWT         │
│ Room + Retrofit          │        JSON + JWT        │ PostgreSQL + SQLAlchemy  │
└──────────────────────────┘                          └──────────────────────────┘
```

- La **app Android** permite a los técnicos registrar traslados, odometría, peajes y
  evidencias fotográficas. Funciona **offline-first**: guarda los viajes en Room y los
  sincroniza cuando hay conexión.
- La **API Flask** centraliza autenticación JWT, usuarios, flota, destinos, tarifas,
  viajes, aprobaciones, reportes y un panel administrativo web.

> La API **se ejecuta aparte** de la app. La app no inicia Flask ni contiene el backend.
> Si la API está apagada, la app puede abrir y guardar viajes localmente, pero no puede
> iniciar sesión ni sincronizar.

---

## 2. Estructura del repositorio

```text
TeqRuta-Project-and-API/
├── TeqRuta/                  # Aplicación Android
│   ├── app/                  # Código Kotlin, Compose, Room, Retrofit
│   ├── docs/                 # Documento de integración y PDFs del caso
│   ├── gradle/               # Wrapper y catálogo de versiones
│   ├── scripts/              # Utilidades (keystore)
│   └── README.md             # README original de la app
├── TeqRuta-API/              # API Flask
│   ├── app/                  # Blueprints, modelos, servicios y panel /admin
│   ├── deploy/               # Nginx y certificados
│   ├── scripts/              # Túnel Ngrok, preparación de entorno
│   ├── tests/                # Pruebas pytest
│   └── README.md             # README original de la API
├── .gitignore
├── NOTICE.md
└── README.md                 # Esta guía
```

Las carpetas conservan los nombres `TeqRuta` y `TeqRuta-API` para que los comandos que
las referencian como proyectos hermanos sigan funcionando.

---

## 3. Tecnologías

| Componente | Tecnología |
|---|---|
| App | Kotlin 2.2, Jetpack Compose, Material 3, Navigation Compose |
| Arquitectura app | MVVM + contenedor manual de dependencias |
| Persistencia local | Room (SQLite) |
| Red app | Retrofit 2.11 + OkHttp 4.12 + Gson |
| Sesión | JWT en `SessionManager` |
| Trabajo en segundo plano | WorkManager |
| API | Flask 3 + Blueprints |
| Persistencia API | **PostgreSQL** vía SQLAlchemy (se levanta y crea la base automáticamente) |
| Seguridad | JWT + Bcrypt + RBAC |
| Panel web | Flask + Jinja2 + sesión/CSRF |
| Túnel | Ngrok |
| Despliegue | Docker Compose + Gunicorn + Nginx |

---

## 4. Requisitos

### Para la app

- Android Studio reciente o JDK 17+.
- Android SDK Platform 37 y Build-Tools 36.
- Emulador Android 8.0+ (API 26+) o dispositivo físico.
- Conexión a Internet para descargar dependencias.

### Para la API

- Python 3.10 o superior.
- `pip` y `venv`.
- En Linux/macOS/WSL: `make`, `curl`, `tar`/`unzip`.
- Opcional: cuenta de Ngrok para publicar la API por HTTPS.
- **No necesitas instalar PostgreSQL**: la API arranca uno **portable** automáticamente
  (descarga única la primera vez). Opcional: Docker o tu propio PostgreSQL.

---

## 5. Inicio rápido

### 5.1 Clonar el repositorio

```bash
git clone https://github.com/0kmango/TeqRuta-Project-and-API.git
cd TeqRuta-Project-and-API
```

### 5.2 Iniciar la API en Windows (PowerShell)

```powershell
cd TeqRuta-API

py -3 -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements-dev.txt

Copy-Item .env.example .env
# Edita .env y cambia SECRET_KEY y JWT_SECRET_KEY.
# Para Ngrok agrega NGROK_AUTHTOKEN.

$env:FLASK_DEBUG = "false"
.\.venv\Scripts\python run.py
```

> Al ejecutar `run.py` la API **levanta PostgreSQL sola** (modo portable, puerto
> **5433**, sin Docker ni instalación) y **crea la base `teqruta` y las tablas** si
> faltan. La primera vez descarga ~15 MB (requiere internet). Si ya tienes un
> PostgreSQL, ajusta `DATABASE_URL`/`POSTGRES_PORT` en `.env` y usa ese.

La API queda en:

```text
http://127.0.0.1:5000
```

Comprobar:

```powershell
Invoke-RestMethod http://127.0.0.1:5000/api/health
```

Respuesta esperada:

```json
{"status":"ok","database":"ok"}
```

### 5.3 Iniciar la API en Linux, macOS o WSL

```bash
cd TeqRuta-API

make setup
# Edita .env y agrega NGROK_AUTHTOKEN si vas a publicar con Ngrok.
# No hace falta levantar PostgreSQL: `make publicar` lo arranca solo (portable).

make publicar   # Flask + túnel HTTPS + actualiza ../TeqRuta/local.properties
make smoke      # 12 verificaciones E2E
make estado
```

Para detenerla:

```bash
make detener
```

### 5.4 Ejecutar la app en el emulador

Con la API corriendo en el PC:

```powershell
cd TeqRuta

adb reverse tcp:5000 tcp:5000

$env:TEQRUTA_API_BASE_URL = "http://localhost:5000/"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

También puedes abrir la carpeta `TeqRuta` en Android Studio y ejecutar con **Run**.

> La configuración debug permite HTTP para `localhost` y `10.0.2.2`.
> `10.0.2.2` es el alias del PC desde el emulador. Si usas esa opción, compila sin
> `TEQRUTA_API_BASE_URL` para que se use el fallback.

### 5.5 Ejecutar la app en un teléfono físico

Un teléfono físico no puede usar `localhost` ni `10.0.2.2`. Necesita una URL accesible
por red. La opción recomendada es Ngrok con HTTPS:

```powershell
# Terminal 1: API
cd TeqRuta-API
.\.venv\Scripts\python run.py

# Terminal 2: túnel
ngrok http 5000
```

Ngrok entrega una URL como:

```text
https://xxxx.ngrok-free.dev
```

Compila la app con esa URL:

```powershell
cd TeqRuta
$env:TEQRUTA_API_BASE_URL = "https://xxxx.ngrok-free.dev/"
.\gradlew.bat :app:assembleDebug
```

Instala el APK en el teléfono. El APK release solo permite HTTPS; no uses HTTP claro
para un dispositivo físico.

---

## 6. Configuración de la URL de la API

La URL se resuelve al compilar, en este orden:

1. `-PteqrutaApiBaseUrl=https://mi-dominio.ngrok-free.dev/`
2. Variable de entorno `TEQRUTA_API_BASE_URL`
3. `TeqRuta/local.properties` → `teqrutaApiBaseUrl=...`
4. Fallback: `http://10.0.2.2:5000/`

Comprobar la URL embebida:

```powershell
cd TeqRuta
.\gradlew.bat :app:printApiBaseUrl
```

Ejemplo de salida:

```text
API_BASE_URL=https://mi-dominio.ngrok-free.dev/
```

La URL debe ser HTTPS para un teléfono físico y terminar en `/`.

### Ngrok y la cabecera especial

La app agrega automáticamente:

```http
Accept: application/json
Ngrok-Skip-Browser-Warning: 1
Authorization: Bearer <JWT>
```

La cabecera `Ngrok-Skip-Browser-Warning` evita que el plan gratuito de Ngrok devuelva
su página HTML de advertencia en lugar del JSON de la API.

---

## 7. Usuarios demo

La API arranca **sin datos de catálogo**: la flota, los destinos y la tarifa se
cargan manualmente desde la app (“Nuevo Vehículo”) o el panel `/admin`. Solo se
crean las cuentas base. Para sembrar el catálogo demo usa `SEED_DEMO_CATALOGOS=true`.

Con `SEED_DEMO_USERS=true` (valor por defecto en desarrollo), la API crea:

| Correo | Contraseña | Rol |
|---|---|---|
| `tecnico@teqmed.cl` | `tecnico123` | técnico |
| `jefe@teqmed.cl` | `jefe123` | jefe |
| `gerencia@teqmed.cl` | `gerencia123` | gerencia |
| `admin@teqmed.cl` | `admin123` | admin |

> Estas son las credenciales del `seed.py` de este repositorio. Si tu instalación usa
> otra base de datos o un seed distinto, las credenciales pueden cambiar.

---

## 8. Guía de uso de la app

### 8.1 Iniciar sesión

1. Abre la app.
2. Ingresa correo y contraseña.
3. La app llama a `POST /api/auth/login`.
4. Si la API responde correctamente, guarda el JWT y muestra la pantalla según el rol.

Roles disponibles:

| Rol | Qué puede hacer |
|---|---|
| `tecnico` | Registrar viajes, ver sus viajes, destinos y tarifa |
| `jefe` | Ver todos los viajes, aprobar u observar, revisar desviaciones |
| `gerencia` | Ver reportes financieros y exportar CSV |
| `admin` | Administrar flota, destinos, usuarios, tarifas y aprobar viajes |

### 8.2 Registrar un viaje (rol técnico)

1. En la pantalla principal selecciona **Iniciar Nuevo Viaje**.
2. Elige el **destino asignado**.
3. Ingresa el **odómetro inicial**.
4. Toma la **foto de evidencia inicial** del odómetro.
5. Presiona **Iniciar Viaje**.
6. Al finalizar, registra:
   - odómetro final,
   - monto total de peajes,
   - fotos de comprobantes de peajes,
   - eventos o observaciones,
   - foto del odómetro final.
7. Finaliza el viaje.

La app calcula y muestra la información del viaje, mientras que el servidor valida y
centraliza el cálculo de costos y desviaciones.

### 8.3 Funcionamiento offline-first

1. Sin conexión, el viaje se guarda en Room con `sincronizado = false` y un UUID.
2. `NetworkHelper` o `SyncWorker` detectan conectividad.
3. `ViajeRepository` envía los pendientes a `POST /api/viajes/sync`.
4. La API inserta los nuevos, ignora duplicados por UUID y rechaza los inválidos.
   El endpoint acepta `{"viajes":[...]}`, un array directo o un viaje único.
5. La app marca como sincronizados solo los UUID aceptados.
6. Al insertar un viaje, la API adelanta el kilometraje del vehículo si el
   `odometroFin` lo supera (consulta luego `GET /api/mantenedores/vehiculos`).

> Los cuerpos de petición listos para Postman están en
> [`TeqRuta-API/docs/POSTMAN.md`](TeqRuta-API/docs/POSTMAN.md).

Esto permite registrar viajes en terreno sin señal y subirlos después.

### 8.4 Historial

El historial muestra los viajes según el rol:

- Técnico: sus propios viajes.
- Jefe/gerencia/admin: todos los viajes permitidos por su rol.

Estados de aprobación habituales:

- `PENDIENTE`
- `APROBADO`
- `OBSERVADO`

### 8.5 Aprobación y observaciones

El jefe o admin puede aprobar u observar un viaje. En la app, la pantalla de jefatura
actualiza el estado local; para dejar el cambio registrado en el servidor usa el panel
web `/admin` o el endpoint:

```http
PATCH /api/viajes/<uuid>/aprobacion
Content-Type: application/json

{ "estado": "APROBADO" }
```

Para observar:

```json
{
  "estado": "OBSERVADO",
  "observacionJefe": "Distancia superior a la oficial"
}
```

### 8.6 Reportes

Jefe, gerencia y admin pueden consultar:

- reporte mensual,
- desviaciones,
- exportación CSV.

En la API:

```http
GET /api/reportes/mensual
GET /api/reportes/mensual.csv
GET /api/reportes/desviaciones
```

### 8.7 Panel administrativo web

Con la API corriendo, abre:

```text
http://127.0.0.1:5000/admin
```

Módulos principales:

| Módulo | Ruta | Roles |
|---|---|---|
| Resumen operativo | `/admin/` | admin, jefe, gerencia |
| Viajes y aprobación | `/admin/viajes` | admin, jefe, gerencia |
| Vehículos | `/admin/vehiculos` | admin |
| Destinos | `/admin/destinos` | admin |
| Usuarios | `/admin/usuarios` | admin |
| Tarifas | `/admin/tarifas` | admin |
| Reportes y CSV | `/admin/reportes` | admin, jefe, gerencia |

El panel usa una sesión de navegador independiente del JWT de la app y exige token
CSRF en cada `POST`.

---

## 9. Endpoints principales de la API

### Autenticación

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/auth/login` | público |
| GET | `/api/auth/me` | autenticado |
| POST | `/api/auth/logout` | autenticado |
| POST | `/api/auth/register` | público |
| GET | `/api/auth/config` | público |

### Viajes

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/viajes/sync` | autenticado |
| POST | `/api/viajes` | autenticado |
| GET | `/api/viajes` | autenticado |
| GET | `/api/viajes/<uuid>` | autenticado |
| PATCH | `/api/viajes/<uuid>/aprobacion` | jefe/admin |
| DELETE | `/api/viajes/<uuid>` | admin |

### Mantenedores

| Método | Ruta | Acceso |
|---|---|---|
| GET/POST | `/api/mantenedores/vehiculos` | lectura autenticada / escritura admin |
| GET/POST | `/api/mantenedores/destinos` | lectura autenticada / escritura admin |
| GET/POST | `/api/mantenedores/usuarios` | admin |
| GET | `/api/mantenedores/tarifas` | autenticado |
| GET | `/api/mantenedores/tarifas/vigente` | autenticado |
| PUT | `/api/mantenedores/tarifas/93` | admin |
| POST | `/api/mantenedores/tarifas/actualizar` | admin |

### Reportes

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/api/reportes/mensual` | jefe/gerencia/admin |
| GET | `/api/reportes/mensual.csv` | jefe/gerencia/admin |
| GET | `/api/reportes/desviaciones` | jefe/gerencia/admin |

### Salud

```http
GET /api/health
```

---

## 10. Pruebas

### App Android

```powershell
cd TeqRuta
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Resultado de referencia: **10 pruebas unitarias, 0 fallos**.

APK generado:

```text
TeqRuta/app/build/outputs/apk/debug/app-debug.apk
```

### API

```powershell
cd TeqRuta-API
.\.venv\Scripts\python -m pytest
```

Resultado de referencia: **todas las pruebas pasan** en Windows y Linux (la suite usa
SQLite en memoria, así que no requiere PostgreSQL para ejecutarse).

Smoke local:

```bash
cd TeqRuta-API
make smoke-local
# o:
python scripts/tunel.py smoke --base-url http://127.0.0.1:5000
```

Resultado de referencia: **12/12 verificaciones OK**.

---

## 11. Solución de problemas

| Síntoma | Causa / solución |
|---|---|
| `401` al iniciar sesión | Verifica `/api/health`, que la base tenga seed y usa las credenciales `@teqmed.cl` |
| La API no levanta la base (`No hay PostgreSQL disponible...`) | Revisa internet (el modo portable descarga los binarios la primera vez) o levanta uno con `make db-postgres` y ajusta `DATABASE_URL`/`POSTGRES_PORT`. |
| La app no conecta | La API debe estar corriendo y la URL debe ser accesible desde el dispositivo |
| `10.0.2.2` no responde | Prueba `adb reverse tcp:5000 tcp:5000` y compila con `http://localhost:5000/` |
| `CLEARTEXT communication not permitted` | Usa HTTPS o una URL permitida en `network_security_config.xml` de debug |
| Ngrok devuelve HTML | La app ya envía `Ngrok-Skip-Browser-Warning`; verifica que el túnel apunte al puerto 5000 |
| Cambió la URL de Ngrok | Recompila el APK con la nueva URL |
| `SDK location not found` | Abre el proyecto en Android Studio o crea `TeqRuta/local.properties` con `sdk.dir=...` |
| `make` no existe en Windows | Usa PowerShell con `python run.py`, o instala WSL |
| Error `chmod 0o600` en pytest | Ya no ocurre: la verificación de permisos POSIX se omite en Windows/NTFS |
| La app funciona en emulador pero no en físico | El físico necesita una URL HTTPS pública, no `localhost` ni `10.0.2.2` |

---

## 12. Seguridad y buenas prácticas

- No versionar `.env`, `local.properties`, `.venv/`, `.tools/`, `.run/` ni datos/volúmenes de PostgreSQL.
- Mantener Flask en `127.0.0.1` y publicar solo mediante Ngrok, Nginx u otro proxy HTTPS.
- Usar `SEED_DEMO_USERS=false` en producción.
- Rotar `NGROK_AUTHTOKEN` si se filtra.
- Firmar el APK release y distribuirlo por un canal controlado.
- No exponer el puerto 5000 directamente a Internet.

---

## 13. Créditos y derechos

**Proyecto académico:** DSY1105 — Desarrollo de Aplicaciones Móviles, Escuela de
Informática y Telecomunicaciones, Duoc UC, para TEQMED SpA.

**Autores:**

- Hans Morales
- Martina Norambuena
- Williams Contreras

**© 2026 — Todos los derechos reservados.**

Este repositorio y su contenido se publican con fines académicos y demostrativos. No se
concede licencia para uso comercial, redistribución, sublicenciamiento o modificación
sin autorización expresa de los autores. Las marcas, nombres y material de TEQMED SpA
pertenecen a sus respectivos titulares.

Para consultas o autorizaciones, contacta a los autores a través de sus perfiles de
GitHub.
