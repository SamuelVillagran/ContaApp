package com.contaapp.core.domain.repository

import java.util.UUID
import kotlinx.coroutines.flow.StateFlow

data class EstadoSesionLocal(
    val perfilActivoId: UUID? = null,
    val cuentaGoogleVinculada: String? = null,
    val ultimaSincronizacionMs: Long? = null,
)

interface SesionLocalRepository {
    val estadoSesion: StateFlow<EstadoSesionLocal>
    fun actualizarPerfilActivo(perfilId: UUID?)
    fun vincularCuentaGoogle(correo: String?)
    fun registrarSincronizacion(timestampMs: Long)
}
