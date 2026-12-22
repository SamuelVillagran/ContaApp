package com.contaapp.feature.budgets.ui

import com.contaapp.feature.transactions.ui.EtiquetaCategoriaUi
import com.contaapp.feature.transactions.ui.FiltroPerfilUi
import com.contaapp.feature.transactions.ui.OpcionCatalogoUi
import java.util.UUID

data class PresupuestoItemUi(
    val id: UUID,
    val categoriaId: UUID,
    val categoriaNombre: String,
    val categoriaColorHex: String,
    val perfilId: UUID,
    val perfilNombre: String,
    val limiteCentavos: Long,
    val gastadoCentavos: Long,
) {
    val progreso: Float
        get() = if (limiteCentavos > 0L) {
            (gastadoCentavos.toFloat() / limiteCentavos.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }

    val porcentaje: Int
        get() = if (limiteCentavos > 0L) {
            ((gastadoCentavos * 100L) / limiteCentavos).toInt()
        } else {
            0
        }

    val restanteCentavos: Long
        get() = limiteCentavos - gastadoCentavos

    val excedido: Boolean
        get() = gastadoCentavos > limiteCentavos
}

data class PresupuestosUiState(
    val mes: Int,
    val anio: Int,
    val filtros: List<FiltroPerfilUi> = emptyList(),
    val filtroPerfilId: UUID? = null,
    val presupuestos: List<PresupuestoItemUi> = emptyList(),
    val totalPresupuestadoCentavos: Long = 0L,
    val totalGastadoCentavos: Long = 0L,
    val categoriasEgreso: List<EtiquetaCategoriaUi> = emptyList(),
    val perfiles: List<OpcionCatalogoUi> = emptyList(),
    val mostrarDialogoPresupuesto: Boolean = false,
    val presupuestoEnEdicion: PresupuestoItemUi? = null,
    val errorDialogo: String? = null,
)
