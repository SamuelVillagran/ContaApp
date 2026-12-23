package com.contaapp.core.data.export

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.data.storage.ArchivoExportado
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ResultadoExportacion
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportadorFinanzasExcelTest {

    private class FakeTransaccionRepository(
        iniciales: List<Transaccion>,
    ) : TransaccionRepository {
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

    private class FakeAlmacenamiento : AlmacenamientoExportacion {
        override val rutaCarpetaVisible: String = "Documents/ContaApp"
        var ultimoNombre: String? = null
        var ultimoMimeType: String? = null
        var ultimoContenido: ByteArray? = null

        override fun prepararCarpetaExportaciones(): Result<String> = Result.success(rutaCarpetaVisible)

        override fun guardarArchivoExportado(
            nombreArchivo: String,
            mimeType: String,
            contenido: ByteArray,
        ): Result<ArchivoExportado> {
            ultimoNombre = nombreArchivo
            ultimoMimeType = mimeType
            ultimoContenido = contenido
            return Result.success(
                ArchivoExportado(
                    nombreArchivo = nombreArchivo,
                    rutaVisible = "$rutaCarpetaVisible/$nombreArchivo",
                    uri = "content://test/$nombreArchivo",
                ),
            )
        }

        override fun leerArchivoImportado(uri: String): Result<ByteArray> {
            val bytes = ultimoContenido
            return if (bytes != null) {
                Result.success(bytes)
            } else {
                Result.failure(IllegalStateException("Sin archivo cargado"))
            }
        }
    }

    @Test
    fun `exportar devuelve SinMovimientos sin crear archivo cuando no hay transacciones`() = runTest {
        val almacenamiento = FakeAlmacenamiento()
        val exportador = ExportadorFinanzasExcel(
            transaccionRepository = FakeTransaccionRepository(emptyList()),
            catalogoRepository = FakeCatalogoRepository(),
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
        )

        val resultado = exportador.exportar().getOrThrow()

        assertEquals(ResultadoExportacion.SinMovimientos, resultado)
        assertNull(almacenamiento.ultimoNombre)
    }

    @Test
    fun `exportar genera archivo xlsx con nombre fechado y conteo exacto de anios y movimientos`() = runTest {
        val almacenamiento = FakeAlmacenamiento()
        val transacciones = listOf(
            Transaccion(
                descripcion = "Sueldo",
                montoCentavos = 50_000_000L,
                tipo = TipoMovimiento.INGRESO,
                fecha = Instant.parse("2026-12-01T10:00:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_INGRESO_SUELDO_ID,
                perfilId = DatosInicialesDb.PERFIL_PERSONAL_ID,
                metodoPagoId = DatosInicialesDb.METODO_TRANSFERENCIA_ID,
            ),
            Transaccion(
                descripcion = "Curso",
                montoCentavos = 10_000_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2025-07-15T16:20:00Z"),
                moneda = "COP",
                categoriaId = DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID,
                perfilId = DatosInicialesDb.PERFIL_EMPRESA_ID,
                metodoPagoId = DatosInicialesDb.METODO_TARJETA_ID,
            ),
        )
        val exportador = ExportadorFinanzasExcel(
            transaccionRepository = FakeTransaccionRepository(transacciones),
            catalogoRepository = FakeCatalogoRepository(),
            almacenamientoExportacion = almacenamiento,
            zonaHoraria = ZoneOffset.UTC,
            relojInstante = { Instant.parse("2026-12-22T14:09:30Z") },
        )

        val resultado = exportador.exportar().getOrThrow() as ResultadoExportacion.Exportado

        assertEquals("ContaApp_Finanzas_2026-12-22_140930.xlsx", resultado.nombreArchivo)
        assertEquals("Documents/ContaApp/ContaApp_Finanzas_2026-12-22_140930.xlsx", resultado.rutaVisible)
        assertEquals(2, resultado.cantidadAnios)
        assertEquals(2, resultado.cantidadMovimientos)
        assertEquals(GeneradorExcelXlsx.MIME_TYPE_XLSX, almacenamiento.ultimoMimeType)
        val contenido = almacenamiento.ultimoContenido!!
        assertTrue(contenido.isNotEmpty())

        // Verificar que la exportación incluye tablas para todos los perfiles activos del catálogo
        val entradasTexto = buildMap {
            java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(contenido)).use { zip ->
                var entrada = zip.nextEntry
                while (entrada != null) {
                    put(entrada.name, zip.readBytes().toString(java.nio.charset.StandardCharsets.UTF_8))
                    entrada = zip.nextEntry
                }
            }
        }
        val hoja2026 = entradasTexto.getValue("xl/worksheets/sheet1.xml")
        assertTrue(hoja2026.contains("Tabla General"))
        assertTrue(hoja2026.contains("Perfil · Personal"))
        assertTrue(hoja2026.contains("Perfil · Empresa"))
    }
}
