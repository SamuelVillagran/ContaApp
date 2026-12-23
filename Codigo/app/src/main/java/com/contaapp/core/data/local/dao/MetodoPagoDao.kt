package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface MetodoPagoDao {

    @Query("SELECT * FROM metodos_pago WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivos(): Flow<List<MetodoPagoEntity>>

    @Query("SELECT * FROM metodos_pago ORDER BY nombre ASC")
    fun observarTodos(): Flow<List<MetodoPagoEntity>>

    @Query("SELECT COUNT(*) FROM metodos_pago WHERE eliminado_en IS NULL")
    suspend fun contarActivos(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(metodos: List<MetodoPagoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(metodo: MetodoPagoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(metodos: List<MetodoPagoEntity>)

    @Query("SELECT * FROM metodos_pago")
    suspend fun obtenerTodosParaSync(): List<MetodoPagoEntity>

    @Query("SELECT COUNT(*) FROM metodos_pago WHERE estado_sync != :estadoSincronizado")
    suspend fun contarPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): Int

    @Query(
        """
        UPDATE metodos_pago
        SET eliminado_en = :eliminadoEn,
            actualizado_en = :actualizadoEn,
            estado_sync = :estadoSync
        WHERE id = :id
        """,
    )
    suspend fun marcarEliminado(
        id: UUID,
        eliminadoEn: Long,
        actualizadoEn: Long,
        estadoSync: EstadoSincronizacion,
    )
}
