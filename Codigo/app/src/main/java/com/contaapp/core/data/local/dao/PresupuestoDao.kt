package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.PresupuestoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PresupuestoDao {

    @Query(
        """
        SELECT * FROM presupuestos
        WHERE eliminado_en IS NULL
          AND mes = :mes
          AND anio = :anio
        """,
    )
    fun observarPorPeriodo(mes: Int, anio: Int): Flow<List<PresupuestoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(presupuesto: PresupuestoEntity)
}
