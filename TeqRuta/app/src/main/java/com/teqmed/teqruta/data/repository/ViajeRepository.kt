package com.teqmed.teqruta.data.repository

import com.teqmed.teqruta.data.SessionManager
import com.teqmed.teqruta.data.network.ApiConfig
import com.teqmed.teqruta.data.network.TeqRutaApi
import com.teqmed.teqruta.data.network.dto.DesviacionesDto
import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteMensualDto
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.data.network.dto.toDto
import com.teqmed.teqruta.model.Viaje
import com.teqmed.teqruta.model.ViajeDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** Resultado detallado de un intento de sincronización de la cola offline. */
data class SyncOutcome(
    val aceptados: Int,
    val pendientes: Int,
    val exitoso: Boolean,
    val mensaje: String?
)

/**
 * Único punto de acceso a los datos de viajes.
 *
 * Room sigue siendo la fuente de verdad en terreno. La API se usa para sincronizar
 * cuando hay red y sesión iniciada; los UUID aceptados por el backend se marcan como
 * sincronizados. Los rechazados quedan pendientes para el siguiente intento.
 */
class ViajeRepository(
    private val viajeDao: ViajeDao,
    private val api: TeqRutaApi
) {
    fun observarViajes(): Flow<List<Viaje>> = viajeDao.getAllViajes()

    suspend fun guardarViaje(viaje: Viaje) = withContext(Dispatchers.IO) {
        viajeDao.insertViaje(viaje)
    }

    suspend fun sincronizarPendientes(): Int = sincronizarConDetalle().aceptados

    /**
     * Envía la cola de viajes pendientes al backend y devuelve cuántos quedaron
     * pendientes y el motivo si hubo un problema. No usa correos ni patentes por
     * defecto: todo sale de la sesión y del catálogo real.
     */
    suspend fun sincronizarConDetalle(): SyncOutcome {
        val pendientes = withContext(Dispatchers.IO) { viajeDao.getViajesPendientes() }
        if (pendientes.isEmpty()) {
            return SyncOutcome(0, 0, true, "No hay viajes pendientes por sincronizar.")
        }

        // Sin JWT el backend respondería 401; no gastamos el lote.
        if (SessionManager.token.isNullOrBlank()) {
            return SyncOutcome(
                aceptados = 0,
                pendientes = pendientes.size,
                exitoso = false,
                mensaje = "Sesión no válida. Inicie sesión nuevamente para sincronizar."
            )
        }

        val tecnicoEmailSesion = SessionManager.currentUserEmail
        if (tecnicoEmailSesion.isBlank()) {
            return SyncOutcome(
                aceptados = 0,
                pendientes = pendientes.size,
                exitoso = false,
                mensaje = "La sesión no tiene un correo de técnico válido."
            )
        }

        val patenteSesion = ApiConfig.normalizarPatente(SessionManager.vehiculoAsignado)
        val viajesPreparados = pendientes.map { viaje ->
            val patente = ApiConfig.normalizarPatente(
                viaje.vehiculoPatente.ifBlank { patenteSesion }
            )
            Triple(viaje, patente, viaje.tecnicoEmail.ifBlank { tecnicoEmailSesion })
        }
        if (viajesPreparados.any { it.second.isBlank() }) {
            return SyncOutcome(
                aceptados = 0,
                pendientes = pendientes.size,
                exitoso = false,
                mensaje = "Hay viajes sin un vehículo válido asignado. Seleccione un vehículo de la flota."
            )
        }

        val resultado = api.subirViajes(
            viajesPreparados.map { (viaje, patente, email) ->
                viaje.toDto(tecnicoEmail = email, vehiculoPatente = patente)
            }
        )

        return resultado.fold(
            onSuccess = { uuidsAceptados ->
                if (uuidsAceptados.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        viajeDao.marcarComoSincronizados(uuidsAceptados)
                    }
                }
                val restantes = withContext(Dispatchers.IO) {
                    viajeDao.getViajesPendientes().size
                }
                if (restantes == 0) {
                    SyncOutcome(
                        aceptados = uuidsAceptados.size,
                        pendientes = 0,
                        exitoso = true,
                        mensaje = "Viaje sincronizado con el servidor."
                    )
                } else {
                    SyncOutcome(
                        aceptados = uuidsAceptados.size,
                        pendientes = restantes,
                        exitoso = false,
                        mensaje = "El servidor rechazó $restantes viaje(s); quedaron pendientes."
                    )
                }
            },
            onFailure = { error ->
                SyncOutcome(
                    aceptados = 0,
                    pendientes = pendientes.size,
                    exitoso = false,
                    mensaje = error.message ?: "No se pudo sincronizar con el servidor."
                )
            }
        )
    }

    suspend fun obtenerDestinos(): Result<List<DestinoDto>> = api.obtenerDestinos()

    suspend fun crearDestino(nuevo: NuevoDestinoDto): Result<DestinoDto> =
        api.crearDestino(nuevo)

    suspend fun obtenerTarifaCombustible(): Result<TarifaCombustibleDto> =
        api.obtenerTarifaCombustible()

    suspend fun actualizarTarifa(
        combustible: String,
        precioLitro: Double,
        fuente: String?
    ): Result<TarifaCombustibleDto> =
        api.actualizarTarifa(combustible, precioLitro, fuente)

    /** Flota disponible en el servidor (fuente de verdad de vehículos). */
    suspend fun obtenerVehiculos(): Result<List<VehiculoDto>> = api.obtenerVehiculos()

    /** Registra un vehículo en el servidor; requiere una sesión de administrador. */
    suspend fun crearVehiculo(nuevo: NuevoVehiculoDto): Result<VehiculoDto> =
        api.crearVehiculo(nuevo)

    suspend fun obtenerViajes(estado: String? = null): Result<List<ViajeApiDto>> =
        api.obtenerViajes(estado = estado)

    suspend fun actualizarAprobacion(
        uuid: String,
        estado: String,
        observacion: String = ""
    ): Result<ViajeApiDto> = api.actualizarAprobacion(uuid, estado, observacion)

    suspend fun obtenerReporteMensual(anio: Int, mes: Int): Result<ReporteMensualDto> =
        api.obtenerReporteMensual(anio, mes)

    suspend fun obtenerDesviaciones(): Result<DesviacionesDto> = api.obtenerDesviaciones()

    suspend fun descargarReporteCsv(anio: Int, mes: Int): Result<String> =
        api.descargarReporteCsv(anio, mes)
}
