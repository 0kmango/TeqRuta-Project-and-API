# TeqRuta — Aplicación Android

App nativa para que técnicos de **TEQMED SpA** registren en terreno los traslados,
odometría, peajes y evidencias fotográficas. Funciona **offline-first** y sincroniza
con la API central cuando hay conexión.

- **Backend oficial:** [TeqRuta-API](https://github.com/Willy-Duoc/TeqRuta-API) (Flask + SQLAlchemy + JWT).
- **Este repositorio:** [TeqRuta](https://github.com/hanspwd/TeqRuta) (Kotlin + Jetpack Compose).
- **Acceso público:** la app consume la API por HTTPS mediante un túnel Ngrok; nunca
  necesita conocer el puerto interno del servidor.

---

## 1. Funcionalidades

- Login real contra la API (`POST /api/auth/login`) con JWT y perfil por rol.
- Rutas por rol: **técnico**, **jefe**, **gerencia** y **admin**.
- **Todos los catálogos vienen de la API**: destinos, vehículos y tarifa vigente en el
  viaje; flota, destinos y tarifa en Administración; con caché offline (`CatalogCache`)
  de respaldo para operar sin conexión.
- Registro de viaje: destino, vehículo, odómetro inicial/final, peajes, bitácora y
  fotos de evidencia.
- Persistencia local con **Room** (solo caché offline del técnico) y cola de viajes
  pendientes.
- Sincronización idempotente por UUID (`POST /api/viajes/sync`), manual y periódica
  mediante **WorkManager**; al finalizar el viaje la app sincroniza y muestra el estado
  real (`SYNCED`/`PENDING`/`SYNCING`) con opción de reintentar.
- **Jefatura** remota: `GET /api/viajes?estado=PENDIENTE` y aprobación/observación con
  `PATCH /api/viajes/<uuid>/aprobacion` (observación obligatoria y validada).
- **Gerencia** remota: `/api/reportes/mensual`, `/api/reportes/desviaciones` y
  exportación del CSV real `/api/reportes/mensual.csv` con `Authorization: Bearer`.
- **Administración** remota: alta de vehículos, alta de destinos y actualización de la
  tarifa vigente contra la API.
- Cálculo de costos y alertas de desviación resueltos en el servidor.
- Captura de cámara y ubicación GPS para respaldar el registro.
- URL del backend configurable sin recompilar código: Gradle, variable de entorno
  o `local.properties`.

## 2. Stack técnico

| Componente | Tecnología |
|---|---|
| Lenguaje | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 + Navigation Compose |
| Arquitectura | MVVM + contenedor manual de dependencias |
| Persistencia | Room (SQLite) |
| Red | Retrofit 2.11 + OkHttp 4.12 + Gson |
| Sesión | JWT y perfil cifrados con Android Keystore AES/GCM (`SecureSessionStore`) |
| Trabajo en segundo plano | WorkManager |
| Observabilidad | Sentry Android 8.65 (opcional, vía `SENTRY_DSN`) |
| Firma release | Keystore y credenciales fuera del repositorio (`~/.config/teqruta`) |
| Build | AGP 9.3, Gradle 9.6, KSP, compileSdk/targetSdk 37, minSdk 26 |

## 3. Estructura del repositorio

```text
TeqRuta/
├── app/
│   ├── src/main/java/com/teqmed/teqruta/
│   │   ├── data/                 # Room, red, repositorios, sesión
│   │   │   └── network/          # Retrofit, DTOs, URL y errores HTTP
│   │   ├── di/                   # Contenedor de dependencias
│   │   ├── model/                # Entidad Viaje y DAO
│   │   ├── ui/                   # Pantallas, navegación, componentes y tema
│   │   ├── utils/                # Red, ubicación, formato y validaciones
│   │   ├── viewmodel/            # Estado y lógica de presentación
│   │   ├── worker/               # Sincronización periódica
│   │   ├── MainActivity.kt
│   │   └── TeqRutaApp.kt
│   ├── src/test/                 # Pruebas JVM
│   ├── src/androidTest/          # Pruebas instrumentadas
│   └── build.gradle.kts
├── docs/                         # Documento de integración y PDFs del caso
├── gradle/                       # Wrapper y catálogo de versiones
├── build.gradle.kts
├── gradle.properties             # Configuración de Gradle y URL del API
├── settings.gradle.kts
└── gradlew / gradlew.bat
```

`local.properties` **no** se versiona: contiene la ruta del SDK y, cuando la API está
publicada, la URL HTTPS del túnel.

## 4. Requisitos

- **Android Studio** reciente (AGP 9.3 / Gradle 9.6) o JDK 17+ para compilar por CLI.
  Gradle puede descargar automáticamente el JDK 25 configurado en el proyecto.
- **Android SDK Platform 37** y **Build-Tools 36** (Android Studio los instala).
- Emulador API 26+ o dispositivo físico Android 8.0+.
- El repositorio [TeqRuta-API](https://github.com/Willy-Duoc/TeqRuta-API) clonado y
  funcionando.
- Conexión a Internet para dependencias y para el túnel Ngrok.

## 5. Inicio rápido (repositorios hermanos)

La forma recomendada es clonar ambos proyectos dentro de la misma carpeta, conservando
los nombres `TeqRuta-API` y `TeqRuta`:

```bash
mkdir teqruta && cd teqruta
git clone https://github.com/Willy-Duoc/TeqRuta-API.git
git clone https://github.com/hanspwd/TeqRuta.git

cd TeqRuta-API
make setup          # .venv + dependencias + Ngrok + .env
# Edita .env y agrega NGROK_AUTHTOKEN (y NGROK_DOMAIN si tienes dominio estático)
make publicar       # Flask en loopback + túnel HTTPS
make smoke          # 12 verificaciones E2E contra la URL pública

cd ../TeqRuta
./gradlew :app:printApiBaseUrl    # confirma la URL inyectada
./gradlew :app:assembleDebug      # genera el APK
```

Abre el proyecto `TeqRuta` en Android Studio, espera la sincronización de Gradle y
ejecuta la app en el emulador o dispositivo. También puedes instalar por CLI:

```bash
./gradlew :app:installDebug
```

**Cuentas de acceso:** la app no incluye usuarios, contraseñas ni patentes demo. Las
cuentas las crea la API: con `SEED_DEMO_USERS=true` **y** `SEED_DEMO_PASSWORD` (mínimo 8
caracteres) se crean las cuentas base (`tecnico@teqmed.cl`, `jefe@teqmed.cl`,
`gerencia@teqmed.cl`, `admin@teqmed.cl`) usando esa contraseña; sin ella no se crea
ninguna. También puedes crear un administrador con
`flask --app wsgi create-admin` y el resto de cuentas desde `/admin` o la app de
Administración. La contraseña debe tener al menos 8 caracteres.

Si los repositorios no quedaron como hermanos, publica indicando la ruta de esta app:

```bash
cd /ruta/TeqRuta-API
TEQRUTA_APP_DIR=/ruta/TeqRuta make publicar
# o: python scripts/tunel.py iniciar --app-dir /ruta/TeqRuta
```

## 6. Configuración de la URL del backend

La URL explícita se resuelve al configurar Gradle, en este orden:

1. `-PteqrutaApiBaseUrl=https://mi-dominio.ngrok-free.dev/`
2. Variable de entorno `TEQRUTA_API_BASE_URL`
3. `local.properties` → `teqrutaApiBaseUrl=...` (lo escribe `make publicar`)
4. **Modo automático** si no hay URL explícita: la app detecta el dispositivo en
   tiempo de ejecución y usa `http://10.0.2.2:5000/` en el emulador Android o
   `http://localhost:5000/` en un teléfono físico conectado por USB.

`10.0.2.2` es el alias del host desde el emulador Android. Para un teléfono físico por
USB ejecuta `adb reverse tcp:5000 tcp:5000` (la app usará `localhost:5000`); sin cable
necesita una URL HTTPS explícita (Ngrok). En Android 17 (API 37) acepta el permiso de
red local (`ACCESS_LOCAL_NETWORK`) que la app solicita al iniciar.

La URL debe ser **HTTPS** y terminar en `/` (Gradle la normaliza). Comprueba el valor
embebido en el APK con:

```bash
./gradlew :app:printApiBaseUrl
# API_BASE_URL=https://mi-dominio.ngrok-free.dev/
```

`make publicar` actualiza `local.properties` preservando `sdk.dir` y comentarios. Si
Ngrok entrega una URL distinta (plan gratuito sin dominio estático), **recompila el APK**
para reinyectar la nueva URL. Con `NGROK_DOMAIN` configurado en el `.env` de la API, la
URL se mantiene y el APK sigue siendo válido entre reinicios.

El cliente OkHttp agrega automáticamente:

- `Authorization: Bearer <JWT>` cuando hay sesión.
- `Accept: application/json`.
- `Ngrok-Skip-Browser-Warning: 1`, necesario para que el plan gratuito devuelva JSON
  en vez de su página HTML de advertencia.

## 7. Compilar, probar e instalar

```bash
# Pruebas JVM (contrato, repositorios y reglas)
./gradlew :app:testDebugUnitTest

# APK debug
./gradlew :app:assembleDebug
# Salida: app/build/outputs/apk/debug/app-debug.apk

# Instalar en el emulador/dispositivo conectado
./gradlew :app:installDebug
```

En Android Studio: **Open** → selecciona la carpeta `TeqRuta` → espera el *Gradle sync*
→ selecciona un dispositivo → **Run**. Si el SDK no está detectado, crea
`local.properties` con:

```properties
sdk.dir=/ruta/a/Android/Sdk
```

El build **release** queda firmado automáticamente cuando existen credenciales (ver
abajo); si no, se genera sin firmar y el comando no falla.

### Firma del APK release (keystore fuera del repositorio)

El keystore y sus credenciales **nunca** se versionan: se guardan en
`~/.config/teqruta/` (permisos `600`) y Gradle los detecta automáticamente.

```bash
# 1) Genera el keystore y keystore.properties (una sola vez, con JDK instalado)
bash scripts/generar_keystore.sh

# 2) Compila el APK release firmado
./gradlew :app:assembleRelease
# Salida: app/build/outputs/apk/release/app-release.apk (firmado)

# 3) Verifica la firma (Linux/macOS)
/opt/android-sdk/build-tools/*/apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk
```

En Windows (PowerShell) la verificación usa el `apksigner.bat` del SDK:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:ANDROID_HOME\build-tools\36.0.0\apksigner.bat" verify --print-certs `
  app\build\outputs\apk\release\app-release.apk
```

La URL de la API se inyecta al compilar. Sin argumentos el release queda en modo
automático: `http://10.0.2.2:5000/` en emulador y `http://localhost:5000/` en teléfono
físico por USB (con `adb reverse tcp:5000 tcp:5000`). Para un teléfono físico sin cable
o distribución real compila con la URL HTTPS pública:

```powershell
.\gradlew.bat :app:assembleRelease -PteqrutaApiBaseUrl=https://mi-dominio.ngrok-free.dev/
```

Gradle resuelve las credenciales en este orden:

1. variables de entorno `TEQRUTA_KEYSTORE_PROPERTIES` (ruta al `.properties`) y
   `TEQRUTA_KEYSTORE_FILE` / `TEQRUTA_KEYSTORE_PASSWORD` / `TEQRUTA_KEY_ALIAS` /
   `TEQRUTA_KEY_PASSWORD` (útil en CI con secretos);
2. `~/.config/teqruta/keystore.properties` (lo crea el script).

Respalda el `.jks` y el `.properties`: si los pierdes no podrás publicar
actualizaciones firmadas con la misma clave. Ambos están en `.gitignore`.

### Reporte de errores con Sentry

Sentry es **opcional**: sin DSN la app no inicializa el SDK. El DSN se inyecta en
`BuildConfig.SENTRY_DSN` (prioridad: `-PteqrutaSentryDsn`, variable
`TEQRUTA_SENTRY_DSN` o `local.properties`).

```bash
./gradlew :app:assembleRelease -PteqrutaSentryDsn=https://public@o0.ingest.sentry.io/0
```

`TeqRutaApp` inicializa Sentry solo cuando hay DSN (`environment` = debug/production,
`tracesSampleRate = 0`, sin PII). El auto-init del manifest está desactivado.

### Integración continua (CI)

`.github/workflows/ci.yml` ejecuta en cada push/PR: pruebas unitarias, `assembleDebug`
y `assembleRelease`, y publica los APK como artefactos. El release se firma si están
definidos los secretos `TEQRUTA_KEYSTORE_BASE64`, `TEQRUTA_KEYSTORE_PASSWORD`,
`TEQRUTA_KEY_ALIAS` y `TEQRUTA_KEY_PASSWORD`; si no, se genera sin firmar.

### Prueba instrumentada contra la API pública

Con el túnel activo, un emulador/dispositivo conectado y el APK de pruebas instalado:

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e teqrutaLive 1 \
  -e teqrutaEmail usuario@dominio.cl -e teqrutaPassword 'contraseña-segura' \
  com.teqmed.teqruta.test/androidx.test.runner.AndroidJUnitRunner
```

La prueba usa el cliente real de la app para hacer login, leer los destinos y la
tarifa. Las credenciales se pasan por argumentos de instrumentación: no hay usuarios
ni contraseñas escritos en el código. Sin `-e teqrutaLive 1` (o sin credenciales) se
omite, de modo que el repositorio no depende del túnel en CI.

## 8. Backend, contrato y flujo offline-first

La API entrega una envoltura uniforme:

```json
{ "data": {}, "message": "texto", "meta": {} }
```

Puntos principales:

- `POST /api/auth/login` → `access_token` + perfil.
- `GET /api/mantenedores/destinos` → catálogo para operar offline.
- `GET /api/mantenedores/tarifas/vigente` → tarifa de combustible vigente.
- `POST /api/viajes/sync` → lote idempotente por UUID; responde `200`/`207`.
- `GET /api/viajes` → historial filtrado por rol.
- Reportes y mantenedores con RBAC.

Flujo de sincronización:

1. El técnico registra el viaje sin señal; Room lo guarda con `sincronizado = false`.
2. `NetworkHelper` o `SyncWorker` detectan conexión.
3. `ViajeRepository` envía los pendientes con `tecnicoEmail` y `vehiculoPatente`.
4. La API ignora duplicados por UUID y devuelve los aceptados.
5. La app marca como sincronizados únicamente los UUID aceptados.

El contrato completo, endpoints, variables de entorno y despliegue están en el
[README de TeqRuta-API](https://github.com/Willy-Duoc/TeqRuta-API#readme) y en
[`docs/PREPARACION_API.md`](docs/PREPARACION_API.md).

## 9. Pruebas incluidas

| Suite | Comando | Resultado de referencia |
|---|---|---|
| Unitarias Android | `./gradlew :app:testDebugUnitTest` | 20 tests, 0 fallos (5/5 `ExampleUnitTest` + 11/11 `ApiIntegrationTest` + 4/4 `ApiConfigTest`) |
| Instrumentadas Android | ver sección 7 | 1 test (se ejecuta con `-e teqrutaLive 1` y credenciales por argumentos) |
| API (pytest) | `cd ../TeqRuta-API && make test` | 65 tests, 0 fallos |
| API contra PostgreSQL real | `TEST_DATABASE_URL=... pytest` | 65 tests, 0 fallos |
| Smoke E2E | `cd ../TeqRuta-API && make smoke-local` / `make smoke` | 12/12 OK |

Las unitarias usan servicios falsos y no requieren red (también prueban los nuevos
endpoints de destinos, tarifa, viajes/aprobación, reportes y CSV). Las instrumentadas
y el smoke validan la API real; el smoke exige credenciales por variables de entorno
(`TEQRUTA_SMOKE_*` o `SEED_DEMO_PASSWORD`) y no las incluye en el código.

## 10. Seguridad

- `local.properties`, `.env`, keystores y `keystore.properties` están fuera de Git; no
  subas tokens, contraseñas ni rutas personales.
- **Sin credenciales ni datos demo en el código**: no hay usuarios, contraseñas,
  patentes, correos ni nombres personales por defecto. La sesión se restaura solo con
  un JWT vigente guardado de forma cifrada.
- **Almacenamiento seguro de sesión:** `SecureSessionStore` cifra token y perfil con
  una clave AES/GCM generada y guardada en Android Keystore; `SessionManager` expone
  la API al resto de la app. Al cerrar sesión se notifica a `/api/auth/logout` y se
  borra la sesión cifrada.
- **`allowBackup=false`** y sin reglas de respaldo: el token y los datos no salen del
  dispositivo por backups de Android.
- **`network_security_config.xml`:** tráfico claro permitido únicamente hacia
  `10.0.2.2`, `localhost` y `127.0.0.1` (desarrollo/emulador); cualquier otro host
  exige HTTPS tanto en debug como en release.
- Contraseñas de mínimo 8 caracteres validadas en la app (`ValidationUtils`) y en la
  API (`PASSWORD_MIN_LENGTH`).
- El token de Ngrok se guarda solo en el `.env` de la API, con permisos `600`.
- La app no conoce ni publica el puerto interno de Flask: solo la URL HTTPS de Ngrok.
- Si un token se filtra, rótalo en el dashboard de Ngrok y actualiza `.env`.
- Para producción real: APK firmado (keystore fuera del repositorio),
  `SEED_DEMO_USERS=false`, `SEED_DEMO_CATALOGOS=false`, HTTPS propio y credenciales
  fuera del repositorio.

## 11. Solución de problemas

| Síntoma | Causa / solución |
|---|---|
| `API_BASE_URL=AUTO (...)` | Modo automático: emulador usa `10.0.2.2:5000` y teléfono USB `localhost:5000` (requiere `adb reverse tcp:5000 tcp:5000`). Para HTTPS público define una URL explícita. |
| `Cleartext HTTP traffic not permitted` | Estás usando una URL HTTP en release. Usa la URL HTTPS de Ngrok. |
| Ngrok devuelve una página HTML | Falta `Ngrok-Skip-Browser-Warning` (la app ya lo envía) o el túnel no apunta al puerto correcto. |
| `401` al iniciar sesión | Contraseña incorrecta. Usa la contraseña de `SEED_DEMO_PASSWORD` (definida antes del primer arranque) o la temporal mostrada en la consola de `run.py`; también puedes cambiarla con `flask --app wsgi create-admin` o desde `/admin`. |
| La app funciona en emulador pero no en físico | Por USB falta `adb reverse tcp:5000 tcp:5000`; sin cable necesita una URL HTTPS pública explícita. En emulador Android 17 acepta el permiso de red local. |
| Cambió la URL de Ngrok | Recompila con `make publicar` o configura `NGROK_DOMAIN` estático. |
| `SDK location not found` | Crea `local.properties` con `sdk.dir=...` o abre el proyecto en Android Studio. |
| Gradle no descarga el JDK | Instala JDK 17+ o permite que Gradle/foojay descargue el toolchain 25. |
| No hay dispositivos para `installDebug` | Inicia un emulador o activa depuración USB. |

## 12. Estado y siguientes pasos

MVP funcional y probado contra la API pública. Completado:

1. Firma del APK release con keystore fuera del repositorio (`scripts/generar_keystore.sh`).
2. Pipeline CI para unitarias + build (`.github/workflows/ci.yml`).
3. Reporte de errores en producción con Sentry (Android y Flask).
4. Dashboard web administrativo en la API (`/admin`).
5. Migración a PostgreSQL y despliegue con Gunicorn/Nginx (Docker Compose).

Siguientes pasos sugeridos: configurar un dominio HTTPS propio, programar respaldos de
PostgreSQL y publicar la app en un canal controlado con la firma release.

## 13. Contexto académico

Proyecto de **Desarrollo de Aplicaciones Móviles (DSY1105)**, Escuela de Informática y
Telecomunicaciones, Duoc UC, para TEQMED SpA.

**App Android y API:** equipo académico del proyecto TeqRuta.

> Uso académico y demostrativo. El uso comercial de este software está restringido.
