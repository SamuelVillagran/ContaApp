package com.contaapp.feature.sync.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorFusionSincronizacionTest {

    private val motor = MotorFusionSincronizacion()

    @Test
    fun `fusiona colecciones disjuntas local y remoto en las 5 entidades`() {
        val local = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 100L)),
            categorias = listOf(CategoriaSyncDto("c1", "Casa", "EGRESO", "#38BDF8", actualizadoEn = 100L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Efectivo", actualizadoEn = 100L)),
            presupuestos = listOf(PresupuestoSyncDto("pr1", 12, 2026, 50_000L, "c1", "p1", actualizadoEn = 100L)),
            transacciones = listOf(
                TransaccionSyncDto("t1", "Mercado", 25_000L, "EGRESO", 1_000L, "COP", "c1", "p1", "m1", actualizadoEn = 100L),
            ),
        )
        val remoto = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p2", "Empresa", "EMPRESA", "USD", actualizadoEn = 200L)),
            categorias = listOf(CategoriaSyncDto("c2", "Sueldo", "INGRESO", "#4ADE80", actualizadoEn = 200L)),
            metodosPago = listOf(MetodoPagoSyncDto("m2", "Tarjeta", actualizadoEn = 200L)),
            presupuestos = listOf(PresupuestoSyncDto("pr2", 12, 2026, 80_000L, "c2", "p2", actualizadoEn = 200L)),
            transacciones = listOf(
                TransaccionSyncDto("t2", "Pago cliente", 90_000L, "INGRESO", 2_000L, "USD", "c2", "p2", "m2", actualizadoEn = 200L),
            ),
        )

        val resultado = motor.fusionar(local = local, remoto = remoto, ahoraMs = 5_000L)

        assertEquals(5, resultado.registrosSubidos)
        assertEquals(5, resultado.registrosDescargados)
        assertEquals(5_000L, resultado.snapshotFinal.generadoEnMs)
        assertEquals(listOf("p1", "p2"), resultado.snapshotFinal.perfiles.map { it.id })
        assertEquals(listOf("c1", "c2"), resultado.snapshotFinal.categorias.map { it.id })
        assertEquals(listOf("m1", "m2"), resultado.snapshotFinal.metodosPago.map { it.id })
        assertEquals(listOf("pr1", "pr2"), resultado.snapshotFinal.presupuestos.map { it.id })
        assertEquals(listOf("t1", "t2"), resultado.snapshotFinal.transacciones.map { it.id })
    }

    @Test
    fun `resuelve conflictos por ultimo cambio gana en ambas direcciones`() {
        val local = SnapshotSincronizacion(
            perfiles = listOf(
                PerfilSyncDto("p1", "Local nuevo", "PERSONAL", "COP", actualizadoEn = 300L),
                PerfilSyncDto("p2", "Local viejo", "EMPRESA", "COP", actualizadoEn = 100L),
            ),
        )
        val remoto = SnapshotSincronizacion(
            perfiles = listOf(
                PerfilSyncDto("p1", "Remoto viejo", "PERSONAL", "COP", actualizadoEn = 150L),
                PerfilSyncDto("p2", "Remoto nuevo", "EMPRESA", "USD", actualizadoEn = 400L),
            ),
        )

        val resultado = motor.fusionar(local = local, remoto = remoto, ahoraMs = 999L)

        assertEquals(1, resultado.registrosSubidos)
        assertEquals(1, resultado.registrosDescargados)
        val p1 = resultado.snapshotFinal.perfiles.first { it.id == "p1" }
        val p2 = resultado.snapshotFinal.perfiles.first { it.id == "p2" }
        assertEquals("Local nuevo", p1.nombre)
        assertEquals("Remoto nuevo", p2.nombre)
        assertEquals("USD", p2.moneda)
    }

    @Test
    fun `semilla inicial con timestamp 0 pierde ante edicion y borrado remoto`() {
        val local = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 0L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Efectivo", actualizadoEn = 0L)),
        )
        val remoto = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Hogar", "PERSONAL", "COP", actualizadoEn = 500L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Efectivo", actualizadoEn = 600L, eliminadoEn = 600L)),
        )

        val resultado = motor.fusionar(local = local, remoto = remoto, ahoraMs = 1_000L)

        assertEquals(0, resultado.registrosSubidos)
        assertEquals(2, resultado.registrosDescargados)
        assertEquals("Hogar", resultado.snapshotFinal.perfiles.single().nombre)
        assertNotNull(resultado.snapshotFinal.metodosPago.single().eliminadoEn)
    }

    @Test
    fun `en empate de timestamp prefiere eliminacion logica para no resucitar borrados`() {
        val local = SnapshotSincronizacion(
            categorias = listOf(CategoriaSyncDto("c1", "Viajes", "EGRESO", "#38BDF8", actualizadoEn = 500L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Nequi", actualizadoEn = 500L, eliminadoEn = 500L)),
        )
        val remoto = SnapshotSincronizacion(
            categorias = listOf(CategoriaSyncDto("c1", "Viajes", "EGRESO", "#38BDF8", actualizadoEn = 500L, eliminadoEn = 500L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Nequi", actualizadoEn = 500L)),
        )

        val resultado = motor.fusionar(local = local, remoto = remoto, ahoraMs = 800L)

        assertEquals(1, resultado.registrosSubidos)
        assertEquals(1, resultado.registrosDescargados)
        assertNotNull(resultado.snapshotFinal.categorias.single().eliminadoEn)
        assertNotNull(resultado.snapshotFinal.metodosPago.single().eliminadoEn)
    }

    @Test
    fun `excluye presupuestos y transacciones huerfanas sin padres existentes`() {
        val local = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 10L)),
            categorias = listOf(CategoriaSyncDto("c1", "Casa", "EGRESO", "#38BDF8", actualizadoEn = 10L)),
            metodosPago = listOf(MetodoPagoSyncDto("m1", "Efectivo", actualizadoEn = 10L)),
            presupuestos = listOf(
                PresupuestoSyncDto("pr-ok", 12, 2026, 10_000L, "c1", "p1", actualizadoEn = 10L),
                PresupuestoSyncDto("pr-huerfano", 12, 2026, 10_000L, "c-inexistente", "p1", actualizadoEn = 10L),
            ),
            transacciones = listOf(
                TransaccionSyncDto("t-ok", "Ok", 1000L, "EGRESO", 100L, "COP", "c1", "p1", "m1", actualizadoEn = 10L),
                TransaccionSyncDto("t-huerfana", "Huerfana", 1000L, "EGRESO", 100L, "COP", "c1", "p1", "m-no", actualizadoEn = 10L),
            ),
        )

        val resultado = motor.fusionar(local = local, remoto = null, ahoraMs = 20L)

        assertEquals(listOf("pr-ok"), resultado.snapshotFinal.presupuestos.map { it.id })
        assertEquals(listOf("t-ok"), resultado.snapshotFinal.transacciones.map { it.id })
    }

    @Test
    fun `serializa y deserializa JSON ignorando campos desconocidos futuros`() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val original = SnapshotSincronizacion(
            version = 1,
            generadoEnMs = 1234L,
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 10L)),
        )
        val codificado = json.encodeToString(SnapshotSincronizacion.serializer(), original)
        val conCampoFuturo = codificado.dropLast(1) + ""","campoFuturo":"valor"}"""

        val decodificado = json.decodeFromString(SnapshotSincronizacion.serializer(), conCampoFuturo)

        assertEquals(original, decodificado)
        assertTrue(decodificado.perfiles.single().nombre == "Personal")
    }

    @Test
    fun `fusiona metasAhorro con LWW y descarta metas huerfanas sin perfil`() {
        val local = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 10L)),
            metasAhorro = listOf(
                MetaAhorroSyncDto("m1", "Viaje", 100_000L, 20_000L, "p1", colorHex = "#34D399", actualizadoEn = 50L),
                MetaAhorroSyncDto("m-huerfana", "Huerfana", 10_000L, 0L, "p-no", colorHex = "#34D399", actualizadoEn = 50L),
            ),
        )
        val remoto = SnapshotSincronizacion(
            perfiles = listOf(PerfilSyncDto("p1", "Personal", "PERSONAL", "COP", actualizadoEn = 10L)),
            metasAhorro = listOf(
                MetaAhorroSyncDto("m1", "Viaje Europa", 100_000L, 60_000L, "p1", colorHex = "#38BDF8", actualizadoEn = 120L),
            ),
        )

        val resultado = motor.fusionar(local = local, remoto = remoto, ahoraMs = 200L)

        assertEquals(1, resultado.snapshotFinal.metasAhorro.size)
        val meta = resultado.snapshotFinal.metasAhorro.single()
        assertEquals("Viaje Europa", meta.nombre)
        assertEquals(60_000L, meta.montoAhorradoCentavos)
    }
}
