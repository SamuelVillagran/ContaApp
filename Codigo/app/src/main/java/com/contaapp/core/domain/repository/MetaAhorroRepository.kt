package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.MetaAhorro
import java.util.UUID
import kotlinx.coroutines.flow.Flow

interface MetaAhorroRepository {
    fun observarActivas(): Flow<List<MetaAhorro>>
    suspend fun guardar(meta: MetaAhorro)
    suspend fun eliminar(id: UUID)
}
