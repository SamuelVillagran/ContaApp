package com.finanzas.app.core.domain.model

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TransaccionTest {

    @Test
    fun `crea transaccion cuando todos los campos son validos`() {
        val categoriaId = UUID.randomUUID()
        val perfilId = UUID.randomUUID()
        val metodoPagoId = UUID.randomUUID()

        val transaccion = Transaccion(
            descripcion = "Mercado semanal",
            montoCentavos = 150_000L,
            tipo = TipoMovimiento.EGRESO,
            moneda = "COP",
            categoriaId = categoriaId,
            perfilId = perfilId,
            metodoPagoId = metodoPagoId,
        )

        assertEquals("Mercado semanal", transaccion.descripcion)
        assertEquals(150_000L, transaccion.montoCentavos)
        assertEquals(TipoMovimiento.EGRESO, transaccion.tipo)
        assertEquals("COP", transaccion.moneda)
        assertEquals(categoriaId, transaccion.categoriaId)
        assertEquals(perfilId, transaccion.perfilId)
        assertEquals(metodoPagoId, transaccion.metodoPagoId)
    }

    @Test
    fun `asigna id y fecha por defecto cuando no se especifican`() {
        val transaccion = Transaccion(
            descripcion = "Sueldo",
            montoCentavos = 500_000L,
            tipo = TipoMovimiento.INGRESO,
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )

        assertNotNull(transaccion.id)
        assertNotNull(transaccion.fecha)
    }

    @Test
    fun `lanza excepcion cuando la descripcion esta en blanco`() {
        listOf("", "   ").forEach { descripcionInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                Transaccion(
                    descripcion = descripcionInvalida,
                    montoCentavos = 50_000L,
                    tipo = TipoMovimiento.EGRESO,
                    moneda = "COP",
                    categoriaId = UUID.randomUUID(),
                    perfilId = UUID.randomUUID(),
                    metodoPagoId = UUID.randomUUID(),
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando el monto es cero o negativo`() {
        listOf(0L, -100L).forEach { montoInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                Transaccion(
                    descripcion = "Recarga",
                    montoCentavos = montoInvalido,
                    tipo = TipoMovimiento.EGRESO,
                    moneda = "COP",
                    categoriaId = UUID.randomUUID(),
                    perfilId = UUID.randomUUID(),
                    metodoPagoId = UUID.randomUUID(),
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando la moneda no es un codigo ISO valido`() {
        listOf("pesos", "cop", "").forEach { monedaInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                Transaccion(
                    descripcion = "Recarga",
                    montoCentavos = 50_000L,
                    tipo = TipoMovimiento.EGRESO,
                    moneda = monedaInvalida,
                    categoriaId = UUID.randomUUID(),
                    perfilId = UUID.randomUUID(),
                    metodoPagoId = UUID.randomUUID(),
                )
            }
        }
    }
}
