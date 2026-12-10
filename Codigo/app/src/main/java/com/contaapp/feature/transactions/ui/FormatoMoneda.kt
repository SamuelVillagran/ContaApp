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

fun formatearMontoCentavos(
    montoCentavos: Long,
    tipo: TipoMovimiento? = null,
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

    val simbolos = DecimalFormatSymbols(Locale("es", "CO")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val enteroFormateado = DecimalFormat("#,##0", simbolos).format(entero)

    return if (decimales == 0L) {
        "$prefijo$ $enteroFormateado"
    } else {
        "$prefijo$ $enteroFormateado,${decimales.toString().padStart(2, '0')}"
    }
}
