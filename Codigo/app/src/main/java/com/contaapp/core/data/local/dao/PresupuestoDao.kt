package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.PresupuestoEntity
import java.util.UUID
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

    @Query(
        """
        UPDATE presupuestos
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
