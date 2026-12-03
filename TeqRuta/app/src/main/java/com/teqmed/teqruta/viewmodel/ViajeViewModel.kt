package com.teqmed.teqruta.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.teqmed.teqruta.TeqRutaApp
import com.teqmed.teqruta.data.AppDatabase
import com.teqmed.teqruta.data.SessionManager
import com.teqmed.teqruta.data.network.ApiConfig
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.repository.ViajeRepository
import com.teqmed.teqruta.model.Viaje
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

data class PeajeInfo(
    val id: String = UUID.randomUUID().toString(),
    val monto: Double,
    val bitmap: Bitmap? = null
)

class ViajeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val viajeDao = db.viajeDao()
    private val viajeRepository: ViajeRepository by lazy {
        (getApplication() as TeqRutaApp).container.viajeRepository
    }

    // Status of trip
    private val _tripState = MutableStateFlow(TripState.SETUP)
    val tripState: StateFlow<TripState> = _tripState

    private val _rutaSeleccionada = MutableStateFlow("Santiago - Rancagua (Clínica RedSalud)")
    val rutaSeleccionada: StateFlow<String> = _rutaSeleccionada

    // Vehicle
    private val _vehiculoPatente = MutableStateFlow("HK-8932 (Toyota Hilux)")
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

    // Room Database Flow of viajes
    val viajesDb: StateFlow<List<Viaje>> = viajeDao.getAllViajes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // La base Room arranca vacía: no se cargan viajes de ejemplo. Los viajes se
    // crean al registrar traslados en la app; el catálogo (flota, destinos y
    // tarifas) se administra en el backend y se carga manualmente.

    // --- Flota (administración, respaldada por el backend) ---

    private val _vehiculos = MutableStateFlow<List<VehiculoDto>>(emptyList())
    val vehiculos: StateFlow<List<VehiculoDto>> = _vehiculos

    private val _vehiculosCargando = MutableStateFlow(false)
    val vehiculosCargando: StateFlow<Boolean> = _vehiculosCargando

    private val _vehiculosError = MutableStateFlow<String?>(null)
    val vehiculosError: StateFlow<String?> = _vehiculosError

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
        val valResult = ValidationUtils.validateOdometroInicio(_odometroInicio.value)
        if (!valResult.isValid || _fotoInicioBitmap.value == null) {
            _odometroInicioError.value = valResult.errorMessage ?: "Debe tomar foto del odómetro inicial"
            return
        }

        val coords = LocationHelper.getCurrentLocation(context)
        _locationInicio.value = coords

        horaInicioViaje = System.currentTimeMillis()
        _tripState.value = TripState.IN_PROGRESS
    }

    fun terminarViaje(context: Context) {
        val startVal = _odometroInicio.value.toIntOrNull()
        val valResult = ValidationUtils.validateOdometroFin(_odometroFin.value, startVal)
        if (!valResult.isValid || _fotoFinBitmap.value == null) {
            _odometroFinError.value = valResult.errorMessage ?: "Debe tomar foto del odómetro final"
            return
        }

        val coords = LocationHelper.getCurrentLocation(context)
        _locationFin.value = coords

        _tripState.value = TripState.FINISHED
        guardarViajeEnRoom()
    }

    fun reset() {
        _tripState.value = TripState.SETUP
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

    private fun guardarViajeEnRoom() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val inicio = _odometroInicio.value.toIntOrNull() ?: 0
            val fin = _odometroFin.value.toIntOrNull() ?: 0
            val totalPeajes = _peajes.value.sumOf { it.monto }
            val eventosStr = _eventos.value.joinToString(";")

            val viaje = Viaje(
                rutaSeleccionada = _rutaSeleccionada.value,
                odometroInicio = inicio,
                fotoOdometroInicio = "cap_start_${System.currentTimeMillis()}",
                odometroFin = fin,
                fotoOdometroFin = "cap_end_${System.currentTimeMillis()}",
                totalMontoPeajes = totalPeajes,
                fotosPeajes = "${_peajes.value.size} comprobante(s)",
                horaInicio = if (horaInicioViaje > 0) horaInicioViaje else System.currentTimeMillis(),
                horaFin = System.currentTimeMillis(),
                eventosExtra = eventosStr,
                latitudInicio = _locationInicio.value?.latitude,
                longitudInicio = _locationInicio.value?.longitude,
                latitudFin = _locationFin.value?.latitude,
                longitudFin = _locationFin.value?.longitude,
                tecnicoEmail = SessionManager.currentUserEmail.ifBlank { "tecnico@teqmed.cl" },
                vehiculoPatente = ApiConfig.normalizarPatente(_vehiculoPatente.value),
                sincronizado = false,
                estadoAprobacion = "PENDIENTE"
            )

            viajeDao.insertViaje(viaje)
        }
    }

    fun cambiarEstadoAprobacion(uuid: String, nuevoEstado: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            viajeDao.actualizarEstadoAprobacion(uuid, nuevoEstado)
        }
    }

    /** Envía los viajes pendientes al backend; solo marca como sincronizados los UUID aceptados. */
    fun sincronizarPendientes() {
        viewModelScope.launch(Dispatchers.IO) {
            viajeRepository.sincronizarPendientes()
        }
    }

    /** Carga la flota desde el backend (fuente de verdad de vehículos). */
    fun cargarVehiculos() {
        viewModelScope.launch {
            _vehiculosCargando.value = true
            _vehiculosError.value = null
            val resultado = withContext(Dispatchers.IO) { viajeRepository.obtenerVehiculos() }
            resultado
                .onSuccess { _vehiculos.value = it.sortedBy { vehiculo -> vehiculo.patente } }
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
            }
            onResult(resultado)
        }
    }
}