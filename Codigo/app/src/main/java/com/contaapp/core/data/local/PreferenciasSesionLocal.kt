package com.contaapp.core.data.local

import android.content.Context
import android.content.SharedPreferences
import com.contaapp.core.domain.repository.EstadoSesionLocal
import com.contaapp.core.domain.repository.SesionLocalRepository
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferenciasSesionLocal(
    context: Context,
) : SesionLocalRepository {

    private val preferencias: SharedPreferences = context.applicationContext
        .getSharedPreferences(NOMBRE_ARCHIVO_PREFERENCIAS, Context.MODE_PRIVATE)

    private val _estadoSesion = MutableStateFlow(leerEstadoInicial())
    override val estadoSesion: StateFlow<EstadoSesionLocal> = _estadoSesion.asStateFlow()

    override fun actualizarPerfilActivo(perfilId: UUID?) {
        preferencias.edit().apply {
            if (perfilId == null) {
                remove(CLAVE_PERFIL_ACTIVO_ID)
            } else {
                putString(CLAVE_PERFIL_ACTIVO_ID, perfilId.toString())
            }
            apply()
        }
        _estadoSesion.value = _estadoSesion.value.copy(perfilActivoId = perfilId)
    }

    override fun vincularCuentaGoogle(correo: String?) {
        val correoNormalizado = correo?.trim()?.takeIf { it.isNotEmpty() }
        preferencias.edit().apply {
            if (correoNormalizado == null) {
                remove(CLAVE_CUENTA_GOOGLE)
                remove(CLAVE_ULTIMA_SINCRONIZACION_MS)
            } else {
                putString(CLAVE_CUENTA_GOOGLE, correoNormalizado)
            }
            apply()
        }
        _estadoSesion.value = _estadoSesion.value.copy(
            cuentaGoogleVinculada = correoNormalizado,
            ultimaSincronizacionMs = if (correoNormalizado == null) null else _estadoSesion.value.ultimaSincronizacionMs,
        )
    }

    override fun registrarSincronizacion(timestampMs: Long) {
        preferencias.edit()
            .putLong(CLAVE_ULTIMA_SINCRONIZACION_MS, timestampMs)
            .apply()
        _estadoSesion.value = _estadoSesion.value.copy(ultimaSincronizacionMs = timestampMs)
    }

    private fun leerEstadoInicial(): EstadoSesionLocal {
        val perfilActivoId = preferencias.getString(CLAVE_PERFIL_ACTIVO_ID, null)
            ?.let { valor -> runCatching { UUID.fromString(valor) }.getOrNull() }
        val cuentaGoogle = preferencias.getString(CLAVE_CUENTA_GOOGLE, null)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val ultimaSync = if (preferencias.contains(CLAVE_ULTIMA_SINCRONIZACION_MS)) {
            preferencias.getLong(CLAVE_ULTIMA_SINCRONIZACION_MS, 0L)
        } else {
            null
        }
        return EstadoSesionLocal(
            perfilActivoId = perfilActivoId,
            cuentaGoogleVinculada = cuentaGoogle,
            ultimaSincronizacionMs = ultimaSync,
        )
    }

    companion object {
        private const val NOMBRE_ARCHIVO_PREFERENCIAS = "contaapp_sesion_local"
        private const val CLAVE_PERFIL_ACTIVO_ID = "perfil_activo_id"
        private const val CLAVE_CUENTA_GOOGLE = "cuenta_google_vinculada"
        private const val CLAVE_ULTIMA_SINCRONIZACION_MS = "ultima_sincronizacion_ms"
    }
}
