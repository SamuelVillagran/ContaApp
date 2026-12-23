package com.contaapp.feature.budgets.data

import com.contaapp.core.data.local.dao.MetaAhorroDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.mapper.aDominio
import com.contaapp.core.data.local.mapper.aEntidad
import com.contaapp.core.domain.model.MetaAhorro
import com.contaapp.core.domain.repository.MetaAhorroRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MetaAhorroRepositoryRoom(
    private val metaAhorroDao: MetaAhorroDao,
    private val reloj: () -> Long = System::currentTimeMillis,
) : MetaAhorroRepository {

    override fun observarActivas(): Flow<List<MetaAhorro>> =
        metaAhorroDao.observarActivas().map { lista -> lista.map { it.aDominio() } }

    override suspend fun guardar(meta: MetaAhorro) {
        metaAhorroDao.guardar(
            meta.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminar(id: UUID) {
        val ahora = reloj()
        metaAhorroDao.marcarEliminada(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }
}
