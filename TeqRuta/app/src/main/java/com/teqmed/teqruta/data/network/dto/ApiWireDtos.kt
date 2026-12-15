package com.teqmed.teqruta.data.network.dto

import com.google.gson.annotations.SerializedName

/** Envoltura idéntica a la de la API TeqRuta: {"data": ..., "message": ..., "meta": ...}. */
data class ApiEnvelope<T>(
    val data: T?,
    val message: String? = null,
    val meta: Any? = null
)

data class ErrorEnvelope(val error: ErrorBodyWire?)
data class ErrorBodyWire(val code: String?, val message: String?)

// ---------------- Auth ----------------

data class LoginRequestWire(val email: String, val password: String)

data class LoginDataWire(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("expires_in") val expiresIn: Int,
    val user: UserWire
)

data class UserWire(
    val email: String,
    val nombre: String? = null,
    val rol: String,
    val cargo: String? = null,
    @SerializedName("vehiculoAsignado") val vehiculoAsignado: String? = null,
    val activo: Boolean? = null
)

// ---------------- Mantenedores ----------------

data class DestinoWire(
    val id: Long,
    val nombre: String,
    val distanciaOficialKm: Double,
    val region: String? = null,
    val comuna: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val activo: Boolean? = null
)

data class DestinoRequestWire(
    val nombre: String,
    val distanciaOficialKm: Double,
    val region: String? = null,
    val comuna: String? = null,
    val activo: Boolean = true
)

data class TarifaWire(
    val id: Long? = null,
    val combustible: String? = null,
    val precioLitro: Double,
    val moneda: String? = null,
    val origen: String? = null,
    val fuente: String? = null,
    val vigenteDesde: String? = null,
    val activa: Boolean? = null,
    val detalle: String? = null
)

data class TarifaUpdateWire(
    val precioLitro: Double,
    val fuente: String? = null
)

data class VehiculoWire(
    val id: Long? = null,
    val patente: String,
    val modelo: String,
    val rendimiento: Double? = null,
    val rendimientoKmL: Double? = null,
    val kilometrajeActual: Int? = null,
    val tecnicoEmail: String? = null,
    val activo: Boolean? = null
)

data class VehiculoRequestWire(
    val patente: String,
    val modelo: String,
    val rendimiento: Double,
    val kilometrajeActual: Int,
    val tecnicoEmail: String? = null,
    val activo: Boolean = true
)

// ---------------- Viajes ----------------

data class SyncRequestWire(val viajes: List<ViajeDto>)

data class SyncResponseWire(
    val resumen: SyncResumenWire? = null,
    val rechazados: List<SyncRechazoWire>? = null,
    val viajes: List<SyncViajeWire>? = null
)

data class SyncResumenWire(
    val recibidos: Int? = null,
    val insertados: Int? = null,
    val duplicados: Int? = null,
    val rechazados: Int? = null
)

data class SyncRechazoWire(val indice: Int? = null, val errores: List<String>? = null)

data class SyncViajeWire(val uuid: String? = null, val estado: String? = null)

/** Respuesta de `GET /api/viajes` (trip_to_json con métricas calculadas). */
data class ViajeWire(
    val uuid: String? = null,
    val rutaSeleccionada: String? = null,
    val odometroInicio: Int? = null,
    val fotoOdometroInicio: String? = null,
    val odometroFin: Int? = null,
    val fotoOdometroFin: String? = null,
    val totalMontoPeajes: Double? = null,
    val fotosPeajes: String? = null,
    val horaInicio: Long? = null,
    val horaFin: Long? = null,
    val eventosExtra: String? = null,
    val latitudInicio: Double? = null,
    val longitudInicio: Double? = null,
    val latitudFin: Double? = null,
    val longitudFin: Double? = null,
    val tecnicoEmail: String? = null,
    val vehiculoPatente: String? = null,
    val sincronizado: Boolean? = null,
    val estadoAprobacion: String? = null,
    val observacionJefe: String? = null,
    val costoCombustibleEstimado: Double? = null,
    val costoTotalCalculado: Double? = null,
    val distanciaDeclaradaKm: Double? = null,
    val distanciaOficialKm: Double? = null,
    val desviacionPorcentaje: Double? = null,
    val alertaDesviacion: Boolean? = null,
    val rendimientoUsadoKmL: Double? = null,
    val tarifaUsadaClpL: Double? = null,
    val fuenteTarifa: String? = null
)

data class AprobacionRequestWire(
    val estado: String,
    val observacionJefe: String? = null
)

// ---------------- Reportes ----------------

data class ReporteResumenWire(
    val viajesAprobados: Int? = null,
    val costoTotal: Double? = null,
    val promedioPorVisita: Double? = null,
    val distanciaTotalKm: Double? = null,
    val costoCombustible: Double? = null,
    val totalPeajes: Double? = null,
    val moneda: String? = null
)

data class ReporteGrupoWire(
    val grupo: String? = null,
    val viajes: Int? = null,
    val costoTotal: Double? = null,
    val distanciaKm: Double? = null
)

data class ReporteMensualWire(
    val resumen: ReporteResumenWire? = null,
    val porCliente: List<ReporteGrupoWire>? = null,
    val porTecnico: List<ReporteGrupoWire>? = null,
    val porVehiculo: List<ReporteGrupoWire>? = null
)

data class DesviacionesWire(
    val umbralPct: Double? = null,
    val total: Int? = null,
    val viajes: List<ViajeWire>? = null
)
