package com.contaapp.core.domain.model

import java.time.Instant
import java.util.Currency
import java.util.UUID

data class Transaccion(
    val id: UUID = UUID.randomUUID(),
    val descripcion: String,
    val montoCentavos: Long,
    val tipo: TipoMovimiento,
    val fecha: Instant = Instant.now(),
    val moneda: String,
    val categoriaId: UUID,
    val perfilId: UUID,
    val metodoPagoId: UUID,
    val rutaComprobante: String? = null,
) {
    init {
        require(descripcion.isNotBlank()) {
            "La descripción de la transacción no puede estar vacía"
        }
        require(montoCentavos > 0L) {
            "El monto de la transacción debe ser mayor a 0 centavos: $montoCentavos"
        }
        require(runCatching { Currency.getInstance(moneda) }.isSuccess) {
            "La moneda debe ser un código ISO 4217 válido (ej. COP, USD): '$moneda'"
        }
    }
}
