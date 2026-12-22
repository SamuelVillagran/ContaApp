package com.contaapp.feature.transactions.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoFechaTest {

    @Test
    fun `formatearFechaHoraDetalle formatea dia, mes abreviado, anio y hora 24h`() {
        val fechaDic = Instant.parse("2026-12-02T14:30:00Z")
        val fechaEne = Instant.parse("2026-01-05T07:09:00Z")

        assertEquals("2 Dic 2026 · 14:30", formatearFechaHoraDetalle(fechaDic, ZoneOffset.UTC))
        assertEquals("5 Ene 2026 · 07:09", formatearFechaHoraDetalle(fechaEne, ZoneOffset.UTC))
    }

    @Test
    fun `formatearFechaCorta devuelve Hoy, Ayer o fecha abreviada`() {
        val hoy = LocalDate.of(2026, 12, 22)

        assertEquals("Hoy", formatearFechaCorta(hoy, hoy))
        assertEquals("Ayer", formatearFechaCorta(hoy.minusDays(1), hoy))
        assertEquals("15 Nov 2026", formatearFechaCorta(LocalDate.of(2026, 11, 15), hoy))
    }
}
