package com.contaapp.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contaapp.core.data.local.entity.BorradorVozEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface BorradorVozDao {

    @Query(
        """
        SELECT * FROM borradores_voz
        WHERE eliminado_en IS NULL
        ORDER BY creado_en DESC
        """,
    )
    fun observarPendientes(): Flow<List<BorradorVozEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(borrador: BorradorVozEntity)

    @Query("UPDATE borradores_voz SET eliminado_en = :eliminadoEn WHERE id = :id")
    suspend fun marcarEliminado(id: UUID, eliminadoEn: Long)
}
