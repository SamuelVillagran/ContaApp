package com.finanzas.app.core.domain.model

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PresupuestoTest {

    @Test
    fun `crea presupuesto cuando todos los campos son validos`() {
        val categoriaId = UUID.randomUUID()
        val perfilId = UUID.randomUUID()

        val enero = Presupuesto(
            mes = 1,
            anio = 2026,
            limiteCentavos = 500_000L,
            categoriaId = categoriaId,
            perfilId = perfilId,
        )
        val diciembre = Presupuesto(
            mes = 12,
            anio = 2026,
            limiteCentavos = 1_000_000L,
            categoriaId = categoriaId,
            perfilId = perfilId,
        )

        assertEquals(1, enero.mes)
        assertEquals(2026, enero.anio)
        assertEquals(500_000L, enero.limiteCentavos)
        assertEquals(categoriaId, enero.categoriaId)
        assertEquals(perfilId, enero.perfilId)
        assertEquals(12, diciembre.mes)
    }

    @Test
    fun `lanza excepcion cuando el mes esta fuera de rango`() {
        val categoriaId = UUID.randomUUID()
        val perfilId = UUID.randomUUID()

        listOf(-1, 0, 13).forEach { mesInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                Presupuesto(
                    mes = mesInvalido,
                    anio = 2026,
                    limiteCentavos = 500_000L,
                    categoriaId = categoriaId,
                    perfilId = perfilId,
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando el anio es menor a 2000`() {
        assertThrows(IllegalArgumentException::class.java) {
            Presupuesto(
                mes = 6,
                anio = 1999,
                limiteCentavos = 500_000L,
                categoriaId = UUID.randomUUID(),
                perfilId = UUID.randomUUID(),
            )
        }
    }

    @Test
    fun `lanza excepcion cuando el limite es cero`() {
        assertThrows(IllegalArgumentException::class.java) {
            Presupuesto(
                mes = 6,
                anio = 2026,
                limiteCentavos = 0L,
                categoriaId = UUID.randomUUID(),
                perfilId = UUID.randomUUID(),
            )
        }
    }

    @Test
    fun `lanza excepcion cuando el limite es negativo`() {
        assertThrows(IllegalArgumentException::class.java) {
            Presupuesto(
                mes = 6,
                anio = 2026,
                limiteCentavos = -500L,
                categoriaId = UUID.randomUUID(),
                perfilId = UUID.randomUUID(),
            )
        }
    }
}
