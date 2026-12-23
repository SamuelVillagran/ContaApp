package com.contaapp.feature.budgets.ui

import com.contaapp.feature.transactions.ui.EtiquetaCategoriaUi
import com.contaapp.feature.transactions.ui.FiltroPerfilUi
import com.contaapp.feature.transactions.ui.OpcionCatalogoUi
import java.time.LocalDate
import java.util.UUID

enum class TabAhorroMetas {
    PRESUPUESTOS,
    METAS,
}

data class PresupuestoItemUi(
    val id: UUID,
    val categoriaId: UUID,
    val categoriaNombre: String,
    val categoriaColorHex: String,
    val perfilId: UUID,
    val perfilNombre: String,
    val limiteCentavos: Long,
    val gastadoCentavos: Long,
    val moneda: String = "COP",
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

data class MetaAhorroItemUi(
    val id: UUID,
    val nombre: String,
    val perfilId: UUID,
    val perfilNombre: String,
    val moneda: String = "COP",
    val montoObjetivoCentavos: Long,
    val montoAhorradoCentavos: Long,
    val fechaLimite: LocalDate? = null,
    val colorHex: String = "#34D399",
) {
    val progreso: Float
        get() = if (montoObjetivoCentavos > 0L) {
            (montoAhorradoCentavos.toFloat() / montoObjetivoCentavos.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }

    val porcentaje: Int
        get() = if (montoObjetivoCentavos > 0L) {
            ((montoAhorradoCentavos * 100L) / montoObjetivoCentavos).toInt()
        } else {
            0
        }

    val faltanteCentavos: Long
        get() = (montoObjetivoCentavos - montoAhorradoCentavos).coerceAtLeast(0L)

    val completada: Boolean
        get() = montoAhorradoCentavos >= montoObjetivoCentavos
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
    val tabActiva: TabAhorroMetas = TabAhorroMetas.PRESUPUESTOS,
    val moneda: String = "COP",
    val metas: List<MetaAhorroItemUi> = emptyList(),
    val totalObjetivoMetasCentavos: Long = 0L,
    val totalAhorradoMetasCentavos: Long = 0L,
    val mostrarDialogoMeta: Boolean = false,
    val metaEnEdicion: MetaAhorroItemUi? = null,
    val metaParaAporte: MetaAhorroItemUi? = null,
)
