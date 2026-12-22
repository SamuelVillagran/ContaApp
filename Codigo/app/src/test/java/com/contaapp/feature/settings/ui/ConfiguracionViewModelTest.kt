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
        override fun vincularCuentaGoogle(correo: String?) = Unit
        override fun registrarSincronizacion(timestampMs: Long) = Unit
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
}
