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

    private fun extraerRangoFilas(ref: String): IntRange {
        val partes = ref.split(":")
        val inicio = partes[0].filter { it.isDigit() }.toInt()
        val fin = partes[1].filter { it.isDigit() }.toInt()
        return inicio..fin
    }

    @Test
    fun `genera Tabla General y tablas por perfil sin solaparse con formulas SUM y transferencia`() {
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
                fecha = Instant.parse("2026-12-14T11:00:00Z"),
                tipo = TipoMovimiento.TRANSFERENCIA,
                categoriaNombre = "A ahorro",
                descripcion = "Reserva diciembre",
                perfilNombre = "Empresa",
                metodoPagoNombre = "Transferencia",
                montoCentavos = 2_500_000L,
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
            perfiles = listOf("Personal", "Empresa", "Ahorro vacío"),
        )
        val entradas = descomprimirYValidarXml(bytes)

        // Partes principales
        assertTrue(entradas.containsKey("[Content_Types].xml"))
        assertTrue(entradas.containsKey("_rels/.rels"))
        assertTrue(entradas.containsKey("xl/workbook.xml"))
        assertTrue(entradas.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entradas.containsKey("xl/styles.xml"))
        assertTrue(entradas.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entradas.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entradas.containsKey("xl/worksheets/_rels/sheet1.xml.rels"))
        assertTrue(entradas.containsKey("xl/worksheets/_rels/sheet2.xml.rels"))

        // 2 años * (1 general + 3 perfiles) = 8 tablas OOXML nativas
        val tablas = entradas.keys.filter { it.startsWith("xl/tables/table") && it.endsWith(".xml") }
        assertEquals(8, tablas.size)

        val contentTypes = entradas.getValue("[Content_Types].xml")
        for (id in 1..8) {
            assertTrue(contentTypes.contains("""PartName="/xl/tables/table$id.xml""""))
            assertTrue(entradas.containsKey("xl/tables/table$id.xml"))
        }

        val workbook = entradas.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("""name="2026" sheetId="1""""))
        assertTrue(workbook.contains("""name="2025" sheetId="2""""))

        val hoja2026 = entradas.getValue("xl/worksheets/sheet1.xml")
        assertTrue(hoja2026.contains("Tabla General"))
        assertTrue(hoja2026.contains("Perfil · Personal"))
        assertTrue(hoja2026.contains("Perfil · Empresa"))
        assertTrue(hoja2026.contains("Perfil · Ahorro vacío"))
        assertFalse(hoja2026.contains("<autoFilter"))
        assertTrue(hoja2026.contains("""<tableParts count="4">"""))
        // KPIs anuales apuntan únicamente a Tabla General (filas 6..8)
        assertTrue(hoja2026.contains("<f>SUM(H6:H8)</f><v>100000.50</v>"))
        assertTrue(hoja2026.contains("<f>SUM(I6:I8)</f><v>12345.67</v>"))
        assertTrue(hoja2026.contains("<f>B2-D2</f><v>87654.83</v>"))
        assertTrue(hoja2026.contains("<f>SUM(J6:J8)</f><v>25000.00</v>"))
        // Columna K = Moneda, Columna J = Transferencia
        assertTrue(hoja2026.contains("Transferencia"))
        assertTrue(hoja2026.contains("Moneda"))

        // Verificar que las 4 tablas de 2026 no se solapan y dejan al menos 2 filas en blanco entre bloques
        val rangos2026 = (1..4).map { id ->
            val xmlTabla = entradas.getValue("xl/tables/table$id.xml")
            val match = Regex("""ref="([^"]+)"""").find(xmlTabla)!!
            extraerRangoFilas(match.groupValues[1])
        }
        assertEquals(5..8, rangos2026[0]) // General: banner 4, header 5, datos 6..8, totales 9
        for (i in 0 until rangos2026.lastIndex) {
            val finBloqueActualConTotales = rangos2026[i].last + 1
            val bannerSiguienteBloque = rangos2026[i + 1].first - 1
            assertTrue(
                "Bloques $i y ${i + 1} deben dejar al menos 2 filas libres",
                bannerSiguienteBloque - finBloqueActualConTotales >= 3,
            )
        }
    }

    @Test
    fun `escapa caracteres especiales XML y genera nombres de tabla unicos`() {
        val registros = listOf(
            RegistroExportacion(
                fecha = Instant.parse("2026-12-01T10:00:00Z"),
                tipo = TipoMovimiento.EGRESO,
                categoriaNombre = "I+D & <Ops>",
                descripcion = """Compra "A" & 'B' <test>""",
                perfilNombre = "Café & Negócio 1",
                metodoPagoNombre = "Efectivo",
                montoCentavos = 100_000L,
                moneda = "COP",
            ),
            RegistroExportacion(
                fecha = Instant.parse("2026-12-02T10:00:00Z"),
                tipo = TipoMovimiento.EGRESO,
                categoriaNombre = "Operación",
                descripcion = "Segundo registro",
                perfilNombre = "Cafe Negocio 1",
                metodoPagoNombre = "Efectivo",
                montoCentavos = 50_000L,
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

        // Los nombres de tabla deben ser únicos sin importar acentos o símbolos
        val nombresTablas = entradas.entries
            .filter { it.key.startsWith("xl/tables/table") }
            .map { (_, xml) -> Regex("""name="([^"]+)"""").find(xml)!!.groupValues[1].lowercase() }
        assertEquals(nombresTablas.size, nombresTablas.toSet().size)
    }

    @Test
    fun `lista vacia genera libro valido con Tabla General y tablas de perfiles sin formulas rotas`() {
        val bytes = generador.generarWorkbookBytes(
            registros = emptyList(),
            anioPorDefecto = 2026,
            zonaHoraria = ZoneOffset.UTC,
            perfiles = listOf("Personal", "Empresa"),
        )
        val entradas = descomprimirYValidarXml(bytes)

        val workbook = entradas.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("""name="2026" sheetId="1""""))
        assertFalse(entradas.containsKey("xl/worksheets/sheet2.xml"))

        val hoja = entradas.getValue("xl/worksheets/sheet1.xml")
        assertTrue(hoja.contains("Tabla General"))
        assertTrue(hoja.contains("Perfil · Personal"))
        assertTrue(hoja.contains("Perfil · Empresa"))
        assertFalse(hoja.contains("SUM(H6:H5)"))
        assertFalse(hoja.contains("SUM(I6:I5)"))
        assertTrue(hoja.contains("<v>0.00</v>"))

        // 3 tablas con rango mínimo válido (encabezado + 1 fila vacía)
        assertTrue(entradas.containsKey("xl/tables/table1.xml"))
        assertTrue(entradas.containsKey("xl/tables/table2.xml"))
        assertTrue(entradas.containsKey("xl/tables/table3.xml"))
        assertTrue(entradas.getValue("xl/tables/table1.xml").contains("""ref="A5:K6""""))
    }
}
