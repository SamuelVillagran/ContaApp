package com.finanzas.app.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MetodoPagoTest {

    @Test
    fun `crea metodo de pago cuando el nombre es valido`() {
        val metodo = MetodoPago(nombre = "Efectivo")

        assertEquals("Efectivo", metodo.nombre)
    }

    @Test
    fun `lanza excepcion cuando el nombre esta vacio`() {
        assertThrows(IllegalArgumentException::class.java) {
            MetodoPago(nombre = "")
        }
    }

    @Test
    fun `lanza excepcion cuando el nombre solo tiene espacios`() {
        assertThrows(IllegalArgumentException::class.java) {
            MetodoPago(nombre = "   ")
        }
    }
}
