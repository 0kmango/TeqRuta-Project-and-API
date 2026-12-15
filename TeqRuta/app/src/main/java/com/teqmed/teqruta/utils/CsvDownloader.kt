package com.teqmed.teqruta.utils

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Guarda el contenido CSV real descargado de la API en el almacenamiento del
 * dispositivo. En Android 10+ usa MediaStore (carpeta pública Descargas/TeqRuta);
 * en versiones anteriores usa el directorio de descargas propio de la app para
 * no requerir permisos peligrosos de almacenamiento.
 */
object CsvDownloader {
    fun guardarEnDescargas(context: Context, nombreArchivo: String, contenido: String): Result<String> =
        runCatching {
            val bytes = contenido.toByteArray(Charsets.UTF_8)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nombreArchivo)
                    put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/TeqRuta")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("No se pudo crear el archivo en Descargas")
                resolver.openOutputStream(uri)?.use { output ->
                    output.write(bytes)
                } ?: error("No se pudo escribir el archivo CSV")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Descargas/TeqRuta/$nombreArchivo"
            } else {
                val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "downloads")
                val dir = File(base, "TeqRuta").apply { mkdirs() }
                val archivo = File(dir, nombreArchivo)
                archivo.writeBytes(bytes)
                archivo.absolutePath
            }
        }
}
