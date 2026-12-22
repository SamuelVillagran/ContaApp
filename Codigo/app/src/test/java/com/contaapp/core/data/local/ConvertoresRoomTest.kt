package com.contaapp.core.data.local

import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import java.time.Instant
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConvertoresRoomTest {

    private val convertores = ConvertoresRoom()

    @Test
    fun `convierte UUID a String y viceversa`() {
        val id = UUID.randomUUID()
        val texto = convertores.desdeUuid(id)

        assertEquals(id.toString(), texto)
        assertEquals(id, convertores.aUuid(texto))
        assertNull(convertores.desdeUuid(null))
        assertNull(convertores.aUuid(null))
    }

    @Test
    fun `convierte Instant a Long y viceversa`() {
        val instante = Instant.ofEpochMilli(1_766_400_000_000L)
        val milis = convertores.desdeInstant(instante)

        assertEquals(1_766_400_000_000L, milis)
        assertEquals(instante, convertores.aInstant(milis))
        assertNull(convertores.desdeInstant(null))
        assertNull(convertores.aInstant(null))
    }

    @Test
    fun `convierte TipoMovimiento a String y viceversa`() {
        TipoMovimiento.entries.forEach { tipo ->
            val texto = convertores.desdeTipoMovimiento(tipo)
            assertEquals(tipo.name, texto)
            assertEquals(tipo, convertores.aTipoMovimiento(texto))
        }
        assertNull(convertores.desdeTipoMovimiento(null))
        assertNull(convertores.aTipoMovimiento(null))
    }

    @Test
    fun `convierte TipoPerfil a String y viceversa`() {
        TipoPerfil.entries.forEach { tipo ->
            val texto = convertores.desdeTipoPerfil(tipo)
            assertEquals(tipo.name, texto)
            assertEquals(tipo, convertores.aTipoPerfil(texto))
        }
        assertNull(convertores.desdeTipoPerfil(null))
        assertNull(convertores.aTipoPerfil(null))
    }

    @Test
    fun `convierte EstadoSincronizacion a String y viceversa`() {
        EstadoSincronizacion.entries.forEach { estado ->
            val texto = convertores.desdeEstadoSincronizacion(estado)
            assertEquals(estado.name, texto)
            assertEquals(estado, convertores.aEstadoSincronizacion(texto))
        }
        assertNull(convertores.desdeEstadoSincronizacion(null))
        assertNull(convertores.aEstadoSincronizacion(null))
    }
}
