package com.contaapp.feature.voice.domain

import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import java.text.Normalizer
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToLong

class ParserTextoVoz(
    private val clasificador: ClasificadorCategoria = ClasificadorCategoriaLexico(),
) {

    fun analizar(
        transcripcion: String,
        categorias: List<Categoria>,
        hoy: LocalDate = LocalDate.now(),
        perfiles: List<Perfil> = emptyList(),
        metodosPago: List<MetodoPago> = emptyList(),
    ): ResultadoAnalisisEntrada? {
        val original = transcripcion.trim()
        if (original.isEmpty()) return null

        val (normalizado, mapaIndices) = normalizarConAcentosPreservados(original)
        val fechaMatch = detectarFecha(normalizado, hoy)
        val tipo = detectarTipo(normalizado)
        val montoMatch = extraerMonto(original, normalizado, fechaMatch?.rangoEnNormalizado)
        val categoriaExplicitaMatch = detectarCategoriaExplicita(normalizado, categorias, tipo)
        val perfilExplicitoMatch = detectarPerfilExplicito(
            normalizado = normalizado,
            perfiles = perfiles,
            rangosExcluidos = listOfNotNull(
                categoriaExplicitaMatch?.rangoEnNormalizado,
                fechaMatch?.rangoEnNormalizado,
            ),
        )
        val metodoMatch = detectarMetodoPago(
            normalizado = normalizado,
            metodosPago = metodosPago,
            rangosExcluidos = listOfNotNull(
                categoriaExplicitaMatch?.rangoEnNormalizado,
                perfilExplicitoMatch?.rangoEnNormalizado,
                fechaMatch?.rangoEnNormalizado,
            ),
        )
        val perfilMatch = perfilExplicitoMatch ?: detectarPerfilImplicito(
            normalizado = normalizado,
            perfiles = perfiles,
            rangosExcluidos = listOfNotNull(
                categoriaExplicitaMatch?.rangoEnNormalizado,
                metodoMatch?.rangoEnNormalizado,
                fechaMatch?.rangoEnNormalizado,
            ),
        )

        val descripcion = limpiarDescripcion(
            original = original,
            mapaIndices = mapaIndices,
            montoMatch = montoMatch,
            fechaRango = fechaMatch?.rangoEnNormalizado,
            metodoRango = metodoMatch?.rangoEnNormalizado,
            perfilRango = perfilMatch?.rangoEnNormalizado,
            categoriaRango = categoriaExplicitaMatch?.rangoEnNormalizado,
        )

        // Priorizar categoría explícita dicha por el usuario; de lo contrario, clasificar
        // primero sobre la descripción limpia y luego sobre el texto sin menciones a perfil/método.
        val (categoriaId, confianzaCategoria) = if (categoriaExplicitaMatch != null) {
            categoriaExplicitaMatch.id to 0.95f
        } else {
            val clasificacionDescripcion = clasificador.clasificar(
                texto = descripcion,
                tipo = tipo,
                categorias = categorias,
            )
            if (clasificacionDescripcion.first != null) {
                clasificacionDescripcion
            } else {
                val textoSinContextoEntidades = construirTextoSinRangosNormalizados(
                    original = original,
                    mapaIndices = mapaIndices,
                    rangosNorm = listOfNotNull(
                        perfilMatch?.rangoEnNormalizado,
                        metodoMatch?.rangoEnNormalizado,
                    ),
                )
                clasificador.clasificar(
                    texto = textoSinContextoEntidades,
                    tipo = tipo,
                    categorias = categorias,
                )
            }
        }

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
            fechaSugerida = fechaMatch?.fecha,
            perfilSugeridoId = perfilMatch?.id,
            metodoPagoSugeridoId = metodoMatch?.id,
        )
    }

    private fun detectarTipo(normalizado: String): TipoMovimiento {
        val esTransferenciaExplicita = PATRONES_TRANSFERENCIA.any { it.containsMatchIn(normalizado) }
        val tieneVerboGastoOIngreso = REGEX_VERBO_GASTO_INGRESO.containsMatchIn(normalizado)

        if (esTransferenciaExplicita && !tieneVerboGastoOIngreso) {
            return TipoMovimiento.TRANSFERENCIA
        }

        val puntajeIngreso = PALABRAS_INGRESO.count { normalizado.contains(it) }
        val puntajeEgreso = PALABRAS_EGRESO.count { normalizado.contains(it) }
        return if (puntajeIngreso > puntajeEgreso) TipoMovimiento.INGRESO else TipoMovimiento.EGRESO
    }

    private fun detectarFecha(normalizado: String, hoy: LocalDate): MatchFecha? {
        REGEX_HACE_DIAS.find(normalizado)?.let { match ->
            val dias = match.groupValues[1].toLongOrNull()
            if (dias != null && dias in 0..365) {
                return MatchFecha(hoy.minusDays(dias), match.range)
            }
        }
        REGEX_ANTEAYER.find(normalizado)?.let { return MatchFecha(hoy.minusDays(2), it.range) }
        REGEX_AYER.find(normalizado)?.let { return MatchFecha(hoy.minusDays(1), it.range) }
        REGEX_HOY.find(normalizado)?.let { return MatchFecha(hoy, it.range) }
        return null
    }

    private fun detectarCategoriaExplicita(
        normalizado: String,
        categorias: List<Categoria>,
        tipo: TipoMovimiento,
    ): MatchEntidad? {
        val ordenadas = categorias
            .filter { it.tipoPermitido == tipo }
            .sortedByDescending { it.nombre.length }
        if (ordenadas.isEmpty()) return null

        for (categoria in ordenadas) {
            val nombreNorm = ClasificadorCategoriaLexico.normalizarTexto(categoria.nombre)
            if (nombreNorm.length < 2) continue
            val patronNombre = construirPatronNombre(nombreNorm)
            val regex = Regex(
                "(?:\\by\\s+)?(?:\\b(?:(?:que\\s+)?va|pon(?:lo|la)?|anota(?:lo|la)?|mete(?:lo|la)?|guarda(?:lo|la)?|deja(?:lo|la)?|agrega(?:lo|la)?|registra(?:lo|la)?)\\s+)?(?:\\b(?:en|para|a|de|del|por)\\s+)?(?:\\b(?:la|mi|esta|esa)\\s+)?\\bcategoria\\b(?:\\s*[:,]\\s*|\\s+)(?:(?:es|de(?:\\s+(?:la|el|los|las))?|del|llamada|que\\s+se\\s+llama)\\s+)?$patronNombre\\b",
            )
            regex.find(normalizado)?.let { match ->
                return MatchEntidad(categoria.id, match.range)
            }
        }
        return null
    }

    private fun detectarMetodoPago(
        normalizado: String,
        metodosPago: List<MetodoPago>,
        rangosExcluidos: List<IntRange> = emptyList(),
    ): MatchEntidad? {
        if (metodosPago.isEmpty()) return null

        val ordenados = metodosPago.sortedByDescending { it.nombre.length }
        for (metodo in ordenados) {
            val nombreNorm = ClasificadorCategoriaLexico.normalizarTexto(metodo.nombre)
            if (nombreNorm.length < 3) continue
            val patronNombre = construirPatronNombre(nombreNorm)
            val regex = Regex(
                "(?:\\b(?:con|en|por|via|mediante|usando)\\s+(?:la\\s+|el\\s+)?)?\\b$patronNombre\\b",
            )
            regex.findAll(normalizado)
                .firstOrNull { !estaEnRangoExcluido(it.range, rangosExcluidos) }
                ?.let { match ->
                    return MatchEntidad(metodo.id, match.range)
                }
        }

        for ((patron, palabraClaveMetodo) in SINONIMOS_METODO_PAGO) {
            val match = patron.findAll(normalizado)
                .firstOrNull { !estaEnRangoExcluido(it.range, rangosExcluidos) }
                ?: continue
            val metodo = ordenados.firstOrNull {
                ClasificadorCategoriaLexico.normalizarTexto(it.nombre).contains(palabraClaveMetodo)
            }
            if (metodo != null) {
                return MatchEntidad(metodo.id, match.range)
            }
        }
        return null
    }

    private fun detectarPerfilExplicito(
        normalizado: String,
        perfiles: List<Perfil>,
        rangosExcluidos: List<IntRange>,
    ): MatchEntidad? {
        if (perfiles.isEmpty()) return null

        val ordenados = perfiles.sortedByDescending { it.nombre.length }
        for (perfil in ordenados) {
            val nombreNorm = ClasificadorCategoriaLexico.normalizarTexto(perfil.nombre)
            if (nombreNorm.length < 2) continue
            val patronNombre = construirPatronNombre(nombreNorm)
            val regex = Regex(
                "(?:\\by\\s+)?(?:\\b(?:(?:que\\s+)?va|pon(?:lo|la)?|anota(?:lo|la)?|mete(?:lo|la)?|guarda(?:lo|la)?|deja(?:lo|la)?|agrega(?:lo|la)?|registra(?:lo|la)?)\\s+)?(?:\\b(?:en|para|al|a|de|del|con|por)\\s+)?(?:\\b(?:el|la|mi|este|ese)\\s+)?\\b(?:perfil(?:\\s+tipo)?|cuenta|tipo(?:\\s+de\\s+perfil)?)\\b(?:\\s*[:,]\\s*|\\s+)(?:(?:es|de(?:\\s+(?:la|el|los|las))?|del|llamad[oa]|que\\s+se\\s+llama)\\s+)?$patronNombre\\b",
            )
            regex.findAll(normalizado)
                .firstOrNull { match ->
                    !estaEnRangoExcluido(match.range, rangosExcluidos) &&
                        !precedidoPorCueCategoria(normalizado, match.range.first)
                }
                ?.let { match ->
                    return MatchEntidad(perfil.id, match.range)
                }
        }
        return null
    }

    private fun detectarPerfilImplicito(
        normalizado: String,
        perfiles: List<Perfil>,
        rangosExcluidos: List<IntRange>,
    ): MatchEntidad? {
        if (perfiles.isEmpty()) return null

        val ordenados = perfiles.sortedByDescending { it.nombre.length }
        for (perfil in ordenados) {
            val nombreNorm = ClasificadorCategoriaLexico.normalizarTexto(perfil.nombre)
            if (nombreNorm.length < 3) continue
            val patronNombre = construirPatronNombre(nombreNorm)
            val regex = Regex(
                "(?:\\by\\s+)?\\b(?:en|para|de|del|al|a)\\s+(?:(?:la|el|mi)\\s+)?$patronNombre\\b",
            )
            regex.findAll(normalizado)
                .firstOrNull { match ->
                    !estaEnRangoExcluido(match.range, rangosExcluidos) &&
                        !precedidoPorCueCategoria(normalizado, match.range.first)
                }
                ?.let { match ->
                    return MatchEntidad(perfil.id, match.range)
                }
        }
        return null
    }

    private fun estaEnRangoExcluido(rango: IntRange, excluidos: List<IntRange>): Boolean =
        excluidos.any { seSolapan(rango, it) }

    private fun precedidoPorCueCategoria(normalizado: String, inicioMatch: Int): Boolean {
        val prefijo = normalizado.substring(0, inicioMatch.coerceIn(0, normalizado.length)).trimEnd()
        return REGEX_CUE_CATEGORIA_ANTERIOR.containsMatchIn(prefijo)
    }

    private fun construirPatronNombre(nombreNorm: String): String =
        nombreNorm
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString("\\s+") { Regex.escape(it) }

    private fun construirTextoSinRangosNormalizados(
        original: String,
        mapaIndices: List<Int>,
        rangosNorm: List<IntRange>,
    ): String {
        val rangosOrig = rangosNorm.mapNotNull { mapearRangoAOriginal(it, mapaIndices, original.length) }
        return removerRangos(original, rangosOrig)
    }

    private fun extraerMonto(
        original: String,
        normalizado: String,
        fechaRango: IntRange?,
    ): MatchMonto? {
        // 1. "medio millón"
        REGEX_MEDIO_MILLON.find(normalizado)?.let { match ->
            return MatchMonto(50_000_000L, rangoNormalizado = match.range)
        }

        // 2. Compuesto: "un/1 millón 500 mil" / "2 millones 300 mil"
        REGEX_MILLON_Y_MIL.find(normalizado)?.let { match ->
            val millonesRaw = match.groupValues[1]
            val millones = if (millonesRaw == "un" || millonesRaw == "uno") {
                1.0
            } else {
                millonesRaw.replace(",", ".").toDoubleOrNull() ?: return@let
            }
            val miles = match.groupValues[2].replace(",", ".").toDoubleOrNull() ?: return@let
            val centavos = ((millones * 1_000_000.0) + (miles * 1_000.0)) * 100.0
            if (centavos > 0.0) {
                return MatchMonto(centavos.roundToLong(), rangoNormalizado = match.range)
            }
        }

        // 3. Número + multiplicador ("30 mil", "25 lucas", "50k", "1,5 millones")
        REGEX_NUMERO_MULTIPLICADOR.find(normalizado)?.let { match ->
            val numeroTexto = match.groupValues[1].replace(",", ".")
            val multiplicadorTexto = match.groupValues[2]
            val base = numeroTexto.toDoubleOrNull()
            if (base != null && base > 0.0) {
                val factor = if (multiplicadorTexto.startsWith("millon")) 1_000_000.0 else 1_000.0
                val centavos = (base * factor * 100.0).roundToLong()
                if (centavos > 0L) {
                    return MatchMonto(centavos, rangoNormalizado = match.range)
                }
            }
        }

        // 4. Número formateado con puntos, comas o espacios de miles ("30,000", "30.000", "30 000", "$30,000.50")
        val candidatos = REGEX_NUMERO_FORMATEADO.findAll(original).mapNotNull { match ->
            if (fechaRango != null && seSolapan(match.range, fechaRango)) return@mapNotNull null
            val centavos = parsearNumeroMonetario(match.value) ?: return@mapNotNull null
            if (centavos <= 0L) return@mapNotNull null

            val raw = match.value
            val tieneSeparadorMiles = raw.contains('.') || raw.contains(',') || raw.trim().replace("$", "").trim().contains(' ')
            val tieneSimbolo = raw.contains('$')
            val antes = normalizado.substring(0, match.range.first.coerceAtMost(normalizado.length)).trimEnd()
            val despues = normalizado.substring((match.range.last + 1).coerceAtMost(normalizado.length)).trimStart()
            val seguidoDeMoneda = REGEX_MONEDA_SIGUIENTE.containsMatchIn(despues)
            val precedidoDeCue = REGEX_CUE_MONTO_ANTERIOR.containsMatchIn(antes)

            var puntaje = 0
            if (tieneSimbolo) puntaje += 4
            if (seguidoDeMoneda) puntaje += 4
            if (tieneSeparadorMiles) puntaje += 3
            if (precedidoDeCue) puntaje += 2
            if (centavos >= 100_000L) puntaje += 1 // >= 1.000 pesos

            CandidatoMonto(
                centavos = centavos,
                rangoOriginal = match.range,
                puntaje = puntaje,
            )
        }.toList()

        if (candidatos.isNotEmpty()) {
            val mejor = candidatos.maxWith(compareBy<CandidatoMonto> { it.puntaje }.thenBy { it.centavos })
            return MatchMonto(mejor.centavos, rangoOriginal = mejor.rangoOriginal)
        }

        // 5. Número hablado en español ("treinta mil", "quince mil", "un millón")
        return extraerNumeroEnPalabras(normalizado)
    }

    private fun parsearNumeroMonetario(raw: String): Long? {
        val sinSimbolo = raw.trim().replace("$", "").trim()
        if (sinSimbolo.isEmpty()) return null

        // Miles con punto y decimales opcionales con coma ("30.000", "1.200.000,50")
        if (sinSimbolo.matches(Regex("^\\d{1,3}(\\.\\d{3})+(,\\d{1,2})?$"))) {
            val partes = sinSimbolo.replace(".", "").split(",")
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        // Miles con coma y decimales opcionales con punto ("30,000", "1,200,000.50")
        if (sinSimbolo.matches(Regex("^\\d{1,3}(,\\d{3})+(\\.\\d{1,2})?$"))) {
            val partes = sinSimbolo.replace(",", "").split(".")
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        // Miles con espacio y decimales opcionales ("30 000", "1 200 000,50")
        if (sinSimbolo.matches(Regex("^\\d{1,3}(\\s\\d{3})+([.,]\\d{1,2})?$"))) {
            val compacto = sinSimbolo.replace(Regex("\\s+"), "")
            val partes = compacto.split(Regex("[.,]"))
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        // Decimal con coma o punto (1 o 2 dígitos decimales)
        if (sinSimbolo.matches(Regex("^\\d+[.,]\\d{1,2}$"))) {
            val partes = sinSimbolo.split(Regex("[.,]"))
            val entero = partes[0].toLongOrNull() ?: return null
            val centavos = partes[1].padEnd(2, '0').toLongOrNull() ?: 0L
            return entero * 100L + centavos
        }

        val entero = sinSimbolo.replace(Regex("[^0-9]"), "").toLongOrNull() ?: return null
        return if (entero > 0L) entero * 100L else null
    }

    private fun extraerNumeroEnPalabras(normalizado: String): MatchMonto? {
        val matchesPalabras = Regex("\\S+").findAll(normalizado).toList()
        var i = 0
        while (i < matchesPalabras.size) {
            val primero = matchesPalabras[i].value.trim(',', '.', ';', ':')
            if (esTokenNumerico(primero)) {
                val recolectados = mutableListOf<MatchResult>()
                var j = i
                while (j < matchesPalabras.size) {
                    val actual = matchesPalabras[j].value.trim(',', '.', ';', ':')
                    val siguiente = matchesPalabras.getOrNull(j + 1)?.value?.trim(',', '.', ';', ':')
                    if (esTokenNumerico(actual) ||
                        (actual == "y" && recolectados.isNotEmpty() && siguiente != null && esTokenNumerico(siguiente))
                    ) {
                        recolectados.add(matchesPalabras[j])
                        j++
                    } else {
                        break
                    }
                }
                val valor = convertirPalabrasANumero(recolectados.map { it.value.trim(',', '.', ';', ':') })
                if (valor != null && valor > 0L) {
                    val rango = recolectados.first().range.first..recolectados.last().range.last
                    return MatchMonto(valor * 100L, rangoNormalizado = rango)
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

    private fun limpiarDescripcion(
        original: String,
        mapaIndices: List<Int>,
        montoMatch: MatchMonto?,
        fechaRango: IntRange?,
        metodoRango: IntRange?,
        perfilRango: IntRange?,
        categoriaRango: IntRange?,
    ): String {
        val rangosBasicos = mutableListOf<IntRange>()
        montoMatch?.rangoOriginal?.let { rangosBasicos.add(it) }
        montoMatch?.rangoNormalizado?.let { mapearRangoAOriginal(it, mapaIndices, original.length) }
            ?.let { rangosBasicos.add(it) }
        fechaRango?.let { mapearRangoAOriginal(it, mapaIndices, original.length) }
            ?.let { rangosBasicos.add(it) }
        metodoRango?.let { mapearRangoAOriginal(it, mapaIndices, original.length) }
            ?.let { rangosBasicos.add(it) }

        val rangoPerfilOrig = perfilRango?.let { mapearRangoAOriginal(it, mapaIndices, original.length) }
        val rangoCategoriaOrig = categoriaRango?.let { mapearRangoAOriginal(it, mapaIndices, original.length) }

        val combinaciones = mutableListOf<List<IntRange>>()
        if (rangoPerfilOrig != null && rangoCategoriaOrig != null) {
            combinaciones.add(rangosBasicos + listOf(rangoPerfilOrig, rangoCategoriaOrig))
        }
        if (rangoCategoriaOrig != null) {
            combinaciones.add(rangosBasicos + listOf(rangoCategoriaOrig))
        }
        if (rangoPerfilOrig != null) {
            combinaciones.add(rangosBasicos + listOf(rangoPerfilOrig))
        }
        combinaciones.add(rangosBasicos)

        val resultado = combinaciones
            .asSequence()
            .map { rangos -> postProcesarTextoDescripcion(removerRangos(original, rangos)) }
            .firstOrNull { it.any { c -> c.isLetter() } }
            ?: original

        return resultado.replaceFirstChar { it.uppercase() }
    }

    private fun postProcesarTextoDescripcion(texto: String): String {
        var limpio = texto
        // Quitar verbos y frases de dictado iniciales (puede haber encadenados: "anota un gasto de...")
        var anterior: String
        do {
            anterior = limpio
            limpio = REGEX_PREFIJO_DICTADO.replaceFirst(limpio.trim(), "")
        } while (limpio != anterior)

        // Quitar palabras de moneda y fechas sueltas
        limpio = REGEX_RUIDO_MONEDA_FECHA.replace(limpio, " ")
        limpio = limpio.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ';', ':')

        // Quitar preposiciones y artículos sobrantes al inicio y al final
        do {
            anterior = limpio
            limpio = REGEX_PREP_INICIAL.replaceFirst(limpio, "")
            limpio = REGEX_PREP_FINAL.replaceFirst(limpio, "")
            limpio = limpio.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ';', ':')
        } while (limpio != anterior)

        return limpio
    }

    private fun normalizarConAcentosPreservados(original: String): Pair<String, List<Int>> {
        val sb = StringBuilder(original.length)
        val mapa = ArrayList<Int>(original.length)
        for (i in original.indices) {
            val c = original[i]
            val nfd = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                .lowercase()
            for (ch in nfd) {
                sb.append(ch)
                mapa.add(i)
            }
        }
        return sb.toString() to mapa
    }

    private fun mapearRangoAOriginal(
        rangoNorm: IntRange,
        mapaIndices: List<Int>,
        longitudOriginal: Int,
    ): IntRange? {
        if (rangoNorm.isEmpty() || mapaIndices.isEmpty()) return null
        val inicio = mapaIndices.getOrNull(rangoNorm.first) ?: return null
        val fin = mapaIndices.getOrNull(rangoNorm.last) ?: (longitudOriginal - 1)
        return inicio.coerceIn(0, longitudOriginal - 1)..fin.coerceIn(0, longitudOriginal - 1)
    }

    private fun removerRangos(texto: String, rangos: List<IntRange>): String {
        if (rangos.isEmpty()) return texto
        val ordenados = rangos
            .filter { it.first <= it.last && it.first in texto.indices }
            .sortedBy { it.first }
        if (ordenados.isEmpty()) return texto

        val fusionados = mutableListOf<IntRange>()
        for (rango in ordenados) {
            val finClamped = rango.last.coerceAtMost(texto.lastIndex)
            val ultimo = fusionados.lastOrNull()
            if (ultimo != null && rango.first <= ultimo.last + 1) {
                fusionados[fusionados.lastIndex] = ultimo.first..maxOf(ultimo.last, finClamped)
            } else {
                fusionados.add(rango.first..finClamped)
            }
        }

        val sb = StringBuilder(texto.length)
        var cursor = 0
        for (rango in fusionados) {
            if (cursor < rango.first) {
                sb.append(texto, cursor, rango.first)
            }
            sb.append(' ')
            cursor = rango.last + 1
        }
        if (cursor < texto.length) {
            sb.append(texto, cursor, texto.length)
        }
        return sb.toString()
    }

    private fun seSolapan(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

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
        val rangoOriginal: IntRange? = null,
        val rangoNormalizado: IntRange? = null,
    )

    private data class CandidatoMonto(
        val centavos: Long,
        val rangoOriginal: IntRange,
        val puntaje: Int,
    )

    private data class MatchFecha(
        val fecha: LocalDate,
        val rangoEnNormalizado: IntRange,
    )

    private data class MatchEntidad(
        val id: UUID,
        val rangoEnNormalizado: IntRange,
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
            "recarga", "domicilio", "loteria",
        )
        private val PATRONES_TRANSFERENCIA = listOf(
            Regex("\\b(?:transfer[ií]|traslad[eé]|mov[ií]\\s+(?:plata|dinero|fondos)?\\s*a|pas[eé]\\s+(?:plata|dinero)?\\s*a)\\b"),
            Regex("\\bentre\\s+cuentas\\b"),
            Regex("\\b(?:hice\\s+)?una\\s+transferencia\\s+(?:a|hacia|entre)\\b"),
            Regex("\\ba\\s+ahorro\\b"),
        )
        private val REGEX_VERBO_GASTO_INGRESO = Regex(
            "\\b(?:gast[eé]|pagu[eé]|compr[eé]|recib[ií]|cobr[eé]|gan[eé]|vend[ií]|me\\s+pagaron|ingres[eé])\\b",
        )

        private val SINONIMOS_METODO_PAGO: List<Pair<Regex, String>> = listOf(
            Regex("\\b(?:con|en|por|via|mediante|usando)?\\s*(?:la\\s+)?tarjeta\\s+de\\s+(?:credito|debito)\\b") to "tarjeta",
            Regex("\\b(?:con|en|por|via|mediante|usando)?\\s*(?:debito|credito|visa|mastercard)\\b") to "tarjeta",
            Regex("\\b(?:con|en|por|via|mediante|usando)\\s+(?:el\\s+)?(?:cash|billete|efectivo)\\b") to "efectivo",
            Regex("\\b(?:con|en|por|via|mediante|usando)\\s+(?:una\\s+)?(?:transferencia\\s+bancaria|transferencia|pse|nequi|daviplata)\\b") to "transferencia",
        )

        private val REGEX_HACE_DIAS = Regex("\\bhace\\s+(\\d{1,2})\\s+dias?\\b")
        private val REGEX_ANTEAYER = Regex("\\b(?:antier|anteayer)\\b")
        private val REGEX_AYER = Regex("\\bayer\\b")
        private val REGEX_HOY = Regex("\\bhoy\\b")

        private val REGEX_MEDIO_MILLON = Regex("\\bmedio\\s+millon\\b")
        private val REGEX_MILLON_Y_MIL = Regex(
            "(?<!\\d)\\$?\\s*(un|uno|\\d+(?:[.,]\\d{1,2})?)\\s*(?:millones|millon)\\s+(\\d+(?:[.,]\\d{1,2})?)\\s*mil\\b",
        )
        private val REGEX_NUMERO_MULTIPLICADOR = Regex(
            "(?<!\\d)\\$?\\s*(\\d+(?:[.,]\\d{1,2})?)\\s*(millones|millon|mil|lucas|luca|k)\\b",
        )
        private val REGEX_NUMERO_FORMATEADO = Regex(
            "(?<!\\d)\\$?\\s*(?:\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,2})?|\\d{1,3}(?:\\s\\d{3})+(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)(?!\\d)",
        )
        private val REGEX_MONEDA_SIGUIENTE = Regex(
            "^(?:pesos|peso|cop|dolares|dolar|usd|euros|euro|eur|soles)\\b",
        )
        private val REGEX_CUE_MONTO_ANTERIOR = Regex(
            "\\b(?:por|de|gaste|pague|compre|recibi|cobre|gane|vendi|transferi|cuesta|costo|salio|valor)$",
        )

        private val REGEX_PREFIJO_DICTADO = Regex(
            "^(?:(?:anota|anotame|agrega|agregame|registra|registrame|pon|ponme|apunta|apuntame)\\s+|(?:un|una)\\s+(?:gasto|ingreso|egreso|compra|pago|transferencia)(?:\\s+(?:de|por))?\\s+|me\\s+|(?:gast[eé]|pagu[eé]|pagaron|compr[eé]|recib[ií]|ingres[eé]|cobr[eé]|gan[eé]|vend[ií]|cost[oó]|sali[oó]|ahorr[eé]|transfer[ií]|traslad[eé]|pas[eé]|mov[ií]|di|puse)(?=\\s|$|[,.;:])\\s*)",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_RUIDO_MONEDA_FECHA = Regex(
            "\\b(?:pesos|peso|cop|d[oó]lares|d[oó]lar|usd|euros|euro|eur|soles|lucas|luca|hoy|ayer|antier|anteayer)\\b|\\$",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_PREP_INICIAL = Regex(
            "^(?:en\\s+el|en\\s+la|en\\s+los|en\\s+las|en|de\\s+la|de\\s+los|del|de|por\\s+el|por\\s+la|por|para\\s+el|para\\s+la|para|con\\s+el|con\\s+la|con|a\\s+la|al|a|un|una|unos|unas|el|la|los|las)\\b\\s*",
            RegexOption.IGNORE_CASE,
        )
        private val REGEX_CUE_CATEGORIA_ANTERIOR = Regex(
            "\\bcategoria\\b(?:\\s*[:,]?\\s*(?:es|llamada|que\\s+se\\s+llama))?$",
        )
        private val REGEX_PREP_FINAL = Regex(
            "\\s+\\b(?:en|de|del|por|para|con|a|al|el|la|un|una|y|que)$",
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
