package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID

@Entity(tableName = "categorias")
data class CategoriaEntity(
    @PrimaryKey
    val id: UUID,
    val nombre: String,
    @ColumnInfo(name = "tipo_permitido")
    val tipoPermitido: TipoMovimiento,
    @ColumnInfo(name = "color_hex")
    val colorHex: String,
    @ColumnInfo(name = "actualizado_en")
    val actualizadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
    @ColumnInfo(name = "estado_sync")
    val estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
)
