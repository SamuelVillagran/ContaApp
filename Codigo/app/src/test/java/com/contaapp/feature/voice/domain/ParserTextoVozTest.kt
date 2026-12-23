package com.contaapp.feature.voice.domain

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.TipoMovimiento
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserTextoVozTest {

    private val parser = ParserTextoVoz()
    private val hoy = LocalDate.of(2026, 12, 22)
    private val categorias = DatosInicialesDb.categorias

    @Test
    fun `analiza gasto con monto con punto de miles y clasifica en Casa`() {
        val resultado = parser.analizar("gasté 50.000 en mercado", categorias, hoy)!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(5_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Mercado", resultado.descripcionSugerida)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, resultado.borrador.categoriaSugeridaId)
        assertTrue(resultado.borrador.requiereConfirmacion)
        assertTrue(resultado.borrador.confianzaIA > 0.7f)
    }

    @Test
    fun `analiza multiplicador mil y fecha relativa ayer`() {
        val resultado = parser.analizar("pagué 25 mil en taxi ayer", categorias, hoy)!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(2_500_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Taxi", resultado.descripcionSugerida)
        assertEquals(hoy.minusDays(1), resultado.fechaSugerida)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `analiza monto hablado en espanol quince mil pesos`() {
        val resultado = parser.analizar("compré café por quince mil pesos", categorias, hoy)!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(1_500_000L, resultado.borrador.montoSugeridoCentavos)
        assertTrue(resultado.descripcionSugerida.contains("café", ignoreCase = true))
    }

    @Test
    fun `analiza ingreso con millones y clasifica en Sueldo`() {
        val resultado = parser.analizar("me pagaron 2 millones de sueldo", categorias, hoy)!!

        assertEquals(TipoMovimiento.INGRESO, resultado.borrador.tipoSugerido)
        assertEquals(200_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Sueldo", resultado.descripcionSugerida)
        assertEquals(DatosInicialesDb.CATEGORIA_INGRESO_SUELDO_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `clasifica en categoria personalizada del usuario`() {
        val mascotas = Categoria(
            nombre = "Mascotas",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#A78BFA",
        )
        val resultado = parser.analizar(
            transcripcion = "gasté 80 lucas en veterinaria mascotas",
            categorias = categorias + mascotas,
            hoy = hoy,
        )!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(8_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals(mascotas.id, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `devuelve null para transcripcion en blanco`() {
        assertNull(parser.analizar("   ", categorias, hoy))
    }
}
