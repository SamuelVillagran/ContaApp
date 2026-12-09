package com.finanzas.app.core.domain.model

import java.util.UUID

data class MetodoPago(
    val id: UUID = UUID.randomUUID(),
    val nombre: String,
) {
    init {
        require(nombre.isNotBlank()) {
            "El nombre del método de pago no puede estar vacío"
        }
    }
}
