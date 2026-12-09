package com.finanzas.app.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BorradorVozTest {

    @Test
    fun `crea borrador valido sin monto ni sugerencias opcionales`() {
        val borrador = BorradorVoz(
            transcripcionOriginal = "Compré café",
            confianzaIA = 0.6f,
        )

        assertEquals("Compré café", borrador.transcripcionOriginal)
        assertEquals(0.6f, borrador.confianzaIA, 0.001f)
        assertNull(borrador.montoSugeridoCentavos)
        assertNull(borrador.tipoSugerido)
        assertNull(borrador.categoriaSugeridaId)
        assertTrue(borrador.requiereConfirmacion)
    }

    @Test
    fun `crea borrador valido en los extremos de confianza y con monto positivo`() {
        val borradorMin = BorradorVoz(
            transcripcionOriginal = "Gasté cinco mil",
            montoSugeridoCentavos = 5_000L,
            confianzaIA = 0f,
        )
        val borradorMax = BorradorVoz(
            transcripcionOriginal = "Pagué diez mil de transporte",
            montoSugeridoCentavos = 10_000L,
            confianzaIA = 1f,
        )

        assertEquals(5_000L, borradorMin.montoSugeridoCentavos)
        assertEquals(0f, borradorMin.confianzaIA, 0.001f)
        assertEquals(10_000L, borradorMax.montoSugeridoCentavos)
        assertEquals(1f, borradorMax.confianzaIA, 0.001f)
    }

    @Test
    fun `lanza excepcion cuando la transcripcion esta en blanco`() {
        listOf("", "   ").forEach { transcripcionInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                BorradorVoz(
                    transcripcionOriginal = transcripcionInvalida,
                    confianzaIA = 0.5f,
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando la confianza esta fuera de rango o es NaN`() {
        listOf(-0.1f, 1.1f, Float.NaN).forEach { confianzaInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                BorradorVoz(
                    transcripcionOriginal = "Compré pan",
                    confianzaIA = confianzaInvalida,
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando el monto sugerido es cero o negativo`() {
        listOf(0L, -50L).forEach { montoInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                BorradorVoz(
                    transcripcionOriginal = "Compré pan",
                    montoSugeridoCentavos = montoInvalido,
                    confianzaIA = 0.8f,
                )
            }
        }
    }
}
