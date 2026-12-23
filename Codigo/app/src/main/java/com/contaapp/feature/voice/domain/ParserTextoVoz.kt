package com.contaapp.feature.voice.domain

import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.TipoMovimiento
import java.time.LocalDate
import kotlin.math.roundToLong

class ParserTextoVoz(
    private val clasificador: ClasificadorCategoria = ClasificadorCategoriaLexico(),
) {

    fun analizar(
        transcripcion: String,
        categorias: List<Categoria>,
        hoy: LocalDate = LocalDate.now(),
    ): ResultadoAnalisisEntrada? {
        val original = transcripcion.trim()
        if (original.isEmpty()) return null

        val normalizado = ClasificadorCategoriaLexico.normalizarTexto(original)
        val tipo = detectarTipo(normalizado)
        val fecha = detectarFecha(normalizado, hoy)
        val montoMatch = extraerMonto(original, normalizado)
        val descripcion = limpiarDescripcion(original, montoMatch?.textoCoincidencia)

        val (categoriaId, confianzaCategoria) = clasificador.clasificar(
            texto = "$descripcion $original",
            tipo = tipo,
            categorias = categorias,
        )

        val confianza = buildConfianza(
            tieneMonto = montoMatch != null,
            tieneDescripcion = descripcion.isNotBlank(),
            confianzaCategoria = confianzaCategoria,
        )

        val borrador = BorradorVoz(
            transcripcionOriginal = original,
            montoSugeridoCentavos = montoMatch?.centavos,
            confianzaIA = confianza,
            requiereConfirmacion = true,
            tipoSugerido = tipo,
            categoriaSugeridaId = categoriaId,
        )

        return ResultadoAnalisisEntrada(
            borrador = borrador,
            descripcionSugerida = descripcion,
            fechaSugerida = fecha,
        )
    }

    private fun detectarTipo(normalizado: String): TipoMovimiento {
        val puntajeIngreso = PALABRAS_INGRESO.count { normalizado.contains(it) }
        val puntajeEgreso = PALABRAS_EGRESO.count { normalizado.contains(it) }
        return if (puntajeIngreso > puntajeEgreso) TipoMovimiento.INGRESO else TipoMovimiento.EGRESO
    }

    private fun detectarFecha(normalizado: String, hoy: LocalDate): LocalDate? = when {
        Regex("\\b(antier|anteayer)\\b").containsMatchIn(normalizado) -> hoy.minusDays(2)
        Regex("\\bayer\\b").containsMatchIn(normalizado) -> hoy.minusDays(1)
        Regex("\\bhoy\\b").containsMatchIn(normalizado) -> hoy
        else -> null
    }

    private fun extraerMonto(original: String, normalizado: String): MatchMonto? {
        // 1. "medio millón"
        REGEX_MEDIO_MILLON.find(normalizado)?.let { match ->
            return MatchMonto(50_000_000L, match.value)
        }

        // 2. Número + multiplicador ("1.5 millones", "2 millones", "50 mil", "25 lucas", "50k")
        REGEX_NUMERO_MULTIPLICADOR.find(normalizado)?.let { match ->
            val numeroTexto = match.groupValues[1].replace(",", ".")
            val multiplicadorTexto = match.groupValues[2]
            val base = numeroTexto.toDoubleOrNull()
            if (base != null && base > 0.0) {
                val factor = when {
                    multiplicadorTexto.startsWith("millon") -> 1_000_000.0
                    else -> 1_000.0
                }
                val centavos = (base * factor * 100.0).roundToLong()
                if (centavos > 0L) {
                    return MatchMonto(centavos, match.value)
                }
            }
        }

        // 3. Número formateado con o sin miles/decimales ("$50.000", "1.200.000", "50000", "123,45")
        REGEX_NUMERO_FORMATEADO.find(original)?.let { match ->
            val centavos = parsearNumeroMonetario(match.value)
            if (centavos != null && centavos > 0L) {
                return MatchMonto(centavos, match.value)
            }
        }

        // 4. Número hablado en español ("cincuenta mil", "quince mil", "un millón", "dos mil quinientos")
        return extraerNumeroEnPalabras(normalizado)
    }

    private fun parsearNumeroMonetario(raw: String): Long? {
        val sinSimbolo = raw.trim().replace("$", "").replace(" ", "")
        if (sinSimbolo.isEmpty()) return null

        // Si tiene punto seguido de exactamente 3 dígitos (repetible), es separador de miles
        if (sinSimbolo.matches(Regex("^\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?$"))) {
            val partes = sinSimbolo.replace(".", "").split(",")
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        // Si tiene coma con 1-2 decimales
        if (sinSimbolo.matches(Regex("^\\d+(,\\d{1,2})$"))) {
            val partes = sinSimbolo.split(",")
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes[1].padEnd(2, '0').toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        // Entero simple (evita confundir años/teléfonos? En voz normalmente es el monto)
        val entero = sinSimbolo.replace(".", "").replace(",", "").toLongOrNull() ?: return null
        return if (entero > 0L) entero * 100L else null
    }

    private fun extraerNumeroEnPalabras(normalizado: String): MatchMonto? {
        val tokens = normalizado.split(Regex("\\s+")).filter { it.isNotBlank() }
        var i = 0
        while (i < tokens.size) {
            val primero = tokens[i].trim(',', '.', ';', ':')
            if (esTokenNumerico(primero)) {
                val recolectados = mutableListOf<String>()
                var j = i
                while (j < tokens.size) {
                    val actual = tokens[j].trim(',', '.', ';', ':')
                    if (esTokenNumerico(actual) || (actual == "y" && recolectados.isNotEmpty() && j + 1 < tokens.size && esTokenNumerico(tokens[j + 1].trim(',', '.', ';', ':')))) {
                        recolectados.add(actual)
                        j++
                    } else {
                        break
                    }
                }
                val valor = convertirPalabrasANumero(recolectados)
                if (valor != null && valor > 0L) {
                    return MatchMonto(valor * 100L, recolectados.joinToString(" "))
                }
                i = j
            } else {
                i++
            }
        }
        return null
    }

    private fun esTokenNumerico(token: String): Boolean =
        token in UNIDADES ||
            token in DECENAS ||
            token in CENTENAS ||
            token == "mil" ||
            token == "millon" ||
            token == "millones"

    private fun convertirPalabrasANumero(tokens: List<String>): Long? {
        var total = 0L
        var actual = 0L
        var vioNumero = false

        tokens.forEach { token ->
            when {
                token == "y" -> Unit
                token in UNIDADES -> {
                    actual += UNIDADES.getValue(token)
                    vioNumero = true
                }
                token in DECENAS -> {
                    actual += DECENAS.getValue(token)
                    vioNumero = true
                }
                token in CENTENAS -> {
                    actual += CENTENAS.getValue(token)
                    vioNumero = true
                }
                token == "mil" -> {
                    val mult = if (actual == 0L) 1L else actual
                    total += mult * 1_000L
                    actual = 0L
                    vioNumero = true
                }
                token == "millon" || token == "millones" -> {
                    val mult = if (actual == 0L) 1L else actual
                    total += mult * 1_000_000L
                    actual = 0L
                    vioNumero = true
                }
            }
        }
        val resultado = total + actual
        return if (vioNumero && resultado > 0L) resultado else null
    }

    private fun limpiarDescripcion(original: String, textoMonto: String?): String {
        var limpio = original
        if (!textoMonto.isNullOrBlank()) {
            limpio = Regex(Regex.escape(textoMonto), RegexOption.IGNORE_CASE)
                .replaceFirst(limpio, " ")
            // Si el monto estaba en texto sin acentos ("un millon" vs "un millón")
            val normLimpio = ClasificadorCategoriaLexico.normalizarTexto(limpio)
            val normMonto = ClasificadorCategoriaLexico.normalizarTexto(textoMonto)
            val idx = normLimpio.indexOf(normMonto)
            if (idx >= 0 && idx + normMonto.length <= limpio.length) {
                limpio = limpio.removeRange(idx, idx + normMonto.length)
            }
        }

        // Quitar verbos de acción iniciales
        limpio = REGEX_VERBO_INICIAL.replaceFirst(limpio.trim(), "")
        // Quitar palabras de moneda y fechas relativas
        limpio = REGEX_RUIDO_MONEDA_FECHA.replace(limpio, " ")
        // Normalizar espacios
        limpio = limpio.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ';', ':')
        // Quitar preposiciones iniciales/finales
        limpio = REGEX_PREP_INICIAL.replaceFirst(limpio, "")
        limpio = REGEX_PREP_FINAL.replaceFirst(limpio, "")
        limpio = limpio.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ';', ':')

        val resultado = limpio.ifBlank { original }
        return resultado.replaceFirstChar { it.uppercase() }
    }

    private fun buildConfianza(
        tieneMonto: Boolean,
        tieneDescripcion: Boolean,
        confianzaCategoria: Float,
    ): Float {
        var score = 0.25f
        if (tieneMonto) score += 0.40f
        if (tieneDescripcion) score += 0.15f
        score += (confianzaCategoria * 0.20f)
        return score.coerceIn(0f, 1f)
    }

    private data class MatchMonto(
        val centavos: Long,
        val textoCoincidencia: String,
    )

    companion object {
        private val PALABRAS_INGRESO = listOf(
            "recibi", "recibimos", "ingres", "sueldo", "nomina", "salario",
            "me pagaron", "pagaron", "cobre", "gane", "entraron", "entro",
            "abono", "vendi", "venta", "devolvieron", "reembolso",
        )
        private val PALABRAS_EGRESO = listOf(
            "gast", "pagu", "compr", "cost", "salio", "factura",
            "mercado", "uber", "taxi", "almuerzo", "cafe", "arriendo",
            "recarga", "domicilio",
        )

        private val REGEX_MEDIO_MILLON = Regex("\\bmedio\\s+millon\\b")
        private val REGEX_NUMERO_MULTIPLICADOR = Regex(
            "\\$?\\s*(\\d+(?:[.,]\\d{1,2})?)\\s*(millones|millon|mil|lucas|luca|k)\\b",
        )
        private val REGEX_NUMERO_FORMATEADO = Regex(
            "\\$?\\s*\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\$?\\s*\\d+(?:,\\d{1,2})?",
        )

        private val REGEX_VERBO_INICIAL = Regex(
            "^(?:ayer\\s+|hoy\\s+|antier\\s+|anteayer\\s+)?(?:me\\s+)?(?:gast[eé]|pagu[eé]|pagaron|compr[eé]|recib[ií]|ingres[eé]|cobr[eé]|gan[eé]|vend[ií]|cost[oó]|sali[oó]|ahorr[eé]|transfer[ií]|di|puse)(?=\\s|$|[,.;:])\\s*",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_RUIDO_MONEDA_FECHA = Regex(
            "\\b(?:pesos|peso|cop|d[oó]lares|d[oó]lar|usd|lucas|luca|hoy|ayer|antier|anteayer|de\\s+pesos)\\b|\\$",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_PREP_INICIAL = Regex(
            "^(?:en\\s+el|en\\s+la|en\\s+los|en\\s+las|en|de\\s+la|de\\s+los|del|de|por\\s+el|por\\s+la|por|para\\s+el|para\\s+la|para|un|una|el|la|los|las)\\b\\s*",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_PREP_FINAL = Regex(
            "\\s+\\b(?:en|de|del|por|para|el|la|un|una)$",
            RegexOption.IGNORE_CASE,
        )

        private val UNIDADES = mapOf(
            "un" to 1L, "uno" to 1L, "una" to 1L, "dos" to 2L, "tres" to 3L,
            "cuatro" to 4L, "cinco" to 5L, "seis" to 6L, "siete" to 7L, "ocho" to 8L,
            "nueve" to 9L, "diez" to 10L, "once" to 11L, "doce" to 12L, "trece" to 13L,
            "catorce" to 14L, "quince" to 15L, "dieciseis" to 16L, "diecisiete" to 17L,
            "dieciocho" to 18L, "diecinueve" to 19L, "veinte" to 20L,
            "veintiuno" to 21L, "veintiun" to 21L, "veintidos" to 22L, "veintitres" to 23L,
            "veinticuatro" to 24L, "veinticinco" to 25L, "veintiseis" to 26L,
            "veintisiete" to 27L, "veintiocho" to 28L, "veintinueve" to 29L,
        )
        private val DECENAS = mapOf(
            "treinta" to 30L, "cuarenta" to 40L, "cincuenta" to 50L,
            "sesenta" to 60L, "setenta" to 70L, "ochenta" to 80L, "noventa" to 90L,
        )
        private val CENTENAS = mapOf(
            "cien" to 100L, "ciento" to 100L, "doscientos" to 200L, "doscientas" to 200L,
            "trescientos" to 300L, "cuatrocientos" to 400L, "quinientos" to 500L,
            "seiscientos" to 600L, "setecientos" to 700L, "ochocientos" to 800L,
            "novecientos" to 900L,
        )
    }
}
