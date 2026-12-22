package com.contaapp.core.data.export

import com.contaapp.core.domain.model.TipoMovimiento
import java.time.Instant

data class RegistroExportacion(
    val fecha: Instant,
    val tipo: TipoMovimiento,
    val categoriaNombre: String,
    val descripcion: String,
    val perfilNombre: String,
    val metodoPagoNombre: String,
    val montoCentavos: Long,
    val moneda: String,
)
