package com.contaapp.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID

@Entity(tableName = "borradores_voz")
data class BorradorVozEntity(
    @PrimaryKey
    val id: UUID,
    @ColumnInfo(name = "transcripcion_original")
    val transcripcionOriginal: String,
    @ColumnInfo(name = "monto_sugerido_centavos")
    val montoSugeridoCentavos: Long? = null,
    @ColumnInfo(name = "confianza_ia")
    val confianzaIA: Float,
    @ColumnInfo(name = "requiere_confirmacion")
    val requiereConfirmacion: Boolean,
    @ColumnInfo(name = "tipo_sugerido")
    val tipoSugerido: TipoMovimiento? = null,
    @ColumnInfo(name = "categoria_sugerida_id")
    val categoriaSugeridaId: UUID? = null,
    @ColumnInfo(name = "creado_en")
    val creadoEn: Long,
    @ColumnInfo(name = "eliminado_en")
    val eliminadoEn: Long? = null,
)
