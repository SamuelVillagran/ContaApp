package com.contaapp.feature.transactions.ui

import java.time.Instant
import java.time.ZoneId

private val MESES_ABREVIADOS = listOf(
    "Ene",
    "Feb",
    "Mar",
    "Abr",
    "May",
    "Jun",
    "Jul",
    "Ago",
    "Sep",
    "Oct",
    "Nov",
    "Dic",
)

fun formatearFechaHoraDetalle(
    fecha: Instant,
    zonaHoraria: ZoneId = ZoneId.systemDefault(),
): String {
    val local = fecha.atZone(zonaHoraria)
    val mesAbreviado = MESES_ABREVIADOS[local.monthValue - 1]
    val hora = local.hour.toString().padStart(2, '0')
    val minuto = local.minute.toString().padStart(2, '0')
    return "${local.dayOfMonth} $mesAbreviado ${local.year} · $hora:$minuto"
}
