package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

data class ResultadoLecturaExcel(
    val registros: List<RegistroExportacion>,
    val cantidadFilasInvalidas: Int,
)

class LectorExcelXlsx {

    fun leerWorkbookBytes(
        bytes: ByteArray,
        zonaHoraria: ZoneId = ZoneId.systemDefault(),
    ): Result<ResultadoLecturaExcel> = runCatching {
        val entradas = descomprimirZipSeguro(bytes)
        val workbookBytes = entradas["xl/workbook.xml"]
            ?: throw IllegalArgumentException("El archivo seleccionado no es un Excel (.xlsx) válido")

        val sharedStrings = entradas["xl/sharedStrings.xml"]
            ?.let(::parsearSharedStrings)
            .orEmpty()

        val rutasHojas = resolverRutasHojas(
            workbookBytes = workbookBytes,
            relsBytes = entradas["xl/_rels/workbook.xml.rels"],
            entradasDisponibles = entradas.keys,
        )
        if (rutasHojas.isEmpty()) {
            throw IllegalArgumentException("El archivo Excel no contiene hojas para importar")
        }

        val todosRegistros = mutableListOf<RegistroExportacion>()
        var totalFilasInvalidas = 0
        var tablasDetectadasEnWorkbook = 0

        for (rutaHoja in rutasHojas) {
            val hojaBytes = entradas[rutaHoja] ?: continue
            val resultadoHoja = parsearHoja(
                hojaBytes = hojaBytes,
                sharedStrings = sharedStrings,
                zonaHoraria = zonaHoraria,
            )
            tablasDetectadasEnWorkbook += resultadoHoja.tablasDetectadas
            todosRegistros.addAll(resultadoHoja.registros)
            totalFilasInvalidas += resultadoHoja.filasInvalidas
        }

        if (tablasDetectadasEnWorkbook == 0) {
            throw IllegalArgumentException("El archivo Excel no tiene el formato de ContaApp")
        }

        ResultadoLecturaExcel(
            registros = todosRegistros,
            cantidadFilasInvalidas = totalFilasInvalidas,
        )
    }

    private fun descomprimirZipSeguro(bytes: ByteArray): Map<String, ByteArray> {
        val entradas = linkedMapOf<String, ByteArray>()
        var bytesTotales = 0L
        val buffer = ByteArray(8192)

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entrada = zip.nextEntry
            while (entrada != null) {
                if (!entrada.isDirectory) {
                    val nombre = entrada.name
                        .replace('\\', '/')
                        .trimStart('/')
                    val salida = ByteArrayOutputStream()
                    var bytesEntrada = 0L
                    while (true) {
                        val leidos = zip.read(buffer)
                        if (leidos <= 0) break
                        bytesEntrada += leidos
                        bytesTotales += leidos
                        if (bytesEntrada > MAX_BYTES_POR_ENTRADA || bytesTotales > MAX_BYTES_TOTALES_ZIP) {
                            throw IllegalArgumentException("El archivo Excel excede el tamaño máximo permitido")
                        }
                        salida.write(buffer, 0, leidos)
                    }
                    entradas[nombre] = salida.toByteArray()
                }
                zip.closeEntry()
                entrada = zip.nextEntry
            }
        }
        return entradas
    }

    private fun parsearXmlSeguro(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            runCatching {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            runCatching {
                setFeature("http://xml.org/sax/features/external-general-entities", false)
            }
            runCatching {
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun parsearSharedStrings(bytes: ByteArray): List<String> {
        val doc = parsearXmlSeguro(bytes)
        val nodosSi = doc.getElementsByTagNameNS("*", "si")
        val resultado = ArrayList<String>(nodosSi.length)
        for (i in 0 until nodosSi.length) {
            val elementoSi = nodosSi.item(i) as? Element ?: continue
            val textos = elementoSi.getElementsByTagNameNS("*", "t")
            val contenido = buildString {
                for (j in 0 until textos.length) {
                    append(textos.item(j).textContent.orEmpty())
                }
            }
            resultado.add(contenido)
        }
        return resultado
    }

    private fun resolverRutasHojas(
        workbookBytes: ByteArray,
        relsBytes: ByteArray?,
        entradasDisponibles: Set<String>,
    ): List<String> {
        val targetsPorId = mutableMapOf<String, String>()
        if (relsBytes != null) {
            val relsDoc = parsearXmlSeguro(relsBytes)
            val relaciones = relsDoc.getElementsByTagNameNS("*", "Relationship")
            for (i in 0 until relaciones.length) {
                val rel = relaciones.item(i) as? Element ?: continue
                val id = rel.getAttribute("Id")
                val target = rel.getAttribute("Target")
                if (id.isNotBlank() && target.isNotBlank()) {
                    targetsPorId[id] = normalizarRutaWorksheet(target)
                }
            }
        }

        val workbookDoc = parsearXmlSeguro(workbookBytes)
        val hojas = workbookDoc.getElementsByTagNameNS("*", "sheet")
        val rutas = mutableListOf<String>()
        for (i in 0 until hojas.length) {
            val hoja = hojas.item(i) as? Element ?: continue
            val rId = hoja.getAttributeNS(NS_OFFICE_REL, "id")
                .ifBlank { hoja.getAttribute("r:id") }
            val ruta = targetsPorId[rId]
            if (ruta != null && ruta in entradasDisponibles) {
                rutas.add(ruta)
            }
        }

        if (rutas.isNotEmpty()) {
            return rutas
        }

        return entradasDisponibles
            .filter { REGEX_WORKSHEET_PATH.matches(it) }
            .sortedWith(compareBy({ extraerIndiceHoja(it) }, { it }))
    }

    private fun normalizarRutaWorksheet(target: String): String {
        val limpio = target.replace('\\', '/').trimStart('/')
        return when {
            limpio.startsWith("xl/") -> limpio
            limpio.startsWith("../") -> "xl/${limpio.removePrefix("../")}"
            else -> "xl/$limpio"
        }
    }

    private fun extraerIndiceHoja(ruta: String): Int {
        val match = REGEX_WORKSHEET_PATH.find(ruta) ?: return Int.MAX_VALUE
        return match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
    }

    private fun parsearHoja(
        hojaBytes: ByteArray,
        sharedStrings: List<String>,
        zonaHoraria: ZoneId,
    ): ResultadoHoja {
        val doc = parsearXmlSeguro(hojaBytes)
        val filasLeidas = leerFilas(doc, sharedStrings)
        if (filasLeidas.isEmpty()) {
            return ResultadoHoja(emptyList(), 0, 0)
        }

        val filasPorNumero = filasLeidas.associateBy { it.numero }
        val registrosGeneral = mutableListOf<RegistroExportacion>()
        var invalidasGeneral = 0
        var filasEnGeneral = 0

        val registrosPerfiles = mutableListOf<RegistroExportacion>()
        var invalidasPerfiles = 0

        var tablasDetectadas = 0
        var indiceTablaEnHoja = 0
        var tablaActual: EstadoTablaActiva? = null

        for (fila in filasLeidas) {
            val mapaEncabezado = detectarEncabezado(fila.celdas)
            if (mapaEncabezado != null) {
                val filaAnterior = filasPorNumero[fila.numero - 1]
                val tipoTabla = clasificarTablaPorBanner(
                    filaAnterior = filaAnterior,
                    esPrimeraTablaDeHoja = indiceTablaEnHoja == 0,
                )
                indiceTablaEnHoja++
                tablasDetectadas++
                tablaActual = EstadoTablaActiva(
                    tipo = tipoTabla,
                    columnas = mapaEncabezado,
                )
                continue
            }

            val activa = tablaActual ?: continue

            if (esBannerDeNuevaTabla(fila.celdas)) {
                tablaActual = null
                continue
            }

            if (esFilaTotales(fila.celdas, activa.columnas)) {
                tablaActual = null
                continue
            }

            if (esFilaVacia(fila.celdas)) {
                continue
            }

            val registro = parsearFilaRegistro(
                celdas = fila.celdas,
                columnas = activa.columnas,
                perfilPorDefecto = (activa.tipo as? TipoTabla.Perfil)?.nombre,
                zonaHoraria = zonaHoraria,
            )

            when (activa.tipo) {
                TipoTabla.General -> {
                    filasEnGeneral++
                    if (registro != null) {
                        registrosGeneral.add(registro)
                    } else {
                        invalidasGeneral++
                    }
                }

                is TipoTabla.Perfil -> {
                    if (registro != null) {
                        registrosPerfiles.add(registro)
                    } else {
                        invalidasPerfiles++
                    }
                }
            }
        }

        return if (filasEnGeneral > 0) {
            ResultadoHoja(
                registros = registrosGeneral,
                filasInvalidas = invalidasGeneral,
                tablasDetectadas = tablasDetectadas,
            )
        } else {
            ResultadoHoja(
                registros = registrosPerfiles,
                filasInvalidas = invalidasPerfiles,
                tablasDetectadas = tablasDetectadas,
            )
        }
    }

    private fun leerFilas(
        doc: Document,
        sharedStrings: List<String>,
    ): List<FilaLeida> {
        val nodosRow = doc.getElementsByTagNameNS("*", "row")
        val filas = mutableListOf<FilaLeida>()
        var numeroFallback = 1

        for (i in 0 until nodosRow.length) {
            val elementoRow = nodosRow.item(i) as? Element ?: continue
            val numeroFila = elementoRow.getAttribute("r").toIntOrNull() ?: numeroFallback
            numeroFallback = numeroFila + 1

            val celdas = mutableMapOf<Int, CeldaLeida>()
            var siguienteColumna = 0
            val hijos = elementoRow.childNodes
            for (j in 0 until hijos.length) {
                val nodo = hijos.item(j)
                if (nodo.nodeType != Node.ELEMENT_NODE) continue
                val elementoCelda = nodo as Element
                if (elementoCelda.localName != "c" && elementoCelda.tagName != "c") continue

                val ref = elementoCelda.getAttribute("r")
                val indiceCol = if (ref.isNotBlank()) {
                    extraerIndiceColumna(ref) ?: siguienteColumna
                } else {
                    siguienteColumna
                }
                siguienteColumna = indiceCol + 1

                val celda = extraerCelda(elementoCelda, sharedStrings)
                if (celda != null) {
                    celdas[indiceCol] = celda
                }
            }
            filas.add(FilaLeida(numero = numeroFila, celdas = celdas))
        }

        return filas.sortedBy { it.numero }
    }

    private fun extraerIndiceColumna(ref: String): Int? {
        var indice = 0
        var encontroLetra = false
        for (c in ref) {
            if (c in 'A'..'Z') {
                indice = indice * 26 + (c - 'A' + 1)
                encontroLetra = true
            } else if (c in 'a'..'z') {
                indice = indice * 26 + (c - 'a' + 1)
                encontroLetra = true
            } else {
                break
            }
        }
        return if (encontroLetra) indice - 1 else null
    }

    private fun extraerCelda(
        elementoCelda: Element,
        sharedStrings: List<String>,
    ): CeldaLeida? {
        val tipo = elementoCelda.getAttribute("t")
        return when (tipo) {
            "s" -> {
                val indice = obtenerTextoHijo(elementoCelda, "v").trim().toIntOrNull() ?: return null
                val valor = sharedStrings.getOrNull(indice) ?: return null
                CeldaLeida(texto = valor, esNumerica = false)
            }

            "inlineStr" -> {
                val elementoIs = obtenerPrimerHijo(elementoCelda, "is") ?: return null
                val nodosT = elementoIs.getElementsByTagNameNS("*", "t")
                val texto = buildString {
                    for (i in 0 until nodosT.length) {
                        append(nodosT.item(i).textContent.orEmpty())
                    }
                }
                CeldaLeida(texto = texto, esNumerica = false)
            }

            "str", "e" -> {
                val texto = obtenerTextoHijo(elementoCelda, "v")
                if (texto.isEmpty()) null else CeldaLeida(texto = texto, esNumerica = false)
            }

            "b" -> {
                val texto = obtenerTextoHijo(elementoCelda, "v")
                if (texto.isEmpty()) null else CeldaLeida(texto = texto, esNumerica = false)
            }

            else -> {
                val texto = obtenerTextoHijo(elementoCelda, "v")
                if (texto.isEmpty()) null else CeldaLeida(texto = texto, esNumerica = true)
            }
        }
    }

    private fun obtenerPrimerHijo(padre: Element, nombreLocal: String): Element? {
        val hijos = padre.childNodes
        for (i in 0 until hijos.length) {
            val nodo = hijos.item(i)
            if (nodo.nodeType != Node.ELEMENT_NODE) continue
            val elem = nodo as Element
            if (elem.localName == nombreLocal || elem.tagName == nombreLocal) {
                return elem
            }
        }
        return null
    }

    private fun obtenerTextoHijo(padre: Element, nombreLocal: String): String {
        return obtenerPrimerHijo(padre, nombreLocal)?.textContent.orEmpty()
    }

    private fun detectarEncabezado(celdas: Map<Int, CeldaLeida>): MapaColumnas? {
        var colFecha: Int? = null
        var colTipo: Int? = null
        var colCategoria: Int? = null
        var colDescripcion: Int? = null
        var colPerfil: Int? = null
        var colMetodoPago: Int? = null
        var colIngreso: Int? = null
        var colGasto: Int? = null
        var colTransferencia: Int? = null
        var colMoneda: Int? = null

        for ((col, celda) in celdas) {
            when (normalizarEtiqueta(celda.texto)) {
                "fecha" -> colFecha = col
                "tipo" -> colTipo = col
                "categoria" -> colCategoria = col
                "descripcion" -> colDescripcion = col
                "perfil" -> colPerfil = col
                "metodo de pago", "metodo" -> colMetodoPago = col
                "ingreso", "ingresos" -> colIngreso = col
                "gasto", "gastos", "egreso", "egresos" -> colGasto = col
                "transferencia", "transferencias" -> colTransferencia = col
                "moneda" -> colMoneda = col
            }
        }

        return if (
            colFecha != null &&
            colTipo != null &&
            colDescripcion != null &&
            colIngreso != null &&
            colGasto != null
        ) {
            MapaColumnas(
                fecha = colFecha,
                tipo = colTipo,
                categoria = colCategoria,
                descripcion = colDescripcion,
                perfil = colPerfil,
                metodoPago = colMetodoPago,
                ingreso = colIngreso,
                gasto = colGasto,
                transferencia = colTransferencia,
                moneda = colMoneda,
            )
        } else {
            null
        }
    }

    private fun clasificarTablaPorBanner(
        filaAnterior: FilaLeida?,
        esPrimeraTablaDeHoja: Boolean,
    ): TipoTabla {
        val textoBanner = filaAnterior?.let(::extraerTextoBanner).orEmpty()
        val normalizado = normalizarEtiqueta(textoBanner)
        return when {
            normalizado.startsWith("tabla general") -> TipoTabla.General
            normalizado.startsWith("perfil") -> {
                TipoTabla.Perfil(extraerNombrePerfilDeBanner(textoBanner))
            }

            esPrimeraTablaDeHoja -> TipoTabla.General
            else -> TipoTabla.Perfil(null)
        }
    }

    private fun esBannerDeNuevaTabla(celdas: Map<Int, CeldaLeida>): Boolean {
        val primeraNoVacia = celdas.entries
            .sortedBy { it.key }
            .firstOrNull { it.value.texto.isNotBlank() }
            ?: return false
        val otrasConTexto = celdas.entries.count { (col, celda) ->
            col != primeraNoVacia.key && celda.texto.isNotBlank()
        }
        if (otrasConTexto > 0) return false
        val normalizado = normalizarEtiqueta(primeraNoVacia.value.texto)
        return normalizado.startsWith("tabla general") || normalizado.startsWith("perfil")
    }

    private fun extraerTextoBanner(fila: FilaLeida): String {
        val celdaA = fila.celdas[0]?.texto?.trim().orEmpty()
        if (celdaA.isNotEmpty()) return celdaA
        return fila.celdas.entries
            .sortedBy { it.key }
            .firstOrNull { it.value.texto.isNotBlank() }
            ?.value?.texto?.trim()
            .orEmpty()
    }

    private fun extraerNombrePerfilDeBanner(textoBanner: String): String? {
        val separadores = listOf("·", ":", "-")
        for (sep in separadores) {
            val idx = textoBanner.indexOf(sep)
            if (idx >= 0) {
                val candidato = textoBanner.substring(idx + sep.length).trim()
                if (candidato.isNotEmpty()) return candidato
            }
        }
        return null
    }

    private fun esFilaTotales(
        celdas: Map<Int, CeldaLeida>,
        columnas: MapaColumnas,
    ): Boolean {
        val fechaTexto = celdas[columnas.fecha]?.texto?.trim().orEmpty()
        if (fechaTexto.isNotEmpty()) return false
        return celdas.values.any { it.texto.trim().equals("TOTALES", ignoreCase = true) }
    }

    private fun esFilaVacia(celdas: Map<Int, CeldaLeida>): Boolean =
        celdas.values.all { it.texto.isBlank() }

    private fun parsearFilaRegistro(
        celdas: Map<Int, CeldaLeida>,
        columnas: MapaColumnas,
        perfilPorDefecto: String?,
        zonaHoraria: ZoneId,
    ): RegistroExportacion? {
        val celdaFecha = celdas[columnas.fecha] ?: return null
        val fecha = parsearFecha(celdaFecha, zonaHoraria) ?: return null

        val ingresoCentavos = parsearMontoCentavos(celdas[columnas.ingreso])
        val gastoCentavos = parsearMontoCentavos(celdas[columnas.gasto])
        val transferenciaCentavos = columnas.transferencia?.let { parsearMontoCentavos(celdas[it]) } ?: 0L

        val tipoTextoNorm = normalizarEtiqueta(celdas[columnas.tipo]?.texto.orEmpty())
        val tipo = when {
            tipoTextoNorm.startsWith("ingreso") -> TipoMovimiento.INGRESO
            tipoTextoNorm.startsWith("gasto") || tipoTextoNorm.startsWith("egreso") -> TipoMovimiento.EGRESO
            tipoTextoNorm.startsWith("transfer") -> TipoMovimiento.TRANSFERENCIA
            ingresoCentavos > 0L -> TipoMovimiento.INGRESO
            gastoCentavos > 0L -> TipoMovimiento.EGRESO
            transferenciaCentavos > 0L -> TipoMovimiento.TRANSFERENCIA
            else -> return null
        }

        val montoCentavos = when (tipo) {
            TipoMovimiento.INGRESO -> ingresoCentavos
            TipoMovimiento.EGRESO -> gastoCentavos
            TipoMovimiento.TRANSFERENCIA -> transferenciaCentavos
        }
        if (montoCentavos <= 0L) return null

        val categoriaNombre = columnas.categoria
            ?.let { celdas[it]?.texto?.trim() }
            ?.takeIf { it.isNotEmpty() }
            ?: "Sin categoría"

        val descripcionCruda = celdas[columnas.descripcion]?.texto?.trim().orEmpty()
        val descripcion = when {
            descripcionCruda.isNotEmpty() -> descripcionCruda
            categoriaNombre != "Sin categoría" -> categoriaNombre
            else -> return null
        }

        val perfilNombre = columnas.perfil
            ?.let { celdas[it]?.texto?.trim() }
            ?.takeIf { it.isNotEmpty() }
            ?: perfilPorDefecto?.takeIf { it.isNotBlank() }
            ?: "Personal"

        val metodoPagoNombre = columnas.metodoPago
            ?.let { celdas[it]?.texto?.trim() }
            ?.takeIf { it.isNotEmpty() }
            ?: "Efectivo"

        val monedaCruda = columnas.moneda
            ?.let { celdas[it]?.texto?.trim()?.uppercase(Locale.ROOT) }
            ?.takeIf { it.isNotEmpty() }
            ?: "COP"
        if (runCatching { Currency.getInstance(monedaCruda) }.isFailure) {
            return null
        }

        return RegistroExportacion(
            fecha = fecha,
            tipo = tipo,
            categoriaNombre = categoriaNombre,
            descripcion = descripcion,
            perfilNombre = perfilNombre,
            metodoPagoNombre = metodoPagoNombre,
            montoCentavos = montoCentavos,
            moneda = monedaCruda,
        )
    }

    private fun parsearFecha(
        celda: CeldaLeida,
        zonaHoraria: ZoneId,
    ): Instant? {
        val texto = celda.texto.trim()
        if (texto.isEmpty()) return null

        if (celda.esNumerica) {
            val serial = texto.toBigDecimalOrNull() ?: return null
            return serialExcelAInstant(serial, zonaHoraria)
        }

        for (formatter in FORMATOS_FECHA_HORA) {
            val localDateTime = runCatching { LocalDateTime.parse(texto, formatter) }.getOrNull()
            if (localDateTime != null) {
                return localDateTime.atZone(zonaHoraria).toInstant()
            }
        }
        for (formatter in FORMATOS_SOLO_FECHA) {
            val localDate = runCatching { LocalDate.parse(texto, formatter) }.getOrNull()
            if (localDate != null) {
                return localDate.atTime(LocalTime.NOON).atZone(zonaHoraria).toInstant()
            }
        }
        return runCatching { Instant.parse(texto) }.getOrNull()
    }

    private fun serialExcelAInstant(
        serial: BigDecimal,
        zonaHoraria: ZoneId,
    ): Instant? = runCatching {
        val diasEnteros = serial.toLong()
        val fraccionDia = serial.subtract(BigDecimal.valueOf(diasEnteros))
        var segundos = fraccionDia
            .multiply(SEGUNDOS_POR_DIA)
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
        var diasAjustados = diasEnteros
        if (segundos >= 86_400L) {
            segundos -= 86_400L
            diasAjustados += 1L
        } else if (segundos < 0L) {
            segundos += 86_400L
            diasAjustados -= 1L
        }
        val fecha = EPOCA_EXCEL.plusDays(diasAjustados)
        val hora = LocalTime.ofSecondOfDay(segundos)
        LocalDateTime.of(fecha, hora).atZone(zonaHoraria).toInstant()
    }.getOrNull()

    private fun parsearMontoCentavos(celda: CeldaLeida?): Long {
        if (celda == null) return 0L
        val crudo = celda.texto.trim()
        if (crudo.isEmpty()) return 0L

        val decimal = if (celda.esNumerica) {
            crudo.toBigDecimalOrNull()
        } else {
            normalizarNumeroTexto(crudo)?.toBigDecimalOrNull()
        } ?: return -1L

        return runCatching {
            decimal.multiply(CIEN).setScale(0, RoundingMode.HALF_UP).longValueExact()
        }.getOrDefault(-1L)
    }

    private fun normalizarNumeroTexto(texto: String): String? {
        val limpio = texto.replace(REGEX_SIMBOLOS_MONEDA, "").trim()
        if (limpio.isEmpty()) return null

        val ultimaComa = limpio.lastIndexOf(',')
        val ultimoPunto = limpio.lastIndexOf('.')

        return when {
            ultimaComa >= 0 && ultimoPunto >= 0 -> {
                if (ultimaComa > ultimoPunto) {
                    // Formato 1.234,56
                    limpio.replace(".", "").replace(',', '.')
                } else {
                    // Formato 1,234.56
                    limpio.replace(",", "")
                }
            }

            ultimaComa >= 0 -> {
                val decimales = limpio.length - ultimaComa - 1
                if (decimales in 1..2 && limpio.count { it == ',' } == 1) {
                    limpio.replace(',', '.')
                } else {
                    limpio.replace(",", "")
                }
            }

            ultimoPunto >= 0 -> {
                val decimales = limpio.length - ultimoPunto - 1
                if (decimales == 3 && limpio.count { it == '.' } >= 1) {
                    limpio.replace(".", "")
                } else {
                    limpio
                }
            }

            else -> limpio
        }
    }

    private fun normalizarEtiqueta(texto: String): String =
        Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
            .replace(REGEX_DIACRITICOS, "")
            .lowercase(Locale.ROOT)
            .replace(REGEX_ESPACIOS, " ")

    private data class CeldaLeida(
        val texto: String,
        val esNumerica: Boolean,
    )

    private data class FilaLeida(
        val numero: Int,
        val celdas: Map<Int, CeldaLeida>,
    )

    private data class MapaColumnas(
        val fecha: Int,
        val tipo: Int,
        val categoria: Int?,
        val descripcion: Int,
        val perfil: Int?,
        val metodoPago: Int?,
        val ingreso: Int,
        val gasto: Int,
        val transferencia: Int?,
        val moneda: Int?,
    )

    private sealed interface TipoTabla {
        data object General : TipoTabla
        data class Perfil(val nombre: String?) : TipoTabla
    }

    private data class EstadoTablaActiva(
        val tipo: TipoTabla,
        val columnas: MapaColumnas,
    )

    private data class ResultadoHoja(
        val registros: List<RegistroExportacion>,
        val filasInvalidas: Int,
        val tablasDetectadas: Int,
    )

    companion object {
        private const val NS_OFFICE_REL =
            "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
        private const val MAX_BYTES_POR_ENTRADA = 20L * 1024L * 1024L
        private const val MAX_BYTES_TOTALES_ZIP = 50L * 1024L * 1024L

        private val EPOCA_EXCEL: LocalDate = LocalDate.of(1899, 12, 30)
        private val SEGUNDOS_POR_DIA: BigDecimal = BigDecimal.valueOf(86_400L)
        private val CIEN: BigDecimal = BigDecimal.valueOf(100L)

        private val REGEX_WORKSHEET_PATH = Regex("^xl/worksheets/sheet(\\d+)\\.xml$", RegexOption.IGNORE_CASE)
        private val REGEX_DIACRITICOS = Regex("\\p{InCombiningDiacriticalMarks}+")
        private val REGEX_ESPACIOS = Regex("\\s+")
        private val REGEX_SIMBOLOS_MONEDA = Regex("[^0-9,.-]")

        private val FORMATOS_FECHA_HORA = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("d/M/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("d/M/yyyy HH:mm:ss"),
        )
        private val FORMATOS_SOLO_FECHA = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
        )
    }
}
