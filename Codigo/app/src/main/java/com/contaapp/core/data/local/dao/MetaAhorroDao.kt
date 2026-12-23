package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetaAhorroEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface MetaAhorroDao {

    @Query("SELECT * FROM metas_ahorro WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivas(): Flow<List<MetaAhorroEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(meta: MetaAhorroEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(metas: List<MetaAhorroEntity>)

    @Query("SELECT * FROM metas_ahorro")
    suspend fun obtenerTodosParaSync(): List<MetaAhorroEntity>

    @Query("SELECT COUNT(*) FROM metas_ahorro WHERE estado_sync != :estadoSincronizado")
    suspend fun contarPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): Int

    @Query(
        """
        UPDATE metas_ahorro
        SET eliminado_en = :eliminadoEn,
            actualizado_en = :actualizadoEn,
            estado_sync = :estadoSync
        WHERE id = :id
        """,
    )
    suspend fun marcarEliminada(
        id: UUID,
        eliminadoEn: Long,
        actualizadoEn: Long,
        estadoSync: EstadoSincronizacion,
    )
}
