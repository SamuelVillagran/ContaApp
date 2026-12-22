package com.contaapp.core.data.local

import androidx.room.TypeConverter
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import java.time.Instant
import java.util.UUID

class ConvertoresRoom {

    @TypeConverter
    fun desdeUuid(uuid: UUID?): String? = uuid?.toString()

    @TypeConverter
    fun aUuid(valor: String?): UUID? = valor?.let(UUID::fromString)

    @TypeConverter
    fun desdeInstant(instante: Instant?): Long? = instante?.toEpochMilli()

    @TypeConverter
    fun aInstant(milisegundos: Long?): Instant? = milisegundos?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun desdeTipoMovimiento(tipo: TipoMovimiento?): String? = tipo?.name

    @TypeConverter
    fun aTipoMovimiento(valor: String?): TipoMovimiento? = valor?.let(TipoMovimiento::valueOf)

    @TypeConverter
    fun desdeTipoPerfil(tipo: TipoPerfil?): String? = tipo?.name

    @TypeConverter
    fun aTipoPerfil(valor: String?): TipoPerfil? = valor?.let(TipoPerfil::valueOf)

    @TypeConverter
    fun desdeEstadoSincronizacion(estado: EstadoSincronizacion?): String? = estado?.name

    @TypeConverter
    fun aEstadoSincronizacion(valor: String?): EstadoSincronizacion? =
        valor?.let(EstadoSincronizacion::valueOf)
}
