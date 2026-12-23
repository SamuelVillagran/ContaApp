package com.contaapp.feature.sync.domain

class TokenExpiradoException(
    mensaje: String = "El token de Google expiró",
) : Exception(mensaje)

data class SnapshotRemotoDrive(
    val fileId: String,
    val contenidoJson: String,
)

data class ResumenSincronizacion(
    val correoCuenta: String,
    val sincronizadoEnMs: Long,
    val registrosSubidos: Int,
    val registrosDescargados: Int,
)

interface FuenteDatosLocalSync {
    suspend fun leerSnapshotLocal(): SnapshotSincronizacion
    suspend fun aplicarSnapshotSincronizado(snapshot: SnapshotSincronizacion)
    suspend fun contarCambiosPendientes(): Int
}

interface ClienteNubeDrive {
    suspend fun obtenerCorreoCuenta(accessToken: String): Result<String>
    suspend fun descargarSnapshot(accessToken: String): Result<SnapshotRemotoDrive?>
    suspend fun subirSnapshot(
        accessToken: String,
        fileIdExistente: String?,
        contenidoJson: String,
    ): Result<String>
}
