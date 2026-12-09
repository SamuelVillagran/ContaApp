package com.finanzas.app.core.domain.model

import java.util.UUID

data class Categoria(
    val id: UUID = UUID.randomUUID(),
    val nombre: String,
    val tipoPermitido: TipoMovimiento,
    val colorHex: String,
) {
    init {
        require(nombre.isNotBlank()) {
            "El nombre de la categoría no puede estar vacío"
        }
        require(colorHex.matches(HEX_COLOR_REGEX)) {
            "El color debe tener formato hexadecimal válido (#RRGGBB o #AARRGGBB): '$colorHex'"
        }
    }

    private companion object {
        val HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
    }
}
