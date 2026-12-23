package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

class GeneradorExcelXlsx {

    fun generarWorkbookBytes(
        registros: List<RegistroExportacion>,
        anioPorDefecto: Int,
        zonaHoraria: ZoneId = ZoneId.systemDefault(),
        perfiles: List<String> = emptyList(),
    ): ByteArray {
        val porAnio = if (registros.isEmpty()) {
            linkedMapOf(anioPorDefecto to emptyList())
        } else {
            registros
                .groupBy { it.fecha.atZone(zonaHoraria).year }
                .toSortedMap(compareByDescending { it })
        }

        val perfilesBase = deduplicarPerfiles(perfiles)
        var siguienteTableId = 1
        val nombresTablasUsados = mutableSetOf<String>()

        val hojas = porAnio.entries.mapIndexed { indice, (anio, lista) ->
            val ordenados = lista.sortedByDescending { it.fecha }
            val perfilesHoja = resolverPerfilesHoja(perfilesBase, ordenados)
            val bloques = buildList {
                add(
                    BloqueTabla(
                        tituloBanner = TITULO_TABLA_GENERAL,
                        prefijoNombreXml = "Tabla_General_$anio",
                        registros = ordenados,
                    ),
                )
                perfilesHoja.forEach { nombrePerfil ->
                    val slugPerfil = sanitizarIdentificadorExcel(nombrePerfil)
                    add(
                        BloqueTabla(
                            tituloBanner = "$PREFIJO_BANNER_PERFIL$nombrePerfil",
                            prefijoNombreXml = "Perfil_${slugPerfil}_$anio",
                            registros = ordenados.filter {
                                it.perfilNombre.trim().equals(nombrePerfil, ignoreCase = true)
                            },
                        ),
                    )
                }
            }

            val contenidoHoja = construirWorksheetYTablas(
                anio = anio,
                bloques = bloques,
                zonaHoraria = zonaHoraria,
                obtenerSiguienteId = { siguienteTableId++ },
                nombresUsados = nombresTablasUsados,
            )

            HojaAnioGenerada(
                indice = indice + 1,
                anio = anio,
                worksheetXml = contenidoHoja.worksheetXml,
                tablas = contenidoHoja.tablas,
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
                    hoja.worksheetXml,
                )
                escribirEntrada(
                    zip,
                    "xl/worksheets/_rels/sheet${hoja.indice}.xml.rels",
                    construirWorksheetRels(hoja.tablas),
                )
                hoja.tablas.forEach { tabla ->
                    escribirEntrada(
                        zip,
                        "xl/tables/table${tabla.id}.xml",
                        construirTableXml(tabla),
                    )
                }
            }
        }
        return salida.toByteArray()
    }

    private fun deduplicarPerfiles(perfiles: List<String>): List<String> {
        val vistos = mutableSetOf<String>()
        val resultado = mutableListOf<String>()
        for (nombre in perfiles) {
            val limpio = nombre.trim()
            if (limpio.isEmpty()) continue
            val clave = limpio.lowercase(Locale.ROOT)
            if (vistos.add(clave)) {
                resultado.add(limpio)
            }
        }
        return resultado
    }

    private fun resolverPerfilesHoja(
        perfilesBase: List<String>,
        registrosHoja: List<RegistroExportacion>,
    ): List<String> {
        val presentes = deduplicarPerfiles(registrosHoja.map { it.perfilNombre })
        if (perfilesBase.isEmpty()) {
            return presentes.sortedBy { it.lowercase(Locale.ROOT) }
        }
        val clavesBase = perfilesBase.map { it.lowercase(Locale.ROOT) }.toSet()
        val extras = presentes
            .filter { it.lowercase(Locale.ROOT) !in clavesBase }
            .sortedBy { it.lowercase(Locale.ROOT) }
        return perfilesBase + extras
    }

    private fun escribirEntrada(zip: ZipOutputStream, ruta: String, contenido: String) {
        zip.putNextEntry(ZipEntry(ruta))
        zip.write(contenido.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun construirContentTypes(hojas: List<HojaAnioGenerada>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        hojas.forEach { hoja ->
            append("""<Override PartName="/xl/worksheets/sheet${hoja.indice}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
            hoja.tablas.forEach { tabla ->
                append("""<Override PartName="/xl/tables/table${tabla.id}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.table+xml"/>""")
            }
        }
        append("""</Types>""")
    }

    private fun construirRootRels(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""")
        append("""</Relationships>""")
    }

    private fun construirWorkbook(hojas: List<HojaAnioGenerada>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        hojas.forEach { hoja ->
            append("""<sheet name="${hoja.anio}" sheetId="${hoja.indice}" r:id="rId${hoja.indice}"/>""")
        }
        append("""</sheets>""")
        append("""</workbook>""")
    }

    private fun construirWorkbookRels(hojas: List<HojaAnioGenerada>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        hojas.forEach { hoja ->
            append("""<Relationship Id="rId${hoja.indice}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${hoja.indice}.xml"/>""")
        }
        val stylesId = hojas.size + 1
        append("""<Relationship Id="rId$stylesId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun construirWorksheetRels(tablas: List<DefinicionTablaExcel>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        tablas.forEach { tabla ->
            append("""<Relationship Id="${tabla.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/table" Target="../tables/table${tabla.id}.xml"/>""")
        }
        append("""</Relationships>""")
    }

    private fun construirTableXml(tabla: DefinicionTablaExcel): String = buildString {
        val nombreEscapado = escaparXml(tabla.nombreXml)
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append(
            """<table xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
                """id="${tabla.id}" name="$nombreEscapado" displayName="$nombreEscapado" """ +
                """ref="${tabla.ref}" totalsRowShown="0">""",
        )
        append("""<autoFilter ref="${tabla.ref}"/>""")
        append("""<tableColumns count="${ENCABEZADOS.size}">""")
        ENCABEZADOS.forEachIndexed { indice, encabezado ->
            append("""<tableColumn id="${indice + 1}" name="${escaparXml(encabezado)}"/>""")
        }
        append("""</tableColumns>""")
        append("""<tableStyleInfo name="TableStyleMedium2" showFirstColumn="0" showLastColumn="0" showRowStripes="1" showColumnStripes="0"/>""")
        append("""</table>""")
    }

    private fun construirStyles(): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<numFmts count="1">""")
        append("""<numFmt numFmtId="164" formatCode="#,##0.00"/>""")
        append("""</numFmts>""")
        append("""<fonts count="7">""")
        append("""<font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="13"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FF15803D"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="11"/><color rgb="FFB91C1C"/><name val="Calibri"/></font>""")
        append("""<font><b/><sz val="12"/><color rgb="FF0F172A"/><name val="Calibri"/></font>""")
        append("""</fonts>""")
        append("""<fills count="5">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FF27454D"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/><bgColor indexed="64"/></patternFill></fill>""")
        append("""<fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/><bgColor indexed="64"/></patternFill></fill>""")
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
        append("""<cellXfs count="9">""")
        append("""<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>""")
        append("""<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>""")
        append("""<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>""")
        append("""<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>""")
        append("""<xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="4" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="164" fontId="5" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>""")
        append("""<xf numFmtId="0" fontId="6" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>""")
        append("""</cellXfs>""")
        append("""</styleSheet>""")
    }

    private fun construirWorksheetYTablas(
        anio: Int,
        bloques: List<BloqueTabla>,
        zonaHoraria: ZoneId,
        obtenerSiguienteId: () -> Int,
        nombresUsados: MutableSet<String>,
    ): ContenidoHojaGenerado {
        val bloqueGeneral = bloques.first()
        val filasGeneral = bloqueGeneral.registros
        val totalIngresosAnio = filasGeneral
            .filter { it.tipo == TipoMovimiento.INGRESO }
            .sumOf { it.montoCentavos }
        val totalGastosAnio = filasGeneral
            .filter { it.tipo == TipoMovimiento.EGRESO }
            .sumOf { it.montoCentavos }
        val balanceNetoAnio = totalIngresosAnio - totalGastosAnio

        // Fila 4: banner Tabla General, Fila 5: encabezado, Fila 6: inicio de datos
        val inicioDatosGeneral = 6
        val finDatosGeneral = inicioDatosGeneral + filasGeneral.size - 1

        val tablas = mutableListOf<DefinicionTablaExcel>()
        val xml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
            append("""<cols>""")
            ANCHOS_COLUMNAS.forEachIndexed { indice, ancho ->
                val col = indice + 1
                append("""<col min="$col" max="$col" width="$ancho" customWidth="1"/>""")
            }
            append("""</cols>""")
            append("""<sheetData>""")

            // Fila 1: Título
            append("""<row r="1" ht="24" customHeight="1">""")
            append(celdaTexto("A1", "ContaApp · Finanzas $anio", ESTILO_TITULO))
            append("""</row>""")

            // Fila 2: Resumen KPI anual vinculado solo a Tabla General para evitar doble conteo
            append("""<row r="2" ht="20" customHeight="1">""")
            append(celdaTexto("A2", "Total Ingresos", ESTILO_ETIQUETA_RESUMEN))
            if (filasGeneral.isNotEmpty()) {
                append(celdaFormula("B2", "SUM(H$inicioDatosGeneral:H$finDatosGeneral)", totalIngresosAnio, ESTILO_KPI_INGRESO))
            } else {
                append(celdaNumero("B2", 0L, ESTILO_KPI_INGRESO))
            }
            append(celdaTexto("C2", "Total Gastos", ESTILO_ETIQUETA_RESUMEN))
            if (filasGeneral.isNotEmpty()) {
                append(celdaFormula("D2", "SUM(I$inicioDatosGeneral:I$finDatosGeneral)", totalGastosAnio, ESTILO_KPI_GASTO))
            } else {
                append(celdaNumero("D2", 0L, ESTILO_KPI_GASTO))
            }
            append(celdaTexto("E2", "Balance Neto", ESTILO_ETIQUETA_RESUMEN))
            append(celdaFormula("F2", "B2-D2", balanceNetoAnio, ESTILO_MONEDA_RESUMEN))
            append("""</row>""")

            // Tablas apiladas verticalmente con 2 filas en blanco entre cada bloque
            var filaActual = 4
            bloques.forEachIndexed { indiceBloque, bloque ->
                val filaBanner = filaActual
                val filaEncabezado = filaBanner + 1
                val filaInicioDatos = filaEncabezado + 1
                val filas = bloque.registros

                // Banner de sección
                append("""<row r="$filaBanner" ht="22" customHeight="1">""")
                append(celdaTexto("A$filaBanner", bloque.tituloBanner, ESTILO_SUBTITULO_TABLA))
                for (colIdx in 1 until ENCABEZADOS.size) {
                    append(celdaVacia("${LETRA_COLUMNA[colIdx]}$filaBanner", ESTILO_SUBTITULO_TABLA))
                }
                append("""</row>""")

                // Encabezados de tabla
                append("""<row r="$filaEncabezado" ht="22" customHeight="1">""")
                ENCABEZADOS.forEachIndexed { indice, encabezado ->
                    append(celdaTexto("${LETRA_COLUMNA[indice]}$filaEncabezado", encabezado, ESTILO_ENCABEZADO))
                }
                append("""</row>""")

                val filaFinDatos: Int
                if (filas.isNotEmpty()) {
                    filas.forEachIndexed { indice, registro ->
                        val numeroFila = filaInicioDatos + indice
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
                        val transferenciaCentavos = if (registro.tipo == TipoMovimiento.TRANSFERENCIA) registro.montoCentavos else 0L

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
                        append(celdaNumero("J$numeroFila", transferenciaCentavos, ESTILO_MONEDA))
                        append(celdaTexto("K$numeroFila", registro.moneda, ESTILO_TEXTO))
                        append("""</row>""")
                    }
                    filaFinDatos = filaInicioDatos + filas.size - 1
                } else {
                    // Una fila vacía para mantener un rango de tabla OOXML válido sin fórmulas rotas
                    append("""<row r="$filaInicioDatos">""")
                    LETRA_COLUMNA.forEachIndexed { colIdx, letra ->
                        val estilo = if (colIdx in 7..9) ESTILO_MONEDA else ESTILO_TEXTO
                        append(celdaVacia("$letra$filaInicioDatos", estilo))
                    }
                    append("""</row>""")
                    filaFinDatos = filaInicioDatos
                }

                // Fila de totales de la tabla
                val totalIngresosBloque = filas
                    .filter { it.tipo == TipoMovimiento.INGRESO }
                    .sumOf { it.montoCentavos }
                val totalGastosBloque = filas
                    .filter { it.tipo == TipoMovimiento.EGRESO }
                    .sumOf { it.montoCentavos }
                val totalTransferenciasBloque = filas
                    .filter { it.tipo == TipoMovimiento.TRANSFERENCIA }
                    .sumOf { it.montoCentavos }
                val balanceBloque = totalIngresosBloque - totalGastosBloque

                val filaTotales = filaFinDatos + 1
                append("""<row r="$filaTotales" ht="20" customHeight="1">""")
                append(celdaTexto("E$filaTotales", "Balance Neto", ESTILO_ETIQUETA_RESUMEN))
                append(celdaFormula("F$filaTotales", "H$filaTotales-I$filaTotales", balanceBloque, ESTILO_MONEDA_RESUMEN))
                append(celdaTexto("G$filaTotales", "TOTALES", ESTILO_ETIQUETA_RESUMEN))
                if (filas.isNotEmpty()) {
                    append(celdaFormula("H$filaTotales", "SUM(H$filaInicioDatos:H$filaFinDatos)", totalIngresosBloque, ESTILO_KPI_INGRESO))
                    append(celdaFormula("I$filaTotales", "SUM(I$filaInicioDatos:I$filaFinDatos)", totalGastosBloque, ESTILO_KPI_GASTO))
                    append(celdaFormula("J$filaTotales", "SUM(J$filaInicioDatos:J$filaFinDatos)", totalTransferenciasBloque, ESTILO_MONEDA_RESUMEN))
                } else {
                    append(celdaNumero("H$filaTotales", 0L, ESTILO_KPI_INGRESO))
                    append(celdaNumero("I$filaTotales", 0L, ESTILO_KPI_GASTO))
                    append(celdaNumero("J$filaTotales", 0L, ESTILO_MONEDA_RESUMEN))
                }
                append("""</row>""")

                val tableId = obtenerSiguienteId()
                val nombreUnico = asignarNombreUnico(bloque.prefijoNombreXml, nombresUsados)
                val relId = "rId${indiceBloque + 1}"
                val ref = "A$filaEncabezado:${LETRA_COLUMNA.last()}$filaFinDatos"
                tablas.add(
                    DefinicionTablaExcel(
                        id = tableId,
                        relId = relId,
                        nombreXml = nombreUnico,
                        ref = ref,
                    ),
                )

                // Dejar exactamente 2 filas en blanco antes de la siguiente tabla
                filaActual = filaTotales + 3
            }

            append("""</sheetData>""")
            append("""<tableParts count="${tablas.size}">""")
            tablas.forEach { tabla ->
                append("""<tablePart r:id="${tabla.relId}"/>""")
            }
            append("""</tableParts>""")
            append("""</worksheet>""")
        }

        return ContenidoHojaGenerado(
            worksheetXml = xml,
            tablas = tablas,
        )
    }

    private fun sanitizarIdentificadorExcel(texto: String): String {
        val sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
            .replace(REGEX_DIACRITICOS, "")
        val limpio = sinAcentos
            .replace(REGEX_NO_ALFANUM, "_")
            .replace(REGEX_GUIONES_BAJOS_MULTIPLES, "_")
            .trim('_')
        val base = if (limpio.isEmpty()) "SinNombre" else limpio
        val conPrefijo = if (base.first().isDigit()) "P_$base" else base
        return conPrefijo.take(MAX_LONGITUD_SLUG)
    }

    private fun asignarNombreUnico(
        base: String,
        nombresUsados: MutableSet<String>,
    ): String {
        var candidato = base
        var sufijo = 2
        while (!nombresUsados.add(candidato.lowercase(Locale.ROOT))) {
            candidato = "${base}_$sufijo"
            sufijo++
        }
        return candidato
    }

    private fun celdaTexto(ref: String, valor: String, estilo: Int): String =
        """<c r="$ref" s="$estilo" t="inlineStr"><is><t xml:space="preserve">${escaparXml(valor)}</t></is></c>"""

    private fun celdaVacia(ref: String, estilo: Int): String =
        """<c r="$ref" s="$estilo"/>"""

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

    private data class BloqueTabla(
        val tituloBanner: String,
        val prefijoNombreXml: String,
        val registros: List<RegistroExportacion>,
    )

    private data class DefinicionTablaExcel(
        val id: Int,
        val relId: String,
        val nombreXml: String,
        val ref: String,
    )

    private data class ContenidoHojaGenerado(
        val worksheetXml: String,
        val tablas: List<DefinicionTablaExcel>,
    )

    private data class HojaAnioGenerada(
        val indice: Int,
        val anio: Int,
        val worksheetXml: String,
        val tablas: List<DefinicionTablaExcel>,
    )

    companion object {
        const val MIME_TYPE_XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

        const val TITULO_TABLA_GENERAL = "Tabla General"
        const val PREFIJO_BANNER_PERFIL = "Perfil · "

        private const val ESTILO_TEXTO = 0
        private const val ESTILO_TITULO = 1
        private const val ESTILO_ENCABEZADO = 2
        private const val ESTILO_MONEDA = 3
        private const val ESTILO_ETIQUETA_RESUMEN = 4
        private const val ESTILO_MONEDA_RESUMEN = 5
        private const val ESTILO_KPI_INGRESO = 6
        private const val ESTILO_KPI_GASTO = 7
        private const val ESTILO_SUBTITULO_TABLA = 8

        private const val MAX_LONGITUD_SLUG = 40

        private val REGEX_DIACRITICOS = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val REGEX_NO_ALFANUM = Regex("[^A-Za-z0-9]+")
        private val REGEX_GUIONES_BAJOS_MULTIPLES = Regex("_+")

        private val FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        private val LETRA_COLUMNA = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K")
        private val ANCHOS_COLUMNAS = listOf(18, 13, 14, 16, 32, 14, 16, 15, 15, 15, 10)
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
            "Transferencia",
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
