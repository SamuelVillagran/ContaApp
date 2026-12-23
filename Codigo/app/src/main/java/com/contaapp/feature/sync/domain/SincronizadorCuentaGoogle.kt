package com.contaapp.feature.sync.domain

import com.contaapp.core.domain.repository.SesionLocalRepository
import kotlinx.serialization.json.Json

class SincronizadorCuentaGoogle(
    private val fuenteLocal: FuenteDatosLocalSync,
    private val clienteNube: ClienteNubeDrive,
    private val sesionLocalRepository: SesionLocalRepository,
    private val motorFusion: MotorFusionSincronizacion = MotorFusionSincronizacion(),
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun sincronizarConToken(
        accessToken: String,
        correoConocido: String? = null,
    ): Result<ResumenSincronizacion> {
        val correo = correoConocido?.trim()?.takeIf { it.isNotEmpty() }
            ?: clienteNube.obtenerCorreoCuenta(accessToken).getOrElse { return Result.failure(it) }

        val snapshotLocal = fuenteLocal.leerSnapshotLocal()
        val remotoDrive = clienteNube.descargarSnapshot(accessToken)
            .getOrElse { return Result.failure(it) }

        val snapshotRemoto = if (remotoDrive != null && remotoDrive.contenidoJson.isNotBlank()) {
            runCatching {
                json.decodeFromString(SnapshotSincronizacion.serializer(), remotoDrive.contenidoJson)
            }.getOrElse {
                return Result.failure(
                    IllegalStateException("El respaldo en Google Drive tiene un formato inválido o dañado."),
                )
            }
        } else {
            null
        }

        val ahora = reloj()
        val fusion = motorFusion.fusionar(
            local = snapshotLocal,
            remoto = snapshotRemoto,
            ahoraMs = ahora,
        )

        val jsonFinal = json.encodeToString(SnapshotSincronizacion.serializer(), fusion.snapshotFinal)
        clienteNube.subirSnapshot(
            accessToken = accessToken,
            fileIdExistente = remotoDrive?.fileId,
            contenidoJson = jsonFinal,
        ).getOrElse { return Result.failure(it) }

        fuenteLocal.aplicarSnapshotSincronizado(fusion.snapshotFinal)
        sesionLocalRepository.vincularCuentaGoogle(correo)
        sesionLocalRepository.registrarSincronizacion(ahora)

        return Result.success(
            ResumenSincronizacion(
                correoCuenta = correo,
                sincronizadoEnMs = ahora,
                registrosSubidos = fusion.registrosSubidos,
                registrosDescargados = fusion.registrosDescargados,
            ),
        )
    }

    fun desvincularCuenta() {
        sesionLocalRepository.vincularCuentaGoogle(null)
    }
}
