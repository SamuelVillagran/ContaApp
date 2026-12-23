package com.contaapp.feature.sync.data

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.tasks.await

sealed interface ResultadoAutorizacionGoogle {
    data class Autorizado(
        val accessToken: String,
        val correo: String?,
    ) : ResultadoAutorizacionGoogle

    data class RequiereConsentimiento(
        val intentSender: IntentSender,
    ) : ResultadoAutorizacionGoogle

    data class Error(
        val mensaje: String,
    ) : ResultadoAutorizacionGoogle
}

class AutorizadorGoogleDrive(
    context: Context,
) {
    private val appContext = context.applicationContext

    suspend fun solicitarAutorizacion(correoCuenta: String? = null): ResultadoAutorizacionGoogle {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(SCOPES)
            val correoLimpio = correoCuenta?.trim()?.takeIf { it.isNotEmpty() }
            if (correoLimpio != null) {
                builder.setAccount(Account(correoLimpio, TIPO_CUENTA_GOOGLE))
            }

            val resultado = Identity.getAuthorizationClient(appContext)
                .authorize(builder.build())
                .await()

            mapearResultado(resultado)
        } catch (error: ApiException) {
            ResultadoAutorizacionGoogle.Error(traducirErrorApi(error))
        } catch (error: Exception) {
            ResultadoAutorizacionGoogle.Error(
                error.message ?: "No se pudo iniciar la autorización con Google.",
            )
        }
    }

    fun extraerResultadoDesdeIntent(intent: Intent): ResultadoAutorizacionGoogle {
        return try {
            val resultado = Identity.getAuthorizationClient(appContext)
                .getAuthorizationResultFromIntent(intent)
            mapearResultado(resultado)
        } catch (error: ApiException) {
            ResultadoAutorizacionGoogle.Error(traducirErrorApi(error))
        } catch (error: Exception) {
            ResultadoAutorizacionGoogle.Error(
                error.message ?: "No se pudo leer la respuesta de Google.",
            )
        }
    }

    suspend fun limpiarTokenCache(token: String) {
        if (token.isBlank()) return
        runCatching {
            val request = ClearTokenRequest.builder()
                .setToken(token)
                .build()
            Identity.getAuthorizationClient(appContext)
                .clearToken(request)
                .await()
        }
    }

    suspend fun revocarAcceso(correoCuenta: String?) {
        val correoLimpio = correoCuenta?.trim()?.takeIf { it.isNotEmpty() } ?: return
        runCatching {
            val request = RevokeAccessRequest.builder()
                .setAccount(Account(correoLimpio, TIPO_CUENTA_GOOGLE))
                .setScopes(SCOPES)
                .build()
            Identity.getAuthorizationClient(appContext)
                .revokeAccess(request)
                .await()
        }
    }

    private fun mapearResultado(resultado: AuthorizationResult): ResultadoAutorizacionGoogle {
        val pendingIntent = resultado.pendingIntent
        if (resultado.hasResolution() && pendingIntent != null) {
            return ResultadoAutorizacionGoogle.RequiereConsentimiento(pendingIntent.intentSender)
        }
        val token = resultado.accessToken
        if (!token.isNullOrBlank()) {
            return ResultadoAutorizacionGoogle.Autorizado(
                accessToken = token,
                correo = extraerCorreoOpcional(resultado),
            )
        }
        return ResultadoAutorizacionGoogle.Error("Google no devolvió un token de acceso válido.")
    }

    @Suppress("DEPRECATION")
    private fun extraerCorreoOpcional(resultado: AuthorizationResult): String? {
        return runCatching {
            resultado.toGoogleSignInAccount()?.email?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun traducirErrorApi(error: ApiException): String {
        return when (error.statusCode) {
            CommonStatusCodes.DEVELOPER_ERROR ->
                "Falta configurar la app en Google Cloud Console (OAuth Android con SHA-1 y Drive API)."

            CommonStatusCodes.NETWORK_ERROR ->
                "Sin conexión a internet para conectar con Google."

            CommonStatusCodes.CANCELED ->
                "Conexión con Google cancelada."

            else ->
                "No se pudo autorizar con Google (${error.statusCode})."
        }
    }

    companion object {
        private const val TIPO_CUENTA_GOOGLE = "com.google"
        private const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        private const val SCOPE_USER_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        val SCOPES: List<Scope> = listOf(
            Scope(SCOPE_DRIVE_APPDATA),
            Scope(SCOPE_USER_EMAIL),
        )
    }
}
