package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneradorExcelXlsxTest {

    private val generador = GeneradorExcelXlsx()

    private fun descomprimirYValidarXml(bytes: ByteArray): Map<String, String> {
        val entradas = linkedMapOf<String, String>()
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entrada = zip.nextEntry
            while (entrada != null) {
                val contenido = zip.readBytes().toString(StandardCharsets.UTF_8)
                // Verifica que cada archivo XML/rels sea XML válido bien formado
                factory.newDocumentBuilder().parse(ByteArrayInputStream(contenido.toByteArray(StandardCharsets.UTF_8)))
                entradas[entrada.name] = contenido
                entrada = zip.nextEntry
            }
        }
        return entradas
    }

    @Test
    fun `genera una hoja por cada anio con formulas SUM, totales exactos y autoFilter`() {
        val registros = listOf(
            RegistroExportacion(
                fecha = Instant.parse("2026-12-10T14:30:00Z"),
                tipo = TipoMovimiento.INGRESO,
                categoriaNombre = "Sueldo",
                descripcion = "Pago mensual",
                perfilNombre = "Personal",
                metodoPagoNombre = "Transferencia",
                montoCentavos = 10_000_050L,
                moneda = "COP",
            ),
            RegistroExportacion(
                fecha = Instant.parse("2026-12-12T09:15:00Z"),
                tipo = TipoMovimiento.EGRESO,
                categoriaNombre = "Casa",
                descripcion = "Mercado semanal",
                perfilNombre = "Personal",
                metodoPagoNombre = "Tarjeta",
                montoCentavos = 1_234_567L,
                moneda = "COP",
            ),
            RegistroExportacion(
                fecha = Instant.parse("2025-11-05T18:00:00Z"),
                tipo = TipoMovimiento.EGRESO,
                categoriaNombre = "Empresa",
                descripcion = "Servidor nube",
                perfilNombre = "Empresa",
                metodoPagoNombre = "Tarjeta",
                montoCentavos = 5_000_000L,
                moneda = "COP",
            ),
        )

        val bytes = generador.generarWorkbookBytes(
            registros = registros,
            anioPorDefecto = 2026,
            zonaHoraria = ZoneOffset.UTC,
        )
        val entradas = descomprimirYValidarXml(bytes)

        assertTrue(entradas.containsKey("[Content_Types].xml"))
        assertTrue(entradas.containsKey("_rels/.rels"))
        assertTrue(entradas.containsKey("xl/workbook.xml"))
        assertTrue(entradas.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entradas.containsKey("xl/styles.xml"))
        assertTrue(entradas.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entradas.containsKey("xl/worksheets/sheet2.xml"))

        val workbook = entradas.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("""name="2026" sheetId="1""""))
        assertTrue(workbook.contains("""name="2025" sheetId="2""""))

        val hoja2026 = entradas.getValue("xl/worksheets/sheet1.xml")
        assertTrue(hoja2026.contains("Pago mensual"))
        assertTrue(hoja2026.contains("Mercado semanal"))
        assertFalse(hoja2026.contains("Servidor nube"))
        assertTrue(hoja2026.contains("<f>SUM(H5:H6)</f><v>100000.50</v>"))
        assertTrue(hoja2026.contains("<f>SUM(I5:I6)</f><v>12345.67</v>"))
        assertTrue(hoja2026.contains("<f>B2-D2</f><v>87654.83</v>"))
        assertTrue(hoja2026.contains("""<autoFilter ref="A4:J6"/>"""))

        val hoja2025 = entradas.getValue("xl/worksheets/sheet2.xml")
        assertTrue(hoja2025.contains("Servidor nube"))
        assertFalse(hoja2025.contains("Pago mensual"))
        assertTrue(hoja2025.contains("<f>SUM(I5:I5)</f><v>50000.00</v>"))
        assertTrue(hoja2025.contains("""<autoFilter ref="A4:J5"/>"""))
    }

    @Test
    fun `escapa caracteres especiales XML en descripciones y categorias`() {
        val registros = listOf(
            RegistroExportacion(
                fecha = Instant.parse("2026-12-01T10:00:00Z"),
                tipo = TipoMovimiento.EGRESO,
                categoriaNombre = "I+D & <Ops>",
                descripcion = """Compra "A" & 'B' <test>""",
                perfilNombre = "Empresa",
                metodoPagoNombre = "Efectivo",
                montoCentavos = 100_000L,
                moneda = "COP",
            ),
        )

        val bytes = generador.generarWorkbookBytes(
            registros = registros,
            anioPorDefecto = 2026,
            zonaHoraria = ZoneOffset.UTC,
        )
        val entradas = descomprimirYValidarXml(bytes)
        val hoja = entradas.getValue("xl/worksheets/sheet1.xml")

        assertTrue(hoja.contains("I+D &amp; &lt;Ops&gt;"))
        assertTrue(hoja.contains("Compra &quot;A&quot; &amp; &apos;B&apos; &lt;test&gt;"))
    }

    @Test
    fun `lista vacia genera libro valido con una hoja y sin formulas rotas`() {
        val bytes = generador.generarWorkbookBytes(
            registros = emptyList(),
            anioPorDefecto = 2026,
            zonaHoraria = ZoneOffset.UTC,
        )
        val entradas = descomprimirYValidarXml(bytes)

        val workbook = entradas.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("""name="2026" sheetId="1""""))
        assertFalse(entradas.containsKey("xl/worksheets/sheet2.xml"))

        val hoja = entradas.getValue("xl/worksheets/sheet1.xml")
        assertFalse(hoja.contains("SUM(H5:H4)"))
        assertFalse(hoja.contains("SUM(I5:I4)"))
        assertEquals(true, hoja.contains("""<autoFilter ref="A4:J4"/>"""))
        assertTrue(hoja.contains("<v>0.00</v>"))
    }
}
