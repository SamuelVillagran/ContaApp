package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.PerfilEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface PerfilDao {

    @Query("SELECT * FROM perfiles WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivos(): Flow<List<PerfilEntity>>

    @Query("SELECT * FROM perfiles ORDER BY nombre ASC")
    fun observarTodos(): Flow<List<PerfilEntity>>

    @Query("SELECT * FROM perfiles WHERE id = :id AND eliminado_en IS NULL LIMIT 1")
    suspend fun obtenerPorId(id: UUID): PerfilEntity?

    @Query("SELECT COUNT(*) FROM perfiles WHERE eliminado_en IS NULL")
    suspend fun contarActivos(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(perfiles: List<PerfilEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(perfil: PerfilEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(perfiles: List<PerfilEntity>)

    @Query("SELECT * FROM perfiles")
    suspend fun obtenerTodosParaSync(): List<PerfilEntity>

    @Query("SELECT COUNT(*) FROM perfiles WHERE estado_sync != :estadoSincronizado")
    suspend fun contarPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): Int

    @Query(
        """
        UPDATE perfiles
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
