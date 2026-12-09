package com.finanzas.app.core.domain.model

import java.util.UUID

data class Presupuesto(
    val id: UUID = UUID.randomUUID(),
    val mes: Int,
    val anio: Int,
    val limiteCentavos: Long,
    val categoriaId: UUID,
    val perfilId: UUID,
) {
    init {
        require(mes in 1..12) {
            "El mes debe estar entre 1 y 12: $mes"
        }
        require(anio >= 2000) {
            "El año debe ser mayor o igual a 2000: $anio"
        }
        require(limiteCentavos > 0L) {
            "El límite del presupuesto debe ser mayor a 0 centavos: $limiteCentavos"
        }
    }
}
