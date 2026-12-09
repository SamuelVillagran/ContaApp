package com.finanzas.app.core.domain.model

import java.util.Currency
import java.util.UUID

data class Perfil(
    val id: UUID = UUID.randomUUID(),
    val nombre: String,
    val tipo: TipoPerfil,
    val moneda: String,
) {
    init {
        require(nombre.isNotBlank()) {
            "El nombre del perfil no puede estar vacío"
        }
        require(runCatching { Currency.getInstance(moneda) }.isSuccess) {
            "La moneda debe ser un código ISO 4217 válido (ej. COP, USD): '$moneda'"
        }
    }
}
