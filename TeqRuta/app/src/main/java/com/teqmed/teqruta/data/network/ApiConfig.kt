package com.teqmed.teqruta.data.network

import android.os.Build
import com.teqmed.teqruta.BuildConfig

/**
 * Configuración de red del backend.
 *
 * - Si Gradle inyectó una URL explícita (Ngrok/HTTPS o -PteqrutaApiBaseUrl),
 *   se usa en cualquier dispositivo.
 * - Si no hay URL explícita (modo automático), la app decide en tiempo de
 *   ejecución: en un emulador de Android Studio usa `http://10.0.2.2:5000/`
 *   (alias del PC anfitrión) y en un teléfono físico usa
 *   `http://localhost:5000/` (requiere `adb reverse tcp:5000 tcp:5000` por USB).
 */
object ApiConfig {
    const val BASE_URL_EMULADOR = "http://10.0.2.2:5000/"
    const val BASE_URL_DISPOSITIVO_USB = "http://localhost:5000/"

    /** BaseUrl de Retrofit siempre termina en '/'; se normaliza si viene sin ella. */
    val baseUrl: String = resolverBaseUrl(BuildConfig.API_BASE_URL, esEmuladorActual())

    /** true cuando Gradle no forzó una URL y se usa la detección automática. */
    fun esModoAutomatico(configurada: String = BuildConfig.API_BASE_URL): Boolean =
        configurada.isBlank()

    /** Resuelve la URL final (testeable en JVM sin framework Android). */
    fun resolverBaseUrl(configurada: String, esEmulador: Boolean): String {
        val explicita = configurada.trim()
        val elegida = when {
            explicita.isNotEmpty() -> explicita
            esEmulador -> BASE_URL_EMULADOR
            else -> BASE_URL_DISPOSITIVO_USB
        }
        return if (elegida.endsWith("/")) elegida else "$elegida/"
    }

    /** Detección pura de emulador Android (testeable en JVM). */
    fun esEmulador(
        fingerprint: String?,
        model: String?,
        hardware: String?,
        product: String?,
        manufacturer: String? = null,
        brand: String? = null,
        device: String? = null,
    ): Boolean {
        val f = fingerprint.orEmpty().lowercase()
        val m = model.orEmpty().lowercase()
        val h = hardware.orEmpty().lowercase()
        val p = product.orEmpty().lowercase()
        val man = manufacturer.orEmpty().lowercase()
        val b = brand.orEmpty().lowercase()
        val d = device.orEmpty().lowercase()
        return f.startsWith("generic") ||
            f.contains("emulator") ||
            f.contains("sdk_gphone") ||
            f.contains("google_sdk") ||
            m.contains("emulator") ||
            m.contains("android sdk built for") ||
            h.contains("goldfish") ||
            h.contains("ranchu") ||
            p.contains("sdk") ||
            p.contains("emulator") ||
            p.contains("vbox86p") ||
            p.contains("generic") ||
            man.contains("genymotion") ||
            b.startsWith("generic") ||
            d.contains("generic") ||
            d.startsWith("emu")
    }

    private fun esEmuladorActual(): Boolean =
        try {
            esEmulador(
                fingerprint = Build.FINGERPRINT,
                model = Build.MODEL,
                hardware = Build.HARDWARE,
                product = Build.PRODUCT,
                manufacturer = Build.MANUFACTURER,
                brand = Build.BRAND,
                device = Build.DEVICE,
            )
        } catch (_: Throwable) {
            // En pruebas JVM locales Build no está disponible: se asume teléfono.
            false
        }

    /**
     * Extrae la patente de textos como "AB-1234 (Toyota Hilux 4x4)" o
     * "MIERDA (Susuki)". La API acepta cualquier patente registrada en la
     * flota, por lo que se conservan identificadores simples además del
     * formato chileno. Si el texto está vacío o no parece una patente
     * devuelve cadena vacía: no se inventan ni reutilizan patentes por defecto.
     */
    fun normalizarPatente(valor: String?): String {
        val etiqueta = valor.orEmpty().substringBefore("(").trim()
        if (etiqueta.isEmpty()) return ""

        val patronChileno = Regex("""\b[A-Z]{2}\s*-?\s*\d{4}\b""", RegexOption.IGNORE_CASE)
        val chilena = patronChileno.find(etiqueta)?.value
            ?.uppercase()
            ?.replace(Regex("""[^A-Z0-9]"""), "")
            .orEmpty()
        if (chilena.length == 6) {
            return "${chilena.substring(0, 2)}-${chilena.substring(2)}"
        }

        val simple = etiqueta.uppercase()
        return if (Regex("""^[A-Z0-9-]{2,10}$""").matches(simple)) simple else ""
    }
}
