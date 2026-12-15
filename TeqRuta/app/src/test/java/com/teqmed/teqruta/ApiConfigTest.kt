package com.teqmed.teqruta

import com.teqmed.teqruta.data.network.ApiConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la selección automática de URL para emulador y teléfono físico. */
class ApiConfigTest {

    @Test
    fun enModoAutomaticoUsa10_0_2_2EnEmulador() {
        assertEquals(
            "http://10.0.2.2:5000/",
            ApiConfig.resolverBaseUrl(configurada = "", esEmulador = true)
        )
    }

    @Test
    fun enModoAutomaticoUsaLocalhostEnTelefonoFisico() {
        assertEquals(
            "http://localhost:5000/",
            ApiConfig.resolverBaseUrl(configurada = "", esEmulador = false)
        )
    }

    @Test
    fun unaUrlExplicitaTienePrioridadSobreLaDeteccion() {
        assertEquals(
            "https://mi-api.ngrok-free.dev/",
            ApiConfig.resolverBaseUrl(
                configurada = "https://mi-api.ngrok-free.dev",
                esEmulador = true
            )
        )
        assertEquals(
            "https://mi-api.ngrok-free.dev/",
            ApiConfig.resolverBaseUrl(
                configurada = "https://mi-api.ngrok-free.dev/",
                esEmulador = false
            )
        )
        assertFalse(ApiConfig.esModoAutomatico("https://mi-api.ngrok-free.dev/"))
        assertTrue(ApiConfig.esModoAutomatico(""))
    }

    @Test
    fun detectaEmuladorYNoConfundeTelefonoHuawei() {
        assertTrue(
            ApiConfig.esEmulador(
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:14/UE1A.230829.036/12345678:userdebug/dev-keys",
                model = "sdk_gphone64_x86_64",
                hardware = "ranchu",
                product = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64xa"
            )
        )
        assertTrue(
            ApiConfig.esEmulador(
                fingerprint = "Android/sdk_phone_x86_64/generic_x86_64:10/QPP6.190730.005.B1/12345678:userdebug/test-keys",
                model = "Android SDK built for x86_64",
                hardware = "goldfish_x86_64",
                product = "sdk_phone_x86_64",
                manufacturer = "Google",
                brand = "Android",
                device = "generic_x86_64"
            )
        )
        assertFalse(
            ApiConfig.esEmulador(
                fingerprint = "HUAWEI/STK-L03B/HWSTK-HF:10/HUAWEISTK-LX3/10.0.0.282C25:user/release-keys",
                model = "STK-LX3",
                hardware = "hi6250",
                product = "STK-L03B",
                manufacturer = "HUAWEI",
                brand = "HUAWEI",
                device = "HWSTK-HF"
            )
        )
    }
}
