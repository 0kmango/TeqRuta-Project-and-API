package com.teqmed.teqruta.data.network.dto

import com.teqmed.teqruta.model.Viaje

/**
 * DTOs del contrato HTTP. La API TeqRuta exige tecnicoEmail y vehiculoPatente
 * en cada viaje del lote de sincronización.
 */

data class DestinoDto(
    val id: String,
    val nombre: String,
    val distanciaOficialKm: Double,
    val region: String? = null,
    val comuna: String? = null,
    val activo: Boolean = true
)

/** Cuerpo para `POST /api/mantenedores/destinos` (solo administrador). */
data class NuevoDestinoDto(
    val nombre: String,
    val distanciaOficialKm: Double,
    val region: String? = null,
    val comuna: String? = null
)

data class TarifaCombustibleDto(
    val precioPorLitro: Double,
    val fecha: String,
    val fuente: String,
    val origen: String = fuente,
    val combustible: String = ""
)

/** Vehículo de la flota, tal como lo expone `GET /api/mantenedores/vehiculos`. */
data class VehiculoDto(
    val id: Long,
    val patente: String,
    val modelo: String,
    val rendimiento: Double,
    val kilometrajeActual: Int,
    val tecnicoEmail: String?,
    val activo: Boolean
)

/** Cuerpo para `POST /api/mantenedores/vehiculos`. */
data class NuevoVehiculoDto(
    val patente: String,
    val modelo: String,
    val rendimiento: Double,
    val kilometrajeActual: Int,
    val tecnicoEmail: String? = null
)

/** Mapea el wire de la API al DTO de dominio. */
fun VehiculoWire.toVehiculoDto(): VehiculoDto = VehiculoDto(
    id = id ?: 0L,
    patente = patente,
    modelo = modelo,
    rendimiento = rendimiento ?: rendimientoKmL ?: 0.0,
    kilometrajeActual = kilometrajeActual ?: 0,
    tecnicoEmail = tecnicoEmail?.takeIf { it.isNotBlank() },
    activo = activo ?: true
)

/** Mapea el wire de destinos al DTO de dominio. */
fun DestinoWire.toDestinoDto(): DestinoDto = DestinoDto(
    id = id.toString(),
    nombre = nombre,
    distanciaOficialKm = distanciaOficialKm,
    region = region?.takeIf { it.isNotBlank() },
    comuna = comuna?.takeIf { it.isNotBlank() },
    activo = activo ?: true
)

/** Mapea la tarifa del backend (GET vigente o PUT de actualización). */
fun TarifaWire.toTarifaDto(): TarifaCombustibleDto = TarifaCombustibleDto(
    precioPorLitro = precioLitro,
    fecha = vigenteDesde.orEmpty(),
    fuente = fuente?.takeIf { it.isNotBlank() }
        ?: origen?.takeIf { it.isNotBlank() }
        ?: "API_EXTERNA",
    origen = origen?.takeIf { it.isNotBlank() } ?: fuente.orEmpty(),
    combustible = combustible.orEmpty()
)

data class ViajeDto(
    val uuid: String,
    val rutaSeleccionada: String,
    val odometroInicio: Int,
    val odometroFin: Int,
    val totalMontoPeajes: Double,
    val horaInicio: Long,
    val horaFin: Long,
    val eventosExtra: String,
    val sincronizado: Boolean,
    val tecnicoEmail: String,
    val vehiculoPatente: String,
    val fotoOdometroInicio: String? = null,
    val fotoOdometroFin: String? = null,
    val fotosPeajes: String = ""
)

/** Las fotos se envían como texto (URI/local path) según el contrato actual del backend. */
fun Viaje.toDto(tecnicoEmail: String, vehiculoPatente: String): ViajeDto = ViajeDto(
    uuid = uuid,
    rutaSeleccionada = rutaSeleccionada,
    odometroInicio = odometroInicio,
    odometroFin = odometroFin,
    totalMontoPeajes = totalMontoPeajes,
    horaInicio = horaInicio,
    horaFin = horaFin,
    eventosExtra = eventosExtra,
    sincronizado = sincronizado,
    tecnicoEmail = tecnicoEmail,
    vehiculoPatente = vehiculoPatente,
    fotoOdometroInicio = fotoOdometroInicio,
    fotoOdometroFin = fotoOdometroFin,
    fotosPeajes = fotosPeajes
)

/** Viaje completo devuelto por `GET /api/viajes` (incluye métricas del servidor). */
data class ViajeApiDto(
    val uuid: String,
    val rutaSeleccionada: String,
    val odometroInicio: Int,
    val fotoOdometroInicio: String?,
    val odometroFin: Int,
    val fotoOdometroFin: String?,
    val totalMontoPeajes: Double,
    val fotosPeajes: String,
    val horaInicio: Long,
    val horaFin: Long,
    val eventosExtra: String,
    val latitudInicio: Double?,
    val longitudInicio: Double?,
    val latitudFin: Double?,
    val longitudFin: Double?,
    val tecnicoEmail: String,
    val vehiculoPatente: String,
    val sincronizado: Boolean,
    val estadoAprobacion: String,
    val observacionJefe: String,
    val costoCombustibleEstimado: Double,
    val costoTotalCalculado: Double,
    val distanciaDeclaradaKm: Double,
    val distanciaOficialKm: Double?,
    val desviacionPorcentaje: Double?,
    val alertaDesviacion: Boolean,
    val rendimientoUsadoKmL: Double,
    val tarifaUsadaClpL: Double,
    val fuenteTarifa: String
)

/** Convierte el viaje remoto al modelo local (caché Room del técnico). */
fun ViajeApiDto.toViaje(): Viaje = Viaje(
    uuid = uuid,
    rutaSeleccionada = rutaSeleccionada,
    odometroInicio = odometroInicio,
    fotoOdometroInicio = fotoOdometroInicio,
    odometroFin = odometroFin,
    fotoOdometroFin = fotoOdometroFin,
    totalMontoPeajes = totalMontoPeajes,
    fotosPeajes = fotosPeajes,
    horaInicio = horaInicio,
    horaFin = horaFin,
    eventosExtra = eventosExtra,
    latitudInicio = latitudInicio,
    longitudInicio = longitudInicio,
    latitudFin = latitudFin,
    longitudFin = longitudFin,
    tecnicoEmail = tecnicoEmail,
    vehiculoPatente = vehiculoPatente,
    sincronizado = sincronizado,
    estadoAprobacion = estadoAprobacion,
    observacionJefe = observacionJefe,
    costoCombustibleEstimado = costoCombustibleEstimado
)

/** Resumen de `GET /api/reportes/mensual`. */
data class ReporteMensualDto(
    val resumen: ReporteResumenDto,
    val porCliente: List<ReporteGrupoDto>,
    val porTecnico: List<ReporteGrupoDto>,
    val porVehiculo: List<ReporteGrupoDto>
)

data class ReporteResumenDto(
    val viajesAprobados: Int,
    val costoTotal: Double,
    val promedioPorVisita: Double,
    val distanciaTotalKm: Double,
    val costoCombustible: Double,
    val totalPeajes: Double,
    val moneda: String
)

data class ReporteGrupoDto(
    val grupo: String,
    val viajes: Int,
    val costoTotal: Double,
    val distanciaKm: Double
)

/** Respuesta de `GET /api/reportes/desviaciones`. */
data class DesviacionesDto(
    val umbralPct: Double,
    val total: Int,
    val viajes: List<ViajeApiDto>
)
