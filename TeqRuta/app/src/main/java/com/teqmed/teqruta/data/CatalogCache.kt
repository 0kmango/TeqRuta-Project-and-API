package com.teqmed.teqruta.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.teqmed.teqruta.data.network.dto.DestinoDto
import com.teqmed.teqruta.data.network.dto.TarifaCombustibleDto
import com.teqmed.teqruta.data.network.dto.VehiculoDto

/**
 * Caché local (no sensible) del catálogo descargado desde la API.
 *
 * Permite que el técnico siga viendo destinos, vehículos y tarifa cuando
 * trabaja sin conexión. La fuente de verdad siempre es el backend: cada carga
 * exitosa reemplaza el contenido de esta caché.
 */
class CatalogCache(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun cargarDestinos(): List<DestinoDto> {
        val json = prefs.getString(KEY_DESTINOS, null) ?: return emptyList()
        val tipo = object : TypeToken<List<DestinoDto>>() {}.type
        return runCatching { gson.fromJson<List<DestinoDto>>(json, tipo) }.getOrNull().orEmpty()
    }

    fun guardarDestinos(items: List<DestinoDto>) {
        prefs.edit().putString(KEY_DESTINOS, gson.toJson(items)).apply()
    }

    fun cargarVehiculos(): List<VehiculoDto> {
        val json = prefs.getString(KEY_VEHICULOS, null) ?: return emptyList()
        val tipo = object : TypeToken<List<VehiculoDto>>() {}.type
        return runCatching { gson.fromJson<List<VehiculoDto>>(json, tipo) }.getOrNull().orEmpty()
    }

    fun guardarVehiculos(items: List<VehiculoDto>) {
        prefs.edit().putString(KEY_VEHICULOS, gson.toJson(items)).apply()
    }

    fun cargarTarifa(): TarifaCombustibleDto? {
        val json = prefs.getString(KEY_TARIFA, null) ?: return null
        return runCatching { gson.fromJson(json, TarifaCombustibleDto::class.java) }.getOrNull()
    }

    fun guardarTarifa(tarifa: TarifaCombustibleDto) {
        prefs.edit().putString(KEY_TARIFA, gson.toJson(tarifa)).apply()
    }

    private companion object {
        const val PREFS_NAME = "teqruta_catalog_cache"
        const val KEY_DESTINOS = "destinos"
        const val KEY_VEHICULOS = "vehiculos"
        const val KEY_TARIFA = "tarifa"
    }
}
