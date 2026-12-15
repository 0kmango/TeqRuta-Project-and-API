package com.teqmed.teqruta.data.network

import com.teqmed.teqruta.data.network.dto.ApiEnvelope
import com.teqmed.teqruta.data.network.dto.AprobacionRequestWire
import com.teqmed.teqruta.data.network.dto.DesviacionesDto
import com.teqmed.teqruta.data.network.dto.DesviacionesWire
import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.DestinoRequestWire
import com.teqmed.teqruta.data.network.dto.DestinoWire
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteGrupoDto
import com.teqmed.teqruta.data.network.dto.ReporteGrupoWire
import com.teqmed.teqruta.data.network.dto.ReporteMensualDto
import com.teqmed.teqruta.data.network.dto.ReporteMensualWire
import com.teqmed.teqruta.data.network.dto.ReporteResumenDto
import com.teqmed.teqruta.data.network.dto.SyncRequestWire
import com.teqmed.teqruta.data.network.dto.SyncResponseWire
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.TarifaUpdateWire
import com.teqmed.teqruta.data.network.dto.TarifaWire
import com.teqmed.teqruta.data.network.dto.VehiculoDto
import com.teqmed.teqruta.data.network.dto.VehiculoRequestWire
import com.teqmed.teqruta.data.network.dto.VehiculoWire
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.data.network.dto.ViajeDto
import com.teqmed.teqruta.data.network.dto.ViajeWire
import com.teqmed.teqruta.data.network.dto.toDestinoDto
import com.teqmed.teqruta.data.network.dto.toTarifaDto
import com.teqmed.teqruta.data.network.dto.toVehiculoDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/** Servicio HTTP interno. El resto de la app sigue dependiendo solo de TeqRutaApi. */
internal interface TeqRutaService {
    @GET("api/mantenedores/destinos")
    suspend fun obtenerDestinos(): Response<ApiEnvelope<List<DestinoWire>>>

    @POST("api/mantenedores/destinos")
    suspend fun crearDestino(@Body body: DestinoRequestWire): Response<ApiEnvelope<DestinoWire>>

    @GET("api/mantenedores/tarifas/vigente")
    suspend fun obtenerTarifa(): Response<ApiEnvelope<TarifaWire>>

    @PUT("api/mantenedores/tarifas/{combustible}")
    suspend fun actualizarTarifa(
        @Path("combustible") combustible: String,
        @Body body: TarifaUpdateWire
    ): Response<ApiEnvelope<TarifaWire>>

    @POST("api/viajes/sync")
    suspend fun sincronizar(@Body body: SyncRequestWire): Response<ApiEnvelope<SyncResponseWire>>

    @GET("api/viajes")
    suspend fun obtenerViajes(
        @Query("estado") estado: String?,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int
    ): Response<ApiEnvelope<List<ViajeWire>>>

    @PATCH("api/viajes/{uuid}/aprobacion")
    suspend fun actualizarAprobacion(
        @Path("uuid") uuid: String,
        @Body body: AprobacionRequestWire
    ): Response<ApiEnvelope<ViajeWire>>

    @GET("api/mantenedores/vehiculos")
    suspend fun obtenerVehiculos(): Response<ApiEnvelope<List<VehiculoWire>>>

    @POST("api/mantenedores/vehiculos")
    suspend fun crearVehiculo(@Body body: VehiculoRequestWire): Response<ApiEnvelope<VehiculoWire>>

    @GET("api/reportes/mensual")
    suspend fun obtenerReporteMensual(
        @Query("anio") anio: Int,
        @Query("mes") mes: Int
    ): Response<ApiEnvelope<ReporteMensualWire>>

    @GET("api/reportes/desviaciones")
    suspend fun obtenerDesviaciones(): Response<ApiEnvelope<DesviacionesWire>>

    @Streaming
    @GET("api/reportes/mensual.csv")
    suspend fun descargarReporteCsv(
        @Query("anio") anio: Int,
        @Query("mes") mes: Int
    ): Response<ResponseBody>
}

private fun ViajeWire.toViajeDto(): ViajeApiDto = ViajeApiDto(
    uuid = uuid.orEmpty(),
    rutaSeleccionada = rutaSeleccionada.orEmpty(),
    odometroInicio = odometroInicio ?: 0,
    fotoOdometroInicio = fotoOdometroInicio,
    odometroFin = odometroFin ?: 0,
    fotoOdometroFin = fotoOdometroFin,
    totalMontoPeajes = totalMontoPeajes ?: 0.0,
    fotosPeajes = fotosPeajes.orEmpty(),
    horaInicio = horaInicio ?: 0L,
    horaFin = horaFin ?: 0L,
    eventosExtra = eventosExtra.orEmpty(),
    latitudInicio = latitudInicio,
    longitudInicio = longitudInicio,
    latitudFin = latitudFin,
    longitudFin = longitudFin,
    tecnicoEmail = tecnicoEmail.orEmpty(),
    vehiculoPatente = vehiculoPatente.orEmpty(),
    sincronizado = sincronizado ?: true,
    estadoAprobacion = estadoAprobacion?.takeIf { it.isNotBlank() } ?: "PENDIENTE",
    observacionJefe = observacionJefe.orEmpty(),
    costoCombustibleEstimado = costoCombustibleEstimado ?: 0.0,
    costoTotalCalculado = costoTotalCalculado ?: 0.0,
    distanciaDeclaradaKm = distanciaDeclaradaKm ?: 0.0,
    distanciaOficialKm = distanciaOficialKm,
    desviacionPorcentaje = desviacionPorcentaje,
    alertaDesviacion = alertaDesviacion ?: false,
    rendimientoUsadoKmL = rendimientoUsadoKmL ?: 0.0,
    tarifaUsadaClpL = tarifaUsadaClpL ?: 0.0,
    fuenteTarifa = fuenteTarifa.orEmpty()
)

private fun ReporteGrupoWire.toDto(): ReporteGrupoDto = ReporteGrupoDto(
    grupo = grupo?.takeIf { it.isNotBlank() } ?: "No informado",
    viajes = viajes ?: 0,
    costoTotal = costoTotal ?: 0.0,
    distanciaKm = distanciaKm ?: 0.0
)

private fun ReporteMensualWire.toDto(): ReporteMensualDto {
    val r = resumen
    return ReporteMensualDto(
        resumen = ReporteResumenDto(
            viajesAprobados = r?.viajesAprobados ?: 0,
            costoTotal = r?.costoTotal ?: 0.0,
            promedioPorVisita = r?.promedioPorVisita ?: 0.0,
            distanciaTotalKm = r?.distanciaTotalKm ?: 0.0,
            costoCombustible = r?.costoCombustible ?: 0.0,
            totalPeajes = r?.totalPeajes ?: 0.0,
            moneda = r?.moneda?.takeIf { it.isNotBlank() } ?: "CLP"
        ),
        porCliente = porCliente.orEmpty().map { it.toDto() },
        porTecnico = porTecnico.orEmpty().map { it.toDto() },
        porVehiculo = porVehiculo.orEmpty().map { it.toDto() }
    )
}

/** Implementación real del contrato contra la API TeqRuta. */
class RetrofitTeqRutaApi internal constructor(
    private val service: TeqRutaService
) : TeqRutaApi {

    override suspend fun obtenerDestinos(): Result<List<DestinoDto>> = try {
        val response = service.obtenerDestinos()
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            Result.success((response.body()?.data ?: emptyList()).map { it.toDestinoDto() })
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun crearDestino(nuevo: NuevoDestinoDto): Result<DestinoDto> = try {
        val response = service.crearDestino(
            DestinoRequestWire(
                nombre = nuevo.nombre,
                distanciaOficialKm = nuevo.distanciaOficialKm,
                region = nuevo.region,
                comuna = nuevo.comuna
            )
        )
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val creado = response.body()?.data
            if (creado == null) {
                Result.failure(IllegalStateException("El servidor no devolvió el destino creado"))
            } else {
                Result.success(creado.toDestinoDto())
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun obtenerTarifaCombustible(): Result<TarifaCombustibleDto> = try {
        val response = service.obtenerTarifa()
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val tarifa = response.body()?.data
            if (tarifa == null) {
                Result.failure(IllegalStateException("El servidor no devolvió la tarifa vigente"))
            } else {
                Result.success(tarifa.toTarifaDto())
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun actualizarTarifa(
        combustible: String,
        precioLitro: Double,
        fuente: String?
    ): Result<TarifaCombustibleDto> = try {
        val response = service.actualizarTarifa(
            combustible,
            TarifaUpdateWire(
                precioLitro = precioLitro,
                fuente = fuente?.trim()?.takeIf { it.isNotBlank() }
            )
        )
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val tarifa = response.body()?.data
            if (tarifa == null) {
                Result.failure(IllegalStateException("El servidor no devolvió la tarifa actualizada"))
            } else {
                Result.success(tarifa.toTarifaDto().copy(combustible = tarifa.combustible.orEmpty().ifBlank { combustible }))
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun subirViajes(viajes: List<ViajeDto>): Result<List<String>> {
        if (viajes.isEmpty()) return Result.success(emptyList())

        return try {
            val response = service.sincronizar(SyncRequestWire(viajes))
            if (!response.isSuccessful) {
                Result.failure(IllegalStateException(ApiErrorParser.message(response)))
            } else {
                val data = response.body()?.data
                val aceptados = data?.viajes?.mapNotNull { it.uuid }.orEmpty()
                if (aceptados.isEmpty() && !data?.rechazados.isNullOrEmpty()) {
                    val detalle = data?.rechazados?.firstOrNull()?.errores?.joinToString(", ")
                    Result.failure(
                        IllegalStateException(detalle ?: "El servidor rechazó todos los viajes")
                    )
                } else {
                    // Incluye insertados y duplicados (idempotencia); nunca incluye rechazados.
                    Result.success(aceptados)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun obtenerViajes(
        estado: String?,
        page: Int,
        perPage: Int
    ): Result<List<ViajeApiDto>> = try {
        val response = service.obtenerViajes(
            estado = estado?.trim()?.takeIf { it.isNotBlank() },
            page = page,
            perPage = perPage
        )
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            Result.success((response.body()?.data ?: emptyList()).map { it.toViajeDto() })
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun actualizarAprobacion(
        uuid: String,
        estado: String,
        observacion: String
    ): Result<ViajeApiDto> = try {
        val response = service.actualizarAprobacion(
            uuid,
            AprobacionRequestWire(
                estado = estado,
                observacionJefe = observacion.trim().takeIf { it.isNotBlank() }
            )
        )
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val actualizado = response.body()?.data
            if (actualizado == null) {
                Result.failure(IllegalStateException("El servidor no devolvió el viaje actualizado"))
            } else {
                Result.success(actualizado.toViajeDto())
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun obtenerVehiculos(): Result<List<VehiculoDto>> = try {
        val response = service.obtenerVehiculos()
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            Result.success((response.body()?.data ?: emptyList()).map { it.toVehiculoDto() })
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun crearVehiculo(nuevo: NuevoVehiculoDto): Result<VehiculoDto> = try {
        val response = service.crearVehiculo(
            VehiculoRequestWire(
                patente = nuevo.patente,
                modelo = nuevo.modelo,
                rendimiento = nuevo.rendimiento,
                kilometrajeActual = nuevo.kilometrajeActual,
                tecnicoEmail = nuevo.tecnicoEmail
            )
        )
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val creado = response.body()?.data
            if (creado == null) {
                Result.failure(IllegalStateException("El servidor no devolvió el vehículo creado"))
            } else {
                Result.success(creado.toVehiculoDto())
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun obtenerReporteMensual(anio: Int, mes: Int): Result<ReporteMensualDto> =
        try {
            val response = service.obtenerReporteMensual(anio, mes)
            if (!response.isSuccessful) {
                Result.failure(IllegalStateException(ApiErrorParser.message(response)))
            } else {
                val data = response.body()?.data
                if (data == null) {
                    Result.failure(IllegalStateException("El servidor no devolvió el reporte mensual"))
                } else {
                    Result.success(data.toDto())
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun obtenerDesviaciones(): Result<DesviacionesDto> = try {
        val response = service.obtenerDesviaciones()
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val data = response.body()?.data
            if (data == null) {
                Result.failure(IllegalStateException("El servidor no devolvió las desviaciones"))
            } else {
                Result.success(
                    DesviacionesDto(
                        umbralPct = data.umbralPct ?: 0.0,
                        total = data.total ?: 0,
                        viajes = data.viajes.orEmpty().map { it.toViajeDto() }
                    )
                )
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun descargarReporteCsv(anio: Int, mes: Int): Result<String> = try {
        val response = service.descargarReporteCsv(anio, mes)
        if (!response.isSuccessful) {
            Result.failure(IllegalStateException(ApiErrorParser.message(response)))
        } else {
            val body = response.body()
            if (body == null) {
                Result.failure(IllegalStateException("El servidor no devolvió el archivo CSV"))
            } else {
                // Se decodifica UTF-8 conservando el BOM que envía la API.
                val texto = body.use { String(it.bytes(), Charsets.UTF_8) }
                Result.success(texto)
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
