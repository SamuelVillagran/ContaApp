package com.contaapp.core.data.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

data class ArchivoExportado(
    val nombreArchivo: String,
    val rutaVisible: String,
    val uri: String,
)

interface AlmacenamientoExportacion {
    val rutaCarpetaVisible: String
    fun prepararCarpetaExportaciones(): Result<String>
    fun guardarArchivoExportado(
        nombreArchivo: String,
        mimeType: String,
        contenido: ByteArray,
    ): Result<ArchivoExportado>
    fun leerArchivoImportado(uri: String): Result<ByteArray>
}

class AlmacenamientoExportacionAndroid(
    private val context: Context,
) : AlmacenamientoExportacion {

    override val rutaCarpetaVisible: String = "${Environment.DIRECTORY_DOCUMENTS}/$NOMBRE_CARPETA"

    override fun prepararCarpetaExportaciones(): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val carpetaRespaldo = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
                NOMBRE_CARPETA,
            )
            if (!carpetaRespaldo.exists() && !carpetaRespaldo.mkdirs()) {
                throw IOException("No se pudo preparar la carpeta local de exportaciones")
            }
            rutaCarpetaVisible
        } else {
            val carpeta = obtenerCarpetaLegada()
            if (!carpeta.exists() && !carpeta.mkdirs()) {
                throw IOException("No se pudo crear la carpeta $rutaCarpetaVisible")
            }
            carpeta.absolutePath
        }
    }

    override fun guardarArchivoExportado(
        nombreArchivo: String,
        mimeType: String,
        contenido: ByteArray,
    ): Result<ArchivoExportado> = runCatching {
        require(nombreArchivo.isNotBlank()) {
            "El nombre del archivo exportado no puede estar vacío"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val valores = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, nombreArchivo)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, rutaCarpetaVisible)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val coleccion = MediaStore.Files.getContentUri("external")
            val uri = resolver.insert(coleccion, valores)
                ?: throw IOException("No se pudo crear el archivo exportado en $rutaCarpetaVisible")

            try {
                resolver.openOutputStream(uri)?.use { salida ->
                    salida.write(contenido)
                } ?: throw IOException("No se pudo abrir el flujo de escritura para $nombreArchivo")

                val finalizado = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, finalizado, null, null)

                ArchivoExportado(
                    nombreArchivo = nombreArchivo,
                    rutaVisible = "$rutaCarpetaVisible/$nombreArchivo",
                    uri = uri.toString(),
                )
            } catch (error: Exception) {
                resolver.delete(uri, null, null)
                throw error
            }
        } else {
            val carpeta = obtenerCarpetaLegada()
            if (!carpeta.exists() && !carpeta.mkdirs()) {
                throw IOException("No se pudo crear la carpeta $rutaCarpetaVisible")
            }
            val archivo = File(carpeta, nombreArchivo)
            archivo.writeBytes(contenido)
            ArchivoExportado(
                nombreArchivo = nombreArchivo,
                rutaVisible = archivo.absolutePath,
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    archivo,
                ).toString(),
            )
        }
    }

    override fun leerArchivoImportado(uri: String): Result<ByteArray> = runCatching {
        require(uri.isNotBlank()) {
            "La ubicación del archivo seleccionado no es válida"
        }
        val uriParseada = Uri.parse(uri)
        context.contentResolver.openInputStream(uriParseada)?.use { entrada ->
            entrada.readBytes()
        } ?: throw IOException("No se pudo abrir el archivo seleccionado")
    }

    private fun obtenerCarpetaLegada(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        return File(base, NOMBRE_CARPETA)
    }

    companion object {
        const val NOMBRE_CARPETA = "ContaApp"
    }
}
