package com.contaapp.core.data.export

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.data.storage.ArchivoExportado
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ResultadoImportacion
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportadorFinanzasExcelTest {

    private class FakeTransaccionRepository : TransaccionRepository {
        val lista = MutableStateFlow<List<Transaccion>>(emptyList())
        override fun observarDelMes(mes: Int, anio: Int, perfilId: UUID?): Flow<List<Transaccion>> = lista
        override fun observarTodas(): Flow<List<Transaccion>> = lista
        override fun observarPorId(id: UUID): Flow<Transaccion?> = flowOf(null)
        override suspend fun guardar(transaccion: Transaccion) {
            lista.value = lista.value.filterNot { it.id == transaccion.id } + transaccion
        }
        override suspend fun eliminar(id: UUID) {
            lista.value = lista.value.filterNot { it.id == id }
        }
    }

    private class FakeCatalogoRepository(
        perfilesIniciales: List<Perfil> = DatosInicialesDb.perfiles,
        categoriasIniciales: List<Categoria> = DatosInicialesDb.categorias,
        metodosIniciales: List<MetodoPago> = DatosInicialesDb.metodosPago,
    ) : CatalogoRepository {
        val perfilesActivos = MutableStateFlow(perfilesIniciales)
        val todosPerfiles = MutableStateFlow(perfilesIniciales)
        val categoriasActivas = MutableStateFlow(categoriasIniciales)
        val todasCategorias = MutableStateFlow(categoriasIniciales)
        val metodosActivos = MutableStateFlow(metodosIniciales)
        val todosMetodos = MutableStateFlow(metodosIniciales)

        override fun observarPerfiles(): Flow<List<Perfil>> = perfilesActivos
        override fun observarTodosPerfiles(): Flow<List<Perfil>> = todosPerfiles
        override fun observarCategorias(): Flow<List<Categoria>> = categoriasActivas
        override fun observarTodasCategorias(): Flow<List<Categoria>> = todasCategorias
        override fun observarMetodosPago(): Flow<List<MetodoPago>> = metodosActivos
        override fun observarTodosMetodosPago(): Flow<List<MetodoPago>> = todosMetodos
        override suspend fun asegurarDatosIniciales() = Unit

        override suspend fun guardarPerfil(perfil: Perfil) {
            perfilesActivos.value = perfilesActivos.value.filterNot { it.id == perfil.id } + perfil
            todosPerfiles.value = todosPerfiles.value.filterNot { it.id == perfil.id } + perfil
        }
        override suspend fun eliminarPerfil(id: UUID) {
            perfilesActivos.value = perfilesActivos.value.filterNot { it.id == id }
        }
        override suspend fun guardarCategoria(categoria: Categoria) {
            categoriasActivas.value = categoriasActivas.value.filterNot { it.id == categoria.id } + categoria
            todasCategorias.value = todasCategorias.value.filterNot { it.id == categoria.id } + categoria
        }
        override suspend fun eliminarCategoria(id: UUID) {
            categoriasActivas.value = categoriasActivas.value.filterNot { it.id == id }
        }
        override suspend fun guardarMetodoPago(metodoPago: MetodoPago) {
            metodosActivos.value = metodosActivos.value.filterNot { it.id == metodoPago.id } + metodoPago
            todosMetodos.value = todosMetodos.value.filterNot { it.id == metodoPago.id } + metodoPago
        }
        override suspend fun eliminarMetodoPago(id: UUID) {
            metodosActivos.value = metodosActivos.value.filterNot { it.id == id }
        }
    }

    private class FakeAlmacenamientoMemoria(
        var contenido: ByteArray? = null,
    ) : AlmacenamientoExportacion {
        override val rutaCarpetaVisible: String = "Documents/ContaApp"
        override fun prepararCarpetaExportaciones(): Result<String> = Result.success(rutaCarpetaVisible)
        override fun guardarArchivoExportado(
            nombreArchivo: String,
            mimeType: String,
            contenido: ByteArray,
        ): Result<ArchivoExportado> {
            this.contenido = contenido
            return Result.success(
                ArchivoExportado(
                    nombreArchivo = nombreArchivo,
                    rutaVisible = "$rutaCarpetaVisible/$nombreArchivo",
                    uri = "content://test/$nombreArchivo",
                ),
            )
        }
        override fun leerArchivoImportado(uri: String): Result<ByteArray> =
            contenido?.let { Result.success(it) } ?: Result.failure(IllegalStateException("Archivo vacío"))
    }

    @Test
    fun `exporta e importa en base limpia creando catalogos faltantes y siendo idempotente al reimportar`() = runTest {
        val almacenamiento = FakeAlmacenamientoMemoria()
        val perfilViajes = Perfil(nombre = "Viajes Negocio", tipo = TipoPerfil.EMPRESA, moneda = "USD")
        val catVuelos = Categoria(nombre = "Vuelos", tipoPermitido = TipoMovimiento.EGRESO, colorHex = "#38BDF8")
        val metodoNequi = MetodoPago(nombre = "Nequi")

        val catalogoOrigen = FakeCatalogoRepository(
            perfilesIniciales = DatosInicialesDb.perfiles + perfilViajes,
            categoriasIniciales = DatosInicialesDb.categorias + catVuelos,
            metodosIniciales = DatosInicialesDb.metodosPago + metodoNequi,
        )
        val txOrigen = FakeTransaccionRepository().apply {
            guardar(
                Transaccion(
                    descripcion = "Tiquete Bogotá-Medellín",
                    montoCentavos = 45_000_000L,
                    tipo = TipoMovimiento.EGRESO,
                    fecha = Instant.parse("2026-12-10T15:30:45Z"),
                    moneda = "USD",
                    categoriaId = catVuelos.id,
                    perfilId = perfilViajes.id,
                    metodoPagoId = metodoNequi.id,
                ),
            )
            guardar(
                Transaccion(
                    descripcion = "Transferencia ahorro",
                    montoCentavos = 20_000_000L,
                    tipo = TipoMovimiento.TRANSFERENCIA,
                    fecha = Instant.parse("2026-12-11T09:00:12Z"),
                    moneda = "COP",
                    categoriaId = DatosInicialesDb.CATEGORIA_TRANSFERENCIA_AHORRO_ID,
                    perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                    metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
                ),
            )
        }

        val exportador = ExportadorFinanzasExcel(
            transaccionRepository = txOrigen,
            catalogoRepository = catalogoOrigen,
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
        )
        exportador.exportar().getOrThrow()

        // Importar en base destino que solo tiene los catálogos iniciales
        val catalogoDestino = FakeCatalogoRepository()
        val txDestino = FakeTransaccionRepository()
        val importador = ImportadorFinanzasExcel(
            transaccionRepository = txDestino,
            catalogoRepository = catalogoDestino,
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
        )

        val primerResultado = importador.importar("content://test/archivo.xlsx").getOrThrow()
            as ResultadoImportacion.Importado
        assertEquals(2, primerResultado.cantidadImportados)
        assertEquals(0, primerResultado.cantidadOmitidosDuplicados)
        assertEquals(1, primerResultado.perfilesCreados)
        assertEquals(1, primerResultado.categoriasCreadas)
        assertEquals(1, primerResultado.metodosPagoCreados)
        assertEquals(2, txDestino.lista.value.size)

        val perfilCreado = catalogoDestino.perfilesActivos.value.first { it.nombre == "Viajes Negocio" }
        assertEquals(TipoPerfil.EMPRESA, perfilCreado.tipo)
        assertEquals("USD", perfilCreado.moneda)

        // Re-importar el mismo archivo no debe duplicar movimientos
        val segundoResultado = importador.importar("content://test/archivo.xlsx").getOrThrow()
            as ResultadoImportacion.Importado
        assertEquals(0, segundoResultado.cantidadImportados)
        assertEquals(2, segundoResultado.cantidadOmitidosDuplicados)
        assertEquals(2, txDestino.lista.value.size)
    }

    @Test
    fun `deduplicacion por multiset importa copia adicional legitima en el mismo minuto`() = runTest {
        val generador = GeneradorExcelXlsx()
        val fecha = Instant.parse("2026-12-12T10:20:00Z")
        val registro = RegistroExportacion(
            fecha = fecha,
            tipo = TipoMovimiento.EGRESO,
            categoriaNombre = "Casa",
            descripcion = "Café",
            perfilNombre = "Personal",
            metodoPagoNombre = "Efectivo",
            montoCentavos = 500_000L,
            moneda = "COP",
        )
        val almacenamiento = FakeAlmacenamientoMemoria(
            contenido = generador.generarWorkbookBytes(
                registros = listOf(registro, registro),
                anioPorDefecto = 2026,
                zonaHoraria = ZoneOffset.UTC,
            ),
        )

        val catalogo = FakeCatalogoRepository()
        val transacciones = FakeTransaccionRepository().apply {
            // Ya existe 1 copia en BD (con segundos distintos dentro del mismo minuto)
            guardar(
                Transaccion(
                    descripcion = "Café",
                    montoCentavos = 500_000L,
                    tipo = TipoMovimiento.EGRESO,
                    fecha = Instant.parse("2026-12-12T10:20:42Z"),
                    moneda = "COP",
                    categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID,
                    perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                    metodoPagoId = DatosInicialesDb.METODO_EFECTIVO_ID,
                ),
            )
        }

        val importador = ImportadorFinanzasExcel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
        )

        val resultado = importador.importar("content://test/archivo.xlsx").getOrThrow()
            as ResultadoImportacion.Importado

        assertEquals(1, resultado.cantidadImportados)
        assertEquals(1, resultado.cantidadOmitidosDuplicados)
        assertEquals(2, transacciones.lista.value.size)
    }

    @Test
    fun `reactiva catalogo eliminado logicamente sin duplicarlo`() = runTest {
        val generador = GeneradorExcelXlsx()
        val almacenamiento = FakeAlmacenamientoMemoria(
            contenido = generador.generarWorkbookBytes(
                registros = listOf(
                    RegistroExportacion(
                        fecha = Instant.parse("2026-12-15T14:00:00Z"),
                        tipo = TipoMovimiento.EGRESO,
                        categoriaNombre = "Casa",
                        descripcion = "Arriendo",
                        perfilNombre = "Personal",
                        metodoPagoNombre = "Efectivo",
                        montoCentavos = 120_000_000L,
                        moneda = "COP",
                    ),
                ),
                anioPorDefecto = 2026,
                zonaHoraria = ZoneOffset.UTC,
            ),
        )

        val catalogo = FakeCatalogoRepository()
        // Simular eliminación lógica previa (permanece en todos*, ausente en activos*)
        catalogo.eliminarPerfil(DatosInicialesDb.PERFIL_PERSONAL_ID)
        catalogo.eliminarCategoria(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID)
        catalogo.eliminarMetodoPago(DatosInicialesDb.METODO_EFECTIVO_ID)

        val transacciones = FakeTransaccionRepository()
        val importador = ImportadorFinanzasExcel(
            transaccionRepository = transacciones,
            catalogoRepository = catalogo,
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
        )

        val resultado = importador.importar("content://test/archivo.xlsx").getOrThrow()
            as ResultadoImportacion.Importado

        assertEquals(1, resultado.cantidadImportados)
        assertEquals(0, resultado.perfilesCreados)
        assertEquals(0, resultado.categoriasCreadas)
        assertEquals(0, resultado.metodosPagoCreados)
        assertTrue(catalogo.perfilesActivos.value.any { it.id == DatosInicialesDb.PERFIL_PERSONAL_ID })
        assertTrue(catalogo.categoriasActivas.value.any { it.id == DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID })
        assertTrue(catalogo.metodosActivos.value.any { it.id == DatosInicialesDb.METODO_EFECTIVO_ID })
    }
}
