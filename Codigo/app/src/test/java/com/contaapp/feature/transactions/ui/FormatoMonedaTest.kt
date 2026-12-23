package com.contaapp.feature.transactions.ui

import com.contaapp.core.domain.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FormatoMonedaTest {

    @Test
    fun `nombreMes devuelve nombre en espanol para meses validos`() {
        assertEquals("Enero", nombreMes(1))
        assertEquals("Diciembre", nombreMes(12))
    }

    @Test
    fun `nombreMes lanza excepcion cuando el mes esta fuera de rango`() {
        listOf(0, 13).forEach { mesInvalido ->
            assertThrows(IllegalArgumentException::class.java) {
                nombreMes(mesInvalido)
            }
        }
    }

    @Test
    fun `formatearMontoCentavos formatea cero y enteros con separador de miles`() {
        assertEquals("$ 0", formatearMontoCentavos(0L))
        assertEquals("$ 1.000.000", formatearMontoCentavos(100_000_000L))
    }

    @Test
    fun `formatearMontoCentavos formatea saldo negativo sin tipo explicito`() {
        assertEquals("- $ 50.000", formatearMontoCentavos(-5_000_000L))
    }

    @Test
    fun `formatearMontoCentavos aplica prefijo segun TipoMovimiento`() {
        assertEquals("+ $ 500.000", formatearMontoCentavos(50_000_000L, TipoMovimiento.INGRESO))
        assertEquals("- $ 50.000", formatearMontoCentavos(5_000_000L, TipoMovimiento.EGRESO))
        assertEquals("$ 250.000", formatearMontoCentavos(25_000_000L, TipoMovimiento.TRANSFERENCIA))
    }

    @Test
    fun `formatearMontoCentavos incluye decimales cuando hay centavos distintos de cero`() {
        assertEquals("$ 123,45", formatearMontoCentavos(12_345L))
        assertEquals("$ 100,05", formatearMontoCentavos(10_005L))
    }

    @Test
    fun `parsearMontoACentavos convierte enteros y miles a centavos`() {
        assertEquals(5_000_000L, parsearMontoACentavos("50000"))
        assertEquals(5_000_000L, parsearMontoACentavos("50.000"))
        assertEquals(100_000_000L, parsearMontoACentavos("1.000.000"))
    }

    @Test
    fun `parsearMontoACentavos convierte montos con decimales`() {
        assertEquals(12_345L, parsearMontoACentavos("123,45"))
        assertEquals(12_350L, parsearMontoACentavos("123,5"))
    }

    @Test
    fun `parsearMontoACentavos devuelve null para entradas invalidas o no positivas`() {
        listOf("", "   ", "0", "0,00", "-50", "abc", "12,345", "12,3,4").forEach { entradaInvalida ->
            assertNull(parsearMontoACentavos(entradaInvalida))
        }
    }

    @Test
    fun `formatearCentavosParaEntrada genera texto editable compatible con parsearMontoACentavos`() {
        assertEquals("50.000", formatearCentavosParaEntrada(5_000_000L))
        assertEquals("50.000,50", formatearCentavosParaEntrada(5_000_050L))
        assertEquals("100,05", formatearCentavosParaEntrada(10_005L))

        listOf(5_000_000L, 5_000_050L, 10_005L, 100_000_000L).forEach { centavos ->
            assertEquals(centavos, parsearMontoACentavos(formatearCentavosParaEntrada(centavos)))
        }
    }

    @Test
    fun `simboloMoneda y formatearMontoCentavos adaptan formato segun moneda del perfil`() {
        assertEquals("$", simboloMoneda("COP"))
        assertEquals("US$", simboloMoneda("USD"))
        assertEquals("€", simboloMoneda("EUR"))
        assertEquals("S/", simboloMoneda("PEN"))
        assertEquals("MX$", simboloMoneda("MXN"))

        assertEquals("US$ 1.250", formatearMontoCentavos(125_000L, moneda = "USD"))
        assertEquals("+ € 500,50", formatearMontoCentavos(50_050L, TipoMovimiento.INGRESO, "EUR"))
        assertEquals("- S/ 80", formatearMontoCentavos(8_000L, TipoMovimiento.EGRESO, "PEN"))
        assertEquals("MX$ 300", formatearMontoCentavos(30_000L, TipoMovimiento.TRANSFERENCIA, "MXN"))
    }

    @Test
    fun `parsearMontoACentavos limpia simbolos de moneda comunes`() {
        assertEquals(5_000_000L, parsearMontoACentavos("US$ 50.000"))
        assertEquals(12_050L, parsearMontoACentavos("€ 120,50"))
        assertEquals(1_500_00L, parsearMontoACentavos("S/ 1.500"))
    }
}
