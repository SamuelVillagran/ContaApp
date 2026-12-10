package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InicioUiStateTest {

    @Test
    fun `crea estado inicial con valores por defecto cuando mes y anio son validos`() {
        val state = InicioUiState(mes = 12, anio = 2026)

        assertEquals(12, state.mes)
        assertEquals(2026, state.anio)
        assertEquals(0L, state.saldoDisponibleCentavos)
        assertEquals("COP", state.moneda)
        assertTrue(state.filtros.isEmpty())
        assertNull(state.filtroPerfilId)
        assertTrue(state.distribucion.isEmpty())
        assertTrue(state.transacciones.isEmpty())
        assertFalse(state.mostrarNuevoMovimiento)
        assertFalse(state.cargando)
        assertNull(state.mensajeError)
    }

    @Test
    fun `crea estado poblado incluyendo saldo negativo y colecciones`() {
        val perfilId = UUID.randomUUID()
        val transaccionId = UUID.randomUUID()
        val filtro = FiltroPerfilUi(id = perfilId, nombre = "Casa")
        val distribucion = DistribucionUi(
            etiqueta = "Casa",
            montoCentavos = 150_000L,
            colorHex = "#34D399",
        )
        val item = TransaccionItemUi(
            id = transaccionId,
            descripcion = "Recarga",
            montoCentavos = 50_000L,
            tipo = TipoMovimiento.EGRESO,
            colorHex = "#EF4444",
        )

        val state = InicioUiState(
            mes = 1,
            anio = 2026,
            saldoDisponibleCentavos = -50_000L,
            moneda = "USD",
            filtros = listOf(filtro),
            filtroPerfilId = perfilId,
            distribucion = listOf(distribucion),
            transacciones = listOf(item),
            mostrarNuevoMovimiento = true,
            cargando = true,
            mensajeError = "Error de prueba",
        )

        assertEquals(-50_000L, state.saldoDisponibleCentavos)
        assertEquals("USD", state.moneda)
        assertEquals(listOf(filtro), state.filtros)
        assertEquals(perfilId, state.filtroPerfilId)
        assertEquals(listOf(distribucion), state.distribucion)
        assertEquals(listOf(item), state.transacciones)
        assertTrue(state.mostrarNuevoMovimiento)
        assertTrue(state.cargando)
        assertEquals("Error de prueba", state.mensajeError)
    }

    @Test
    fun `lanza excepcion cuando el mes esta fuera de rango`() {
        listOf(0, 13).forEach { mesInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                InicioUiState(mes = mesInvalido, anio = 2026)
            }
        }
    }

    @Test
    fun `lanza excepcion cuando el anio es menor a 2000`() {
        assertThrows(IllegalArgumentException::class.java) {
            InicioUiState(mes = 12, anio = 1999)
        }
    }

    @Test
    fun `lanza excepcion cuando la moneda no es un codigo ISO valido`() {
        listOf("cop", "", "pesos").forEach { monedaInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                InicioUiState(mes = 12, anio = 2026, moneda = monedaInvalida)
            }
        }
    }

    @Test
    fun `lanza excepcion cuando el nombre del filtro esta en blanco`() {
        listOf("", "   ").forEach { nombreInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                FiltroPerfilUi(id = UUID.randomUUID(), nombre = nombreInvalido)
            }
        }
    }

    @Test
    fun `lanza excepcion cuando DistribucionUi tiene etiqueta en blanco`() {
        listOf("", "   ").forEach { etiquetaInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                DistribucionUi(
                    etiqueta = etiquetaInvalida,
                    montoCentavos = 0L,
                    colorHex = "#34D399",
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando DistribucionUi tiene monto negativo`() {
        assertThrows(IllegalArgumentException::class.java) {
            DistribucionUi(
                etiqueta = "Personal",
                montoCentavos = -1L,
                colorHex = "#34D399",
            )
        }
    }

    @Test
    fun `lanza excepcion cuando DistribucionUi tiene colorHex invalido`() {
        listOf("34D399", "#GGG", "#12345").forEach { colorInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                DistribucionUi(
                    etiqueta = "Personal",
                    montoCentavos = 10_000L,
                    colorHex = colorInvalido,
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando TransaccionItemUi tiene descripcion en blanco`() {
        listOf("", "   ").forEach { descripcionInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                TransaccionItemUi(
                    id = UUID.randomUUID(),
                    descripcion = descripcionInvalida,
                    montoCentavos = 50_000L,
                    tipo = TipoMovimiento.EGRESO,
                    colorHex = "#EF4444",
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando TransaccionItemUi tiene monto cero o negativo`() {
        listOf(0L, -100L).forEach { montoInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                TransaccionItemUi(
                    id = UUID.randomUUID(),
                    descripcion = "Recarga",
                    montoCentavos = montoInvalido,
                    tipo = TipoMovimiento.EGRESO,
                    colorHex = "#EF4444",
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando TransaccionItemUi tiene colorHex invalido`() {
        listOf("EF4444", "#XYZ123", "#12345").forEach { colorInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                TransaccionItemUi(
                    id = UUID.randomUUID(),
                    descripcion = "Recarga",
                    montoCentavos = 50_000L,
                    tipo = TipoMovimiento.EGRESO,
                    colorHex = colorInvalido,
                )
            }
        }
    }
}
