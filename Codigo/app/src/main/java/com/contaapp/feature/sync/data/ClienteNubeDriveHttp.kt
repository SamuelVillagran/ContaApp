package com.contaapp.feature.sync.data

import com.contaapp.feature.sync.domain.ClienteNubeDrive
import com.contaapp.feature.sync.domain.SnapshotRemotoDrive
import com.contaapp.feature.sync.domain.TokenExpiradoException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class ClienteNubeDriveHttp : ClienteNubeDrive {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    private data class RespuestaUserInfo(
        val email: String? = null,
    )

    @Serializable
    private data class ArchivoDriveMeta(
        val id: String,
        val name: String? = null,
    )

    @Serializable
    private data class RespuestaListaArchivosDrive(
        val files: List<ArchivoDriveMeta> = emptyList(),
    )

    @Serializable
    private data class MetadataSubidaDrive(
        val name: String,
        val parents: List<String>,
    )

    override suspend fun obtenerCorreoCuenta(accessToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            ejecutarSeguro {
                val respuesta = realizarPeticion(
                    urlString = URL_USER_INFO,
                    metodo = "GET",
                    accessToken = accessToken,
                )
                val email = json.decodeFromString(RespuestaUserInfo.serializer(), respuesta)
                    .email
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: throw IllegalStateException("No se pudo obtener el correo de la cuenta de Google.")
                email
            }
        }

    override suspend fun descargarSnapshot(accessToken: String): Result<SnapshotRemotoDrive?> =
        withContext(Dispatchers.IO) {
            ejecutarSeguro {
                val query = URLEncoder.encode(
                    "name='$NOMBRE_ARCHIVO_SYNC' and trashed=false",
                    Charsets.UTF_8.name(),
                )
                val urlBusqueda = "$URL_DRIVE_FILES?spaces=appDataFolder&q=$query&fields=files(id,name)&pageSize=1"
                val respuestaLista = realizarPeticion(
                    urlString = urlBusqueda,
                    metodo = "GET",
                    accessToken = accessToken,
                )
                val archivo = json.decodeFromString(RespuestaListaArchivosDrive.serializer(), respuestaLista)
                    .files
                    .firstOrNull()
                    ?: return@ejecutarSeguro null

                val urlDescarga = "$URL_DRIVE_FILES/${URLEncoder.encode(archivo.id, Charsets.UTF_8.name())}?alt=media"
                val contenido = realizarPeticion(
                    urlString = urlDescarga,
                    metodo = "GET",
                    accessToken = accessToken,
                )
                SnapshotRemotoDrive(fileId = archivo.id, contenidoJson = contenido)
            }
        }

    override suspend fun subirSnapshot(
        accessToken: String,
        fileIdExistente: String?,
        contenidoJson: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        ejecutarSeguro {
            val respuesta = if (fileIdExistente == null) {
                crearArchivoMultipart(accessToken, contenidoJson)
            } else {
                actualizarArchivoExistente(accessToken, fileIdExistente, contenidoJson)
            }
            json.decodeFromString(ArchivoDriveMeta.serializer(), respuesta).id
        }
    }

    private fun crearArchivoMultipart(accessToken: String, contenidoJson: String): String {
        val metadataJson = json.encodeToString(
            MetadataSubidaDrive.serializer(),
            MetadataSubidaDrive(
                name = NOMBRE_ARCHIVO_SYNC,
                parents = listOf("appDataFolder"),
            ),
        )
        val cuerpo = buildString {
            append("--$BOUNDARY\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$BOUNDARY\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(contenidoJson)
            append("\r\n--$BOUNDARY--\r\n")
        }
        return realizarPeticion(
            urlString = "$URL_DRIVE_UPLOAD?uploadType=multipart&fields=id",
            metodo = "POST",
            accessToken = accessToken,
            contentType = "multipart/related; boundary=$BOUNDARY",
            cuerpo = cuerpo,
        )
    }

    private fun actualizarArchivoExistente(
        accessToken: String,
        fileId: String,
        contenidoJson: String,
    ): String {
        val idCodificado = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val url = "$URL_DRIVE_UPLOAD/$idCodificado?uploadType=media&fields=id"
        return try {
            realizarPeticion(
                urlString = url,
                metodo = "PATCH",
                accessToken = accessToken,
                contentType = "application/json; charset=UTF-8",
                cuerpo = contenidoJson,
            )
        } catch (_: ProtocolException) {
            realizarPeticion(
                urlString = url,
                metodo = "POST",
                accessToken = accessToken,
                contentType = "application/json; charset=UTF-8",
                cuerpo = contenidoJson,
                headersExtra = mapOf("X-HTTP-Method-Override" to "PATCH"),
            )
        }
    }

    private fun realizarPeticion(
        urlString: String,
        metodo: String,
        accessToken: String,
        contentType: String? = null,
        cuerpo: String? = null,
        headersExtra: Map<String, String> = emptyMap(),
    ): String {
        val conexion = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = metodo
            connectTimeout = TIMEOUT_CONEXION_MS
            readTimeout = TIMEOUT_LECTURA_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            if (contentType != null) {
                setRequestProperty("Content-Type", contentType)
            }
            headersExtra.forEach { (clave, valor) ->
                setRequestProperty(clave, valor)
            }
            if (cuerpo != null) {
                doOutput = true
            }
        }

        return try {
            if (cuerpo != null) {
                val bytes = cuerpo.toByteArray(Charsets.UTF_8)
                conexion.setFixedLengthStreamingMode(bytes.size)
                conexion.outputStream.use { salida ->
                    salida.write(bytes)
                }
            }

            val codigo = conexion.responseCode
            val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
            val textoRespuesta = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            when (codigo) {
                in 200..299 -> textoRespuesta
                HTTP_UNAUTHORIZED -> throw TokenExpiradoException()
                else -> throw IOException("Error al comunicarse con Google Drive (HTTP $codigo).")
            }
        } finally {
            conexion.disconnect()
        }
    }

    private inline fun <T> ejecutarSeguro(bloque: () -> T): Result<T> {
        return try {
            Result.success(bloque())
        } catch (error: TokenExpiradoException) {
            Result.failure(error)
        } catch (error: ProtocolException) {
            Result.failure(error)
        } catch (error: IOException) {
            val mensaje = if (error.message?.contains("HTTP ") == true) {
                error.message!!
            } else {
                "No se pudo conectar con Google Drive. Verifica tu conexión a internet."
            }
            Result.failure(IOException(mensaje, error))
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    companion object {
        private const val URL_USER_INFO = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val URL_DRIVE_FILES = "https://www.googleapis.com/drive/v3/files"
        private const val URL_DRIVE_UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        private const val NOMBRE_ARCHIVO_SYNC = "contaapp_sync_v1.json"
        private const val BOUNDARY = "contaapp_sync_boundary"
        private const val HTTP_UNAUTHORIZED = 401
        private const val TIMEOUT_CONEXION_MS = 15_000
        private const val TIMEOUT_LECTURA_MS = 20_000
    }
}
