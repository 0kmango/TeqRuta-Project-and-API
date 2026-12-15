package com.teqmed.teqruta.data.network

import com.teqmed.teqruta.data.network.dto.DesviacionesDto
import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteMensualDto
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.data.network.dto.ViajeDto

/**
 * Implementación vacía de [TeqRutaApi] para pruebas sin red.
 *
 * No contiene catálogos ni credenciales: todo dato real proviene del backend.
 */
class StubTeqRutaApi : TeqRutaApi {

    private fun sinRed(): Nothing = throw IllegalStateException("API no conectada en este doble de pruebas")

    override suspend fun obtenerDestinos(): Result<List<DestinoDto>> =
        Result.success(emptyList())

    override suspend fun crearDestino(nuevo: NuevoDestinoDto): Result<DestinoDto> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))

    override suspend fun obtenerTarifaCombustible(): Result<TarifaCombustibleDto> =
        Result.failure(IllegalStateException("No hay tarifa vigente sin conexión"))

    override suspend fun actualizarTarifa(
        combustible: String,
        precioLitro: Double,
        fuente: String?
    ): Result<TarifaCombustibleDto> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))

    override suspend fun subirViajes(viajes: List<ViajeDto>): Result<List<String>> =
        Result.success(emptyList())

    override suspend fun obtenerViajes(
        estado: String?,
        page: Int,
        perPage: Int
    ): Result<List<ViajeApiDto>> =
        Result.failure(IllegalStateException("No se pueden listar viajes sin conexión"))

    override suspend fun actualizarAprobacion(
        uuid: String,
        estado: String,
        observacion: String
    ): Result<ViajeApiDto> =
        Result.failure(IllegalStateException("No se puede aprobar sin conexión"))

    override suspend fun obtenerVehiculos(): Result<List<VehiculoDto>> =
        Result.success(emptyList())

    override suspend fun crearVehiculo(nuevo: NuevoVehiculoDto): Result<VehiculoDto> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))

    override suspend fun obtenerReporteMensual(
        anio: Int,
        mes: Int
    ): Result<ReporteMensualDto> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))

    override suspend fun obtenerDesviaciones(): Result<DesviacionesDto> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))

    override suspend fun descargarReporteCsv(anio: Int, mes: Int): Result<String> =
        Result.failure(IllegalStateException("API no conectada en este doble de pruebas"))
}
