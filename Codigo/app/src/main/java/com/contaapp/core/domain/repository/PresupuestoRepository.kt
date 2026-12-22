package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.Presupuesto
import java.util.UUID
import kotlinx.coroutines.flow.Flow

interface PresupuestoRepository {
    fun observarPorPeriodo(mes: Int, anio: Int): Flow<List<Presupuesto>>
    suspend fun guardar(presupuesto: Presupuesto)
    suspend fun eliminar(id: UUID)
}
