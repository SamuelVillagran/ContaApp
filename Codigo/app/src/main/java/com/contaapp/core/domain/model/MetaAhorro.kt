package com.contaapp.core.domain.model

import java.time.LocalDate
import java.util.UUID

private val HEX_COLOR_META_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

data class MetaAhorro(
    val id: UUID = UUID.randomUUID(),
    val nombre: String,
    val montoObjetivoCentavos: Long,
    val montoAhorradoCentavos: Long = 0L,
    val perfilId: UUID,
    val fechaLimite: LocalDate? = null,
    val colorHex: String = "#34D399",
) {
    init {
        require(nombre.isNotBlank()) {
            "El nombre de la meta de ahorro no puede estar vacío"
        }
        require(montoObjetivoCentavos > 0L) {
            "El monto objetivo debe ser mayor a 0 centavos: $montoObjetivoCentavos"
        }
        require(montoAhorradoCentavos >= 0L) {
            "El monto ahorrado no puede ser negativo: $montoAhorradoCentavos"
        }
        require(colorHex.matches(HEX_COLOR_META_REGEX)) {
            "El color de la meta debe tener formato hexadecimal válido (#RRGGBB o #AARRGGBB): '$colorHex'"
        }
    }
}
