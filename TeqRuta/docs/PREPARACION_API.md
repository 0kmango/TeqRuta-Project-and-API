# Integración con TeqRuta-API

Detalle técnico de cómo la app consume la API Flask publicada por Ngrok.

- API: <https://github.com/Willy-Duoc/TeqRuta-API>
- App: <https://github.com/hanspwd/TeqRuta>

## Requisitos de integración

- Flask escucha en `127.0.0.1:5000` (loopback); Ngrok es la única salida pública HTTPS.
- La app usa la URL pública, nunca `127.0.0.1` ni el puerto interno.
- **Sin credenciales en el código.** Las cuentas base (`tecnico@teqmed.cl`,
  `jefe@teqmed.cl`, `gerencia@teqmed.cl`, `admin@teqmed.cl`) solo se crean si la API
  arranca con `SEED_DEMO_USERS=true` **y** `SEED_DEMO_PASSWORD` (mínimo 8 caracteres);
  todos usan esa contraseña de desarrollo. También puedes crear un administrador con
  `flask --app wsgi create-admin` (mínimo 8 caracteres) y el resto de cuentas desde
  `/admin` o `POST /api/mantenedores/usuarios`.
- El registro público (`POST /api/auth/register`) está deshabilitado por defecto
  (`ALLOW_PUBLIC_REGISTER=false`).
- Los catálogos (destinos, flota, tarifa) viven en la API: la app no tiene listas ni
  valores hardcodeados. Al arrancar sin conexión usa la última copia en `CatalogCache`.

## Archivos de integración en la app

| Archivo | Responsabilidad |
|---|---|
| `data/network/NetworkModule.kt` | Retrofit + OkHttp; agrega `Authorization`, `Accept`, `Ngrok-Skip-Browser-Warning` y timeouts. |
| `data/network/ApiConfig.kt` | Normaliza la base URL y extrae la patente del vehículo (`normalizarPatente`); si no hay patente válida devuelve vacío, sin patentes por defecto. |
| `data/network/RetrofitTeqRutaApi.kt` | Implementa login/logout, catálogo de destinos, tarifa vigente/actualización, flota, sincronización, listado/aprobación de viajes, reportes, desviaciones y descarga CSV. |
| `data/network/AuthService.kt` + `data/network/dto/` | Login, logout y DTOs del contrato `data/message/meta` (`ViajeWire.toViaje()`, `DestinoWire.toDestinoDto()`, `TarifaWire.toTarifaDto()`). |
| `data/network/ApiErrorParser.kt` | Convierte errores HTTP/red en mensajes de UI. |
| `data/repository/RetrofitAuthRepository.kt` | Login/logout; guarda JWT y perfil cifrados vía `SessionManager`/`SecureSessionStore`. |
| `data/repository/ViajeRepository.kt` | Envía `tecnicoEmail` y `vehiculoPatente`; marca solo UUID aceptados (`sincronizarConDetalle`); catálogos, aprobación y reportes. |
| `data/SecureSessionStore.kt` | Cifra token/perfil con AES/GCM y clave en Android Keystore. |
| `data/SessionManager.kt` | Fachada de sesión: token, rol, vencimiento y vehículo asignado (sin valores demo). |
| `data/CatalogCache.kt` | Caché offline (SharedPreferences + Gson) de destinos, vehículos y tarifa. |
| `data/CsvDownloader.kt` | Descarga el CSV autenticado y lo guarda en el almacenamiento de la app. |
| `ui/screens/LoginScreen.kt` | Login real, contraseña mínimo 8 y navegación según el rol devuelto. |
| `ui/screens/ActiveTripScreen.kt` | Combos de destino/vehículo desde la API, tarifa vigente, bitácora con foto y estado real de sincronización al finalizar. |
| `ui/screens/RoleScreens.kt` | Jefatura remota (aprobar/observar), Gerencia (reportes, desviaciones, CSV real) y Administración (flota, destinos y tarifa desde la API). |
| `viewmodel/ViajeViewModel.kt` | Estado de catálogos, jefatura, gerencia, exportación CSV y sincronización real. |
| `TeqRutaApp.kt` + `worker/SyncWorker.kt` | Contenedor de dependencias y sync periódica cada 15 min. |
| `di/AppContainer.kt` | Inyección de los repositorios reales (autenticación y viajes). |

## Endpoints consumidos por la app

| Uso | Endpoint |
|---|---|
| Sesión | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`, `GET /api/auth/config` |
| Catálogo técnico | `GET /api/mantenedores/destinos`, `GET /api/mantenedores/vehiculos`, `GET /api/mantenedores/tarifas/vigente` |
| Sincronización | `POST /api/viajes/sync` (200/207) |
| Jefatura | `GET /api/viajes?estado=PENDIENTE`, `PATCH /api/viajes/<uuid>/aprobacion` (`APROBADO` u `OBSERVADO` con `observacionJefe`) |
| Gerencia | `GET /api/reportes/mensual?anio=&mes=`, `GET /api/reportes/desviaciones`, `GET /api/reportes/mensual.csv?anio=&mes=` con `Authorization: Bearer` |
| Administración | `GET/POST/PUT/DELETE /api/mantenedores/vehiculos`, `GET/POST/PUT/DELETE /api/mantenedores/destinos`, `PUT /api/mantenedores/tarifas/<combustible>` |

## URL del backend

Prioridad:

```text
-PteqrutaApiBaseUrl  >  TEQRUTA_API_BASE_URL  >  local.properties  >  modo automático
```

En modo automático la app usa `http://10.0.2.2:5000/` si corre en un emulador Android y
`http://localhost:5000/` si corre en un teléfono físico por USB (requiere
`adb reverse tcp:5000 tcp:5000`). Sin cable, un teléfono físico debe usar una URL HTTPS
explícita como la de Ngrok. En Android 17 (API 37) la app solicita el permiso de red
local (`ACCESS_LOCAL_NETWORK`).

Con ambos repositorios hermanos:

```bash
cd ../TeqRuta-API
make setup          # crea .env, .venv e instala Ngrok si falta
# edita .env -> NGROK_AUTHTOKEN=...
make publicar       # Flask loopback + túnel y escribe local.properties
cd ../TeqRuta
./gradlew :app:printApiBaseUrl
```

Resultado esperado:

```text
API_BASE_URL=https://mi-dominio.ngrok-free.dev/
```

Si la app está en otra ruta:

```bash
cd /ruta/TeqRuta-API
TEQRUTA_APP_DIR=/ruta/TeqRuta make publicar
```

El script preserva `sdk.dir` en `local.properties`. Si el archivo no existe, Android
Studio lo completa al sincronizar; para CLI agrégalo manualmente.

### Cuándo recompilar

- `NGROK_DOMAIN` fijo (recomendado): la URL no cambia; el APK sigue funcionando.
- Sin dominio estático: Ngrok puede asignar otra URL en cada inicio; reconstruye el APK.
- Cambios manuales de URL: ejecuta `./gradlew :app:assembleDebug` para reinyectar
  `BuildConfig.API_BASE_URL`.

## Flujo de sincronización

1. Login → el JWT y el perfil se guardan cifrados (AES/GCM con clave en Android
   Keystore) a través de `SessionManager`/`SecureSessionStore`.
2. El interceptor agrega `Authorization: Bearer <token>`.
3. `SyncWorker`, el botón de la pantalla final o el ViewModel llaman a
   `sincronizarConDetalle()`.
4. `POST /api/viajes/sync` responde `200` o `207`; se aceptan UUID insertados y
   duplicados. Los rechazados quedan pendientes.
5. La pantalla final muestra el estado real (`SYNCED`, `PENDING`, `SYNCING`) y permite
   reintentar; si no hay token vigente no se envía el lote para evitar `401`.

## Verificación

```bash
# App
cd TeqRuta
./gradlew :app:printApiBaseUrl :app:testDebugUnitTest :app:assembleDebug

# API
cd ../TeqRuta-API
make test        # 65 pruebas (SQLite en memoria por defecto)
make smoke-local # E2E contra 127.0.0.1:5000 (requiere credenciales por entorno)
make smoke       # 12 verificaciones E2E contra la URL pública
```

Para ejecutar la suite de la API contra PostgreSQL real:

```bash
cd TeqRuta-API
TEST_DATABASE_URL=postgresql+psycopg://teqruta:teqruta@127.0.0.1:5433/teqruta_test \
  pytest -q
```

### Prueba instrumentada real

Con túnel activo, emulador/dispositivo conectado y APKs construidos:

```bash
cd TeqRuta
./gradlew :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e teqrutaLive 1 \
  -e teqrutaEmail usuario@dominio.cl -e teqrutaPassword 'contraseña-segura' \
  com.teqmed.teqruta.test/androidx.test.runner.AndroidJUnitRunner
```

Sin `-e teqrutaLive 1` o sin `teqrutaEmail`/`teqrutaPassword` la prueba se omite; las
credenciales nunca están en el código. Valida login contra la URL HTTPS embebida,
catálogo de destinos y tarifa con el mismo cliente OkHttp/Retrofit de la app.
