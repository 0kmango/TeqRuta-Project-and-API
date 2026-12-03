package com.teqmed.teqruta.data.network.dto

import com.teqmed.teqruta.model.Viaje

/**
 * DTOs del contrato HTTP. La API TeqRuta exige tecnicoEmail y vehiculoPatente
 * en cada viaje del lote de sincronización.
 */

data class DestinoDto(
    val id: String,
    val nombre: String,
    val distanciaOficialKm: Double
)

data class TarifaCombustibleDto(
    val precioPorLitro: Double,
    val fecha: String,
    val fuente: String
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
