package com.contaapp.feature.transactions.data

import com.contaapp.core.data.local.dao.TransaccionDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.TransaccionEntity
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransaccionRepositoryRoomTest {

    private class FakeTransaccionDao : TransaccionDao {
        val datos = MutableStateFlow<List<TransaccionEntity>>(emptyList())
        var ultimoInicioMs: Long? = null
        var ultimoFinExclusivoMs: Long? = null
        var ultimoPerfilIdConsultado: UUID? = null
        var llamoConsultaPorPerfil = false

        override fun observarPorRango(
            inicioMs: Long,
            finExclusivoMs: Long,
        ): Flow<List<TransaccionEntity>> {
            llamoConsultaPorPerfil = false
            ultimoPerfilIdConsultado = null
            ultimoInicioMs = inicioMs
            ultimoFinExclusivoMs = finExclusivoMs
            return datos.map { lista ->
                lista.filter {
                    it.eliminadoEn == null &&
                        it.fecha.toEpochMilli() >= inicioMs &&
                        it.fecha.toEpochMilli() < finExclusivoMs
                }
            }
        }

        override fun observarPorPerfilYRango(
            perfilId: UUID,
            inicioMs: Long,
            finExclusivoMs: Long,
        ): Flow<List<TransaccionEntity>> {
            llamoConsultaPorPerfil = true
            ultimoPerfilIdConsultado = perfilId
            ultimoInicioMs = inicioMs
            ultimoFinExclusivoMs = finExclusivoMs
            return datos.map { lista ->
                lista.filter {
                    it.eliminadoEn == null &&
                        it.perfilId == perfilId &&
                        it.fecha.toEpochMilli() >= inicioMs &&
                        it.fecha.toEpochMilli() < finExclusivoMs
                }
            }
        }

        override fun observarTodasActivas(): Flow<List<TransaccionEntity>> =
            datos.map { lista ->
                lista.filter { it.eliminadoEn == null }.sortedByDescending { it.fecha }
            }

        override fun observarPorId(id: UUID): Flow<TransaccionEntity?> =
            datos.map { lista -> lista.firstOrNull { it.id == id && it.eliminadoEn == null } }

        override suspend fun obtenerPorId(id: UUID): TransaccionEntity? =
            datos.value.firstOrNull { it.id == id && it.eliminadoEn == null }

        override suspend fun guardar(transaccion: TransaccionEntity) {
            datos.value = datos.value.filterNot { it.id == transaccion.id } + transaccion
        }

        override suspend fun guardarTodos(transacciones: List<TransaccionEntity>) {
            val ids = transacciones.map { it.id }.toSet()
            datos.value = datos.value.filterNot { it.id in ids } + transacciones
        }

        override suspend fun obtenerTodosParaSync(): List<TransaccionEntity> = datos.value

        override suspend fun contarPendientesSync(estadoSincronizado: EstadoSincronizacion): Int =
            datos.value.count { it.estadoSync != estadoSincronizado }

        override suspend fun marcarEliminada(
            id: UUID,
            eliminadoEn: Long,
            actualizadoEn: Long,
            estadoSync: EstadoSincronizacion,
        ) {
            datos.value = datos.value.map { actual ->
                if (actual.id == id) {
                    actual.copy(
                        eliminadoEn = eliminadoEn,
                        actualizadoEn = actualizadoEn,
                        estadoSync = estadoSync,
                    )
                } else {
                    actual
                }
            }
        }

        override suspend fun obtenerPendientesSync(
            estadoSincronizado: EstadoSincronizacion,
        ): List<TransaccionEntity> = datos.value.filter { it.estadoSync != estadoSincronizado }
    }

    @Test
    fun `guardar persiste entidad con estado PENDIENTE_SUBIDA y reloj inyectado`() = runTest {
        val dao = FakeTransaccionDao()
        val repositorio = TransaccionRepositoryRoom(
            transaccionDao = dao,
            zonaHoraria = ZoneOffset.UTC,
            reloj = { 123_456L },
        )

        val transaccion = Transaccion(
            descripcion = "Café",
            montoCentavos = 1_500_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )

        repositorio.guardar(transaccion)

        val guardada = dao.datos.value.single()
        assertEquals(transaccion, guardada.let {
            Transaccion(
                id = it.id,
                descripcion = it.descripcion,
                montoCentavos = it.montoCentavos,
                tipo = it.tipo,
                fecha = it.fecha,
                moneda = it.moneda,
                categoriaId = it.categoriaId,
                perfilId = it.perfilId,
                metodoPagoId = it.metodoPagoId,
            )
        })
        assertEquals(123_456L, guardada.actualizadoEn)
        assertNull(guardada.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, guardada.estadoSync)
    }

    @Test
    fun `eliminar aplica borrado logico con PENDIENTE_ELIMINACION y timestamp`() = runTest {
        val dao = FakeTransaccionDao()
        var ahora = 1_000L
        val repositorio = TransaccionRepositoryRoom(
            transaccionDao = dao,
            zonaHoraria = ZoneOffset.UTC,
            reloj = { ahora },
        )

        val transaccion = Transaccion(
            descripcion = "Transporte",
            montoCentavos = 800_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )

        repositorio.guardar(transaccion)
        ahora = 9_999L
        repositorio.eliminar(transaccion.id)

        val eliminada = dao.datos.value.single()
        assertEquals(9_999L, eliminada.eliminadoEn)
        assertEquals(9_999L, eliminada.actualizadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_ELIMINACION, eliminada.estadoSync)
        assertNull(dao.obtenerPorId(transaccion.id))
    }

    @Test
    fun `observarDelMes calcula limites exactos del mes y delega por perfil cuando aplica`() = runTest {
        val dao = FakeTransaccionDao()
        val perfilA = UUID.randomUUID()
        val perfilB = UUID.randomUUID()
        val repositorio = TransaccionRepositoryRoom(
            transaccionDao = dao,
            zonaHoraria = ZoneOffset.UTC,
        )

        repositorio.guardar(
            Transaccion(
                descripcion = "En mes y perfil A",
                montoCentavos = 100_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2026-12-01T00:00:00Z"),
                moneda = "COP",
                categoriaId = UUID.randomUUID(),
                perfilId = perfilA,
                metodoPagoId = UUID.randomUUID(),
            ),
        )
        repositorio.guardar(
            Transaccion(
                descripcion = "En mes y perfil B",
                montoCentavos = 200_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2026-12-15T12:00:00Z"),
                moneda = "COP",
                categoriaId = UUID.randomUUID(),
                perfilId = perfilB,
                metodoPagoId = UUID.randomUUID(),
            ),
        )
        repositorio.guardar(
            Transaccion(
                descripcion = "Mes siguiente",
                montoCentavos = 300_000L,
                tipo = TipoMovimiento.EGRESO,
                fecha = Instant.parse("2027-01-01T00:00:00Z"),
                moneda = "COP",
                categoriaId = UUID.randomUUID(),
                perfilId = perfilA,
                metodoPagoId = UUID.randomUUID(),
            ),
        )

        val inicioEsperado = LocalDate.of(2026, 12, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val finEsperado = LocalDate.of(2027, 1, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val todos = repositorio.observarDelMes(mes = 12, anio = 2026, perfilId = null).first()
        assertEquals(2, todos.size)
        assertEquals(false, dao.llamoConsultaPorPerfil)
        assertEquals(inicioEsperado, dao.ultimoInicioMs)
        assertEquals(finEsperado, dao.ultimoFinExclusivoMs)

        val soloA = repositorio.observarDelMes(mes = 12, anio = 2026, perfilId = perfilA).first()
        assertEquals(1, soloA.size)
        assertEquals("En mes y perfil A", soloA.single().descripcion)
        assertEquals(true, dao.llamoConsultaPorPerfil)
        assertEquals(perfilA, dao.ultimoPerfilIdConsultado)
        assertNotNull(dao.ultimoInicioMs)
    }

    @Test
    fun `observarPorId emite transaccion activa y null luego de borrado logico`() = runTest {
        val dao = FakeTransaccionDao()
        val repositorio = TransaccionRepositoryRoom(
            transaccionDao = dao,
            zonaHoraria = ZoneOffset.UTC,
            reloj = { 5_000L },
        )

        val transaccion = Transaccion(
            descripcion = "Internet",
            montoCentavos = 9_000_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-12T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )

        repositorio.guardar(transaccion)
        assertEquals(transaccion, repositorio.observarPorId(transaccion.id).first())

        repositorio.eliminar(transaccion.id)
        assertNull(repositorio.observarPorId(transaccion.id).first())
    }

    @Test
    fun `observarTodas devuelve solo transacciones activas ordenadas por fecha`() = runTest {
        val dao = FakeTransaccionDao()
        val repositorio = TransaccionRepositoryRoom(
            transaccionDao = dao,
            zonaHoraria = ZoneOffset.UTC,
            reloj = { 5_000L },
        )

        val antigua = Transaccion(
            descripcion = "Antigua",
            montoCentavos = 100_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2025-05-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )
        val reciente = Transaccion(
            descripcion = "Reciente",
            montoCentavos = 200_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-10T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )
        val eliminada = Transaccion(
            descripcion = "Eliminada",
            montoCentavos = 300_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.parse("2026-12-11T10:00:00Z"),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )

        repositorio.guardar(antigua)
        repositorio.guardar(reciente)
        repositorio.guardar(eliminada)
        repositorio.eliminar(eliminada.id)

        val resultado = repositorio.observarTodas().first()
        assertEquals(listOf("Reciente", "Antigua"), resultado.map { it.descripcion })
    }
}
