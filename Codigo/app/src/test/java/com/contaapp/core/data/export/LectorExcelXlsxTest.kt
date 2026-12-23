package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LectorExcelXlsxTest {

    private val generador = GeneradorExcelXlsx()
    private val lector = LectorExcelXlsx()

    private fun construirZip(entradas: Map<String, String>): ByteArray {
        val salida = ByteArrayOutputStream()
        ZipOutputStream(salida, StandardCharsets.UTF_8).use { zip ->
            for ((ruta, contenido) in entradas) {
                zip.putNextEntry(ZipEntry(ruta))
                zip.write(contenido.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }
        return salida.toByteArray()
    }

    @Test
    fun `round trip completo conserva todos los movimientos sin duplicar por tablas de perfil`() {
        val originales = listOf(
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
                moneda = "USD",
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
            registros = originales,
            anioPorDefecto = 2026,
            zonaHoraria = ZoneOffset.UTC,
            perfiles = listOf("Personal", "Empresa", "Ahorro vacío"),
        )

        val lectura = lector.leerWorkbookBytes(bytes, ZoneOffset.UTC).getOrThrow()

        assertEquals(0, lectura.cantidadFilasInvalidas)
        assertEquals(originales.size, lectura.registros.size)
        assertEquals(originales.toSet(), lectura.registros.toSet())
    }

    @Test
    fun `lee xlsx estilo Microsoft Excel con sharedStrings rich text y fechas seriales`() {
        // 46366.5 = 2026-12-10 12:00:00 en época Excel (1899-12-30)
        val zipBytes = construirZip(
            mapOf(
                "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets><sheet name="2026" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""",
                "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                    </Relationships>""",
                "xl/sharedStrings.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <si><t>Tabla General</t></si>
                      <si><t>Fecha</t></si>
                      <si><t>Tipo</t></si>
                      <si><t>Categoría</t></si>
                      <si><t>Descripción</t></si>
                      <si><t>Perfil</t></si>
                      <si><t>Método de pago</t></si>
                      <si><t>Ingreso</t></si>
                      <si><t>Gasto</t></si>
                      <si><t>Moneda</t></si>
                      <si><r><t>Compra </t></r><r><t>oficina</t></r></si>
                      <si><t>Empresa</t></si>
                      <si><t>Tarjeta</t></si>
                      <si><t>COP</t></si>
                    </sst>""",
                "xl/worksheets/sheet1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <sheetData>
                        <row r="4"><c r="A4" t="s"><v>0</v></c></row>
                        <row r="5">
                          <c r="A5" t="s"><v>1</v></c>
                          <c r="B5" t="s"><v>2</v></c>
                          <c r="C5" t="s"><v>3</v></c>
                          <c r="D5" t="s"><v>4</v></c>
                          <c r="E5" t="s"><v>5</v></c>
                          <c r="F5" t="s"><v>6</v></c>
                          <c r="G5" t="s"><v>7</v></c>
                          <c r="H5" t="s"><v>8</v></c>
                          <c r="I5" t="s"><v>9</v></c>
                        </row>
                        <row r="6">
                          <c r="A6"><v>46366.5</v></c>
                          <c r="B6" t="s"><v>8</v></c>
                          <c r="C6" t="s"><v>11</v></c>
                          <c r="D6" t="s"><v>10</v></c>
                          <c r="E6" t="s"><v>11</v></c>
                          <c r="F6" t="s"><v>12</v></c>
                          <c r="G6"><v>0</v></c>
                          <c r="H6"><v>45000.75</v></c>
                          <c r="I6" t="s"><v>13</v></c>
                        </row>
                      </sheetData>
                    </worksheet>""",
            ),
        )

        val lectura = lector.leerWorkbookBytes(zipBytes, ZoneOffset.UTC).getOrThrow()

        assertEquals(0, lectura.cantidadFilasInvalidas)
        assertEquals(1, lectura.registros.size)
        val reg = lectura.registros.single()
        assertEquals(Instant.parse("2026-12-10T12:00:00Z"), reg.fecha)
        assertEquals(TipoMovimiento.EGRESO, reg.tipo)
        assertEquals("Compra oficina", reg.descripcion)
        assertEquals("Empresa", reg.categoriaNombre)
        assertEquals("Empresa", reg.perfilNombre)
        assertEquals("Tarjeta", reg.metodoPagoNombre)
        assertEquals(4_500_075L, reg.montoCentavos)
        assertEquals("COP", reg.moneda)
    }

    @Test
    fun `mantiene retrocompatibilidad con formato legado de 10 columnas sin banner ni columna Transferencia`() {
        val zipBytes = construirZip(
            mapOf(
                "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets><sheet name="2026" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""",
                "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                    </Relationships>""",
                "xl/worksheets/sheet1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <sheetData>
                        <row r="1"><c r="A1" t="inlineStr"><is><t>ContaApp · Finanzas 2026</t></is></c></row>
                        <row r="4">
                          <c r="A4" t="inlineStr"><is><t>Fecha</t></is></c>
                          <c r="B4" t="inlineStr"><is><t>Mes</t></is></c>
                          <c r="C4" t="inlineStr"><is><t>Tipo</t></is></c>
                          <c r="D4" t="inlineStr"><is><t>Categoría</t></is></c>
                          <c r="E4" t="inlineStr"><is><t>Descripción</t></is></c>
                          <c r="F4" t="inlineStr"><is><t>Perfil</t></is></c>
                          <c r="G4" t="inlineStr"><is><t>Método de pago</t></is></c>
                          <c r="H4" t="inlineStr"><is><t>Ingreso</t></is></c>
                          <c r="I4" t="inlineStr"><is><t>Gasto</t></is></c>
                          <c r="J4" t="inlineStr"><is><t>Moneda</t></is></c>
                        </row>
                        <row r="5">
                          <c r="A5" t="inlineStr"><is><t>2026-08-20 09:45</t></is></c>
                          <c r="B5" t="inlineStr"><is><t>Agosto</t></is></c>
                          <c r="C5" t="inlineStr"><is><t>Ingreso</t></is></c>
                          <c r="D5" t="inlineStr"><is><t>Sueldo</t></is></c>
                          <c r="E5" t="inlineStr"><is><t>Nómina agosto</t></is></c>
                          <c r="F5" t="inlineStr"><is><t>Personal</t></is></c>
                          <c r="G5" t="inlineStr"><is><t>Transferencia</t></is></c>
                          <c r="H5"><v>2500000.00</v></c>
                          <c r="I5"><v>0.00</v></c>
                          <c r="J5" t="inlineStr"><is><t>COP</t></is></c>
                        </row>
                        <row r="6">
                          <c r="G6" t="inlineStr"><is><t>TOTALES</t></is></c>
                          <c r="H6"><v>2500000.00</v></c>
                          <c r="I6"><v>0.00</v></c>
                        </row>
                      </sheetData>
                    </worksheet>""",
            ),
        )

        val lectura = lector.leerWorkbookBytes(zipBytes, ZoneOffset.UTC).getOrThrow()

        assertEquals(0, lectura.cantidadFilasInvalidas)
        assertEquals(1, lectura.registros.size)
        val reg = lectura.registros.single()
        assertEquals(TipoMovimiento.INGRESO, reg.tipo)
        assertEquals("Nómina agosto", reg.descripcion)
        assertEquals(250_000_000L, reg.montoCentavos)
        assertEquals("COP", reg.moneda)
    }

    @Test
    fun `usa tablas de perfil como fallback cuando Tabla General esta ausente o vacia`() {
        val zipBytes = construirZip(
            mapOf(
                "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets><sheet name="2026" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""",
                "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                    </Relationships>""",
                "xl/worksheets/sheet1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <sheetData>
                        <row r="4"><c r="A4" t="inlineStr"><is><t>Tabla General</t></is></c></row>
                        <row r="5">
                          <c r="A5" t="inlineStr"><is><t>Fecha</t></is></c>
                          <c r="B5" t="inlineStr"><is><t>Tipo</t></is></c>
                          <c r="C5" t="inlineStr"><is><t>Descripción</t></is></c>
                          <c r="D5" t="inlineStr"><is><t>Ingreso</t></is></c>
                          <c r="E5" t="inlineStr"><is><t>Gasto</t></is></c>
                        </row>
                        <row r="6"><c r="A6"/></row>
                        <row r="9"><c r="A9" t="inlineStr"><is><t>Perfil · Hogar</t></is></c></row>
                        <row r="10">
                          <c r="A10" t="inlineStr"><is><t>Fecha</t></is></c>
                          <c r="B10" t="inlineStr"><is><t>Tipo</t></is></c>
                          <c r="C10" t="inlineStr"><is><t>Descripción</t></is></c>
                          <c r="D10" t="inlineStr"><is><t>Ingreso</t></is></c>
                          <c r="E10" t="inlineStr"><is><t>Gasto</t></is></c>
                        </row>
                        <row r="11">
                          <c r="A11" t="inlineStr"><is><t>2026-09-01 10:00</t></is></c>
                          <c r="B11" t="inlineStr"><is><t>Gasto</t></is></c>
                          <c r="C11" t="inlineStr"><is><t>Servicios públicos</t></is></c>
                          <c r="D11"><v>0</v></c>
                          <c r="E11"><v>120000</v></c>
                        </row>
                      </sheetData>
                    </worksheet>""",
            ),
        )

        val lectura = lector.leerWorkbookBytes(zipBytes, ZoneOffset.UTC).getOrThrow()

        assertEquals(1, lectura.registros.size)
        val reg = lectura.registros.single()
        assertEquals("Hogar", reg.perfilNombre)
        assertEquals("Servicios públicos", reg.descripcion)
        assertEquals(12_000_000L, reg.montoCentavos)
    }

    @Test
    fun `rechaza archivo no zip y xlsx sin formato ContaApp`() {
        val noZip = lector.leerWorkbookBytes("esto no es un excel".toByteArray(), ZoneOffset.UTC)
        assertTrue(noZip.isFailure)

        val otroXlsx = construirZip(
            mapOf(
                "xl/workbook.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets><sheet name="Hoja1" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>""",
                "xl/_rels/workbook.xml.rels" to """<?xml version="1.0" encoding="UTF-8"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                    </Relationships>""",
                "xl/worksheets/sheet1.xml" to """<?xml version="1.0" encoding="UTF-8"?>
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <sheetData>
                        <row r="1"><c r="A1" t="inlineStr"><is><t>ColumnaAjena</t></is></c></row>
                      </sheetData>
                    </worksheet>""",
            ),
        )
        val formatoInvalido = lector.leerWorkbookBytes(otroXlsx, ZoneOffset.UTC)
        assertTrue(formatoInvalido.isFailure)
        assertTrue(formatoInvalido.exceptionOrNull()?.message?.contains("ContaApp") == true)
    }
}
