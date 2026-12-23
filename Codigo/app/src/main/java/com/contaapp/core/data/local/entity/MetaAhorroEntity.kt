package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "metas_ahorro",
    foreignKeys = [
        ForeignKey(
            entity = PerfilEntity::class,
            parentColumns = ["id"],
            childColumns = ["perfil_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["perfil_id"]),
    ],
)
data class MetaAhorroEntity(
    @PrimaryKey
    val id: UUID,
    val nombre: String,
    @ColumnInfo(name = "monto_objetivo_centavos")
    val montoObjetivoCentavos: Long,
    @ColumnInfo(name = "monto_ahorrado_centavos")
    val montoAhorradoCentavos: Long,
    @ColumnInfo(name = "perfil_id")
    val perfilId: UUID,
    @ColumnInfo(name = "fecha_limite_epoch_day")
    val fechaLimiteEpochDay: Long? = null,
    @ColumnInfo(name = "color_hex")
    val colorHex: String,
    @ColumnInfo(name = "actualizado_en")
    val actualizadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
    @ColumnInfo(name = "estado_sync")
    val estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
)
