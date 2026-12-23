package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.contaapp.core.domain.model.TipoMovimiento
import java.time.Instant
import java.util.UUID

@Entity(
    tableName = "transacciones",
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
        ForeignKey(
            entity = MetodoPagoEntity::class,
            parentColumns = ["id"],
            childColumns = ["metodo_pago_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoria_id"]),
        Index(value = ["perfil_id"]),
        Index(value = ["metodo_pago_id"]),
        Index(value = ["fecha"]),
    ],
)
data class TransaccionEntity(
    @PrimaryKey
    val id: UUID,
    val descripcion: String,
    @ColumnInfo(name = "monto_centavos")
    val montoCentavos: Long,
    val tipo: TipoMovimiento,
    val fecha: Instant,
    val moneda: String,
    @ColumnInfo(name = "categoria_id")
    val categoriaId: UUID,
    @ColumnInfo(name = "perfil_id")
    val perfilId: UUID,
    @ColumnInfo(name = "metodo_pago_id")
    val metodoPagoId: UUID,
    @ColumnInfo(name = "actualizado_en")
    val actualizadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
    @ColumnInfo(name = "estado_sync")
    val estadoSync: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE_SUBIDA,
    @ColumnInfo(name = "ruta_comprobante")
    val rutaComprobante: String? = null,
)
