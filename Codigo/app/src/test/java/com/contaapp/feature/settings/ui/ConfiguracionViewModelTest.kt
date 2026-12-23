package com.contaapp.feature.settings.ui

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.EstadoSesionLocal
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.feature.sync.domain.ClienteNubeDrive
import com.contaapp.feature.sync.domain.FuenteDatosLocalSync
import com.contaapp.feature.sync.domain.PerfilSyncDto
import com.contaapp.feature.sync.domain.SincronizadorCuentaGoogle
import com.contaapp.feature.sync.domain.SnapshotRemotoDrive
import com.contaapp.feature.sync.domain.SnapshotSincronizacion
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConfiguracionViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeCatalogoRepository : CatalogoRepository {
        val perfiles = MutableStateFlow(DatosInicialesDb.perfiles)
        val categorias = MutableStateFlow(DatosInicialesDb.categorias)
        val metodos = MutableStateFlow(DatosInicialesDb.metodosPago)

        override fun observarPerfiles(): Flow<List<Perfil>> = perfiles
        override fun observarTodosPerfiles(): Flow<List<Perfil>> = perfiles
        override fun observarCategorias(): Flow<List<Categoria>> = categorias
        override fun observarTodasCategorias(): Flow<List<Categoria>> = categorias
        override fun observarMetodosPago(): Flow<List<MetodoPago>> = metodos
        override fun observarTodosMetodosPago(): Flow<List<MetodoPago>> = metodos
        override suspend fun asegurarDatosIniciales() = Unit

        override suspend fun guardarPerfil(perfil: Perfil) {
            perfiles.value = (perfiles.value.filterNot { it.id == perfil.id } + perfil).sortedBy { it.nombre }
        }
        override suspend fun eliminarPerfil(id: UUID) {
            perfiles.value = perfiles.value.filterNot { it.id == id }
        }
        override suspend fun guardarCategoria(categoria: Categoria) {
            categorias.value = (categorias.value.filterNot { it.id == categoria.id } + categoria).sortedBy { it.nombre }
        }
        override suspend fun eliminarCategoria(id: UUID) {
            categorias.value = categorias.value.filterNot { it.id == id }
        }
        override suspend fun guardarMetodoPago(metodoPago: MetodoPago) {
            metodos.value = (metodos.value.filterNot { it.id == metodoPago.id } + metodoPago).sortedBy { it.nombre }
        }
        override suspend fun eliminarMetodoPago(id: UUID) {
            metodos.value = metodos.value.filterNot { it.id == id }
        }
    }

    private class FakeSesionLocalRepository : SesionLocalRepository {
        private val _estado = MutableStateFlow(EstadoSesionLocal(perfilActivoId = DatosInicialesDb.PERFIL_EMPRESA_ID))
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

    private class FakeFuenteSync(var pendientes: Int = 2) : FuenteDatosLocalSync {
        var snapshot = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 100L)),
        )
        override suspend fun leerSnapshotLocal(): SnapshotSincronizacion = snapshot
        override suspend fun aplicarSnapshotSincronizado(snapshot: SnapshotSincronizacion) {
            this.snapshot = snapshot
            pendientes = 0
        }
        override suspend fun contarCambiosPendientes(): Int = pendientes
    }

    private class FakeClienteDrive(
        var fallo: Throwable? = null,
    ) : ClienteNubeDrive {
        override suspend fun obtenerCorreoCuenta(accessToken: String): Result<String> =
            fallo?.let { Result.failure(it) } ?: Result.success("usuario@gmail.com")
        override suspend fun descargarSnapshot(accessToken: String): Result<SnapshotRemotoDrive?> =
            fallo?.let { Result.failure(it) } ?: Result.success(null)
        override suspend fun subirSnapshot(
            accessToken: String,
            fileIdExistente: String?,
            contenidoJson: String,
        ): Result<String> = fallo?.let { Result.failure(it) } ?: Result.success("file-1")
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `gestiona perfiles, valida duplicados, resetea perfil activo al borrar y protege el ultimo`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val sesion = FakeSesionLocalRepository()
        val vm = ConfiguracionViewModel(catalogo, sesion, "Documents/ContaApp")

        // Duplicado rechazado
        vm.guardarPerfil(null, "personal", TipoPerfil.PERSONAL, "COP")
        assertNotNull(vm.configuracionState.value.mensajeError)
        vm.limpiarError()

        // Alta válida
        vm.guardarPerfil(null, "Hogar", TipoPerfil.PERSONAL, "USD")
        assertNull(vm.configuracionState.value.mensajeError)
        assertEquals(3, vm.configuracionState.value.perfiles.size)

        // Borrar perfil activo resetea sesionLocalRepository
        vm.eliminarPerfil(DatosInicialesDb.PERFIL_EMPRESA_ID)
        assertNull(sesion.estadoSesion.value.perfilActivoId)

        // Borrar otro deja 1, y el último no puede borrarse
        val hogar = catalogo.perfiles.value.first { it.nombre == "Hogar" }
        vm.eliminarPerfil(hogar.id)
        vm.eliminarPerfil(DatosInicialesDb.PERFIL_PERSONAL_ID)
        assertEquals("Debe quedar al menos un perfil activo", vm.configuracionState.value.mensajeError)
        assertEquals(1, catalogo.perfiles.value.size)
    }

    @Test
    fun `gestiona categorias y metodos de pago bloqueando duplicados y borrado del ultimo`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val sesion = FakeSesionLocalRepository()
        val vm = ConfiguracionViewModel(catalogo, sesion, "Documents/ContaApp")

        vm.guardarCategoria(null, "Salud", TipoMovimiento.EGRESO, "#34D399")
        assertEquals(5, vm.configuracionState.value.categoriasGasto.size)

        vm.guardarCategoria(null, "salud", TipoMovimiento.EGRESO, "#34D399")
        assertEquals("Ya existe una categoría con ese nombre", vm.configuracionState.value.mensajeError)
        vm.limpiarError()

        vm.guardarMetodoPago(null, "Nequi")
        assertEquals(4, vm.configuracionState.value.metodosPago.size)
        vm.guardarMetodoPago(null, "nequi")
        assertEquals("Ya existe un método de pago con ese nombre", vm.configuracionState.value.mensajeError)
        vm.limpiarError()

        catalogo.metodos.value.dropLast(1).forEach { vm.eliminarMetodoPago(it.id) }
        vm.eliminarMetodoPago(catalogo.metodos.value.single().id)
        assertEquals("Debe quedar al menos un método de pago activo", vm.configuracionState.value.mensajeError)
        assertEquals(1, catalogo.metodos.value.size)
    }

    @Test
    fun `sincroniza cuenta Google actualiza estado y desvincula correctamente`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val sesion = FakeSesionLocalRepository()
        val fuente = FakeFuenteSync(pendientes = 2)
        val nube = FakeClienteDrive()
        val sincronizador = SincronizadorCuentaGoogle(fuente, nube, sesion, reloj = { 42_000L })
        val vm = ConfiguracionViewModel(
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            rutaExportaciones = "Documents/ContaApp",
            sincronizadorCuentaGoogle = sincronizador,
            fuenteDatosLocalSync = fuente,
            ioDispatcher = testDispatcher,
        )

        assertEquals(2, vm.configuracionState.value.cambiosPendientesSync)

        vm.iniciarSincronizacionConToken(accessToken = "tok", correo = "maria@gmail.com")

        assertEquals("maria@gmail.com", vm.configuracionState.value.cuentaGoogleVinculada)
        assertEquals(42_000L, vm.configuracionState.value.ultimaSincronizacionMs)
        assertEquals(0, vm.configuracionState.value.cambiosPendientesSync)
        assertEquals("Sincronizado: 1 enviados, 0 descargados.", vm.configuracionState.value.mensajeEstadoNube)
        assertNull(vm.configuracionState.value.mensajeError)

        vm.desvincularCuentaGoogle()

        assertNull(vm.configuracionState.value.cuentaGoogleVinculada)
        assertNull(vm.configuracionState.value.ultimaSincronizacionMs)
        assertEquals(
            "Cuenta de Google desvinculada. Tus datos locales se conservan.",
            vm.configuracionState.value.mensajeEstadoNube,
        )
    }

    @Test
    fun `reporta error cuando falla sincronizacion con Google Drive`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val sesion = FakeSesionLocalRepository()
        val fuente = FakeFuenteSync(pendientes = 1)
        val nube = FakeClienteDrive(fallo = IllegalStateException("Sin red"))
        val sincronizador = SincronizadorCuentaGoogle(fuente, nube, sesion)
        val vm = ConfiguracionViewModel(
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            rutaExportaciones = "Documents/ContaApp",
            sincronizadorCuentaGoogle = sincronizador,
            fuenteDatosLocalSync = fuente,
            ioDispatcher = testDispatcher,
        )

        vm.iniciarSincronizacionConToken(accessToken = "tok", correo = "maria@gmail.com")

        assertEquals("Sin red", vm.configuracionState.value.mensajeError)
        assertNull(vm.configuracionState.value.cuentaGoogleVinculada)
    }
}
