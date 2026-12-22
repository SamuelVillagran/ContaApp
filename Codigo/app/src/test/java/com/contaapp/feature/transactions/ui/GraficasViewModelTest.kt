package com.contaapp.feature.transactions.ui

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.EstadoSesionLocal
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GraficasViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeTransaccionRepository(iniciales: List<Transaccion>) : TransaccionRepository {
        private val flujo = MutableStateFlow(iniciales)
        override fun observarDelMes(mes: Int, anio: Int, perfilId: UUID?): Flow<List<Transaccion>> = flujo
        override fun observarTodas(): Flow<List<Transaccion>> = flujo
        override fun observarPorId(id: UUID): Flow<Transaccion?> = flowOf(null)
        override suspend fun guardar(transaccion: Transaccion) = Unit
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
    fun `calcula serie 12 meses, tasa de ahorro, filtro de perfil y desglose por tipo`() = runTest {
        val movimientos = listOf(
            Transaccion(
                descripcion = "Sueldo",
                montoCentavos = 100_000_000L,
                tipo = TipoMovimiento.INGRESO,
                fecha = Instant.parse("2026-01-10T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_INGRESO_SUELDO_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
            ),
            Transaccion(
                descripcion = "Arriendo",
                montoCentavos = 40_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2026-01-15T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
            ),
            Transaccion(
                descripcion = "Nube",
                montoCentavos = 20_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2026-03-05T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID,
                perfilId = DatosInicialesDb.PERFIL_EMPRESA_ID,
                metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
            ),
        )

        val vm = GraficasViewModel(
            transaccionRepository = FakeTransaccionRepository(movimientos),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        val state = vm.graficasState.value
        assertEquals(12, state.evolucionMensual.size)
        assertEquals(100_000_000L, state.totalIngresosCentavos)
        assertEquals(60_000_000L, state.totalGastosCentavos)
        assertEquals(40_000_000L, state.balanceNetoCentavos)
        assertEquals(40, state.tasaAhorroPorcentaje)
        assertEquals(listOf("Casa", "Empresa"), state.desgloseCategorias.map { it.nombre })
        assertEquals(100, state.desgloseCategorias.sumOf { it.porcentaje })

        vm.seleccionarTipoDesglose(TipoMovimiento.INGRESO)
        assertEquals(listOf("Sueldo"), vm.graficasState.value.desgloseCategorias.map { it.nombre })

        vm.seleccionarFiltroPerfil(DatosInicialesDb.PERFIL_EMPRESA_ID)
        assertEquals(20_000_000L, vm.graficasState.value.totalGastosCentavos)
        assertEquals(0L, vm.graficasState.value.totalIngresosCentavos)
    }
}
