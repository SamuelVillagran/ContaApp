package com.contaapp.feature.sync.domain

import kotlinx.serialization.Serializable

@Serializable
data class SnapshotSincronizacion(
    val version: Int = VERSION_ACTUAL,
    val generadoEnMs: Long = 0L,
    val perfiles: List<PerfilSyncDto> = emptyList(),
    val categorias: List<CategoriaSyncDto> = emptyList(),
    val metodosPago: List<MetodoPagoSyncDto> = emptyList(),
    val presupuestos: List<PresupuestoSyncDto> = emptyList(),
    val transacciones: List<TransaccionSyncDto> = emptyList(),
    val metasAhorro: List<MetaAhorroSyncDto> = emptyList(),
) {
    companion object {
        const val VERSION_ACTUAL = 1
    }
}

@Serializable
data class PerfilSyncDto(
    val id: String,
    val nombre: String,
    val tipo: String,
    val moneda: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)

@Serializable
data class CategoriaSyncDto(
    val id: String,
    val nombre: String,
    val tipoPermitido: String,
    val colorHex: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)

@Serializable
data class MetodoPagoSyncDto(
    val id: String,
    val nombre: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)

@Serializable
data class PresupuestoSyncDto(
    val id: String,
    val mes: Int,
    val anio: Int,
    val limiteCentavos: Long,
    val categoriaId: String,
    val perfilId: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)

@Serializable
data class TransaccionSyncDto(
    val id: String,
    val descripcion: String,
    val montoCentavos: Long,
    val tipo: String,
    val fechaEpochMs: Long,
    val moneda: String,
    val categoriaId: String,
    val perfilId: String,
    val metodoPagoId: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)

@Serializable
data class MetaAhorroSyncDto(
    val id: String,
    val nombre: String,
    val montoObjetivoCentavos: Long,
    val montoAhorradoCentavos: Long,
    val perfilId: String,
    val fechaLimiteEpochDay: Long? = null,
    val colorHex: String,
    val actualizadoEn: Long,
    val eliminadoEn: Long? = null,
)
