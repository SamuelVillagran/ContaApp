package com.contaapp.feature.budgets.data

import com.contaapp.core.data.local.dao.PresupuestoDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.mapper.aDominio
import com.contaapp.core.data.local.mapper.aEntidad
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.repository.PresupuestoRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PresupuestoRepositoryRoom(
    private val presupuestoDao: PresupuestoDao,
    private val reloj: () -> Long = System::currentTimeMillis,
) : PresupuestoRepository {

    override fun observarPorPeriodo(mes: Int, anio: Int): Flow<List<Presupuesto>> =
        presupuestoDao.observarPorPeriodo(mes = mes, anio = anio)
            .map { lista -> lista.map { it.aDominio() } }

    override suspend fun guardar(presupuesto: Presupuesto) {
        presupuestoDao.guardar(
            presupuesto.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminar(id: UUID) {
        val ahora = reloj()
        presupuestoDao.marcarEliminado(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }
}
