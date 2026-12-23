package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.TransaccionEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface TransaccionDao {

    @Query(
        """
        SELECT * FROM transacciones
        WHERE eliminado_en IS NULL
          AND fecha >= :inicioMs
          AND fecha < :finExclusivoMs
        ORDER BY fecha DESC
        """,
    )
    fun observarPorRango(
        inicioMs: Long,
        finExclusivoMs: Long,
    ): Flow<List<TransaccionEntity>>

    @Query(
        """
        SELECT * FROM transacciones
        WHERE eliminado_en IS NULL
          AND perfil_id = :perfilId
          AND fecha >= :inicioMs
          AND fecha < :finExclusivoMs
        ORDER BY fecha DESC
        """,
    )
    fun observarPorPerfilYRango(
        perfilId: UUID,
        inicioMs: Long,
        finExclusivoMs: Long,
    ): Flow<List<TransaccionEntity>>

    @Query("SELECT * FROM transacciones WHERE eliminado_en IS NULL ORDER BY fecha DESC")
    fun observarTodasActivas(): Flow<List<TransaccionEntity>>

    @Query("SELECT * FROM transacciones WHERE id = :id AND eliminado_en IS NULL LIMIT 1")
    fun observarPorId(id: UUID): Flow<TransaccionEntity?>

    @Query("SELECT * FROM transacciones WHERE id = :id AND eliminado_en IS NULL LIMIT 1")
    suspend fun obtenerPorId(id: UUID): TransaccionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(transaccion: TransaccionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(transacciones: List<TransaccionEntity>)

    @Query("SELECT * FROM transacciones")
    suspend fun obtenerTodosParaSync(): List<TransaccionEntity>

    @Query("SELECT COUNT(*) FROM transacciones WHERE estado_sync != :estadoSincronizado")
    suspend fun contarPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): Int

    @Query(
        """
        UPDATE transacciones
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

    @Query("SELECT * FROM transacciones WHERE estado_sync != :estadoSincronizado")
    suspend fun obtenerPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): List<TransaccionEntity>
}
