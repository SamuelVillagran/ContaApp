package com.contaapp.feature.transactions.data

import com.contaapp.core.data.local.dao.TransaccionDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.mapper.aDominio
import com.contaapp.core.data.local.mapper.aEntidad
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransaccionRepositoryRoom(
    private val transaccionDao: TransaccionDao,
    private val zonaHoraria: ZoneId = ZoneId.systemDefault(),
    private val reloj: () -> Long = System::currentTimeMillis,
) : TransaccionRepository {

    override fun observarDelMes(
        mes: Int,
        anio: Int,
        perfilId: UUID?,
    ): Flow<List<Transaccion>> {
        val periodo = YearMonth.of(anio, mes)
        val inicioMs = periodo.atDay(1).atStartOfDay(zonaHoraria).toInstant().toEpochMilli()
        val finExclusivoMs = periodo.plusMonths(1).atDay(1).atStartOfDay(zonaHoraria).toInstant().toEpochMilli()

        val origen = if (perfilId == null) {
            transaccionDao.observarPorRango(inicioMs = inicioMs, finExclusivoMs = finExclusivoMs)
        } else {
            transaccionDao.observarPorPerfilYRango(
                perfilId = perfilId,
                inicioMs = inicioMs,
                finExclusivoMs = finExclusivoMs,
            )
        }
        return origen.map { lista -> lista.map { it.aDominio() } }
    }

    override fun observarTodas(): Flow<List<Transaccion>> =
        transaccionDao.observarTodasActivas().map { lista -> lista.map { it.aDominio() } }

    override fun observarPorId(id: UUID): Flow<Transaccion?> =
        transaccionDao.observarPorId(id).map { it?.aDominio() }

    override suspend fun guardar(transaccion: Transaccion) {
        transaccionDao.guardar(
            transaccion.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminar(id: UUID) {
        val ahora = reloj()
        transaccionDao.marcarEliminada(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }
}
