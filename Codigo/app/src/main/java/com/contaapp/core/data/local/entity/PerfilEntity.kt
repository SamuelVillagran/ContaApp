package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contaapp.core.domain.model.TipoPerfil
import java.util.UUID

@Entity(tableName = "perfiles")
data class PerfilEntity(
    @PrimaryKey
    val id: UUID,
    val nombre: String,
    val tipo: TipoPerfil,
    val moneda: String,
    @ColumnInfo(name = "actualizado_en")
    val actualizadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
    @ColumnInfo(name = "estado_sync")
    val estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
)
