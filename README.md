# TeqRuta — Proyecto completo (App Android + API)

Repositorio único que reúne la **aplicación Android TeqRuta** y la **API Flask TeqRuta-API**,
desarrolladas para **TEQMED SpA** como proyecto académico del ramo **DSY1105 —
Desarrollo de Aplicaciones Móviles** de **Duoc UC**.

> **Aviso académico y de derechos**
>
> Este es un proyecto académico desarrollado por el **equipo del proyecto TeqRuta**.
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
| Sesión | JWT y perfil cifrados con Android Keystore (AES/GCM) en `SecureSessionStore` |
| Trabajo en segundo plano | WorkManager |
| API | Flask 3 + Blueprints |
| Persistencia API | **PostgreSQL** vía SQLAlchemy (se levanta y crea la base automáticamente) |
| Seguridad | JWT + Bcrypt + RBAC, secretos solo por entorno, sin credenciales en el código |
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
```

Edita `TeqRuta-API/.env` antes de arrancar:

- **Dónde generar `SECRET_KEY` y `JWT_SECRET_KEY` (obligatorio, mínimo 32 caracteres cada una):**
  ejecuta este comando en la terminal dentro de `TeqRuta-API` y copia los dos valores
  generados al `.env` (reemplazando los de ejemplo):

  ```powershell
  .\.venv\Scripts\python -c "import secrets; print('SECRET_KEY=' + secrets.token_urlsafe(48)); print('JWT_SECRET_KEY=' + secrets.token_urlsafe(48))"
  ```

  En Linux/macOS/WSL puedes usar `python3 -c "..."` con el mismo comando, o bien
  `make setup` / `python3 scripts/preparar_env.py`, que crean `.env` con secretos
  aleatorios automáticamente.

- **Contraseñas de las cuentas base:** en el primer arranque la API crea (o deja
  existentes) las cuentas base `tecnico@teqmed.cl`, `jefe@teqmed.cl`,
  `gerencia@teqmed.cl` y `admin@teqmed.cl` con contraseñas base fijas por rol:
  `tecnico123`, `jefe123`, `gerencia123` y `admin123` respectivamente. Si defines
  `SEED_DEMO_PASSWORD` (mínimo 8 caracteres), esa contraseña reemplaza a todas las
  anteriores. También puedes cambiarlas después con `flask --app wsgi create-admin`
  o desde `/admin`.
- Agrega `NGROK_AUTHTOKEN` solo si vas a publicar con Ngrok.

Luego inicia la API:

```powershell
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

### 5.4 Ejecutar la app desde Android Studio (emulador o teléfono)

Con la API corriendo en el PC (terminal 1):

1. Abre **Android Studio**.
2. Selecciona **Open** y elige la carpeta `TeqRuta` del repositorio.
3. Espera a que termine el **Gradle sync** (la primera vez descarga dependencias).
4. Elige el emulador o el teléfono físico en la barra de dispositivos.
5. Pulsa **Run** (▶). La app se compila, instala y abre.

La misma app sirve para ambos sin recompilar ni cambiar `local.properties`:

- **Emulador Android:** usa automáticamente `http://10.0.2.2:5000/` (alias del PC desde
  el emulador). No requiere `adb reverse`.
- **Teléfono físico por USB:** usa automáticamente `http://localhost:5000/`; ejecuta una
  vez por conexión:

  ```powershell
  adb reverse tcp:5000 tcp:5000
  ```

En Android 17 (API 37, emulador reciente) la primera vez la app pide permiso de
**red local** (`ACCESS_LOCAL_NETWORK`): pulsa **Allow** para que pueda llegar a
`10.0.2.2` o `localhost`.

También puedes compilar e instalar desde PowerShell sin abrir Android Studio:

```powershell
cd TeqRuta
.\gradlew.bat :app:installDebug
```

Si hay más de un dispositivo conectado, indica el destino con `adb -s <serial>` o usa
**Run** de Android Studio. Antes de la primera app, asegúrate de tener usuarios creados
(sección 7).

### 5.5 Ejecutar la app en un teléfono físico sin cable (HTTPS)

Sin USB el teléfono necesita una URL accesible por red; la opción recomendada es Ngrok
con HTTPS. Con `NGROK_AUTHTOKEN` definido en `TeqRuta-API/.env`, `run.py` levanta el
túnel automáticamente, actualiza `TeqRuta/local.properties` y muestra tanto la URL local
como el dominio público:

```powershell
cd TeqRuta-API
.\.venv\Scripts\python run.py
```

Salida esperada (el dominio puede variar si no reservaste uno):

```text
  API local   : http://127.0.0.1:5000
  Ngrok       : https://xxxx.ngrok-free.dev
```

Luego compila e instala la app; Gradle ya toma la URL HTTPS desde `local.properties`:

```powershell
cd TeqRuta
.\gradlew.bat :app:assembleDebug
```

Si prefieres fijar la URL manualmente al compilar, define
`$env:TEQRUTA_API_BASE_URL = "https://xxxx.ngrok-free.dev/"` (tiene prioridad sobre
`local.properties`). Para que `run.py` no inicie el túnel usa
`$env:TEQRUTA_NGROK_AUTOSTART = "false"` y gestiona Ngrok con `scripts/tunel.py iniciar`
o `ngrok http 5000`. Para distribución real usa HTTPS; no uses HTTP claro fuera de
`localhost`/`10.0.2.2`.

---

## 6. Configuración de la URL de la API

Una URL explícita se resuelve al compilar, en este orden:

1. `-PteqrutaApiBaseUrl=https://mi-dominio.ngrok-free.dev/`
2. Variable de entorno `TEQRUTA_API_BASE_URL`
3. `TeqRuta/local.properties` → `teqrutaApiBaseUrl=...`
4. **Modo automático** (si no hay ninguna URL explícita): en tiempo de ejecución la app
   elige `http://10.0.2.2:5000/` en emulador Android y `http://localhost:5000/` en
   teléfono físico por USB (con `adb reverse tcp:5000 tcp:5000`).

Comprobar la URL configurada:

```powershell
cd TeqRuta
.\gradlew.bat :app:printApiBaseUrl
```

Salida en modo automático:

```text
API_BASE_URL=AUTO (emulador=http://10.0.2.2:5000/, teléfono USB=http://localhost:5000/)
```

Salida con URL explícita:

```text
API_BASE_URL=https://mi-dominio.ngrok-free.dev/
```

La URL explícita debe ser HTTPS si se usa en un teléfono físico sin USB y terminar en `/`.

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

## 7. Usuarios y datos iniciales

La API siembra por defecto los **destinos base** (clínicas) si faltan
(`SEED_DEFAULT_DESTINATIONS=true`), para que la app pueda cachear el catálogo sin
conexión. La flota y la tarifa se cargan manualmente desde la app (“Nuevo Vehículo”,
“Actualizar” tarifa) o el panel `/admin`, siempre contra la API. Para sembrar además el
catálogo demo completo (flota y tarifa) usa `SEED_DEMO_CATALOGOS=true`.

**Las cuentas base existen siempre** (al primer arranque, si aún no están en la base):
`tecnico@teqmed.cl`, `jefe@teqmed.cl`, `gerencia@teqmed.cl` y `admin@teqmed.cl`.

- **Contraseñas base por rol:** al primer arranque las 4 cuentas base se crean con:
  - `tecnico@teqmed.cl` → `tecnico123`
  - `jefe@teqmed.cl` → `jefe123`
  - `gerencia@teqmed.cl` → `gerencia123`
  - `admin@teqmed.cl` → `admin123`
- **Reemplazar todas (opcional):** define `SEED_DEMO_PASSWORD` en `TeqRuta-API/.env`
  con mínimo 8 caracteres **antes** del primer arranque y esa será la contraseña de
  las 4 cuentas base.
- **Cambiar contraseña después:** con la API corriendo usa
  `.\.venv\Scripts\python -m flask --app wsgi create-admin` (crea/gestiona un admin) o
  entra al panel `/admin` con una cuenta admin y actualiza usuarios.

Notas:

- La cuenta `tecnico@teqmed.cl` es para la app móvil; no tiene acceso al panel web `/admin`
  (solo `admin`, `jefe` y `gerencia`).
- El registro público (`POST /api/auth/register`) está **deshabilitado por defecto**
  (`ALLOW_PUBLIC_REGISTER=false`).
- En una base de datos que ya existe, la API no sobreescribe usuarios/contraseñas
  existentes (solo crea las cuentas base que falten).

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
2. Elige el **destino**, el **vehículo** y revisa la **tarifa vigente**: los tres
   catálogos se cargan desde la API (con caché offline de respaldo).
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

El jefe o admin puede aprobar u observar un viaje. La pantalla de jefatura de la app
consulta `GET /api/viajes?estado=PENDIENTE` y registra la decisión directamente en el
servidor con el endpoint (también disponible desde `/admin`):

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

- reporte mensual por período (selector de año/mes en la app),
- desviaciones sobre el umbral configurado,
- exportación CSV real descargada desde la API (`CsvDownloader`, con archivo y
  mensaje de error visibles en la app).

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
| POST | `/api/auth/register` | deshabilitado por defecto (`ALLOW_PUBLIC_REGISTER=false`) |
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

Resultado de referencia: **20 pruebas unitarias, 0 fallos** (5/5 en
`ExampleUnitTest` + 11/11 en `ApiIntegrationTest` + 4/4 en `ApiConfigTest`).

APK debug generado:

```text
TeqRuta/app/build/outputs/apk/debug/app-debug.apk
```

APK release firmado (ver sección de firma en `TeqRuta/README.md`):

```powershell
cd TeqRuta
.\gradlew.bat :app:assembleRelease
# Salida: app/build/outputs/apk/release/app-release.apk
```

### API

```powershell
cd TeqRuta-API
.\.venv\Scripts\python -m pytest
```

Resultado de referencia: **65 pruebas pasan** en Windows y Linux. Por defecto la suite
usa SQLite en memoria; para correrla contra PostgreSQL real define
`TEST_DATABASE_URL=postgresql+psycopg://teqruta:teqruta@127.0.0.1:5433/teqruta_test`
(base de pruebas aparte, se crea automáticamente si falta).

Smoke local:

```bash
cd TeqRuta-API
make smoke-local
# o:
python scripts/tunel.py smoke --base-url http://127.0.0.1:5000
```

Resultado de referencia: **12/12 verificaciones OK** (el script usa
`TEQRUTA_SMOKE_TECH_PASSWORD` y `TEQRUTA_SMOKE_ADMIN_PASSWORD`, o bien
`SEED_DEMO_PASSWORD`; si no se definen, usa las contraseñas base `tecnico123` y
`admin123`).

---

## 11. Solución de problemas

| Síntoma | Causa / solución |
|---|---|
| `401` al iniciar sesión | Correo o contraseña incorrectos. Verifica que la API responda en `/api/health` y usa la contraseña base del rol (`tecnico123`, `jefe123`, `gerencia123`, `admin123`) o la definida en `SEED_DEMO_PASSWORD` antes del primer arranque. También puedes cambiarla con `flask --app wsgi create-admin` / desde `/admin`. |
| La API no levanta la base (`No hay PostgreSQL disponible...`) | Revisa internet (el modo portable descarga los binarios la primera vez) o levanta uno con `make db-postgres` y ajusta `DATABASE_URL`/`POSTGRES_PORT`. |
| La app no conecta | La API debe estar corriendo. En emulador usa sola `10.0.2.2:5000`; en teléfono por USB ejecuta `adb reverse tcp:5000 tcp:5000` (la app usa `localhost:5000`) |
| `10.0.2.2` no responde en emulador | Verifica `/api/health` en el PC y acepta el permiso de red local (Android 17 / API 37) cuando la app lo pida |
| El teléfono físico no conecta por USB | Ejecuta `adb reverse tcp:5000 tcp:5000` con la API corriendo; si no hay cable usa una URL HTTPS (Ngrok) explícita |
| `CLEARTEXT communication not permitted` | Usa HTTPS o una URL permitida en `network_security_config.xml` de debug |
| Ngrok devuelve HTML | La app ya envía `Ngrok-Skip-Browser-Warning`; verifica que el túnel apunte al puerto 5000 |
| Cambió la URL de Ngrok | Recompila el APK con la nueva URL |
| `SDK location not found` | Abre el proyecto en Android Studio o crea `TeqRuta/local.properties` con `sdk.dir=...` |
| `make` no existe en Windows | Usa PowerShell con `python run.py`, o instala WSL |
| Error `chmod 0o600` en pytest | Ya no ocurre: la verificación de permisos POSIX se omite en Windows/NTFS |
| La app funciona en emulador pero no en físico | Por USB falta `adb reverse tcp:5000 tcp:5000`; sin cable necesita una URL HTTPS pública explícita |

---

## 12. Seguridad y buenas prácticas

- No versionar `.env`, `local.properties`, keystores/`keystore.properties`, `.venv/`,
  `.tools/`, `.run/` ni datos/volúmenes de PostgreSQL.
- **Secretos por entorno, nunca en el código:** `SECRET_KEY` y `JWT_SECRET_KEY` no
  tienen default. En desarrollo `create_app` genera secretos aleatorios efímeros; en
  producción (`APP_ENV=production`) la API se niega a arrancar con `RuntimeError` si
  faltan, son de ejemplo, miden menos de 32 caracteres o son iguales. Genéralos con
  `scripts/preparar_env_produccion.py`.
- **Contraseñas:** mínimo 8 caracteres (`PASSWORD_MIN_LENGTH`) en registro, panel y
  cambiadores de usuarios. Se almacenan con Bcrypt. Las cuentas base se crean al primer
  arranque si faltan con sus contraseñas base por rol (`tecnico123`, `jefe123`,
  `gerencia123`, `admin123`); si se define `SEED_DEMO_PASSWORD` (8+ caracteres), esa
  contraseña reemplaza a todas. En `TestingConfig` el seed
  de usuarios demo está desactivado y las pruebas crean usuarios con contraseñas aleatorias.
- **Registro público deshabilitado** por defecto (`ALLOW_PUBLIC_REGISTER=false`); las
  cuentas las crea un administrador o `flask --app wsgi create-admin`.
- **CORS vacío por defecto** (`CORS_ORIGINS=`), porque la app Android no envía
  `Origin`. Si se necesita un navegador externo, define una lista separada por comas o
  `*` solo en desarrollo.
- **App Android:** sesión y JWT cifrados con Android Keystore (AES/GCM), sin
  credenciales ni patentes por defecto en el código, `allowBackup=false`,
  `network_security_config.xml` con tráfico claro permitido solo para `10.0.2.2`,
  `localhost` y `127.0.0.1`; cualquier otro host debe usar HTTPS.
- **APK firmado:** keystore y `keystore.properties` fuera del repositorio
  (`~/.config/teqruta/`), nunca en Git; distribuir el release por un canal controlado.
- Mantener Flask en `127.0.0.1` y publicar solo mediante Ngrok, Nginx u otro proxy HTTPS.
- Usar `SEED_DEMO_USERS=false`, `SEED_DEMO_CATALOGOS=false` y, si no se quieren destinos base, `SEED_DEFAULT_DESTINATIONS=false` en producción.
- Rotar `NGROK_AUTHTOKEN` si se filtra.
- No exponer el puerto 5000 directamente a Internet.

---

## 13. Créditos y derechos

**Proyecto académico:** DSY1105 — Desarrollo de Aplicaciones Móviles, Escuela de
Informática y Telecomunicaciones, Duoc UC, para TEQMED SpA.

**Autores:** Hans Morales, Martina Norambuena y Williams Contreras

**© 2026 — Todos los derechos reservados.**

Este repositorio y su contenido se publican con fines académicos y demostrativos. No se
concede licencia para uso comercial, redistribución, sublicenciamiento o modificación
sin autorización expresa de los autores. Las marcas, nombres y material de TEQMED SpA
pertenecen a sus respectivos titulares.

Para consultas o autorizaciones, contacta a los autores a través de sus perfiles de
GitHub.
