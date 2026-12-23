package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

private val NOMBRES_MESES = listOf(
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

fun nombreMes(mes: Int): String {
    require(mes in 1..12) {
        "El mes debe estar entre 1 y 12: $mes"
    }
    return NOMBRES_MESES[mes - 1]
}

fun simboloMoneda(moneda: String): String {
    return when (moneda.trim().uppercase(Locale.ROOT)) {
        "COP" -> "$"
        "USD" -> "US$"
        "EUR" -> "€"
        "MXN" -> "MX$"
        "ARS" -> "AR$"
        "PEN" -> "S/"
        "CLP" -> "CL$"
        "" -> "$"
        else -> moneda.trim().uppercase(Locale.ROOT)
    }
}

fun formatearMontoCentavos(
    montoCentavos: Long,
    tipo: TipoMovimiento? = null,
    moneda: String = "COP",
): String {
    val prefijo = when (tipo) {
        TipoMovimiento.INGRESO -> "+ "
        TipoMovimiento.EGRESO -> "- "
        TipoMovimiento.TRANSFERENCIA -> ""
        null -> if (montoCentavos < 0L) "- " else ""
    }

    val absValor = abs(montoCentavos)
    val entero = absValor / 100L
    val decimales = absValor % 100L

    val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("es-CO")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val enteroFormateado = DecimalFormat("#,##0", simbolos).format(entero)
    val simbolo = simboloMoneda(moneda)

    return if (decimales == 0L) {
        "$prefijo$simbolo $enteroFormateado"
    } else {
        "$prefijo$simbolo $enteroFormateado,${decimales.toString().padStart(2, '0')}"
    }
}

fun formatearCentavosParaEntrada(montoCentavos: Long): String {
    val absValor = abs(montoCentavos)
    val entero = absValor / 100L
    val decimales = absValor % 100L

    val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("es-CO")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val enteroFormateado = DecimalFormat("#,##0", simbolos).format(entero)

    return if (decimales == 0L) {
        enteroFormateado
    } else {
        "$enteroFormateado,${decimales.toString().padStart(2, '0')}"
    }
}

fun parsearMontoACentavos(texto: String): Long? {
    val limpio = texto
        .trim()
        .replace("US$", "", ignoreCase = true)
        .replace("MX$", "", ignoreCase = true)
        .replace("AR$", "", ignoreCase = true)
        .replace("CL$", "", ignoreCase = true)
        .replace("S/", "", ignoreCase = true)
        .replace("€", "")
        .replace("$", "")
        .replace(" ", "")
        .replace(".", "")

    if (limpio.isEmpty()) return null
    if (limpio.any { !it.isDigit() && it != ',' }) return null

    val partes = limpio.split(",")
    return when (partes.size) {
        1 -> {
            val entero = partes[0].toLongOrNull() ?: return null
            if (entero <= 0L) return null
            runCatching { Math.multiplyExact(entero, 100L) }.getOrNull()
        }

        2 -> {
            val parteEntera = partes[0]
            val parteDecimal = partes[1]
            if (parteDecimal.length !in 1..2 || parteDecimal.any { !it.isDigit() }) return null

            val entero = if (parteEntera.isEmpty()) 0L else parteEntera.toLongOrNull() ?: return null
            val centavos = parteDecimal.padEnd(2, '0').toLongOrNull() ?: return null

            val total = runCatching {
                Math.addExact(Math.multiplyExact(entero, 100L), centavos)
            }.getOrNull() ?: return null

            if (total > 0L) total else null
        }

        else -> null
    }
}
