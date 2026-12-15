package com.teqmed.teqruta

import com.teqmed.teqruta.data.SessionManager
import com.teqmed.teqruta.data.network.AuthService
import com.teqmed.teqruta.data.network.RetrofitTeqRutaApi
import com.teqmed.teqruta.data.network.TeqRutaService
import com.teqmed.teqruta.data.network.dto.ApiEnvelope
import com.teqmed.teqruta.data.network.dto.AprobacionRequestWire
import com.teqmed.teqruta.data.network.dto.DestinoRequestWire
import com.teqmed.teqruta.data.network.dto.DestinoWire
import com.teqmed.teqruta.data.network.dto.LoginDataWire
import com.teqmed.teqruta.data.network.dto.LoginRequestWire
import com.teqmed.teqruta.data.network.dto.NuevoDestinoDto
import com.teqmed.teqruta.data.network.dto.NuevoVehiculoDto
import com.teqmed.teqruta.data.network.dto.ReporteGrupoWire
import com.teqmed.teqruta.data.network.dto.ReporteMensualWire
import com.teqmed.teqruta.data.network.dto.ReporteResumenWire
import com.teqmed.teqruta.data.network.dto.SyncRechazoWire
import com.teqmed.teqruta.data.network.dto.SyncRequestWire
import com.teqmed.teqruta.data.network.dto.SyncResponseWire
import com.teqmed.teqruta.data.network.dto.SyncViajeWire
import com.teqmed.teqruta.data.network.dto.TarifaUpdateWire
import com.teqmed.teqruta.data.network.dto.TarifaWire
import com.teqmed.teqruta.data.network.dto.UserWire
import com.teqmed.teqruta.data.network.dto.VehiculoRequestWire
import com.teqmed.teqruta.data.network.dto.VehiculoWire
import com.teqmed.teqruta.data.network.dto.ViajeDto
import com.teqmed.teqruta.data.network.dto.ViajeWire
import com.teqmed.teqruta.data.repository.LoginResult
import com.teqmed.teqruta.data.repository.RetrofitAuthRepository
import com.teqmed.teqruta.data.repository.ViajeRepository
import com.teqmed.teqruta.model.Viaje
import com.teqmed.teqruta.model.ViajeDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

private class FakeTeqRutaService : TeqRutaService {
    var destinos: Response<ApiEnvelope<List<DestinoWire>>> = Response.success(ApiEnvelope(emptyList()))
    var destinoCreado: Response<ApiEnvelope<DestinoWire>> = Response.success(
        ApiEnvelope(DestinoWire(1L, "Destino de prueba", 10.0))
    )
    var ultimoDestinoBody: DestinoRequestWire? = null

    var tarifa: Response<ApiEnvelope<TarifaWire>> = Response.success(
        ApiEnvelope(TarifaWire(precioLitro = 0.0))
    )
    var tarifaActualizada: Response<ApiEnvelope<TarifaWire>> = Response.success(
        ApiEnvelope(TarifaWire(combustible = "93", precioLitro = 1700.0))
    )
    var ultimoTarifaPath: String? = null
    var ultimoTarifaBody: TarifaUpdateWire? = null

    var sync: Response<ApiEnvelope<SyncResponseWire>> = Response.success(ApiEnvelope(SyncResponseWire()))
    var ultimoBody: SyncRequestWire? = null

    var viajes: Response<ApiEnvelope<List<ViajeWire>>> = Response.success(ApiEnvelope(emptyList()))
    var ultimoEstadoFiltro: String? = null
    var ultimaPagina: Int? = null
    var ultimoPerPage: Int? = null

    var viajeAprobado: Response<ApiEnvelope<ViajeWire>> = Response.success(
        ApiEnvelope(ViajeWire(uuid = "uuid-1", estadoAprobacion = "APROBADO"))
    )
    var ultimoAprobacionUuid: String? = null
    var ultimoAprobacionBody: AprobacionRequestWire? = null

    var vehiculos: Response<ApiEnvelope<List<VehiculoWire>>> = Response.success(ApiEnvelope(emptyList()))
    var vehiculoCreado: Response<ApiEnvelope<VehiculoWire>> = Response.success(
        ApiEnvelope(VehiculoWire(patente = "AB-1234", modelo = "Test", rendimiento = 10.0, kilometrajeActual = 0))
    )
    var ultimoVehiculoBody: VehiculoRequestWire? = null

    var reporteMensual: Response<ApiEnvelope<ReporteMensualWire>> = Response.success(ApiEnvelope(ReporteMensualWire()))
    var ultimoAnio: Int? = null
    var ultimoMes: Int? = null

    var desviaciones: Response<ApiEnvelope<com.teqmed.teqruta.data.network.dto.DesviacionesWire>> =
        Response.success(ApiEnvelope(com.teqmed.teqruta.data.network.dto.DesviacionesWire()))
    var csv: Response<ResponseBody> = Response.success("".toResponseBody("text/csv".toMediaType()))

    override suspend fun obtenerDestinos() = destinos
    override suspend fun crearDestino(body: DestinoRequestWire): Response<ApiEnvelope<DestinoWire>> {
        ultimoDestinoBody = body
        return destinoCreado
    }

    override suspend fun obtenerTarifa() = tarifa
    override suspend fun actualizarTarifa(
        combustible: String,
        body: TarifaUpdateWire
    ): Response<ApiEnvelope<TarifaWire>> {
        ultimoTarifaPath = combustible
        ultimoTarifaBody = body
        return tarifaActualizada
    }

    override suspend fun sincronizar(body: SyncRequestWire): Response<ApiEnvelope<SyncResponseWire>> {
        ultimoBody = body
        return sync
    }

    override suspend fun obtenerViajes(
        estado: String?,
        page: Int,
        perPage: Int
    ): Response<ApiEnvelope<List<ViajeWire>>> {
        ultimoEstadoFiltro = estado
        ultimaPagina = page
        ultimoPerPage = perPage
        return viajes
    }

    override suspend fun actualizarAprobacion(
        uuid: String,
        body: AprobacionRequestWire
    ): Response<ApiEnvelope<ViajeWire>> {
        ultimoAprobacionUuid = uuid
        ultimoAprobacionBody = body
        return viajeAprobado
    }

    override suspend fun obtenerVehiculos() = vehiculos
    override suspend fun crearVehiculo(body: VehiculoRequestWire): Response<ApiEnvelope<VehiculoWire>> {
        ultimoVehiculoBody = body
        return vehiculoCreado
    }

    override suspend fun obtenerReporteMensual(
        anio: Int,
        mes: Int
    ): Response<ApiEnvelope<ReporteMensualWire>> {
        ultimoAnio = anio
        ultimoMes = mes
        return reporteMensual
    }

    override suspend fun obtenerDesviaciones() = desviaciones

    override suspend fun descargarReporteCsv(anio: Int, mes: Int): Response<ResponseBody> {
        ultimoAnio = anio
        ultimoMes = mes
        return csv
    }
}

private class FakeAuthService : AuthService {
    var respuesta: Response<ApiEnvelope<LoginDataWire>> = error401()
    var ultimoRequest: LoginRequestWire? = null
    var logoutLlamado: Boolean = false

    override suspend fun login(request: LoginRequestWire): Response<ApiEnvelope<LoginDataWire>> {
        ultimoRequest = request
        return respuesta
    }

    override suspend fun logout(): Response<ApiEnvelope<Any>> {
        logoutLlamado = true
        return Response.success(ApiEnvelope(null))
    }

    companion object {
        fun error401(): Response<ApiEnvelope<LoginDataWire>> {
            val json = "{\"error\":{\"code\":\"invalid_credentials\",\"message\":\"Credenciales inválidas\"}}"
            return Response.error(401, json.toResponseBody("application/json".toMediaType()))
        }
    }
}

private class FakeViajeDaoParaApi : ViajeDao {
    private val viajes = mutableListOf<Viaje>()
    private val flow = MutableStateFlow<List<Viaje>>(emptyList())

    override fun insertViaje(viaje: Viaje) {
        viajes.add(viaje)
        flow.value = viajes.toList()
    }

    override fun getViajesPendientes(): List<Viaje> = viajes.filter { !it.sincronizado }

    override fun marcarComoSincronizados(uuids: List<String>) {
        viajes.forEachIndexed { index, viaje ->
            if (viaje.uuid in uuids) {
                viajes[index] = viaje.copy(sincronizado = true)
            }
        }
        flow.value = viajes.toList()
    }

    override fun actualizarEstadoAprobacion(uuid: String, estado: String) = Unit

    override fun actualizarEstadoAprobacionConObservacion(
        uuid: String,
        estado: String,
        observacion: String
    ) = Unit

    override fun getAllViajes(): Flow<List<Viaje>> = flow

    override fun deleteViajeByUuid(uuid: String) {
        viajes.removeAll { it.uuid == uuid }
        flow.value = viajes.toList()
    }
}

private fun viajeDePruebaApi() = Viaje(
    rutaSeleccionada = "Sede Concepción - Clínica RedSalud Concepción",
    odometroInicio = 1000,
    fotoOdometroInicio = null,
    odometroFin = 1023,
    fotoOdometroFin = null,
    totalMontoPeajes = 500.0,
    fotosPeajes = "",
    horaInicio = 1763500000000L,
    horaFin = 1763503600000L,
    tecnicoEmail = "tecnico@teqmed.cl",
    vehiculoPatente = "CD-1101"
)

private fun viajeDePruebaDto() = ViajeDto(
    uuid = "11111111-1111-4111-8111-111111111111",
    rutaSeleccionada = "Sede Concepción - Clínica RedSalud Concepción",
    odometroInicio = 1000,
    odometroFin = 1023,
    totalMontoPeajes = 500.0,
    horaInicio = 1763500000000L,
    horaFin = 1763503600000L,
    eventosExtra = "",
    sincronizado = false,
    tecnicoEmail = "tecnico@teqmed.cl",
    vehiculoPatente = "CD-1101"
)

private fun sesionDePrueba() = SessionManager.saveBackendSession(
    role = "tecnico",
    token = "token-de-prueba",
    email = "tecnico@teqmed.cl",
    nombre = "Técnico de Servicio",
    cargo = "Técnico de Servicio en Terreno",
    vehiculoAsignado = "CD-1101 (Toyota Hilux)"
)

class ApiIntegrationTest {

    @After
    fun limpiarSesion() {
        SessionManager.logout()
    }

    @Test
    fun retrofitMapeaDestinosYTarifaDelBackend() = runTest {
        val service = FakeTeqRutaService().apply {
            destinos = Response.success(
                ApiEnvelope(
                    listOf(
                        DestinoWire(7L, "Hospital Regional de Chillán", 315.0, region = "Ñuble", comuna = "Chillán"),
                        DestinoWire(9L, "Clínica RedSalud Concepción", 12.5)
                    )
                )
            )
            tarifa = Response.success(
                ApiEnvelope(
                    TarifaWire(
                        precioLitro = 1581.0,
                        vigenteDesde = "2026-11-19T10:00:00Z",
                        origen = "API_EXTERNA",
                        fuente = "CNE",
                        combustible = "93"
                    )
                )
            )
        }
        val api = RetrofitTeqRutaApi(service)

        val destinos = api.obtenerDestinos().getOrThrow()
        val tarifa = api.obtenerTarifaCombustible().getOrThrow()

        assertEquals(2, destinos.size)
        assertEquals("7", destinos[0].id)
        assertEquals("Hospital Regional de Chillán", destinos[0].nombre)
        assertEquals(315.0, destinos[0].distanciaOficialKm, 0.0)
        assertEquals("Ñuble", destinos[0].region)
        assertEquals("Chillán", destinos[0].comuna)
        assertEquals(1581.0, tarifa.precioPorLitro, 0.0)
        assertEquals("CNE", tarifa.fuente)
        assertEquals("93", tarifa.combustible)
    }

    @Test
    fun retrofitCreaDestinoYActualizaTarifa() = runTest {
        val service = FakeTeqRutaService().apply {
            destinoCreado = Response.success(
                ApiEnvelope(DestinoWire(11L, "Clínica Los Andes", 42.5, region = "Valparaíso", comuna = "Los Andes"))
            )
            tarifaActualizada = Response.success(
                ApiEnvelope(TarifaWire(combustible = "93", precioLitro = 1650.0, fuente = "Overwrite manual"))
            )
        }
        val api = RetrofitTeqRutaApi(service)

        val destino = api.crearDestino(
            NuevoDestinoDto("Clínica Los Andes", 42.5, region = "Valparaíso", comuna = "Los Andes")
        ).getOrThrow()
        assertEquals("11", destino.id)
        assertEquals("Clínica Los Andes", service.ultimoDestinoBody?.nombre)
        assertEquals(42.5, service.ultimoDestinoBody?.distanciaOficialKm ?: 0.0, 0.0)

        val tarifa = api.actualizarTarifa("93", 1650.0, "Overwrite manual").getOrThrow()
        assertEquals("93", service.ultimoTarifaPath)
        assertEquals(1650.0, service.ultimoTarifaBody?.precioLitro ?: 0.0, 0.0)
        assertEquals("Overwrite manual", service.ultimoTarifaBody?.fuente)
        assertEquals(1650.0, tarifa.precioPorLitro, 0.0)
        assertEquals("93", tarifa.combustible)
    }

    @Test
    fun retrofitListaViajesYAprobaConObservacion() = runTest {
        val service = FakeTeqRutaService().apply {
            viajes = Response.success(
                ApiEnvelope(
                    listOf(
                        ViajeWire(
                            uuid = "uuid-1",
                            rutaSeleccionada = "Clínica RedSalud Concepción",
                            odometroInicio = 1000,
                            odometroFin = 1023,
                            tecnicoEmail = "tecnico@teqmed.cl",
                            vehiculoPatente = "CD-1101",
                            estadoAprobacion = "PENDIENTE",
                            costoTotalCalculado = 12345.0,
                            alertaDesviacion = false
                        )
                    )
                )
            )
            viajeAprobado = Response.success(
                ApiEnvelope(
                    ViajeWire(
                        uuid = "uuid-1",
                        estadoAprobacion = "OBSERVADO",
                        observacionJefe = "Kilometraje no coincide con la ruta"
                    )
                )
            )
        }
        val api = RetrofitTeqRutaApi(service)

        val pendientes = api.obtenerViajes("PENDIENTE").getOrThrow()
        assertEquals("PENDIENTE", service.ultimoEstadoFiltro)
        assertEquals(100, service.ultimoPerPage)
        assertEquals(1, pendientes.size)
        assertEquals("PENDIENTE", pendientes[0].estadoAprobacion)
        assertEquals(12345.0, pendientes[0].costoTotalCalculado, 0.0)

        val observado = api.actualizarAprobacion(
            "uuid-1",
            "OBSERVADO",
            "Kilometraje no coincide con la ruta"
        ).getOrThrow()
        assertEquals("uuid-1", service.ultimoAprobacionUuid)
        assertEquals("OBSERVADO", service.ultimoAprobacionBody?.estado)
        assertEquals("Kilometraje no coincide con la ruta", service.ultimoAprobacionBody?.observacionJefe)
        assertEquals("OBSERVADO", observado.estadoAprobacion)
        assertEquals("Kilometraje no coincide con la ruta", observado.observacionJefe)
    }

    @Test
    fun retrofitMapeaReportesYDescargaCsvConservandoBom() = runTest {
        val csvReal = "\uFEFFfecha,ruta,tecnico\n2026-11-19,Clínica RedSalud Concepción,tecnico@teqmed.cl\n"
        val service = FakeTeqRutaService().apply {
            reporteMensual = Response.success(
                ApiEnvelope(
                    ReporteMensualWire(
                        resumen = ReporteResumenWire(
                            viajesAprobados = 3,
                            costoTotal = 42000.0,
                            promedioPorVisita = 14000.0,
                            distanciaTotalKm = 120.0,
                            costoCombustible = 27000.0,
                            totalPeajes = 15000.0,
                            moneda = "CLP"
                        ),
                        porCliente = listOf(
                            ReporteGrupoWire("Clínica RedSalud Concepción", 3, 42000.0, 120.0)
                        )
                    )
                )
            )
            csv = Response.success(csvReal.toResponseBody("text/csv; charset=utf-8".toMediaType()))
        }
        val api = RetrofitTeqRutaApi(service)

        val reporte = api.obtenerReporteMensual(2026, 11).getOrThrow()
        assertEquals(2026, service.ultimoAnio)
        assertEquals(11, service.ultimoMes)
        assertEquals(3, reporte.resumen.viajesAprobados)
        assertEquals(42000.0, reporte.resumen.costoTotal, 0.0)
        assertEquals("Clínica RedSalud Concepción", reporte.porCliente.first().grupo)

        val csv = api.descargarReporteCsv(2026, 11).getOrThrow()
        assertTrue("El CSV debe conservar el BOM UTF-8", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Clínica RedSalud Concepción"))
    }

    @Test
    fun retrofitMapeaFlotaYCreaVehiculoConLaPatenteCorrecta() = runTest {
        val service = FakeTeqRutaService().apply {
            vehiculos = Response.success(
                ApiEnvelope(
                    listOf(
                        VehiculoWire(
                            id = 3,
                            patente = "CD-1101",
                            modelo = "Toyota Hilux",
                            rendimiento = 11.5,
                            kilometrajeActual = 84210,
                            tecnicoEmail = "tecnico@teqmed.cl",
                            activo = true
                        )
                    )
                )
            )
            vehiculoCreado = Response.success(
                ApiEnvelope(
                    VehiculoWire(
                        id = 4,
                        patente = "AB-1234",
                        modelo = "Nissan",
                        rendimiento = 9.5,
                        kilometrajeActual = 100,
                        activo = true
                    )
                )
            )
        }
        val api = RetrofitTeqRutaApi(service)

        val flota = api.obtenerVehiculos().getOrThrow()
        assertEquals(1, flota.size)
        assertEquals("CD-1101", flota[0].patente)
        assertEquals(84210, flota[0].kilometrajeActual)
        assertEquals(11.5, flota[0].rendimiento, 0.0)

        val creado = api.crearVehiculo(
            NuevoVehiculoDto("AB-1234", "Nissan", 9.5, 100, "tecnico@teqmed.cl")
        ).getOrThrow()
        assertEquals("AB-1234", creado.patente)
        assertEquals("AB-1234", service.ultimoVehiculoBody?.patente)
    }

    @Test
    fun syncAceptaInsertadosYDuplicadosPeroNoRechazados() = runTest {
        val service = FakeTeqRutaService().apply {
            sync = Response.success(
                ApiEnvelope(
                    SyncResponseWire(
                        rechazados = listOf(SyncRechazoWire(1, listOf("odometroFin inválido"))),
                        viajes = listOf(
                            SyncViajeWire("11111111-1111-4111-8111-111111111111", "insertado"),
                            SyncViajeWire("22222222-2222-4222-8222-222222222222", null)
                        )
                    )
                )
            )
        }
        sesionDePrueba()

        val aceptados = RetrofitTeqRutaApi(service)
            .subirViajes(listOf(viajeDePruebaDto()))
            .getOrThrow()

        assertEquals(2, aceptados.size)
        assertEquals("tecnico@teqmed.cl", service.ultimoBody?.viajes?.first()?.tecnicoEmail)
        assertEquals("CD-1101", service.ultimoBody?.viajes?.first()?.vehiculoPatente)
    }

    @Test
    fun repositorioMarcaSoloUuidsAceptados() = runTest {
        val dao = FakeViajeDaoParaApi()
        val service = FakeTeqRutaService().apply {
            sync = Response.success(
                ApiEnvelope(
                    SyncResponseWire(
                        viajes = listOf(SyncViajeWire("uuid-aceptado", "insertado"))
                    )
                )
            )
        }
        sesionDePrueba()
        dao.insertViaje(viajeDePruebaApi().copy(uuid = "uuid-aceptado"))

        val marcados = ViajeRepository(dao, RetrofitTeqRutaApi(service)).sincronizarPendientes()

        assertEquals(1, marcados)
        assertTrue(dao.getViajesPendientes().isEmpty())
    }

    @Test
    fun repositorioRechazaSyncSinSesionValida() = runTest {
        val dao = FakeViajeDaoParaApi()
        dao.insertViaje(viajeDePruebaApi())
        val outcome = ViajeRepository(dao, RetrofitTeqRutaApi(FakeTeqRutaService()))
            .sincronizarConDetalle()

        assertTrue(!outcome.exitoso)
        assertEquals(1, outcome.pendientes)
        assertNotNull(outcome.mensaje)
        assertEquals(1, dao.getViajesPendientes().size)
    }

    @Test
    fun loginGuardaJwtYPerfilEnSesion() = runTest {
        val service = FakeAuthService().apply {
            respuesta = Response.success(
                ApiEnvelope(
                    LoginDataWire(
                        accessToken = "jwt-firmado",
                        tokenType = "Bearer",
                        expiresIn = 28800,
                        user = UserWire(
                            email = "tecnico@teqmed.cl",
                            nombre = "Técnico de Servicio",
                            rol = "tecnico",
                            cargo = "Técnico de Servicio en Terreno",
                            vehiculoAsignado = "CD-1101"
                        )
                    )
                )
            )
        }
        val password = "ClaveSegura123"

        val resultado = RetrofitAuthRepository(service).login("tecnico@teqmed.cl", password)

        assertTrue(resultado is LoginResult.Success && resultado.role == "tecnico")
        assertEquals("jwt-firmado", SessionManager.token)
        assertEquals("tecnico@teqmed.cl", SessionManager.currentUserEmail)
        assertEquals("CD-1101", SessionManager.vehiculoAsignado)
        assertEquals(password, service.ultimoRequest?.password)
        assertNotNull(SessionManager.expiresAt)
    }

    @Test
    fun logoutNotificaAlBackendYLimpiaSesion() = runTest {
        sesionDePrueba()
        val service = FakeAuthService()

        RetrofitAuthRepository(service).logout()

        assertTrue(service.logoutLlamado)
        assertEquals(null, SessionManager.token)
        assertTrue(!SessionManager.isLoggedIn())
    }

    @Test
    fun loginConCredencialesInvalidasLimpiaSesion() = runTest {
        sesionDePrueba()
        val resultado = RetrofitAuthRepository(FakeAuthService())
            .login("jefe@teqmed.cl", "mala")

        assertTrue(resultado is LoginResult.Error)
        assertTrue((resultado as LoginResult.Error).message.contains("Credenciales inválidas"))
        assertEquals(null, SessionManager.token)
    }
}
