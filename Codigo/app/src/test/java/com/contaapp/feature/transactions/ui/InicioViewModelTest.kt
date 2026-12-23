package com.contaapp.feature.transactions.ui

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.data.storage.AlmacenamientoComprobantes
import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.BorradorVozRepository
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.EstadoSesionLocal
import com.contaapp.core.domain.repository.ExportadorExcel
import com.contaapp.core.domain.repository.ImportadorExcel
import com.contaapp.core.domain.repository.ResultadoExportacion
import com.contaapp.core.domain.repository.ResultadoImportacion
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import com.contaapp.feature.voice.domain.ReconocedorOcr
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeCatalogoRepository : CatalogoRepository {
        val perfiles = MutableStateFlow<List<Perfil>>(emptyList())
        val todosPerfiles = MutableStateFlow<List<Perfil>>(emptyList())
        val categorias = MutableStateFlow<List<Categoria>>(emptyList())
        val todasCategorias = MutableStateFlow<List<Categoria>>(emptyList())
        val metodosPago = MutableStateFlow<List<MetodoPago>>(emptyList())
        val todosMetodosPago = MutableStateFlow<List<MetodoPago>>(emptyList())
        var llamadasSeed = 0

        override fun observarPerfiles(): Flow<List<Perfil>> = perfiles
        override fun observarTodosPerfiles(): Flow<List<Perfil>> = todosPerfiles
        override fun observarCategorias(): Flow<List<Categoria>> = categorias
        override fun observarTodasCategorias(): Flow<List<Categoria>> = todasCategorias
        override fun observarMetodosPago(): Flow<List<MetodoPago>> = metodosPago
        override fun observarTodosMetodosPago(): Flow<List<MetodoPago>> = todosMetodosPago

        override suspend fun asegurarDatosIniciales() {
            llamadasSeed++
            if (perfiles.value.isEmpty()) {
                perfiles.value = DatosInicialesDb.perfiles
                todosPerfiles.value = DatosInicialesDb.perfiles
            }
            if (categorias.value.isEmpty()) {
                categorias.value = DatosInicialesDb.categorias
                todasCategorias.value = DatosInicialesDb.categorias
            }
            if (metodosPago.value.isEmpty()) {
                metodosPago.value = DatosInicialesDb.metodosPago
                todosMetodosPago.value = DatosInicialesDb.metodosPago
            }
        }

        override suspend fun guardarPerfil(perfil: Perfil) {
            perfiles.value = (perfiles.value.filterNot { it.id == perfil.id } + perfil).sortedBy { it.nombre }
            todosPerfiles.value = (todosPerfiles.value.filterNot { it.id == perfil.id } + perfil).sortedBy { it.nombre }
        }

        override suspend fun eliminarPerfil(id: UUID) {
            perfiles.value = perfiles.value.filterNot { it.id == id }
        }

        override suspend fun guardarCategoria(categoria: Categoria) {
            categorias.value = (categorias.value.filterNot { it.id == categoria.id } + categoria)
                .sortedBy { it.nombre }
            todasCategorias.value = (todasCategorias.value.filterNot { it.id == categoria.id } + categoria)
                .sortedBy { it.nombre }
        }

        override suspend fun eliminarCategoria(id: UUID) {
            categorias.value = categorias.value.filterNot { it.id == id }
        }

        override suspend fun guardarMetodoPago(metodoPago: MetodoPago) {
            metodosPago.value = (metodosPago.value.filterNot { it.id == metodoPago.id } + metodoPago)
                .sortedBy { it.nombre }
            todosMetodosPago.value = (todosMetodosPago.value.filterNot { it.id == metodoPago.id } + metodoPago)
                .sortedBy { it.nombre }
        }

        override suspend fun eliminarMetodoPago(id: UUID) {
            metodosPago.value = metodosPago.value.filterNot { it.id == id }
        }
    }

    private class FakeTransaccionRepository : TransaccionRepository {
        val transacciones = MutableStateFlow<List<Transaccion>>(emptyList())

        override fun observarDelMes(
            mes: Int,
            anio: Int,
            perfilId: UUID?,
        ): Flow<List<Transaccion>> = transacciones.map { lista ->
            lista.filter { tx ->
                val fechaLocal = tx.fecha.atZone(ZoneOffset.UTC)
                fechaLocal.year == anio &&
                    fechaLocal.monthValue == mes &&
                    (perfilId == null || tx.perfilId == perfilId)
            }
        }

        override fun observarTodas(): Flow<List<Transaccion>> = transacciones

        override fun observarPorId(id: UUID): Flow<Transaccion?> =
            transacciones.map { lista -> lista.firstOrNull { it.id == id } }

        override suspend fun guardar(transaccion: Transaccion) {
            transacciones.value = listOf(transaccion) + transacciones.value.filterNot { it.id == transaccion.id }
        }

        override suspend fun eliminar(id: UUID) {
            transacciones.value = transacciones.value.filterNot { it.id == id }
        }
    }

    private class FakeSesionLocalRepository(
        inicial: EstadoSesionLocal = EstadoSesionLocal(),
    ) : SesionLocalRepository {
        private val _estado = MutableStateFlow(inicial)
        override val estadoSesion: StateFlow<EstadoSesionLocal> = _estado.asStateFlow()

        override fun actualizarPerfilActivo(perfilId: UUID?) {
            _estado.value = _estado.value.copy(perfilActivoId = perfilId)
        }

        override fun vincularCuentaGoogle(correo: String?) {
            _estado.value = _estado.value.copy(cuentaGoogleVinculada = correo)
        }

        override fun registrarSincronizacion(timestampMs: Long) {
            _estado.value = _estado.value.copy(ultimaSincronizacionMs = timestampMs)
        }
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
    fun `al iniciar siembra datos iniciales y expone perfiles como filtros`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
        )

        val state = viewModel.inicioState.value
        assertEquals(1, catalogo.llamadasSeed)
        assertFalse(state.cargando)
        assertEquals(12, state.mes)
        assertEquals(2026, state.anio)
        assertEquals(DatosInicialesDb.perfiles.map { it.nombre }, state.filtros.map { it.nombre })
        assertNull(state.filtroPerfilId)
    }

    @Test
    fun `restaura perfilActivoId persistido y lo actualiza al seleccionar filtro`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository(
            EstadoSesionLocal(perfilActivoId = DatosInicialesDb.PERFIL_EMPRESA_ID),
        )

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
        )

        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, viewModel.inicioState.value.filtroPerfilId)

        viewModel.seleccionarFiltroPerfil(DatosInicialesDb.PERFIL_PERSONAL_ID)
        assertEquals(DatosInicialesDb.PERFIL_PERSONAL_ID, sesion.estadoSesion.value.perfilActivoId)
        assertEquals(DatosInicialesDb.PERFIL_PERSONAL_ID, viewModel.inicioState.value.filtroPerfilId)

        viewModel.seleccionarFiltroPerfil(null)
        assertNull(sesion.estadoSesion.value.perfilActivoId)
        assertNull(viewModel.inicioState.value.filtroPerfilId)
    }

    @Test
    fun `cambiar entre gasto e ingreso actualiza categorias segun tipoPermitido`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
        )

        viewModel.abrirNuevoMovimiento()
        val egresoNombres = viewModel.nuevoMovimientoState.value.categorias.map { it.nombre }.toSet()
        assertEquals(
            DatosInicialesDb.categorias.filter { it.tipoPermitido == TipoMovimiento.EGRESO }.map { it.nombre }.toSet(),
            egresoNombres,
        )

        viewModel.cambiarTipo(TipoMovimiento.INGRESO)
        val ingresoNombres = viewModel.nuevoMovimientoState.value.categorias.map { it.nombre }.toSet()
        assertEquals(
            DatosInicialesDb.categorias.filter { it.tipoPermitido == TipoMovimiento.INGRESO }.map { it.nombre }.toSet(),
            ingresoNombres,
        )
        assertTrue(viewModel.nuevoMovimientoState.value.categoriaSeleccionadaId != null)
    }

    @Test
    fun `guardarNuevoMovimiento persiste transaccion y calcula saldo y distribucion sin mezclar tipos`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
        )

        // Registrar ingreso de 100.000
        viewModel.abrirNuevoMovimiento()
        viewModel.cambiarTipo(TipoMovimiento.INGRESO)
        viewModel.cambiarMonto("100.000")
        viewModel.cambiarDescripcion("Sueldo")
        viewModel.guardarNuevoMovimiento()

        // Registrar egreso de 30.000
        viewModel.abrirNuevoMovimiento()
        viewModel.cambiarTipo(TipoMovimiento.EGRESO)
        viewModel.cambiarMonto("30.000")
        viewModel.cambiarDescripcion("Mercado")
        viewModel.seleccionarCategoria(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID)
        viewModel.guardarNuevoMovimiento()

        val state = viewModel.inicioState.value
        assertEquals(2, transacciones.transacciones.value.size)
        assertEquals(2, state.transacciones.size)
        assertEquals(7_000_000L, state.saldoDisponibleCentavos)
        assertFalse(state.mostrarNuevoMovimiento)

        // La distribución prioriza únicamente los egresos cuando existen, sin mezclar ingresos
        assertEquals(1, state.distribucion.size)
        assertEquals("Casa", state.distribucion.single().etiqueta)
        assertEquals(3_000_000L, state.distribucion.single().montoCentavos)
    }

    @Test
    fun `abrirDetalleTransaccion resuelve metadatos y cerrarDetalleTransaccion limpia estado`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()
        val fecha = Instant.parse("2026-12-02T14:30:00Z")
        val existente = Transaccion(
            descripcion = "Arriendo diciembre",
            montoCentavos = 120_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = fecha,
            moneda = "COP",
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
        )
        transacciones.guardar(existente)

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirDetalleTransaccion(existente.id)
        val detalle = viewModel.detalleState.value
        assertEquals(existente.id, detalle?.id)
        assertEquals("Arriendo diciembre", detalle?.descripcion)
        assertEquals("Casa", detalle?.categoriaNombre)
        assertEquals("Personal", detalle?.perfilNombre)
        assertEquals("Transferencia", detalle?.metodoPagoNombre)
        assertEquals("2 Dic 2026 · 14:30", detalle?.fechaFormateada)

        viewModel.cerrarDetalleTransaccion()
        assertNull(viewModel.detalleState.value)
    }

    @Test
    fun `abrirEditarMovimiento y guardarNuevoMovimiento actualiza transaccion preservando metadatos`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()
        val fechaOriginal = Instant.parse("2026-12-05T09:15:00Z")
        val existente = Transaccion(
            descripcion = "Mercado",
            montoCentavos = 5_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = fechaOriginal,
            moneda = "COP",
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_EMPRESA_ID,
            metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
        )
        transacciones.guardar(existente)

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirDetalleTransaccion(existente.id)
        viewModel.abrirEditarMovimiento()

        assertTrue(viewModel.nuevoMovimientoState.value.esEdicion)
        assertEquals("50.000", viewModel.nuevoMovimientoState.value.montoTexto)

        viewModel.cambiarMonto("75.000")
        viewModel.cambiarDescripcion("Mercado ampliado")
        viewModel.seleccionarCategoria(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID)
        viewModel.guardarNuevoMovimiento()

        val actualizada = transacciones.transacciones.value.single()
        assertEquals(existente.id, actualizada.id)
        assertEquals(fechaOriginal, actualizada.fecha)
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, actualizada.perfilId)
        assertEquals(DatosInicialesDb.METODO_TARJETA_ID, actualizada.metodoPagoId)
        assertEquals("Mercado ampliado", actualizada.descripcion)
        assertEquals(7_500_000L, actualizada.montoCentavos)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, actualizada.categoriaId)

        assertEquals("Mercado ampliado", viewModel.detalleState.value?.descripcion)
        assertEquals(-7_500_000L, viewModel.inicioState.value.saldoDisponibleCentavos)
        assertFalse(viewModel.inicioState.value.mostrarNuevoMovimiento)
    }

    @Test
    fun `eliminarTransaccion desde detalle borra registro y limpia detalleState`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()
        val existente = Transaccion(
            descripcion = "Suscripción",
            montoCentavos = 2_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-08T11:00:00Z"),
            moneda = "COP",
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
        )
        transacciones.guardar(existente)

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirDetalleTransaccion(existente.id)
        assertEquals(existente.id, viewModel.detalleState.value?.id)

        viewModel.eliminarTransaccion(existente.id)

        assertTrue(transacciones.transacciones.value.isEmpty())
        assertNull(viewModel.detalleState.value)
        assertTrue(viewModel.inicioState.value.transacciones.isEmpty())
        assertEquals(0L, viewModel.inicioState.value.saldoDisponibleCentavos)
    }

    @Test
    fun `registrosState agrupa por anio incluyendo el actual y solo suma egresos como gastos`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        transacciones.guardar(
            Transaccion(
                descripcion = "Sueldo 2025",
                montoCentavos = 50_000_000L,
                tipo = TipoMovimiento.INGRESO,
                fecha = Instant.parse("2025-11-10T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_INGRESO_SUELDO_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
            ),
        )
        transacciones.guardar(
            Transaccion(
                descripcion = "Mercado 2025",
                montoCentavos = 8_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-11-15T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_EFECTIVO_ID,
            ),
        )
        transacciones.guardar(
            Transaccion(
                descripcion = "Laptop 2025",
                montoCentavos = 12_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-06-05T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID,
                perfilId = DatosInicialesDb.PERFIL_EMPRESA_ID,
                metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
            ),
        )

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        val registros = viewModel.registrosState.value
        assertEquals(listOf(2026, 2025), registros.anios.map { it.anio })

        val anio2026 = registros.anios.first { it.anio == 2026 }
        assertTrue(anio2026.esAnioActual)
        assertEquals(0L, anio2026.totalGastosCentavos)

        val anio2025 = registros.anios.first { it.anio == 2025 }
        assertFalse(anio2025.esAnioActual)
        assertEquals(2, anio2025.cantidadMesesConMovimientos)
        assertEquals(20_000_000L, anio2025.totalGastosCentavos)
    }

    @Test
    fun `abrirAnioRegistros calcula meses y distribucion y reacciona al filtro de perfil`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        transacciones.guardar(
            Transaccion(
                descripcion = "Arriendo 2025",
                montoCentavos = 10_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-12-01T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
            ),
        )
        transacciones.guardar(
            Transaccion(
                descripcion = "Servidor 2025",
                montoCentavos = 4_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-10-12T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID,
                perfilId = DatosInicialesDb.PERFIL_EMPRESA_ID,
                metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
            ),
        )

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirAnioRegistros(2025)
        val sinFiltro = viewModel.registrosState.value
        assertEquals(2025, sinFiltro.anioSeleccionado)
        assertEquals(14_000_000L, sinFiltro.totalGastosAnioCentavos)
        assertEquals(listOf(12, 10), sinFiltro.mesesDelAnio.map { it.mes })
        assertEquals(listOf("Casa", "Empresa"), sinFiltro.distribucionAnio.map { it.etiqueta })

        viewModel.seleccionarFiltroPerfil(DatosInicialesDb.PERFIL_EMPRESA_ID)
        val soloEmpresa = viewModel.registrosState.value
        assertEquals(4_000_000L, soloEmpresa.totalGastosAnioCentavos)
        assertEquals(listOf(10), soloEmpresa.mesesDelAnio.map { it.mes })
        assertEquals(listOf("Empresa"), soloEmpresa.distribucionAnio.map { it.etiqueta })

        viewModel.cerrarAnioRegistros()
        assertNull(viewModel.registrosState.value.anioSeleccionado)
    }

    @Test
    fun `abrirMesEnInicio navega a un mes historico y volverAMesActual restaura el mes actual`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        transacciones.guardar(
            Transaccion(
                descripcion = "Gasto historico",
                montoCentavos = 3_500_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-10-15T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_EFECTIVO_ID,
            ),
        )

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        assertTrue(viewModel.inicioState.value.esMesActual)
        assertTrue(viewModel.inicioState.value.transacciones.isEmpty())

        viewModel.abrirMesEnInicio(mes = 10, anio = 2025)
        val historico = viewModel.inicioState.value
        assertEquals(10, historico.mes)
        assertEquals(2025, historico.anio)
        assertFalse(historico.esMesActual)
        assertEquals(listOf("Gasto historico"), historico.transacciones.map { it.descripcion })
        assertEquals(-3_500_000L, historico.saldoDisponibleCentavos)

        viewModel.volverAMesActual()
        val actual = viewModel.inicioState.value
        assertEquals(12, actual.mes)
        assertEquals(2026, actual.anio)
        assertTrue(actual.esMesActual)
        assertTrue(actual.transacciones.isEmpty())
    }

    @Test
    fun `exportarAExcel emite evento con ruta y uri al exportar y limpia al consumir`() = runTest {
        val exportadorFake = object : ExportadorExcel {
            var proximoResultado: ResultadoExportacion = ResultadoExportacion.Exportado(
                nombreArchivo = "ContaApp_Finanzas.xlsx",
                rutaVisible = "Documents/ContaApp/ContaApp_Finanzas.xlsx",
                uri = "content://test/archivo.xlsx",
                cantidadAnios = 2,
                cantidadMovimientos = 5,
            )

            override suspend fun exportar(): Result<ResultadoExportacion> =
                Result.success(proximoResultado)
        }

        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            exportadorExcel = exportadorFake,
            ioDispatcher = testDispatcher,
        )

        viewModel.exportarAExcel()
        val evento = viewModel.eventoExportacion.value
        assertEquals(
            "Excel guardado en Documents/ContaApp/ContaApp_Finanzas.xlsx (2 hojas)",
            evento?.mensaje,
        )
        assertEquals("content://test/archivo.xlsx", evento?.uriArchivo)

        viewModel.consumirEventoExportacion()
        assertNull(viewModel.eventoExportacion.value)

        exportadorFake.proximoResultado = ResultadoExportacion.SinMovimientos
        viewModel.exportarAExcel()
        assertEquals("No hay movimientos para exportar", viewModel.eventoExportacion.value?.mensaje)
        assertNull(viewModel.eventoExportacion.value?.uriArchivo)
    }

    @Test
    fun `crearCategoriaPersonalizada la guarda, la autoselecciona y se usa en movimientos y detalle`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val sesion = FakeSesionLocalRepository()

        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = sesion,
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.abrirDialogoNuevaCategoria()
        assertTrue(viewModel.nuevoMovimientoState.value.mostrarDialogoNuevaCategoria)

        viewModel.crearCategoriaPersonalizada("  Salud  ", "#A78BFA")

        val form = viewModel.nuevoMovimientoState.value
        assertFalse(form.mostrarDialogoNuevaCategoria)
        assertNull(form.errorNuevaCategoria)

        val creada = catalogo.categorias.value.first { it.nombre == "Salud" }
        assertEquals(TipoMovimiento.EGRESO, creada.tipoPermitido)
        assertEquals("#A78BFA", creada.colorHex)
        assertEquals(creada.id, form.categoriaSeleccionadaId)
        assertTrue(form.categorias.any { it.id == creada.id && it.nombre == "Salud" })

        viewModel.cambiarMonto("25.000")
        viewModel.cambiarDescripcion("Consulta médica")
        viewModel.guardarNuevoMovimiento()

        val guardada = transacciones.transacciones.value.single()
        assertEquals(creada.id, guardada.categoriaId)
        assertEquals("#A78BFA", viewModel.inicioState.value.transacciones.single().colorHex)

        viewModel.abrirDetalleTransaccion(guardada.id)
        assertEquals("Salud", viewModel.detalleState.value?.categoriaNombre)
        assertEquals("#A78BFA", viewModel.detalleState.value?.categoriaColorHex)
    }

    @Test
    fun `crearCategoriaPersonalizada rechaza nombres vacios o duplicados del mismo tipo y permite mismo nombre en otro tipo`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = catalogo,
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        val cantidadInicial = catalogo.categorias.value.size

        viewModel.abrirNuevoMovimiento()
        viewModel.abrirDialogoNuevaCategoria()

        // Nombre vacío
        viewModel.crearCategoriaPersonalizada("   ", "#38BDF8")
        assertEquals("Ingresa un nombre para la categoría", viewModel.nuevoMovimientoState.value.errorNuevaCategoria)
        assertTrue(viewModel.nuevoMovimientoState.value.mostrarDialogoNuevaCategoria)

        // Duplicado sin importar mayúsculas en EGRESO ("Casa" ya existe)
        viewModel.crearCategoriaPersonalizada("casa", "#38BDF8")
        assertEquals("Ya existe una categoría con ese nombre", viewModel.nuevoMovimientoState.value.errorNuevaCategoria)
        assertTrue(viewModel.nuevoMovimientoState.value.mostrarDialogoNuevaCategoria)
        assertEquals(cantidadInicial, catalogo.categorias.value.size)

        // Mismo nombre "Casa" en INGRESO sí se permite
        viewModel.cambiarTipo(TipoMovimiento.INGRESO)
        viewModel.crearCategoriaPersonalizada("Casa", "#34D399")
        assertFalse(viewModel.nuevoMovimientoState.value.mostrarDialogoNuevaCategoria)
        assertNull(viewModel.nuevoMovimientoState.value.errorNuevaCategoria)
        assertEquals(cantidadInicial + 1, catalogo.categorias.value.size)
    }

    @Test
    fun `guardarCategoriaEditada actualiza nombre y color y bloquea duplicados`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        val existente = Transaccion(
            descripcion = "Mercado",
            montoCentavos = 1_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            metodoPagoId = DatosInicialesDb.METODO_EFECTIVO_ID,
        )
        transacciones.guardar(existente)

        viewModel.abrirNuevoMovimiento()
        viewModel.abrirEditarCategoria(
            EtiquetaCategoriaUi(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, "Casa", "#38BDF8"),
        )
        viewModel.guardarCategoriaEditada(
            DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            "Personal",
            "#A78BFA",
        )
        assertEquals("Ya existe una categoría con ese nombre", viewModel.nuevoMovimientoState.value.errorNuevaCategoria)

        viewModel.guardarCategoriaEditada(
            DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            "Hogar",
            "#A78BFA",
        )
        assertNull(viewModel.nuevoMovimientoState.value.errorNuevaCategoria)
        assertFalse(viewModel.nuevoMovimientoState.value.mostrarDialogoNuevaCategoria)

        viewModel.abrirDetalleTransaccion(existente.id)
        assertEquals("Hogar", viewModel.detalleState.value?.categoriaNombre)
        assertEquals("#A78BFA", viewModel.detalleState.value?.categoriaColorHex)
    }

    @Test
    fun `eliminarCategoriaPersonalizada conserva etiqueta historica y bloquea borrar la ultima`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        val existente = Transaccion(
            descripcion = "Arriendo",
            montoCentavos = 1_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
            perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
            metodoPagoId = DatosInicialesDb.METODO_EFECTIVO_ID,
        )
        transacciones.guardar(existente)

        viewModel.abrirNuevoMovimiento()
        viewModel.eliminarCategoriaPersonalizada(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID)

        assertFalse(catalogo.categorias.value.any { it.id == DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID })
        viewModel.abrirDetalleTransaccion(existente.id)
        assertEquals("Casa", viewModel.detalleState.value?.categoriaNombre)

        // Intentar eliminar hasta quedar 1 categoría: la última no debe eliminarse
        val restantes = catalogo.categorias.value.filter { it.tipoPermitido == TipoMovimiento.EGRESO }
        restantes.dropLast(1).forEach { viewModel.eliminarCategoriaPersonalizada(it.id) }
        val ultima = catalogo.categorias.value.filter { it.tipoPermitido == TipoMovimiento.EGRESO }.single()
        viewModel.eliminarCategoriaPersonalizada(ultima.id)

        assertEquals(
            "Debe quedar al menos una categoría disponible",
            viewModel.nuevoMovimientoState.value.errorGestionCategorias,
        )
        assertEquals(1, catalogo.categorias.value.count { it.tipoPermitido == TipoMovimiento.EGRESO })
    }

    @Test
    fun `guardarNuevoMovimiento aplica fecha, perfil y metodo de pago seleccionados`() = runTest {
        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.cambiarMonto("40.000")
        viewModel.cambiarDescripcion("Taxi aeropuerto")
        viewModel.cambiarFechaMovimiento(LocalDate.of(2026, 12, 15))
        viewModel.seleccionarPerfilMovimiento(DatosInicialesDb.PERFIL_EMPRESA_ID)
        viewModel.seleccionarMetodoPagoMovimiento(DatosInicialesDb.METODO_TARJETA_ID)
        viewModel.guardarNuevoMovimiento()

        val guardada = transacciones.transacciones.value.single()
        assertEquals(LocalDate.of(2026, 12, 15), guardada.fecha.atZone(ZoneOffset.UTC).toLocalDate())
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, guardada.perfilId)
        assertEquals(DatosInicialesDb.METODO_TARJETA_ID, guardada.metodoPagoId)
    }

    @Test
    fun `procesarEntradaVoz prellena formulario, guarda borrador y permite guardar movimiento`() = runTest {
        val borradores = mutableListOf<BorradorVoz>()
        val borradorRepo = object : BorradorVozRepository {
            override suspend fun guardar(borrador: BorradorVoz) {
                borradores.add(borrador)
            }
        }
        val transacciones = FakeTransaccionRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            borradorVozRepository = borradorRepo,
            ioDispatcher = testDispatcher,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.procesarEntradaVoz("gasté 50.000 en mercado")

        val form = viewModel.nuevoMovimientoState.value
        assertEquals(TipoMovimiento.EGRESO, form.tipo)
        assertEquals("50.000", form.montoTexto)
        assertEquals("Mercado", form.descripcion)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, form.categoriaSeleccionadaId)
        assertEquals(1, borradores.size)

        viewModel.guardarNuevoMovimiento()
        val guardada = transacciones.transacciones.value.single()
        assertEquals(5_000_000L, guardada.montoCentavos)
        assertEquals("Mercado", guardada.descripcion)
        assertEquals(TipoMovimiento.EGRESO, guardada.tipo)
    }

    @Test
    fun `procesarComprobanteDesdeUri escanea OCR, adjunta foto, expone en detalle y permite quitar`() = runTest {
        val almacenamientoFake = object : AlmacenamientoComprobantes {
            override fun guardarDesdeUri(uriString: String): Result<String> =
                Result.success("/data/files/comprobantes/recibo1.jpg")
            override fun crearArchivoTemporalCamara(): Result<Pair<String, String>> =
                Result.success("/tmp/cam.jpg" to "content://tmp/cam.jpg")
        }
        val ocrFake = object : ReconocedorOcr {
            override suspend fun extraerTexto(rutaArchivo: String): Result<String> = Result.success(
                """
                TIENDAS D1
                FECHA: 18/12/2026
                TOTAL A PAGAR $ 50.000
                """.trimIndent(),
            )
        }
        val transacciones = FakeTransaccionRepository()
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            ioDispatcher = testDispatcher,
            almacenamientoComprobantes = almacenamientoFake,
            reconocedorOcr = ocrFake,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.procesarComprobanteDesdeUri("content://galeria/foto1.jpg")

        val form = viewModel.nuevoMovimientoState.value
        assertEquals("/data/files/comprobantes/recibo1.jpg", form.rutaComprobante)
        assertTrue(form.tieneComprobanteAdjunto)
        assertEquals("50.000", form.montoTexto)
        assertEquals("Tiendas D1", form.descripcion)
        assertEquals(LocalDate.of(2026, 12, 18), form.fechaSeleccionada)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, form.categoriaSeleccionadaId)

        viewModel.guardarNuevoMovimiento()
        val guardada = transacciones.transacciones.value.single()
        assertEquals("/data/files/comprobantes/recibo1.jpg", guardada.rutaComprobante)

        viewModel.abrirDetalleTransaccion(guardada.id)
        assertEquals("/data/files/comprobantes/recibo1.jpg", viewModel.detalleState.value?.rutaComprobante)

        viewModel.abrirEditarMovimiento()
        viewModel.quitarComprobanteAdjunto()
        assertNull(viewModel.nuevoMovimientoState.value.rutaComprobante)
        viewModel.guardarNuevoMovimiento()
        assertNull(transacciones.transacciones.value.single().rutaComprobante)
    }

    @Test
    fun `transferencia carga categorias propias, respeta moneda del perfil y no altera saldo neto`() = runTest {
        val transacciones = FakeTransaccionRepository()
        val catalogo = FakeCatalogoRepository()
        val perfilUsd = com.contaapp.core.domain.model.Perfil(
            nombre = "Viajes USD",
            tipo = com.contaapp.core.domain.model.TipoPerfil.PERSONAL,
            moneda = "USD",
        )
        catalogo.guardarPerfil(perfilUsd)
        val viewModel = InicioViewModel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            ioDispatcher = testDispatcher,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.cambiarTipo(TipoMovimiento.TRANSFERENCIA)
        val categoriasTransfer = viewModel.nuevoMovimientoState.value.categorias
        assertTrue(categoriasTransfer.isNotEmpty())
        assertTrue(categoriasTransfer.any { it.nombre == "Entre cuentas" })

        viewModel.seleccionarPerfilMovimiento(perfilUsd.id)
        assertEquals("USD", viewModel.nuevoMovimientoState.value.moneda)
        viewModel.cambiarMonto("250.000")
        viewModel.cambiarDescripcion("Paso a ahorro")
        viewModel.guardarNuevoMovimiento()

        val guardada = transacciones.transacciones.value.single()
        assertEquals(TipoMovimiento.TRANSFERENCIA, guardada.tipo)
        assertEquals("USD", guardada.moneda)
        assertEquals(0L, viewModel.inicioState.value.saldoDisponibleCentavos)
        assertEquals("USD", viewModel.inicioState.value.transacciones.single().moneda)
    }

    @Test
    fun `procesarEntradaVoz rellena monto, descripcion, categoria, perfil y metodo de pago`() = runTest {
        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            ioDispatcher = testDispatcher,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.procesarEntradaVoz("gasté 30,000 pesos en una lotería con tarjeta en empresa")

        val form = viewModel.nuevoMovimientoState.value
        assertEquals(TipoMovimiento.EGRESO, form.tipo)
        assertEquals("30.000", form.montoTexto)
        assertEquals("Lotería", form.descripcion)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, form.categoriaSeleccionadaId)
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, form.perfilSeleccionadoId)
        assertEquals(DatosInicialesDb.METODO_TARJETA_ID, form.metodoPagoSeleccionadoId)
    }

    @Test
    fun `procesarEntradaVoz cambia perfil si existe y lo conserva si no existe`() = runTest {
        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            ioDispatcher = testDispatcher,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.procesarEntradaVoz("gasté 50 mil en almuerzo en el perfil de empresa")
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, viewModel.nuevoMovimientoState.value.perfilSeleccionadoId)
        assertEquals("Almuerzo", viewModel.nuevoMovimientoState.value.descripcion)

        viewModel.procesarEntradaVoz("gasté 20 mil en café en el perfil inexistente")
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, viewModel.nuevoMovimientoState.value.perfilSeleccionadoId)
        assertEquals("20.000", viewModel.nuevoMovimientoState.value.montoTexto)
    }

    @Test
    fun `procesarEntradaVoz selecciona categoria explicita si existe y la conserva si no existe`() = runTest {
        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            ioDispatcher = testDispatcher,
        )

        viewModel.abrirNuevoMovimiento()
        viewModel.procesarEntradaVoz("gasté 50 mil en almuerzo que va en la categoría casa")
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, viewModel.nuevoMovimientoState.value.categoriaSeleccionadaId)
        assertEquals("Almuerzo", viewModel.nuevoMovimientoState.value.descripcion)

        viewModel.procesarEntradaVoz("gasté 50 mil en escritorio que va en la categoría viajes")
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, viewModel.nuevoMovimientoState.value.categoriaSeleccionadaId)
    }

    @Test
    fun `importarDesdeExcel reporta exito, duplicados omitidos, archivo vacio y error`() = runTest {
        val importadorFake = object : ImportadorExcel {
            var proximoResultado: Result<ResultadoImportacion> = Result.success(
                ResultadoImportacion.Importado(
                    cantidadImportados = 3,
                    cantidadOmitidosDuplicados = 1,
                    cantidadFilasInvalidas = 1,
                    perfilesCreados = 1,
                    categoriasCreadas = 0,
                    metodosPagoCreados = 0,
                ),
            )

            override suspend fun importar(uriArchivo: String): Result<ResultadoImportacion> = proximoResultado
        }

        val viewModel = InicioViewModel(
            transaccionRepository = FakeTransaccionRepository(),
            catalogoRepository = FakeCatalogoRepository(),
            sesionLocalRepository = FakeSesionLocalRepository(),
            fechaActual = { LocalDate.of(2026, 12, 22) },
            zonaHoraria = ZoneOffset.UTC,
            importadorExcel = importadorFake,
            ioDispatcher = testDispatcher,
        )

        viewModel.importarDesdeExcel("content://test/finanzas.xlsx")
        assertEquals(
            "Se importaron 3 movimientos (1 omitidos por duplicado, 1 filas inválidas)",
            viewModel.eventoExportacion.value?.mensaje,
        )
        assertNull(viewModel.eventoExportacion.value?.uriArchivo)

        importadorFake.proximoResultado = Result.success(
            ResultadoImportacion.Importado(
                cantidadImportados = 0,
                cantidadOmitidosDuplicados = 4,
                cantidadFilasInvalidas = 0,
                perfilesCreados = 0,
                categoriasCreadas = 0,
                metodosPagoCreados = 0,
            ),
        )
        viewModel.importarDesdeExcel("content://test/finanzas.xlsx")
        assertEquals(
            "No había movimientos nuevos (4 ya registrados)",
            viewModel.eventoExportacion.value?.mensaje,
        )

        importadorFake.proximoResultado = Result.success(ResultadoImportacion.SinMovimientos)
        viewModel.importarDesdeExcel("content://test/vacio.xlsx")
        assertEquals(
            "El archivo Excel no contiene movimientos válidos para importar",
            viewModel.eventoExportacion.value?.mensaje,
        )

        importadorFake.proximoResultado = Result.failure(IllegalArgumentException("Formato inválido"))
        viewModel.importarDesdeExcel("content://test/malo.xlsx")
        assertEquals("Formato inválido", viewModel.eventoExportacion.value?.mensaje)
    }
}
