package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.util.Currency
import java.util.UUID

private val HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

data class FiltroPerfilUi(
    val id: UUID,
    val nombre: String,
) {
    init {
        require(nombre.isNotBlank()) {
            "El nombre del filtro no puede estar vacío"
        }
    }
}

data class DistribucionUi(
    val etiqueta: String,
    val montoCentavos: Long,
    val colorHex: String,
) {
    init {
        require(etiqueta.isNotBlank()) {
            "La etiqueta de distribución no puede estar vacía"
        }
        require(montoCentavos >= 0L) {
            "El monto de distribución no puede ser negativo: $montoCentavos"
        }
        require(colorHex.matches(HEX_COLOR_REGEX)) {
            "El color debe tener formato hexadecimal válido (#RRGGBB o #AARRGGBB): '$colorHex'"
        }
    }
}

data class TransaccionItemUi(
    val id: UUID,
    val descripcion: String,
    val montoCentavos: Long,
    val tipo: TipoMovimiento,
    val colorHex: String,
    val moneda: String = "COP",
) {
    init {
        require(descripcion.isNotBlank()) {
            "La descripción de la transacción no puede estar vacía"
        }
        require(montoCentavos > 0L) {
            "El monto de la transacción debe ser mayor a 0 centavos: $montoCentavos"
        }
        require(colorHex.matches(HEX_COLOR_REGEX)) {
            "El color debe tener formato hexadecimal válido (#RRGGBB o #AARRGGBB): '$colorHex'"
        }
    }
}

data class InicioUiState(
    val mes: Int,
    val anio: Int,
    val saldoDisponibleCentavos: Long = 0L,
    val moneda: String = "COP",
    val filtros: List<FiltroPerfilUi> = emptyList(),
    val filtroPerfilId: UUID? = null,
    val distribucion: List<DistribucionUi> = emptyList(),
    val transacciones: List<TransaccionItemUi> = emptyList(),
    val mostrarNuevoMovimiento: Boolean = false,
    val cargando: Boolean = false,
    val mensajeError: String? = null,
    val esMesActual: Boolean = true,
) {
    init {
        require(mes in 1..12) {
            "El mes debe estar entre 1 y 12: $mes"
        }
        require(anio >= 2000) {
            "El año debe ser mayor o igual a 2000: $anio"
        }
        require(runCatching { Currency.getInstance(moneda) }.isSuccess) {
            "La moneda debe ser un código ISO 4217 válido (ej. COP, USD): '$moneda'"
        }
    }
}
