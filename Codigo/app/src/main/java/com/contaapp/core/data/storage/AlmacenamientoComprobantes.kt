package com.contaapp.core.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlin.math.max

interface AlmacenamientoComprobantes {
    fun guardarDesdeUri(uriString: String): Result<String>
    fun crearArchivoTemporalCamara(): Result<Pair<String, String>>
}

class AlmacenamientoComprobantesAndroid(
    private val context: Context,
) : AlmacenamientoComprobantes {

    override fun guardarDesdeUri(uriString: String): Result<String> = runCatching {
        val uri = Uri.parse(uriString)
        val carpeta = File(context.filesDir, CARPETA_COMPROBANTES)
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw IOException("No se pudo crear la carpeta local de comprobantes")
        }

        val destino = File(carpeta, "comprobante_${UUID.randomUUID()}.jpg")
        val bytesOriginales = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("No se pudo leer la imagen seleccionada")

        val bitmapDecodificado = decodificarEscalado(bytesOriginales, MAX_DIMENSION_PX)
        if (bitmapDecodificado != null) {
            try {
                FileOutputStream(destino).use { salida ->
                    bitmapDecodificado.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
                }
            } finally {
                bitmapDecodificado.recycle()
            }
        } else {
            destino.writeBytes(bytesOriginales)
        }
        destino.absolutePath
    }

    override fun crearArchivoTemporalCamara(): Result<Pair<String, String>> = runCatching {
        val carpeta = File(context.cacheDir, CARPETA_CAMARA)
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw IOException("No se pudo preparar la carpeta temporal de cámara")
        }
        val archivo = File(carpeta, "captura_${UUID.randomUUID()}.jpg")
        val autoridad = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, autoridad, archivo)
        archivo.absolutePath to contentUri.toString()
    }

    private fun decodificarEscalado(bytes: ByteArray, maxDimension: Int): Bitmap? {
        val opcionesBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opcionesBounds)
        if (opcionesBounds.outWidth <= 0 || opcionesBounds.outHeight <= 0) return null

        var inSampleSize = 1
        while (
            max(opcionesBounds.outWidth / inSampleSize, opcionesBounds.outHeight / inSampleSize) >
            maxDimension
        ) {
            inSampleSize *= 2
        }

        val opcionesFinales = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opcionesFinales)
    }

    companion object {
        private const val CARPETA_COMPROBANTES = "comprobantes"
        private const val CARPETA_CAMARA = "camara"
        private const val MAX_DIMENSION_PX = 1600
        private const val CALIDAD_JPEG = 85
    }
}
