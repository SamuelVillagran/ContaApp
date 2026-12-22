package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "presupuestos",
    foreignKeys = [
        ForeignKey(
            entity = CategoriaEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoria_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PerfilEntity::class,
            parentColumns = ["id"],
            childColumns = ["perfil_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoria_id"]),
        Index(value = ["perfil_id"]),
    ],
)
data class PresupuestoEntity(
    @PrimaryKey
    val id: UUID,
    val mes: Int,
    val anio: Int,
    @ColumnInfo(name = "limite_centavos")
    val limiteCentavos: Long,
    @ColumnInfo(name = "categoria_id")
    val categoriaId: UUID,
    @ColumnInfo(name = "perfil_id")
    val perfilId: UUID,
    @ColumnInfo(name = "actualizado_en")
    val actualizadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
    @ColumnInfo(name = "estado_sync")
    val estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
)
