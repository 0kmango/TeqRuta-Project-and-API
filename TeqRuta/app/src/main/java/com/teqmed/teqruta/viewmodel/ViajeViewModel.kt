package com.teqmed.teqruta.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.teqmed.teqruta.TeqRutaApp
import com.teqmed.teqruta.data.AppDatabase
import com.teqmed.teqruta.data.CatalogCache
import com.teqmed.teqruta.data.SessionManager
import com.teqmed.teqruta.data.network.ApiConfig
import com.teqmed.teqruta.data.network.dto.DesviacionesDto
import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteMensualDto
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.data.repository.ViajeRepository
import com.teqmed.teqruta.model.Viaje
import com.teqmed.teqruta.utils.CsvDownloader
import com.teqmed.teqruta.utils.LocationHelper
import com.teqmed.teqruta.utils.ValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class TripState {
    SETUP, IN_PROGRESS, FINISHED
}

enum class SyncStatus {
    IDLE, SYNCING, SYNCED, PENDING
}

data class SyncUiState(
    val status: SyncStatus = SyncStatus.IDLE,
    val mensaje: String = ""
)

data class PeajeInfo(
    val id: String = UUID.randomUUID().toString(),
    val monto: Double,
    val bitmap: Bitmap? = null
)

class ViajeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val viajeDao = db.viajeDao()
    private val catalogCache = CatalogCache(application)
    private val viajeRepository: ViajeRepository by lazy {
        (getApplication() as TeqRutaApp).container.viajeRepository
    }

    // Status of trip
    private val _tripState = MutableStateFlow(TripState.SETUP)
    val tripState: StateFlow<TripState> = _tripState

    private val _rutaSeleccionada = MutableStateFlow("")
    val rutaSeleccionada: StateFlow<String> = _rutaSeleccionada

    // Vehicle (label "PATENTE (Modelo)" del catálogo real)
    private val _vehiculoPatente = MutableStateFlow("")
    val vehiculoPatente: StateFlow<String> = _vehiculoPatente

    // Form: Inicio
    private val _odometroInicio = MutableStateFlow("")
    val odometroInicio: StateFlow<String> = _odometroInicio

    private val _odometroInicioError = MutableStateFlow<String?>(null)
    val odometroInicioError: StateFlow<String?> = _odometroInicioError

    private val _fotoInicioBitmap = MutableStateFlow<Bitmap?>(null)
    val fotoInicioBitmap: StateFlow<Bitmap?> = _fotoInicioBitmap

    private val _locationInicio = MutableStateFlow<LocationHelper.LocationCoordinates?>(null)
    val locationInicio: StateFlow<LocationHelper.LocationCoordinates?> = _locationInicio

    // Form: Peajes & Eventos
    private val _peajes = MutableStateFlow<List<PeajeInfo>>(emptyList())
    val peajes: StateFlow<List<PeajeInfo>> = _peajes

    private val _montoPeajeInput = MutableStateFlow("")
    val montoPeajeInput: StateFlow<String> = _montoPeajeInput

    private val _montoPeajeError = MutableStateFlow<String?>(null)
    val montoPeajeError: StateFlow<String?> = _montoPeajeError

    private val _fotoPeajeActual = MutableStateFlow<Bitmap?>(null)
    val fotoPeajeActual: StateFlow<Bitmap?> = _fotoPeajeActual

    private val _eventos = MutableStateFlow<List<String>>(emptyList())
    val eventos: StateFlow<List<String>> = _eventos

    private val _eventoInput = MutableStateFlow("")
    val eventoInput: StateFlow<String> = _eventoInput

    // Foto específica para la bitácora/evento
    private val _fotoBitacoraActual = MutableStateFlow<Bitmap?>(null)
    val fotoBitacoraActual: StateFlow<Bitmap?> = _fotoBitacoraActual

    // Form: Fin
    private val _odometroFin = MutableStateFlow("")
    val odometroFin: StateFlow<String> = _odometroFin

    private val _odometroFinError = MutableStateFlow<String?>(null)
    val odometroFinError: StateFlow<String?> = _odometroFinError

    private val _fotoFinBitmap = MutableStateFlow<Bitmap?>(null)
    val fotoFinBitmap: StateFlow<Bitmap?> = _fotoFinBitmap

    private val _locationFin = MutableStateFlow<LocationHelper.LocationCoordinates?>(null)
    val locationFin: StateFlow<LocationHelper.LocationCoordinates?> = _locationFin

    private var horaInicioViaje: Long = 0L

    // Estado real de sincronización del viaje recién finalizado
    private val _syncEstado = MutableStateFlow(SyncUiState())
    val syncEstado: StateFlow<SyncUiState> = _syncEstado

    // Room Database Flow of viajes (caché offline del técnico)
    val viajesDb: StateFlow<List<Viaje>> = viajeDao.getAllViajes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Catálogo (destinos, flota y tarifa) respaldado por la API ---

    private val _destinos = MutableStateFlow<List<DestinoDto>>(emptyList())
    val destinos: StateFlow<List<DestinoDto>> = _destinos

    private val _destinosCargando = MutableStateFlow(false)
    val destinosCargando: StateFlow<Boolean> = _destinosCargando

    private val _destinosError = MutableStateFlow<String?>(null)
    val destinosError: StateFlow<String?> = _destinosError

    private val _vehiculos = MutableStateFlow<List<VehiculoDto>>(emptyList())
    val vehiculos: StateFlow<List<VehiculoDto>> = _vehiculos

    private val _vehiculosCargando = MutableStateFlow(false)
    val vehiculosCargando: StateFlow<Boolean> = _vehiculosCargando

    private val _vehiculosError = MutableStateFlow<String?>(null)
    val vehiculosError: StateFlow<String?> = _vehiculosError

    private val _tarifa = MutableStateFlow<TarifaCombustibleDto?>(null)
    val tarifa: StateFlow<TarifaCombustibleDto?> = _tarifa

    private val _tarifaCargando = MutableStateFlow(false)
    val tarifaCargando: StateFlow<Boolean> = _tarifaCargando

    private val _tarifaError = MutableStateFlow<String?>(null)
    val tarifaError: StateFlow<String?> = _tarifaError

    // --- Jefatura (viajes remotos) ---

    private val _viajesPendientesJefatura = MutableStateFlow<List<ViajeApiDto>>(emptyList())
    val viajesPendientesJefatura: StateFlow<List<ViajeApiDto>> = _viajesPendientesJefatura

    private val _viajesAprobadosJefatura = MutableStateFlow<List<ViajeApiDto>>(emptyList())
    val viajesAprobadosJefatura: StateFlow<List<ViajeApiDto>> = _viajesAprobadosJefatura

    private val _jefaturaCargando = MutableStateFlow(false)
    val jefaturaCargando: StateFlow<Boolean> = _jefaturaCargando

    private val _jefaturaError = MutableStateFlow<String?>(null)
    val jefaturaError: StateFlow<String?> = _jefaturaError

    // --- Gerencia (reportes reales) ---

    private val _reporteMensual = MutableStateFlow<ReporteMensualDto?>(null)
    val reporteMensual: StateFlow<ReporteMensualDto?> = _reporteMensual

    private val _desviaciones = MutableStateFlow<DesviacionesDto?>(null)
    val desviaciones: StateFlow<DesviacionesDto?> = _desviaciones

    private val _gerenciaCargando = MutableStateFlow(false)
    val gerenciaCargando: StateFlow<Boolean> = _gerenciaCargando

    private val _gerenciaError = MutableStateFlow<String?>(null)
    val gerenciaError: StateFlow<String?> = _gerenciaError

    private val _csvGenerando = MutableStateFlow(false)
    val csvGenerando: StateFlow<Boolean> = _csvGenerando

    init {
        cargarCacheCatalogos()
    }

    private fun cargarCacheCatalogos() {
        val destinosCache = catalogCache.cargarDestinos().filter { it.activo }
        if (_destinos.value.isEmpty() && destinosCache.isNotEmpty()) {
            _destinos.value = destinosCache.sortedBy { it.nombre }
            asegurarDestinoSeleccionado(destinosCache)
        }
        val vehiculosCache = catalogCache.cargarVehiculos()
        if (_vehiculos.value.isEmpty() && vehiculosCache.isNotEmpty()) {
            _vehiculos.value = vehiculosCache.sortedBy { it.patente }
            asegurarVehiculoSeleccionado(vehiculosCache)
        }
        if (_tarifa.value == null) {
            catalogCache.cargarTarifa()?.let { _tarifa.value = it }
        }
    }

    private fun asegurarDestinoSeleccionado(destinosActivos: List<DestinoDto>) {
        val actual = _rutaSeleccionada.value
        if (actual.isBlank() || destinosActivos.none { it.nombre == actual }) {
            _rutaSeleccionada.value = destinosActivos.firstOrNull()?.nombre.orEmpty()
        }
    }

    private fun asegurarVehiculoSeleccionado(vehiculos: List<VehiculoDto>) {
        val activos = vehiculos.filter { it.activo }
        val actual = ApiConfig.normalizarPatente(_vehiculoPatente.value)
        val asignada = ApiConfig.normalizarPatente(SessionManager.vehiculoAsignado)
        val elegido = activos.firstOrNull { it.patente.equals(actual, ignoreCase = true) }
            ?: activos.firstOrNull { it.patente.equals(asignada, ignoreCase = true) }
            ?: activos.firstOrNull()
        _vehiculoPatente.value = elegido?.let { "${it.patente} (${it.modelo})" }.orEmpty()
    }

    // Input handlers with real-time validation
    fun onRutaChange(ruta: String) { _rutaSeleccionada.value = ruta }
    fun onVehiculoChange(vehiculo: String) { _vehiculoPatente.value = vehiculo }

    fun onOdometroInicioChange(valor: String) {
        _odometroInicio.value = valor
        val res = ValidationUtils.validateOdometroInicio(valor)
        _odometroInicioError.value = res.errorMessage
    }

    fun onFotoInicioTomada(bitmap: Bitmap) {
        _fotoInicioBitmap.value = bitmap
    }

    fun onOdometroFinChange(valor: String) {
        _odometroFin.value = valor
        val startVal = _odometroInicio.value.toIntOrNull()
        val res = ValidationUtils.validateOdometroFin(valor, startVal)
        _odometroFinError.value = res.errorMessage
    }

    fun onFotoFinTomada(bitmap: Bitmap) {
        _fotoFinBitmap.value = bitmap
    }

    fun onMontoPeajeChange(valor: String) {
        _montoPeajeInput.value = valor
        val res = ValidationUtils.validateMontoPeaje(valor)
        _montoPeajeError.value = res.errorMessage
    }

    fun onFotoPeajeTomada(bitmap: Bitmap) {
        _fotoPeajeActual.value = bitmap
    }

    fun onEventoInputChange(valor: String) {
        _eventoInput.value = valor
    }

    fun onFotoBitacoraTomada(bitmap: Bitmap) {
        _fotoBitacoraActual.value = bitmap
    }

    fun agregarPeaje() {
        val valResult = ValidationUtils.validateMontoPeaje(_montoPeajeInput.value)
        if (!valResult.isValid) {
            _montoPeajeError.value = valResult.errorMessage
            return
        }
        val monto = _montoPeajeInput.value.toDoubleOrNull() ?: return
        val list = _peajes.value.toMutableList()
        list.add(PeajeInfo(monto = monto, bitmap = _fotoPeajeActual.value))
        _peajes.value = list

        // Reset peaje fields
        _montoPeajeInput.value = ""
        _montoPeajeError.value = null
        _fotoPeajeActual.value = null
    }

    fun eliminarPeaje(peajeId: String) {
        _peajes.value = _peajes.value.filter { it.id != peajeId }
    }

    fun agregarEvento() {
        val valResult = ValidationUtils.validateEvento(_eventoInput.value)
        if (valResult.isValid) {
            val list = _eventos.value.toMutableList()
            list.add("${System.currentTimeMillis()}|${_eventoInput.value.trim()}")
            _eventos.value = list
            _eventoInput.value = ""
            _fotoBitacoraActual.value = null
        }
    }

    fun iniciarViaje(context: Context) {
        if (_rutaSeleccionada.value.isBlank()) {
            _odometroInicioError.value = "Seleccione un destino del catálogo"
            return
        }
        if (ApiConfig.normalizarPatente(_vehiculoPatente.value).isBlank()) {
            _odometroInicioError.value = "Seleccione un vehículo válido de la flota"
            return
        }
        if (SessionManager.currentUserEmail.isBlank()) {
            _odometroInicioError.value = "La sesión no es válida. Inicie sesión nuevamente."
            return
        }
        val valResult = ValidationUtils.validateOdometroInicio(_odometroInicio.value)
        if (!valResult.isValid || _fotoInicioBitmap.value == null) {
            _odometroInicioError.value = valResult.errorMessage ?: "Debe tomar foto del odómetro inicial"
            return
        }

        val coords = LocationHelper.getCurrentLocation(context)
        _locationInicio.value = coords

        horaInicioViaje = System.currentTimeMillis()
        _odometroInicioError.value = null
        _tripState.value = TripState.IN_PROGRESS
    }

    fun terminarViaje(context: Context) {
        val patente = ApiConfig.normalizarPatente(_vehiculoPatente.value)
        if (patente.isBlank()) {
            _odometroFinError.value = "Seleccione un vehículo válido de la flota"
            return
        }
        val email = SessionManager.currentUserEmail.trim()
        if (email.isBlank()) {
            _odometroFinError.value = "La sesión no es válida. Inicie sesión nuevamente."
            return
        }
        val startVal = _odometroInicio.value.toIntOrNull()
        val valResult = ValidationUtils.validateOdometroFin(_odometroFin.value, startVal)
        if (!valResult.isValid || _fotoFinBitmap.value == null) {
            _odometroFinError.value = valResult.errorMessage ?: "Debe tomar foto del odómetro final"
            return
        }

        val coords = LocationHelper.getCurrentLocation(context)
        _locationFin.value = coords
        _odometroFinError.value = null

        val inicio = _odometroInicio.value.toIntOrNull() ?: 0
        val fin = _odometroFin.value.toIntOrNull() ?: 0
        val ahora = System.currentTimeMillis()
        val viaje = Viaje(
            rutaSeleccionada = _rutaSeleccionada.value,
            odometroInicio = inicio,
            fotoOdometroInicio = "cap_start_${ahora}",
            odometroFin = fin,
            fotoOdometroFin = "cap_end_${ahora}",
            totalMontoPeajes = _peajes.value.sumOf { it.monto },
            fotosPeajes = "${_peajes.value.size} comprobante(s)",
            horaInicio = if (horaInicioViaje > 0) horaInicioViaje else ahora,
            horaFin = ahora,
            eventosExtra = _eventos.value.joinToString(";"),
            latitudInicio = _locationInicio.value?.latitude,
            longitudInicio = _locationInicio.value?.longitude,
            latitudFin = _locationFin.value?.latitude,
            longitudFin = _locationFin.value?.longitude,
            tecnicoEmail = email,
            vehiculoPatente = patente,
            sincronizado = false,
            estadoAprobacion = "PENDIENTE"
        )

        _tripState.value = TripState.FINISHED
        guardarViajeYSincronizar(viaje)
    }

    private fun guardarViajeYSincronizar(viaje: Viaje) {
        _syncEstado.value = SyncUiState(SyncStatus.SYNCING, "Guardando viaje y sincronizando...")
        viewModelScope.launch {
            withContext(Dispatchers.IO) { viajeDao.insertViaje(viaje) }
            ejecutarSincronizacion()
        }
    }

    private suspend fun ejecutarSincronizacion() {
        _syncEstado.value = SyncUiState(SyncStatus.SYNCING, "Sincronizando con el servidor...")
        val outcome = withContext(Dispatchers.IO) { viajeRepository.sincronizarConDetalle() }
        _syncEstado.value = if (outcome.exitoso && outcome.pendientes == 0) {
            SyncUiState(
                status = SyncStatus.SYNCED,
                mensaje = outcome.mensaje ?: "Viaje sincronizado con el servidor."
            )
        } else {
            SyncUiState(
                status = SyncStatus.PENDING,
                mensaje = outcome.mensaje ?: "Viaje guardado en el dispositivo, pendiente de sincronización."
            )
        }
    }

    fun reset() {
        _tripState.value = TripState.SETUP
        _syncEstado.value = SyncUiState()
        _odometroInicio.value = ""
        _odometroInicioError.value = null
        _fotoInicioBitmap.value = null
        _locationInicio.value = null

        _odometroFin.value = ""
        _odometroFinError.value = null
        _fotoFinBitmap.value = null
        _locationFin.value = null

        _peajes.value = emptyList()
        _montoPeajeInput.value = ""
        _montoPeajeError.value = null
        _fotoPeajeActual.value = null

        _eventos.value = emptyList()
        _eventoInput.value = ""
        _fotoBitacoraActual.value = null
        horaInicioViaje = 0L
    }

    /** Envía los viajes pendientes al backend y actualiza el estado real de sincronización. */
    fun sincronizarPendientes() {
        viewModelScope.launch { ejecutarSincronizacion() }
    }

    // --- Catálogo desde la API ---

    /** Carga destinos, flota y tarifa desde el backend; mantiene la caché offline. */
    fun cargarCatalogos() {
        viewModelScope.launch {
            _destinosCargando.value = true
            _vehiculosCargando.value = true
            _tarifaCargando.value = true
            _destinosError.value = null
            _vehiculosError.value = null
            _tarifaError.value = null

            val destinosRes = withContext(Dispatchers.IO) { viajeRepository.obtenerDestinos() }
            val vehiculosRes = withContext(Dispatchers.IO) { viajeRepository.obtenerVehiculos() }
            val tarifaRes = withContext(Dispatchers.IO) { viajeRepository.obtenerTarifaCombustible() }

            destinosRes
                .onSuccess { lista ->
                    _destinos.value = lista.filter { it.activo }.sortedBy { it.nombre }
                    catalogCache.guardarDestinos(lista)
                    asegurarDestinoSeleccionado(lista.filter { it.activo })
                }
                .onFailure { _destinosError.value = it.message ?: "No se pudo cargar el catálogo de destinos" }

            vehiculosRes
                .onSuccess { lista ->
                    _vehiculos.value = lista.sortedBy { it.patente }
                    catalogCache.guardarVehiculos(lista)
                    asegurarVehiculoSeleccionado(lista)
                }
                .onFailure { _vehiculosError.value = it.message ?: "No se pudo cargar la flota" }

            tarifaRes
                .onSuccess {
                    _tarifa.value = it
                    catalogCache.guardarTarifa(it)
                }
                .onFailure { _tarifaError.value = it.message ?: "No se pudo cargar la tarifa vigente" }

            _destinosCargando.value = false
            _vehiculosCargando.value = false
            _tarifaCargando.value = false
        }
    }

    /** Carga la flota desde el backend (fuente de verdad de vehículos). */
    fun cargarVehiculos() {
        viewModelScope.launch {
            _vehiculosCargando.value = true
            _vehiculosError.value = null
            val resultado = withContext(Dispatchers.IO) { viajeRepository.obtenerVehiculos() }
            resultado
                .onSuccess { lista ->
                    _vehiculos.value = lista.sortedBy { vehiculo -> vehiculo.patente }
                    catalogCache.guardarVehiculos(lista)
                    asegurarVehiculoSeleccionado(lista)
                }
                .onFailure { _vehiculosError.value = it.message ?: "No se pudo cargar la flota" }
            _vehiculosCargando.value = false
        }
    }

    /** Crea un vehículo en el backend y refresca la lista local al terminar. */
    fun crearVehiculo(
        patente: String,
        modelo: String,
        rendimiento: Double,
        kilometrajeActual: Int,
        tecnicoEmail: String?,
        onResult: (Result<VehiculoDto>) -> Unit
    ) {
        viewModelScope.launch {
            val nuevo = NuevoVehiculoDto(
                patente = patente.trim().uppercase(),
                modelo = modelo.trim(),
                rendimiento = rendimiento,
                kilometrajeActual = kilometrajeActual,
                tecnicoEmail = tecnicoEmail?.trim()?.takeIf { it.isNotBlank() }
            )
            val resultado = withContext(Dispatchers.IO) { viajeRepository.crearVehiculo(nuevo) }
            resultado.onSuccess { creado ->
                _vehiculos.value = (_vehiculos.value + creado)
                    .distinctBy { it.patente }
                    .sortedBy { it.patente }
                catalogCache.guardarVehiculos(_vehiculos.value)
            }
            onResult(resultado)
        }
    }

    /** Carga los destinos desde el backend (panel de administración). */
    fun cargarDestinos() {
        viewModelScope.launch {
            _destinosCargando.value = true
            _destinosError.value = null
            val resultado = withContext(Dispatchers.IO) { viajeRepository.obtenerDestinos() }
            resultado
                .onSuccess { lista ->
                    _destinos.value = lista.filter { it.activo }.sortedBy { it.nombre }
                    catalogCache.guardarDestinos(lista)
                    asegurarDestinoSeleccionado(lista.filter { it.activo })
                }
                .onFailure { _destinosError.value = it.message ?: "No se pudo cargar el catálogo de destinos" }
            _destinosCargando.value = false
        }
    }

    /** Crea un destino en el backend; requiere sesión de administrador. */
    fun crearDestino(
        nombre: String,
        distanciaOficialKm: Double,
        region: String?,
        comuna: String?,
        onResult: (Result<DestinoDto>) -> Unit
    ) {
        viewModelScope.launch {
            val nuevo = NuevoDestinoDto(
                nombre = nombre.trim(),
                distanciaOficialKm = distanciaOficialKm,
                region = region?.trim()?.takeIf { it.isNotBlank() },
                comuna = comuna?.trim()?.takeIf { it.isNotBlank() }
            )
            val resultado = withContext(Dispatchers.IO) { viajeRepository.crearDestino(nuevo) }
            resultado.onSuccess { creado ->
                _destinos.value = (_destinos.value + creado)
                    .distinctBy { it.id }
                    .sortedBy { it.nombre }
                catalogCache.guardarDestinos(_destinos.value)
            }
            onResult(resultado)
        }
    }

    /** Carga la tarifa vigente desde el backend. */
    fun cargarTarifa() {
        viewModelScope.launch {
            _tarifaCargando.value = true
            _tarifaError.value = null
            val resultado = withContext(Dispatchers.IO) { viajeRepository.obtenerTarifaCombustible() }
            resultado
                .onSuccess {
                    _tarifa.value = it
                    catalogCache.guardarTarifa(it)
                }
                .onFailure { _tarifaError.value = it.message ?: "No se pudo cargar la tarifa vigente" }
            _tarifaCargando.value = false
        }
    }

    /** Sobrescribe la tarifa vigente; requiere sesión de administrador. */
    fun actualizarTarifa(
        precioLitro: Double,
        fuente: String?,
        onResult: (Result<TarifaCombustibleDto>) -> Unit
    ) {
        viewModelScope.launch {
            val combustible = _tarifa.value?.combustible?.takeIf { it.isNotBlank() } ?: "93"
            val resultado = withContext(Dispatchers.IO) {
                viajeRepository.actualizarTarifa(combustible, precioLitro, fuente)
            }
            resultado.onSuccess {
                _tarifa.value = it
                catalogCache.guardarTarifa(it)
            }
            onResult(resultado)
        }
    }

    // --- Jefatura ---

    /** Lista pendientes desde `GET /api/viajes?estado=PENDIENTE` y aprobados para métricas. */
    fun cargarViajesJefatura() {
        viewModelScope.launch {
            _jefaturaCargando.value = true
            _jefaturaError.value = null
            val pendientesRes = withContext(Dispatchers.IO) { viajeRepository.obtenerViajes("PENDIENTE") }
            val todosRes = withContext(Dispatchers.IO) { viajeRepository.obtenerViajes(null) }

            pendientesRes.onSuccess { _viajesPendientesJefatura.value = it }
            todosRes.onSuccess { lista ->
                _viajesAprobadosJefatura.value = lista.filter { it.estadoAprobacion == "APROBADO" }
            }
            _jefaturaError.value = pendientesRes.exceptionOrNull()?.message
                ?: todosRes.exceptionOrNull()?.message
            _jefaturaCargando.value = false
        }
    }

    /** Aprueba u observa un viaje en el servidor y actualiza las listas reales. */
    fun actualizarAprobacion(
        uuid: String,
        estado: String,
        observacion: String = "",
        onResult: (Result<ViajeApiDto>) -> Unit
    ) {
        viewModelScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                viajeRepository.actualizarAprobacion(uuid, estado, observacion)
            }
            resultado.onSuccess { actualizado ->
                _viajesPendientesJefatura.value =
                    _viajesPendientesJefatura.value.filterNot { it.uuid == actualizado.uuid }
                if (actualizado.estadoAprobacion == "APROBADO") {
                    _viajesAprobadosJefatura.value =
                        (_viajesAprobadosJefatura.value + actualizado).distinctBy { it.uuid }
                }
                withContext(Dispatchers.IO) {
                    runCatching {
                        viajeDao.actualizarEstadoAprobacionConObservacion(
                            actualizado.uuid,
                            actualizado.estadoAprobacion,
                            actualizado.observacionJefe
                        )
                    }
                }
            }
            onResult(resultado)
        }
    }

    // --- Gerencia ---

    /** Carga el resumen mensual y las desviaciones directamente del backend. */
    fun cargarReporteGerencia(anio: Int, mes: Int) {
        viewModelScope.launch {
            _gerenciaCargando.value = true
            _gerenciaError.value = null
            val reporteRes = withContext(Dispatchers.IO) {
                viajeRepository.obtenerReporteMensual(anio, mes)
            }
            val desviacionesRes = withContext(Dispatchers.IO) {
                viajeRepository.obtenerDesviaciones()
            }
            reporteRes.onSuccess { _reporteMensual.value = it }
            desviacionesRes.onSuccess { _desviaciones.value = it }
            _gerenciaError.value = reporteRes.exceptionOrNull()?.message
                ?: desviacionesRes.exceptionOrNull()?.message
            _gerenciaCargando.value = false
        }
    }

    /** Descarga el CSV real (con Bearer) y lo guarda en el dispositivo. */
    fun exportarCsv(anio: Int, mes: Int, onResult: (Result<String>) -> Unit) {
        if (_csvGenerando.value) return
        viewModelScope.launch {
            _csvGenerando.value = true
            val resultado = withContext(Dispatchers.IO) {
                viajeRepository.descargarReporteCsv(anio, mes).mapCatching { csv ->
                    val nombre = "TeqRuta_reporte_${anio}_${mes.toString().padStart(2, '0')}.csv"
                    CsvDownloader.guardarEnDescargas(getApplication(), nombre, csv).getOrThrow()
                }
            }
            onResult(resultado)
            _csvGenerando.value = false
        }
    }
}
