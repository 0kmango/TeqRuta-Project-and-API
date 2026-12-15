package com.teqmed.teqruta.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persiste la sesión (perfil + JWT) cifrada con AES-256-GCM usando una clave
 * no exportable guardada en Android Keystore. El archivo de preferencias solo
 * contiene el IV y el texto cifrado en Base64.
 */
class SecureSessionStore(context: Context) : SessionStore {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    override fun save(session: StoredSession) {
        val cifrado = cifrar(gson.toJson(session))
        prefs.edit().putString(KEY_SESSION, cifrado).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    override fun load(): StoredSession? {
        val cifrado = prefs.getString(KEY_SESSION, null) ?: return null
        val json = descifrar(cifrado) ?: return null
        return runCatching { gson.fromJson(json, StoredSession::class.java) }.getOrNull()
    }

    private fun obtenerClave(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existente = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existente != null) return existente

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun cifrar(textoPlano: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, obtenerClave())
        val iv = cipher.iv
        val contenido = cipher.doFinal(textoPlano.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val contenidoB64 = Base64.encodeToString(contenido, Base64.NO_WRAP)
        return "$ivB64:$contenidoB64"
    }

    private fun descifrar(valor: String): String? = runCatching {
        val partes = valor.split(":")
        if (partes.size != 2) return null
        val iv = Base64.decode(partes[0], Base64.NO_WRAP)
        val contenido = Base64.decode(partes[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, obtenerClave(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(contenido), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val PREFS_NAME = "teqruta_session_secure"
        const val KEY_SESSION = "session_ciphertext"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "teqruta_session_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
