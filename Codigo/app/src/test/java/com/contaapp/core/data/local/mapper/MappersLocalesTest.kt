package com.contaapp.core.data.local.mapper

import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.domain.model.Transaccion
import java.time.Instant
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersLocalesTest {

    @Test
    fun `mapea Perfil entre dominio y entidad con metadatos sync por defecto`() {
        val perfil = Perfil(nombre = "Personal", tipo = TipoPerfil.PERSONAL, moneda = "COP")
        val entidad = perfil.aEntidad(actualizadoEn = 100L)

        assertEquals(perfil, entidad.aDominio())
        assertEquals(100L, entidad.actualizadoEn)
        assertNull(entidad.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, entidad.estadoSync)
    }

    @Test
    fun `mapea Categoria entre dominio y entidad con metadatos sync por defecto`() {
        val categoria = Categoria(
            nombre = "Casa",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#38BDF8",
        )
        val entidad = categoria.aEntidad(actualizadoEn = 200L)

        assertEquals(categoria, entidad.aDominio())
        assertEquals(200L, entidad.actualizadoEn)
        assertNull(entidad.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, entidad.estadoSync)
    }

    @Test
    fun `mapea MetodoPago entre dominio y entidad con metadatos sync por defecto`() {
        val metodo = MetodoPago(nombre = "Efectivo")
        val entidad = metodo.aEntidad(actualizadoEn = 300L)

        assertEquals(metodo, entidad.aDominio())
        assertEquals(300L, entidad.actualizadoEn)
        assertNull(entidad.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, entidad.estadoSync)
    }

    @Test
    fun `mapea Transaccion entre dominio y entidad con metadatos sync por defecto`() {
        val transaccion = Transaccion(
            descripcion = "Mercado",
            montoCentavos = 150_000L,
            tipo = TipoMovimiento.EGRESO,
            fecha = Instant.ofEpochMilli(1_766_400_000_000L),
            moneda = "COP",
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
            metodoPagoId = UUID.randomUUID(),
        )
        val entidad = transaccion.aEntidad(actualizadoEn = 400L)

        assertEquals(transaccion, entidad.aDominio())
        assertEquals(400L, entidad.actualizadoEn)
        assertNull(entidad.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, entidad.estadoSync)
    }

    @Test
    fun `mapea Presupuesto entre dominio y entidad con metadatos sync por defecto`() {
        val presupuesto = Presupuesto(
            mes = 12,
            anio = 2026,
            limiteCentavos = 500_000L,
            categoriaId = UUID.randomUUID(),
            perfilId = UUID.randomUUID(),
        )
        val entidad = presupuesto.aEntidad(actualizadoEn = 500L)

        assertEquals(presupuesto, entidad.aDominio())
        assertEquals(500L, entidad.actualizadoEn)
        assertNull(entidad.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, entidad.estadoSync)
    }

    @Test
    fun `mapea BorradorVoz entre dominio y entidad`() {
        val borrador = BorradorVoz(
            transcripcionOriginal = "Pagué veinte mil de café",
            montoSugeridoCentavos = 2_000_000L,
            confianzaIA = 0.85f,
            requiereConfirmacion = true,
            tipoSugerido = TipoMovimiento.EGRESO,
            categoriaSugeridaId = UUID.randomUUID(),
        )
        val entidad = borrador.aEntidad(creadoEn = 600L)

        assertEquals(borrador, entidad.aDominio())
        assertEquals(600L, entidad.creadoEn)
        assertNull(entidad.eliminadoEn)
    }
}
