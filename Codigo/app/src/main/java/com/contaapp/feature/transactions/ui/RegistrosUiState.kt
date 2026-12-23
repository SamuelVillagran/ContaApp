package com.contaapp.feature.transactions.ui

import java.util.UUID

data class ResumenAnioUi(
    val anio: Int,
    val cantidadMesesConMovimientos: Int,
    val totalGastosCentavos: Long,
    val esAnioActual: Boolean,
)

data class ResumenMesUi(
    val mes: Int,
    val anio: Int,
    val totalGastosCentavos: Long,
    val cantidadMovimientos: Int,
)

data class RegistrosUiState(
    val anios: List<ResumenAnioUi> = emptyList(),
    val anioSeleccionado: Int? = null,
    val totalGastosAnioCentavos: Long = 0L,
    val distribucionAnio: List<DistribucionUi> = emptyList(),
    val filtros: List<FiltroPerfilUi> = emptyList(),
    val filtroPerfilId: UUID? = null,
    val mesesDelAnio: List<ResumenMesUi> = emptyList(),
    val moneda: String = "COP",
)
