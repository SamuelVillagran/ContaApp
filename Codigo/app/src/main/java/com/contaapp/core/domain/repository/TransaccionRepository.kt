package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.Transaccion
import java.util.UUID
import kotlinx.coroutines.flow.Flow

interface TransaccionRepository {
    fun observarDelMes(
        mes: Int,
        anio: Int,
        perfilId: UUID? = null,
    ): Flow<List<Transaccion>>

    fun observarTodas(): Flow<List<Transaccion>>

    fun observarPorId(id: UUID): Flow<Transaccion?>

    suspend fun guardar(transaccion: Transaccion)
    suspend fun eliminar(id: UUID)
}
