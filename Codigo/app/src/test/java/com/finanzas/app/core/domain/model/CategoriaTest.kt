package com.finanzas.app.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CategoriaTest {

    @Test
    fun `crea categoria con color hexadecimal de 6 digitos`() {
        val categoria = Categoria(
            nombre = "Casa",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#FF5733",
        )

        assertEquals("Casa", categoria.nombre)
        assertEquals(TipoMovimiento.EGRESO, categoria.tipoPermitido)
        assertEquals("#FF5733", categoria.colorHex)
    }

    @Test
    fun `crea categoria con color hexadecimal de 8 digitos con transparencia`() {
        val categoria = Categoria(
            nombre = "Ahorro",
            tipoPermitido = TipoMovimiento.INGRESO,
            colorHex = "#80FF5733",
        )

        assertEquals("#80FF5733", categoria.colorHex)
    }

    @Test
    fun `lanza excepcion cuando el nombre esta en blanco`() {
        assertThrows(IllegalArgumentException::class.java) {
            Categoria(
                nombre = "   ",
                tipoPermitido = TipoMovimiento.EGRESO,
                colorHex = "#FF5733",
            )
        }
    }

    @Test
    fun `lanza excepcion cuando el color no tiene prefijo numeral`() {
        assertThrows(IllegalArgumentException::class.java) {
            Categoria(
                nombre = "Casa",
                tipoPermitido = TipoMovimiento.EGRESO,
                colorHex = "FF5733",
            )
        }
    }

    @Test
    fun `lanza excepcion cuando el color tiene longitud o caracteres invalidos`() {
        listOf("#FFF", "#GGGGGG", "rojo", "#12345", "").forEach { colorInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                Categoria(
                    nombre = "Casa",
                    tipoPermitido = TipoMovimiento.EGRESO,
                    colorHex = colorInvalido,
                )
            }
        }
    }
}
