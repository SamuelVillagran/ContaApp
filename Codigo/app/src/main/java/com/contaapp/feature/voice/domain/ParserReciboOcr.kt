package com.contaapp.feature.voice.domain

import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.TipoMovimiento
import java.time.LocalDate

class ParserReciboOcr(
    private val clasificador: ClasificadorCategoria = ClasificadorCategoriaLexico(),
) {

    fun analizar(
        textoOcr: String,
        categorias: List<Categoria>,
    ): ResultadoAnalisisEntrada? {
        val lineas = textoOcr.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lineas.isEmpty()) return null

        val textoNormalizado = ClasificadorCategoriaLexico.normalizarTexto(textoOcr)
        val tipo = detectarTipo(textoNormalizado)
        val montoCentavos = extraerTotal(lineas)
        val comercio = extraerComercio(lineas)
        val fecha = extraerFecha(textoOcr)

        val (categoriaId, confianzaCat) = clasificador.clasificar(
            texto = "$comercio $textoOcr",
            tipo = tipo,
            categorias = categorias,
        )

        var confianza = 0.25f
        if (montoCentavos != null) confianza += 0.45f
        if (fecha != null) confianza += 0.10f
        confianza += (confianzaCat * 0.20f)

        val borrador = BorradorVoz(
            transcripcionOriginal = textoOcr.trim(),
            montoSugeridoCentavos = montoCentavos,
            confianzaIA = confianza.coerceIn(0f, 1f),
            requiereConfirmacion = true,
            tipoSugerido = tipo,
            categoriaSugeridaId = categoriaId,
        )

        return ResultadoAnalisisEntrada(
            borrador = borrador,
            descripcionSugerida = comercio,
            fechaSugerida = fecha,
        )
    }

    private fun detectarTipo(textoNormalizado: String): TipoMovimiento = when {
        textoNormalizado.contains("comprobante de ingreso") ||
            textoNormalizado.contains("desprendible de pago") ||
            textoNormalizado.contains("recibo de nomina") -> TipoMovimiento.INGRESO
        else -> TipoMovimiento.EGRESO
    }

    private fun extraerTotal(lineas: List<String>): Long? {
        // 1. Buscar líneas prioritarias de TOTAL (evitando SUBTOTAL)
        for (patron in PATRONES_TOTAL) {
            for (i in lineas.indices) {
                val lineaNorm = ClasificadorCategoriaLexico.normalizarTexto(lineas[i])
                if (lineaNorm.contains("subtotal")) continue
                if (patron.containsMatchIn(lineaNorm)) {
                    val enMismaLinea = extraerMayorMontoMonetario(lineas[i])
                    if (enMismaLinea != null) return enMismaLinea
                    if (i + 1 < lineas.size) {
                        val enSiguienteLinea = extraerMayorMontoMonetario(lineas[i + 1])
                        if (enSiguienteLinea != null) return enSiguienteLinea
                    }
                }
            }
        }

        // 2. Fallback: mayor monto monetario plausible en líneas que no sean NIT/teléfono/factura/cambio
        return lineas
            .filterNot { linea ->
                val norm = ClasificadorCategoriaLexico.normalizarTexto(linea)
                PALABRAS_EXCLUIDAS_MONTO.any { norm.contains(it) }
            }
            .mapNotNull { extraerMayorMontoMonetario(it, exigirSeparadorOSimbolo = true) }
            .maxOrNull()
    }

    private fun extraerMayorMontoMonetario(
        linea: String,
        exigirSeparadorOSimbolo: Boolean = false,
    ): Long? {
        val candidatos = REGEX_MONTO_RECIBO.findAll(linea).mapNotNull { match ->
            val raw = match.value.trim()
            val tieneSimbolo = raw.contains('$')
            val tieneSeparador = raw.contains('.') || raw.contains(',')
            val soloDigitos = raw.replace(Regex("[^0-9]"), "")

            if (soloDigitos.isEmpty()) return@mapNotNull null
            if (!tieneSeparador && soloDigitos.length >= 8) return@mapNotNull null // NIT / CUFE / autorización
            if (exigirSeparadorOSimbolo && !tieneSimbolo && !tieneSeparador) return@mapNotNull null

            parsearMontoRecibo(raw)
        }.filter { it > 0L }

        return candidatos.maxOrNull()
    }

    private fun parsearMontoRecibo(raw: String): Long? {
        val limpio = raw.replace("$", "").replace(" ", "").trim()
        if (limpio.isEmpty()) return null

        // Formato colombiano / europeo: 1.234.567 o 1.234,56
        if (limpio.matches(Regex("^\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?$"))) {
            val partes = limpio.replace(".", "").split(",")
            val entero = partes[0].toLongOrNull() ?: return null
            val dec = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + dec
        }

        // Formato US: 1,234,567 o 1,234.56
        if (limpio.matches(Regex("^\\d{1,3}(,\\d{3})+(\\.\\d{1,2})?$"))) {
            val partes = limpio.replace(",", "").split(".")
            val entero = partes[0].toLongOrNull() ?: return null
            val dec = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + dec
        }

        // Decimal con coma o punto (1-2 decimales)
        if (limpio.matches(Regex("^\\d+[.,]\\d{1,2}$"))) {
            val partes = limpio.split(Regex("[.,]"))
            val entero = partes[0].toLongOrNull() ?: return null
            val dec = partes[1].padEnd(2, '0').toLongOrNull() ?: 0L
            return entero * 100L + dec
        }

        val entero = limpio.toLongOrNull() ?: return null
        return entero * 100L
    }

    private fun extraerComercio(lineas: List<String>): String {
        val candidata = lineas.take(6).firstOrNull { linea ->
            val norm = ClasificadorCategoriaLexico.normalizarTexto(linea)
            val tieneLetras = linea.any { it.isLetter() }
            val esRuido = PREFIJOS_RUIDO_COMERCIO.any { norm.startsWith(it) || norm.contains(it) }
            tieneLetras && !esRuido && linea.length in 3..45
        } ?: return "Compra con comprobante"

        return if (candidata == candidata.uppercase()) {
            candidata.lowercase().split(Regex("\\s+")).joinToString(" ") { palabra ->
                palabra.replaceFirstChar { it.uppercase() }
            }
        } else {
            candidata
        }
    }

    private fun extraerFecha(texto: String): LocalDate? {
        REGEX_FECHA_DMY.find(texto)?.let { match ->
            val dia = match.groupValues[1].toIntOrNull() ?: return@let
            val mes = match.groupValues[2].toIntOrNull() ?: return@let
            val anioRaw = match.groupValues[3].toIntOrNull() ?: return@let
            val anio = if (anioRaw < 100) 2000 + anioRaw else anioRaw
            if (anio in 2000..2100) {
                runCatching { LocalDate.of(anio, mes, dia) }.getOrNull()?.let { return it }
            }
        }
        REGEX_FECHA_YMD.find(texto)?.let { match ->
            val anio = match.groupValues[1].toIntOrNull() ?: return@let
            val mes = match.groupValues[2].toIntOrNull() ?: return@let
            val dia = match.groupValues[3].toIntOrNull() ?: return@let
            if (anio in 2000..2100) {
                runCatching { LocalDate.of(anio, mes, dia) }.getOrNull()?.let { return it }
            }
        }
        return null
    }

    companion object {
        private val PATRONES_TOTAL = listOf(
            Regex("\\btotal\\s+a\\s+pagar\\b"),
            Regex("\\btotal\\s+pagar\\b"),
            Regex("\\bvalor\\s+total\\b"),
            Regex("\\bgran\\s+total\\b"),
            Regex("\\bneto\\s+a\\s+pagar\\b"),
            Regex("\\bimporte\\s+total\\b"),
            Regex("\\ba\\s+pagar\\b"),
            Regex("\\btotal\\b"),
        )
        private val PALABRAS_EXCLUIDAS_MONTO = listOf(
            "nit", "tel", "pbx", "fact", "aut", "aprob", "cufe", "cambio", "devuelta", "efectivo recibido",
        )
        private val PREFIJOS_RUIDO_COMERCIO = listOf(
            "nit", "regimen", "factura", "tel", "pbx", "dir", "calle", "cra", "carrera",
            "fecha", "hora", "caja", "cajero", "iva", "subtotal", "responsable", "resolucion",
        )
        private val REGEX_MONTO_RECIBO = Regex(
            "\\$?\\s*(?:\\d{1,3}(?:[.,]\\d{3})+(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)",
        )
        private val REGEX_FECHA_DMY = Regex("\\b(\\d{1,2})[/\\-](\\d{1,2})[/\\-](\\d{2,4})\\b")
        private val REGEX_FECHA_YMD = Regex("\\b(\\d{4})[/\\-](\\d{1,2})[/\\-](\\d{1,2})\\b")
    }
}
