package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID

data class DetalleTransaccionUiState(
    val id: UUID,
    val descripcion: String,
    val montoCentavos: Long,
    val tipo: TipoMovimiento,
    val fechaFormateada: String,
    val categoriaNombre: String,
    val categoriaColorHex: String,
    val perfilNombre: String,
    val metodoPagoNombre: String,
    val moneda: String = "COP",
    val rutaComprobante: String? = null,
) {
    val etiquetaTipo: String
        get() = when (tipo) {
            TipoMovimiento.INGRESO -> "Ingreso"
            TipoMovimiento.EGRESO -> "Gasto"
            TipoMovimiento.TRANSFERENCIA -> "Transferencia"
        }
}
