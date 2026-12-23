package com.contaapp.feature.budgets.data

import com.contaapp.core.data.local.dao.PresupuestoDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.PresupuestoEntity
import com.contaapp.core.domain.model.Presupuesto
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresupuestoRepositoryRoomTest {

    private class FakePresupuestoDao : PresupuestoDao {
        val datos = MutableStateFlow<List<PresupuestoEntity>>(emptyList())

        override fun observarPorPeriodo(mes: Int, anio: Int): Flow<List<PresupuestoEntity>> =
            datos.map { lista ->
                lista.filter { it.eliminadoEn == null && it.mes == mes && it.anio == anio }
            }

        override suspend fun guardar(presupuesto: PresupuestoEntity) {
            datos.value = datos.value.filterNot { it.id == presupuesto.id } + presupuesto
        }

        override suspend fun guardarTodos(presupuestos: List<PresupuestoEntity>) {
            val ids = presupuestos.map { it.id }.toSet()
            datos.value = datos.value.filterNot { it.id in ids } + presupuestos
        }

        override suspend fun obtenerTodosParaSync(): List<PresupuestoEntity> = datos.value

        override suspend fun contarPendientesSync(estadoSincronizado: EstadoSincronizacion): Int =
            datos.value.count { it.estadoSync != estadoSincronizado }

        override suspend fun marcarEliminado(
            id: UUID,
            eliminadoEn: Long,
            actualizadoEn: Long,
            estadoSync: EstadoSincronizacion,
        ) {
            datos.value = datos.value.map {
                if (it.id == id) {
                    it.copy(eliminadoEn = eliminadoEn, actualizadoEn = actualizadoEn, estadoSync = estadoSync)
                } else {
                    it
                }
            }
        }
    }

    @Test
    fun `guardar y eliminar presupuesto usan metadatos sync correctos y filtran por periodo`() = runTest {
        val dao = FakePresupuestoDao()
        var ahora = 10_000L
        val repositorio = PresupuestoRepositoryRoom(presupuestoDao = dao, reloj = { ahora })

        val dic = Presupuesto(
            mes = 12,
            anio = 2026,
            limiteCentavos = 50_000_000L,
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
        )
        val nov = Presupuesto(
            mes = 11,
            anio = 2026,
            limiteCentavos = 40_000_000L,
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
        )

        repositorio.guardar(dic)
        repositorio.guardar(nov)

        assertEquals(listOf(dic), repositorio.observarPorPeriodo(12, 2026).first())
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, dao.datos.value.first { it.id == dic.id }.estadoSync)

        ahora = 20_000L
        repositorio.eliminar(dic.id)
        assertTrue(repositorio.observarPorPeriodo(12, 2026).first().isEmpty())
        val eliminado = dao.datos.value.first { it.id == dic.id }
        assertEquals(20_000L, eliminado.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_ELIMINACION, eliminado.estadoSync)
    }
}
