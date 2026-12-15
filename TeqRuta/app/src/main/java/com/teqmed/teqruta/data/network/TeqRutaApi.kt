package com.teqmed.teqruta.data.network

import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.DesviacionesDto
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteMensualDto
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.data.network.dto.ViajeDto

/**
 * Contrato de comunicación con la API TeqRuta.
 *
 * La interfaz de dominio no tiene anotaciones HTTP: [RetrofitTeqRutaApi] es la
 * implementación real y [StubTeqRutaApi] se conserva como doble de pruebas.
 */
interface TeqRutaApi {
    suspend fun obtenerDestinos(): Result<List<DestinoDto>>

    /** Crea un destino/clínica; requiere rol admin. */
    suspend fun crearDestino(nuevo: NuevoDestinoDto): Result<DestinoDto>

    suspend fun obtenerTarifaCombustible(): Result<TarifaCombustibleDto>

    /** Sobrescribe la tarifa vigente del combustible indicado; requiere rol admin. */
    suspend fun actualizarTarifa(
        combustible: String,
        precioLitro: Double,
        fuente: String? = null
    ): Result<TarifaCombustibleDto>

    /** Debe ser idempotente por uuid en el servidor. */
    suspend fun subirViajes(viajes: List<ViajeDto>): Result<List<String>>

    /** Viajes registrados en el servidor; permite filtrar por estado de aprobación. */
    suspend fun obtenerViajes(
        estado: String? = null,
        page: Int = 1,
        perPage: Int = 100
    ): Result<List<ViajeApiDto>>

    /** Aprueba u observa un viaje; requiere rol jefe o admin. */
    suspend fun actualizarAprobacion(
        uuid: String,
        estado: String,
        observacion: String = ""
    ): Result<ViajeApiDto>

    /** Flota registrada en el servidor (solo admin la modifica). */
    suspend fun obtenerVehiculos(): Result<List<VehiculoDto>>

    /** Crea un vehículo en el servidor; requiere rol admin. */
    suspend fun crearVehiculo(nuevo: NuevoVehiculoDto): Result<VehiculoDto>

    /** Resumen mensual de viajes aprobados (gerencia/admin/jefe). */
    suspend fun obtenerReporteMensual(anio: Int, mes: Int): Result<ReporteMensualDto>

    /** Viajes aprobados con desviación sobre el umbral configurado. */
    suspend fun obtenerDesviaciones(): Result<DesviacionesDto>

    /** CSV real del reporte mensual (incluye BOM para Excel). */
    suspend fun descargarReporteCsv(anio: Int, mes: Int): Result<String>
}
