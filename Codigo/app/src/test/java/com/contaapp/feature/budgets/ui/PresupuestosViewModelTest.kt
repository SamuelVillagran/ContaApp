package com.contaapp.feature.budgets.ui

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.EstadoSesionLocal
import com.contaapp.core.domain.repository.PresupuestoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PresupuestosViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakePresupuestoRepository : PresupuestoRepository {
        val datos = MutableStateFlow<List<Presupuesto>>(emptyList())
        override fun observarPorPeriodo(mes: Int, anio: Int): Flow<List<Presupuesto>> =
            datos.map { lista -> lista.filter { it.mes == mes && it.anio == anio } }
        override suspend fun guardar(presupuesto: Presupuesto) {
            datos.value = datos.value.filterNot { it.id == presupuesto.id } + presupuesto
        }
        override suspend fun eliminar(id: UUID) {
            datos.value = datos.value.filterNot { it.id == id }
        }
    }

    private class FakeTransaccionRepository : TransaccionRepository {
        val datos = MutableStateFlow<List<Transaccion>>(emptyList())
        override fun observarDelMes(mes: Int, anio: Int, perfilId: UUID?): Flow<List<Transaccion>> =
            datos.map { lista ->
                lista.filter {
                    val fecha = it.fecha.atZone(ZoneOffset.UTC)
                    fecha.year == anio && fecha.monthValue == mes
                }
            }
        override fun observarTodas(): Flow<List<Transaccion>> = datos
        override fun observarPorId(id: UUID): Flow<Transaccion?> = flowOf(null)
        override suspend fun guardar(transaccion: Transaccion) {
            datos.value = datos.value + transaccion
        }
        override suspend fun eliminar(id: UUID) = Unit
    }

    private class FakeCatalogoRepository : CatalogoRepository {
        override fun observarPerfiles(): Flow<List<Perfil>> = flowOf(DatosInicialesDb.perfiles)
        override fun observarTodosPerfiles(): Flow<List<Perfil>> = flowOf(DatosInicialesDb.perfiles)
        override fun observarCategorias(): Flow<List<Categoria>> = flowOf(DatosInicialesDb.categorias)
        override fun observarTodasCategorias(): Flow<List<Categoria>> = flowOf(DatosInicialesDb.categorias)
        override fun observarMetodosPago(): Flow<List<MetodoPago>> = flowOf(DatosInicialesDb.metodosPago)
        override fun observarTodosMetodosPago(): Flow<List<MetodoPago>> = flowOf(DatosInicialesDb.metodosPago)
        override suspend fun asegurarDatosIniciales() = Unit
        override suspend fun guardarPerfil(perfil: Perfil) = Unit
        override suspend fun eliminarPerfil(id: UUID) = Unit
        override suspend fun guardarCategoria(categoria: Categoria) = Unit
        override suspend fun eliminarCategoria(id: UUID) = Unit
        override suspend fun guardarMetodoPago(metodoPago: MetodoPago) = Unit
        override suspend fun eliminarMetodoPago(id: UUID) = Unit
    }

    private class FakeSesionLocalRepository : SesionLocalRepository {
        private val _estado = MutableStateFlow(EstadoSesionLocal())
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
    fun `calcula gastado vs limite, detecta excedido y bloquea duplicados`() = runTest {
        val presupuestoRepo = FakePresupuestoRepository()
        val transaccionRepo = FakeTransaccionRepository()
        transaccionRepo.guardar(
            Transaccion(
                descripcion = "Mercado grande",
                montoCentavos = 60_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2026-12-10T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
            ),
        )

        val vm = PresupuestosViewModel(
            presupuestoRepository = presupuestoRepo,
            transaccionRepository = transaccionRepo,
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
        )

        vm.abrirNuevoPresupuesto()
        vm.guardarPresupuesto(
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            limiteTexto = "500.000",
        )

        val state = vm.presupuestosState.value
        assertEquals(1, state.presupuestos.size)
        val item = state.presupuestos.single()
        assertEquals(50_000_000L, item.limiteCentavos)
        assertEquals(60_000_000L, item.gastadoCentavos)
        assertTrue(item.excedido)
        assertEquals(120, item.porcentaje)

        // Duplicado en el mismo periodo
        vm.abrirNuevoPresupuesto()
        vm.guardarPresupuesto(
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            limiteTexto = "700.000",
        )
        assertNotNull(vm.presupuestosState.value.errorDialogo)
        assertEquals(1, presupuestoRepo.datos.value.size)

        // Editar el mismo presupuesto sí funciona
        vm.abrirEditarPresupuesto(item)
        vm.guardarPresupuesto(
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            limiteTexto = "800.000",
        )
        assertNull(vm.presupuestosState.value.errorDialogo)
        assertFalse(vm.presupuestosState.value.presupuestos.single().excedido)

        // Navegar de mes y eliminar
        vm.mesAnterior()
        assertEquals(11, vm.presupuestosState.value.mes)
        assertTrue(vm.presupuestosState.value.presupuestos.isEmpty())

        vm.mesSiguiente()
        assertEquals(12, vm.presupuestosState.value.mes)
        vm.eliminarPresupuesto(item.id)
        assertTrue(vm.presupuestosState.value.presupuestos.isEmpty())
    }
}
