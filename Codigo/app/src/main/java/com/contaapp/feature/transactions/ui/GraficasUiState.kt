package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID

data class PuntoMensualGraficaUi(
    val mes: Int,
    val ingresosCentavos: Long,
    val gastosCentavos: Long,
)

data class CategoriaGraficaUi(
    val nombre: String,
    val colorHex: String,
    val montoCentavos: Long,
    val porcentaje: Int,
)

data class GraficasUiState(
    val anioSeleccionado: Int,
    val aniosDisponibles: List<Int> = emptyList(),
    val filtros: List<FiltroPerfilUi> = emptyList(),
    val filtroPerfilId: UUID? = null,
    val tipoDesglose: TipoMovimiento = TipoMovimiento.EGRESO,
    val totalIngresosCentavos: Long = 0L,
    val totalGastosCentavos: Long = 0L,
    val balanceNetoCentavos: Long = 0L,
    val tasaAhorroPorcentaje: Int = 0,
    val evolucionMensual: List<PuntoMensualGraficaUi> = emptyList(),
    val desgloseCategorias: List<CategoriaGraficaUi> = emptyList(),
    val moneda: String = "COP",
)
