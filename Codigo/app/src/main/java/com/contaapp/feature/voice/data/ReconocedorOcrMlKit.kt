package com.contaapp.feature.voice.data

import android.content.Context
import android.net.Uri
import com.contaapp.feature.voice.domain.ReconocedorOcr
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class ReconocedorOcrMlKit(
    private val context: Context,
) : ReconocedorOcr {

    override suspend fun extraerTexto(rutaArchivo: String): Result<String> {
        val imagen = runCatching {
            InputImage.fromFilePath(context, Uri.fromFile(File(rutaArchivo)))
        }.getOrElse { error ->
            return Result.failure(error)
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { continuacion ->
            recognizer.process(imagen)
                .addOnSuccessListener { resultado ->
                    recognizer.close()
                    if (continuacion.isActive) {
                        continuacion.resume(Result.success(resultado.text))
                    }
                }
                .addOnFailureListener { error ->
                    recognizer.close()
                    if (continuacion.isActive) {
                        continuacion.resume(Result.failure(error))
                    }
                }
            continuacion.invokeOnCancellation {
                recognizer.close()
            }
        }
    }
}
