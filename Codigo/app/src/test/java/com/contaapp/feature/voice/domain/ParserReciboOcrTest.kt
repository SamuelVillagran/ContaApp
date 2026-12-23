package com.contaapp.feature.voice.domain

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.TipoMovimiento
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParserReciboOcrTest {

    private val parser = ParserReciboOcr()
    private val categorias = DatosInicialesDb.categorias

    @Test
    fun `extrae total, comercio, fecha y categoria desde recibo de supermercado`() {
        val recibo = """
            TIENDAS D1
            NIT 900276962
            FECHA: 18/12/2026
            SUBTOTAL 42.000
            IVA 8.000
            TOTAL A PAGAR $ 50.000
            GRACIAS POR SU COMPRA
        """.trimIndent()

        val resultado = parser.analizar(recibo, categorias)!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(5_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Tiendas D1", resultado.descripcionSugerida)
        assertEquals(LocalDate.of(2026, 12, 18), resultado.fechaSugerida)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `extrae total cuando el valor esta en la linea siguiente`() {
        val recibo = """
            Café Central
            Factura 00123456
            TOTAL
            35.500
        """.trimIndent()

        val resultado = parser.analizar(recibo, categorias)!!

        assertEquals(3_550_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Café Central", resultado.descripcionSugerida)
    }

    @Test
    fun `devuelve null cuando el texto OCR esta vacio`() {
        assertNull(parser.analizar("   \n  ", categorias))
    }
}
