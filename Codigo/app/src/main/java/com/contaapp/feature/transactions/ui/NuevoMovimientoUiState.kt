package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.time.LocalDate
import java.util.UUID

private val HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

data class EtiquetaCategoriaUi(
    val id: UUID,
    val nombre: String,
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
}

data class OpcionCatalogoUi(
    val id: UUID,
    val nombre: String,
)

data class NuevoMovimientoUiState(
    val montoTexto: String = "",
    val tipo: TipoMovimiento = TipoMovimiento.EGRESO,
    val categorias: List<EtiquetaCategoriaUi> = emptyList(),
    val categoriaSeleccionadaId: UUID? = null,
    val descripcion: String = "",
    val tieneComprobanteAdjunto: Boolean = false,
    val mensajeAviso: String? = null,
    val transaccionEditandoId: UUID? = null,
    val mostrarDialogoNuevaCategoria: Boolean = false,
    val errorNuevaCategoria: String? = null,
    val fechaSeleccionada: LocalDate? = null,
    val perfiles: List<OpcionCatalogoUi> = emptyList(),
    val perfilSeleccionadoId: UUID? = null,
    val metodosPago: List<OpcionCatalogoUi> = emptyList(),
    val metodoPagoSeleccionadoId: UUID? = null,
    val mostrarGestionCategorias: Boolean = false,
    val categoriaEnEdicion: EtiquetaCategoriaUi? = null,
    val errorGestionCategorias: String? = null,
    val rutaComprobante: String? = null,
    val escuchandoVoz: Boolean = false,
    val procesandoComprobante: Boolean = false,
    val moneda: String = "COP",
) {
    val esEdicion: Boolean
        get() = transaccionEditandoId != null

    val montoCentavos: Long?
        get() = parsearMontoACentavos(montoTexto)

    val puedeGuardar: Boolean
        get() = montoCentavos != null &&
            descripcion.isNotBlank() &&
            categoriaSeleccionadaId != null
}
