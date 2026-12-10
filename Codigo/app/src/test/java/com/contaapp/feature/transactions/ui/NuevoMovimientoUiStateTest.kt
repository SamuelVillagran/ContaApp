package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NuevoMovimientoUiStateTest {

    @Test
    fun `estado inicial por defecto es egreso y no permite guardar`() {
        val state = NuevoMovimientoUiState()

        assertEquals(TipoMovimiento.EGRESO, state.tipo)
        assertNull(state.montoCentavos)
        assertFalse(state.puedeGuardar)
    }

    @Test
    fun `puedeGuardar es verdadero cuando monto, descripcion y categoria son validos`() {
        val categoriaId = UUID.randomUUID()
        val state = NuevoMovimientoUiState(
            montoTexto = "50.000",
            tipo = TipoMovimiento.EGRESO,
            categorias = listOf(EtiquetaCategoriaUi(categoriaId, "Casa", "#38BDF8")),
            categoriaSeleccionadaId = categoriaId,
            descripcion = "Mercado",
        )

        assertEquals(5_000_000L, state.montoCentavos)
        assertTrue(state.puedeGuardar)
    }

    @Test
    fun `puedeGuardar es falso cuando falta monto valido, descripcion o categoria`() {
        val categoriaId = UUID.randomUUID()

        val sinMontoValido = NuevoMovimientoUiState(
            montoTexto = "0",
            categoriaSeleccionadaId = categoriaId,
            descripcion = "Mercado",
        )
        val sinDescripcion = NuevoMovimientoUiState(
            montoTexto = "50000",
            categoriaSeleccionadaId = categoriaId,
            descripcion = "   ",
        )
        val sinCategoria = NuevoMovimientoUiState(
            montoTexto = "50000",
            categoriaSeleccionadaId = null,
            descripcion = "Mercado",
        )

        assertFalse(sinMontoValido.puedeGuardar)
        assertFalse(sinDescripcion.puedeGuardar)
        assertFalse(sinCategoria.puedeGuardar)
    }

    @Test
    fun `EtiquetaCategoriaUi lanza excepcion cuando el nombre esta en blanco`() {
        listOf("", "   ").forEach { nombreInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                EtiquetaCategoriaUi(
                    id = UUID.randomUUID(),
                    nombre = nombreInvalido,
                    colorHex = "#38BDF8",
                )
            }
        }
    }

    @Test
    fun `EtiquetaCategoriaUi lanza excepcion cuando colorHex es invalido`() {
        listOf("38BDF8", "#GGG", "#12345").forEach { colorInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                EtiquetaCategoriaUi(
                    id = UUID.randomUUID(),
                    nombre = "Casa",
                    colorHex = colorInvalido,
                )
            }
        }
    }
}
