package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MetodoPagoDao {

    @Query("SELECT * FROM metodos_pago WHERE eliminado_en IS NULL ORDER BY nombre ASC")
    fun observarActivos(): Flow<List<MetodoPagoEntity>>

    @Query("SELECT COUNT(*) FROM metodos_pago WHERE eliminado_en IS NULL")
    suspend fun contarActivos(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(metodos: List<MetodoPagoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(metodo: MetodoPagoEntity)
}
