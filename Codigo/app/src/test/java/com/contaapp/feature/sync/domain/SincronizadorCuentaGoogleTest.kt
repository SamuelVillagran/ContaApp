package com.contaapp.feature.sync.domain

import com.contaapp.core.domain.repository.EstadoSesionLocal
import com.contaapp.core.domain.repository.SesionLocalRepository
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SincronizadorCuentaGoogleTest {

    private class FakeFuenteLocal(
        var snapshot: SnapshotSincronizacion = SnapshotSincronizacion(),
    ) : FuenteDatosLocalSync {
        var aplicado: SnapshotSincronizacion? = null
        var pendientes: Int = 0

        override suspend fun leerSnapshotLocal(): SnapshotSincronizacion = snapshot
        override suspend fun aplicarSnapshotSincronizado(snapshot: SnapshotSincronizacion) {
            aplicado = snapshot
            this.snapshot = snapshot
            pendientes = 0
        }
        override suspend fun contarCambiosPendientes(): Int = pendientes
    }

    private class FakeClienteNubeDrive : ClienteNubeDrive {
        var correoRespuesta: Result<String> = Result.success("usuario@gmail.com")
        var descargaRespuesta: Result<SnapshotRemotoDrive?> = Result.success(null)
        var subidaRespuesta: Result<String> = Result.success("file-123")
        var ultimoFileIdSubida: String? = "no-llamado"
        var ultimoJsonSubido: String? = null
        var llamoObtenerCorreo: Boolean = false

        override suspend fun obtenerCorreoCuenta(accessToken: String): Result<String> {
            llamoObtenerCorreo = true
            return correoRespuesta
        }

        override suspend fun descargarSnapshot(accessToken: String): Result<SnapshotRemotoDrive?> =
            descargaRespuesta

        override suspend fun subirSnapshot(
            accessToken: String,
            fileIdExistente: String?,
            contenidoJson: String,
        ): Result<String> {
            ultimoFileIdSubida = fileIdExistente
            ultimoJsonSubido = contenidoJson
            return subidaRespuesta
        }
    }

    private class FakeSesionLocal : SesionLocalRepository {
        private val _estado = MutableStateFlow(EstadoSesionLocal())
        override val estadoSesion: StateFlow<EstadoSesionLocal> = _estado.asStateFlow()

        override fun actualizarPerfilActivo(perfilId: UUID?) {
            _estado.value = _estado.value.copy(perfilActivoId = perfilId)
        }

        override fun vincularCuentaGoogle(correo: String?) {
            _estado.value = _estado.value.copy(
                cuentaGoogleVinculada = correo,
                ultimaSincronizacionMs = if (correo == null) null else _estado.value.ultimaSincronizacionMs,
            )
        }

        override fun registrarSincronizacion(timestampMs: Long) {
            _estado.value = _estado.value.copy(ultimaSincronizacionMs = timestampMs)
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `primera sincronizacion sin archivo remoto crea respaldo y vincula cuenta`() = runTest {
        val local = FakeFuenteLocal(
            SnapshotSincronizacion(
                perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 100L)),
            ),
        )
        val nube = FakeClienteNubeDrive()
        val sesion = FakeSesionLocal()
        val sync = SincronizadorCuentaGoogle(local, nube, sesion, reloj = { 9_000L })

        val result = sync.sincronizarConToken(accessToken = "token-1", correoConocido = "ana@gmail.com")

        assertTrue(result.isSuccess)
        val resumen = result.getOrThrow()
        assertEquals("ana@gmail.com", resumen.correoCuenta)
        assertEquals(9_000L, resumen.sincronizadoEnMs)
        assertEquals(1, resumen.registrosSubidos)
        assertEquals(0, resumen.registrosDescargados)
        assertNull(nube.ultimoFileIdSubida)
        assertTrue(!nube.llamoObtenerCorreo)
        assertEquals("ana@gmail.com", sesion.estadoSesion.value.cuentaGoogleVinculada)
        assertEquals(9_000L, sesion.estadoSesion.value.ultimaSincronizacionMs)
    }

    @Test
    fun `sincronizacion posterior fusiona y actualiza fileId existente resolviendo correo`() = runTest {
        val remotoSnapshot = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p2", "Empresa", "EMPRESA", "COP", actualizadoEn = 500L)),
        )
        val remotoJson = json.encodeToString(SnapshotSincronizacion.serializer(), remotoSnapshot)
        val local = FakeFuenteLocal(
            SnapshotSincronizacion(
                perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 100L)),
            ),
        )
        val nube = FakeClienteNubeDrive().apply {
            correoRespuesta = Result.success("carlos@gmail.com")
            descargaRespuesta = Result.success(SnapshotRemotoDrive("file-abc", remotoJson))
        }
        val sesion = FakeSesionLocal()
        val sync = SincronizadorCuentaGoogle(local, nube, sesion, reloj = { 12_000L })

        val result = sync.sincronizarConToken(accessToken = "token-2", correoConocido = null)

        assertTrue(result.isSuccess)
        assertTrue(nube.llamoObtenerCorreo)
        assertEquals("file-abc", nube.ultimoFileIdSubida)
        assertEquals(listOf("p1", "p2"), local.aplicado?.perfiles?.map { it.id })
        assertEquals("carlos@gmail.com", sesion.estadoSesion.value.cuentaGoogleVinculada)
        assertEquals(12_000L, sesion.estadoSesion.value.ultimaSincronizacionMs)
    }

    @Test
    fun `propaga TokenExpiradoException sin modificar sesion ni base local`() = runTest {
        val local = FakeFuenteLocal()
        val nube = FakeClienteNubeDrive().apply {
            descargaRespuesta = Result.failure(TokenExpiradoException())
        }
        val sesion = FakeSesionLocal()
        val sync = SincronizadorCuentaGoogle(local, nube, sesion)

        val result = sync.sincronizarConToken(accessToken = "expirado", correoConocido = "ana@gmail.com")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is TokenExpiradoException)
        assertNull(local.aplicado)
        assertNull(sesion.estadoSesion.value.cuentaGoogleVinculada)
        assertNull(sesion.estadoSesion.value.ultimaSincronizacionMs)
    }

    @Test
    fun `desvincularCuenta limpia correo y ultima sincronizacion`() = runTest {
        val sesion = FakeSesionLocal()
        sesion.vincularCuentaGoogle("ana@gmail.com")
        sesion.registrarSincronizacion(5_000L)
        val sync = SincronizadorCuentaGoogle(FakeFuenteLocal(), FakeClienteNubeDrive(), sesion)

        sync.desvincularCuenta()

        assertNull(sesion.estadoSesion.value.cuentaGoogleVinculada)
        assertNull(sesion.estadoSesion.value.ultimaSincronizacionMs)
    }
}
