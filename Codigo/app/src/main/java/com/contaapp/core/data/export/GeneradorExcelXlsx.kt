package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

class GeneradorExcelXlsx {

    fun generarWorkbookBytes(
        registros: List<RegistroExportacion>,
        anioPorDefecto: Int,
        zonaHoraria: ZoneId = ZoneId.systemDefault(),
    ): ByteArray {
        val porAnio = if (registros.isEmpty()) {
            linkedMapOf(anioPorDefecto to emptyList())
        } else {
            registros
                .groupBy { it.fecha.atZone(zonaHoraria).year }
                .toSortedMap(compareByDescending { it })
        }

        val hojas = porAnio.entries.mapIndexed { indice, (anio, lista) ->
            HojaAnio(
                indice = indice + 1,
                anio = anio,
                registros = lista.sortedByDescending { it.fecha },
            )
        }

        val salida = ByteArrayOutputStream()
        ZipOutputStream(salida, StandardCharsets.UTF_8).use { zip ->
            escribirEntrada(zip, "[Content_Types].xml", construirContentTypes(hojas))
            escribirEntrada(zip, "_rels/.rels", construirRootRels())
            escribirEntrada(zip, "xl/workbook.xml", construirWorkbook(hojas))
            escribirEntrada(zip, "xl/_rels/workbook.xml.rels", construirWorkbookRels(hojas))
            escribirEntrada(zip, "xl/styles.xml", construirStyles())
            hojas.forEach { hoja ->
                escribirEntrada(
                    zip,
                    "xl/worksheets/sheet${hoja.indice}.xml",
                    construirWorksheet(hoja, zonaHoraria),
                )
            }
        }
        return salida.toByteArray()
    }

    private fun escribirEntrada(zip: ZipOutputStream, ruta: String, contenido: String) {
        zip.putNextEntry(ZipEntry(ruta))
        zip.write(contenido.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun construirContentTypes(hojas: List<HojaAnio>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        hojas.forEach { hoja ->
            append("""<Override PartName="/xl/worksheets/sheet${hoja.indice}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun construirRootRels(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
        append("""</Relationships>""")
    }

    private fun construirWorkbook(hojas: List<HojaAnio>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        hojas.forEach { hoja ->
            append("""<sheet name="${hoja.anio}" sheetId="${hoja.indice}" r:id="rId${hoja.indice}"/>""")
        }
        append("""</sheets>""")
        append("""</workbook>""")
    }

    private fun construirWorkbookRels(hojas: List<HojaAnio>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        hojas.forEach { hoja ->
            append("""<Relationship Id="rId${hoja.indice}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${hoja.indice}.xml"/>""")
        }
        val stylesId = hojas.size + 1
        append("""<Relationship Id="rId$stylesId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun construirStyles(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<numFmts count="1">""")
        append("""<numFmt numFmtId="164" formatCode="#,##0.00"/>""")
        append("""</numFmts>""")
        append("""<fonts count="6">""")
        append("""<font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="13"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FF15803D"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FFB91C1C"/><name val="Calibri"/></font>""")
        append("""</fonts>""")
        append("""<fills count="4">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FF27454D"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""</fills>""")
        append("""<borders count="2">""")
        append("""<border><left/><right/><top/><bottom/><diagonal/></border>""")
        append("""<border>""")
        append("""<left style="thin"><color rgb="FFCBD5E1"/></left>""")
        append("""<right style="thin"><color rgb="FFCBD5E1"/></right>""")
        append("""<top style="thin"><color rgb="FFCBD5E1"/></top>""")
        append("""<bottom style="thin"><color rgb="FFCBD5E1"/></bottom>""")
        append("""<diagonal/>""")
        append("""</border>""")
        append("""</borders>""")
        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")
        append("""<cellXfs count="8">""")
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>""")
        append("""<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>""")
        append("""<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>""")
        append("""<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>""")
        append("""<xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="4" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="5" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""</cellXfs>""")
        append("""</styleSheet>""")
    }

    private fun construirWorksheet(
        hoja: HojaAnio,
        zonaHoraria: ZoneId,
    ): String = buildString {
        val filas = hoja.registros
        val totalIngresosCentavos = filas
            .filter { it.tipo == TipoMovimiento.INGRESO }
            .sumOf { it.montoCentavos }
        val totalGastosCentavos = filas
            .filter { it.tipo == TipoMovimiento.EGRESO }
            .sumOf { it.montoCentavos }
        val balanceNetoCentavos = totalIngresosCentavos - totalGastosCentavos
        val ultimaFilaDatos = 4 + filas.size

        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<cols>""")
        ANCHOS_COLUMNAS.forEachIndexed { indice, ancho ->
            val col = indice + 1
            append("""<col min="$col" max="$col" width="$ancho" customWidth="1"/>""")
        }
        append("""</cols>""")
        append("""<sheetData>""")

        // Fila 1: Título
        append("""<row r="1" ht="24" customHeight="1">""")
        append(celdaTexto("A1", "ContaApp · Finanzas ${hoja.anio}", ESTILO_TITULO))
        append("""</row>""")

        // Fila 2: Resumen KPI
        append("""<row r="2" ht="20" customHeight="1">""")
        append(celdaTexto("A2", "Total Ingresos", ESTILO_ETIQUETA_RESUMEN))
        if (filas.isNotEmpty()) {
            append(celdaFormula("B2", "SUM(H5:H$ultimaFilaDatos)", totalIngresosCentavos, ESTILO_KPI_INGRESO))
        } else {
            append(celdaNumero("B2", 0L, ESTILO_KPI_INGRESO))
        }
        append(celdaTexto("C2", "Total Gastos", ESTILO_ETIQUETA_RESUMEN))
        if (filas.isNotEmpty()) {
            append(celdaFormula("D2", "SUM(I5:I$ultimaFilaDatos)", totalGastosCentavos, ESTILO_KPI_GASTO))
        } else {
            append(celdaNumero("D2", 0L, ESTILO_KPI_GASTO))
        }
        append(celdaTexto("E2", "Balance Neto", ESTILO_ETIQUETA_RESUMEN))
        append(celdaFormula("F2", "B2-D2", balanceNetoCentavos, ESTILO_MONEDA_RESUMEN))
        append("""</row>""")

        // Fila 4: Encabezados de tabla
        append("""<row r="4" ht="22" customHeight="1">""")
        ENCABEZADOS.forEachIndexed { indice, encabezado ->
            append(celdaTexto("${LETRA_COLUMNA[indice]}4", encabezado, ESTILO_ENCABEZADO))
        }
        append("""</row>""")

        // Filas de datos
        filas.forEachIndexed { indice, registro ->
            val numeroFila = 5 + indice
            val fechaLocal = registro.fecha.atZone(zonaHoraria)
            val fechaTexto = FORMATO_FECHA.format(fechaLocal)
            val mesTexto = MESES_ESPANOL[fechaLocal.monthValue - 1]
            val tipoTexto = when (registro.tipo) {
                TipoMovimiento.INGRESO -> "Ingreso"
                TipoMovimiento.EGRESO -> "Gasto"
                TipoMovimiento.TRANSFERENCIA -> "Transferencia"
            }
            val ingresoCentavos = if (registro.tipo == TipoMovimiento.INGRESO) registro.montoCentavos else 0L
            val gastoCentavos = if (registro.tipo == TipoMovimiento.EGRESO) registro.montoCentavos else 0L

            append("""<row r="$numeroFila">""")
            append(celdaTexto("A$numeroFila", fechaTexto, ESTILO_TEXTO))
            append(celdaTexto("B$numeroFila", mesTexto, ESTILO_TEXTO))
            append(celdaTexto("C$numeroFila", tipoTexto, ESTILO_TEXTO))
            append(celdaTexto("D$numeroFila", registro.categoriaNombre, ESTILO_TEXTO))
            append(celdaTexto("E$numeroFila", registro.descripcion, ESTILO_TEXTO))
            append(celdaTexto("F$numeroFila", registro.perfilNombre, ESTILO_TEXTO))
            append(celdaTexto("G$numeroFila", registro.metodoPagoNombre, ESTILO_TEXTO))
            append(celdaNumero("H$numeroFila", ingresoCentavos, ESTILO_MONEDA))
            append(celdaNumero("I$numeroFila", gastoCentavos, ESTILO_MONEDA))
            append(celdaTexto("J$numeroFila", registro.moneda, ESTILO_TEXTO))
            append("""</row>""")
        }

        // Fila de totales al final de la tabla
        if (filas.isNotEmpty()) {
            val filaTotales = ultimaFilaDatos + 1
            append("""<row r="$filaTotales" ht="20" customHeight="1">""")
            append(celdaTexto("G$filaTotales", "TOTALES", ESTILO_ETIQUETA_RESUMEN))
            append(celdaFormula("H$filaTotales", "SUM(H5:H$ultimaFilaDatos)", totalIngresosCentavos, ESTILO_MONEDA_RESUMEN))
            append(celdaFormula("I$filaTotales", "SUM(I5:I$ultimaFilaDatos)", totalGastosCentavos, ESTILO_MONEDA_RESUMEN))
            append("""</row>""")
        }

        append("""</sheetData>""")
        append("""<autoFilter ref="A4:J${maxOf(4, ultimaFilaDatos)}"/>""")
        append("""</worksheet>""")
    }

    private fun celdaTexto(ref: String, valor: String, estilo: Int): String =
        """<c r="$ref" s="$estilo" t="inlineStr"><is><t xml:space="preserve">${escaparXml(valor)}</t></is></c>"""

    private fun celdaNumero(ref: String, centavos: Long, estilo: Int): String =
        """<c r="$ref" s="$estilo"><v>${centavosADecimalXml(centavos)}</v></c>"""

    private fun celdaFormula(ref: String, formula: String, valorCacheCentavos: Long, estilo: Int): String =
        """<c r="$ref" s="$estilo"><f>$formula</f><v>${centavosADecimalXml(valorCacheCentavos)}</v></c>"""

    private fun centavosADecimalXml(centavos: Long): String {
        val signo = if (centavos < 0L) "-" else ""
        val absoluto = abs(centavos)
        val entero = absoluto / 100L
        val decimales = (absoluto % 100L).toString().padStart(2, '0')
        return "$signo$entero.$decimales"
    }

    private fun escaparXml(texto: String): String = buildString(texto.length) {
        for (caracter in texto) {
            when (caracter) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\t', '\n', '\r' -> append(caracter)
                else -> if (caracter.code >= 0x20) append(caracter)
            }
        }
    }

    private data class HojaAnio(
        val indice: Int,
        val anio: Int,
        val registros: List<RegistroExportacion>,
    )

    companion object {
        const val MIME_TYPE_XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

        private const val ESTILO_TEXTO = 0
        private const val ESTILO_TITULO = 1
        private const val ESTILO_ENCABEZADO = 2
        private const val ESTILO_MONEDA = 3
        private const val ESTILO_ETIQUETA_RESUMEN = 4
        private const val ESTILO_MONEDA_RESUMEN = 5
        private const val ESTILO_KPI_INGRESO = 6
        private const val ESTILO_KPI_GASTO = 7

        private val FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        private val LETRA_COLUMNA = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
        private val ANCHOS_COLUMNAS = listOf(18, 13, 14, 16, 32, 14, 16, 15, 15, 10)
        private val ENCABEZADOS = listOf(
            "Fecha",
            "Mes",
            "Tipo",
            "Categoría",
            "Descripción",
            "Perfil",
            "Método de pago",
            "Ingreso",
            "Gasto",
            "Moneda",
        )
        private val MESES_ESPANOL = listOf(
            "Enero",
            "Febrero",
            "Marzo",
            "Abril",
            "Mayo",
            "Junio",
            "Julio",
            "Agosto",
            "Septiembre",
            "Octubre",
            "Noviembre",
            "Diciembre",
        )
    }
}
