package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {

    @Query("SELECT * FROM categorias WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivas(): Flow<List<CategoriaEntity>>

    @Query("SELECT * FROM categorias ORDER BY nombre ASC")
    fun observarTodas(): Flow<List<CategoriaEntity>>

    @Query("SELECT * FROM categorias WHERE eliminado_en IS NULL AND tipo_permitido = :tipo ORDER BY nombre ASC")
    fun observarPorTipo(tipo: TipoMovimiento): Flow<List<CategoriaEntity>>

    @Query("SELECT COUNT(*) FROM categorias WHERE eliminado_en IS NULL")
    suspend fun contarActivas(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodas(categorias: List<CategoriaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(categoria: CategoriaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(categorias: List<CategoriaEntity>)

    @Query("SELECT * FROM categorias")
    suspend fun obtenerTodosParaSync(): List<CategoriaEntity>

    @Query("SELECT COUNT(*) FROM categorias WHERE estado_sync != :estadoSincronizado")
    suspend fun contarPendientesSync(
        estadoSincronizado: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    ): Int

    @Query(
        """
        UPDATE categorias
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
