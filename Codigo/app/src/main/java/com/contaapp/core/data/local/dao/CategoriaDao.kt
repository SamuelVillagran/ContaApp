package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.domain.model.TipoMovimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {

    @Query("SELECT * FROM categorias WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivas(): Flow<List<CategoriaEntity>>

    @Query("SELECT * FROM categorias WHERE eliminado_en IS NULL AND tipo_permitido = :tipo ORDER BY nombre ASC")
    fun observarPorTipo(tipo: TipoMovimiento): Flow<List<CategoriaEntity>>

    @Query("SELECT COUNT(*) FROM categorias WHERE eliminado_en IS NULL")
    suspend fun contarActivas(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodas(categorias: List<CategoriaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(categoria: CategoriaEntity)
}
