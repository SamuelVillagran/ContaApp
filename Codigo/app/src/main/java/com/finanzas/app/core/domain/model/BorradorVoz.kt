package com.finanzas.app.core.domain.model

import java.util.UUID

data class BorradorVoz(
    val id: UUID = UUID.randomUUID(),
    val transcripcionOriginal: String,
    val montoSugeridoCentavos: Long? = null,
    val confianzaIA: Float,
    val requiereConfirmacion: Boolean = true,
    val tipoSugerido: TipoMovimiento? = null,
    val categoriaSugeridaId: UUID? = null,
) {
    init {
        require(transcripcionOriginal.isNotBlank()) {
            "La transcripción original no puede estar vacía"
        }
        require(confianzaIA in 0f..1f) {
            "La confianza de la IA debe estar entre 0.0 y 1.0: $confianzaIA"
        }
        if (montoSugeridoCentavos != null) {
            require(montoSugeridoCentavos > 0L) {
                "El monto sugerido debe ser mayor a 0 centavos: $montoSugeridoCentavos"
            }
        }
    }
}
