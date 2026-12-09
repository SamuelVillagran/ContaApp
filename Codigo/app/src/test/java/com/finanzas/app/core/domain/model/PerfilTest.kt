package com.finanzas.app.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PerfilTest {

    @Test
    fun `crea perfil cuando nombre y moneda ISO son validos`() {
        val perfil = Perfil(
            nombre = "Personal",
            tipo = TipoPerfil.PERSONAL,
            moneda = "COP",
        )

        assertEquals("Personal", perfil.nombre)
        assertEquals(TipoPerfil.PERSONAL, perfil.tipo)
        assertEquals("COP", perfil.moneda)
    }

    @Test
    fun `lanza excepcion cuando el nombre esta en blanco`() {
        assertThrows(IllegalArgumentException::class.java) {
            Perfil(
                nombre = "   ",
                tipo = TipoPerfil.PERSONAL,
                moneda = "COP",
            )
        }
    }

    @Test
    fun `lanza excepcion cuando la moneda no es un codigo ISO valido`() {
        listOf("", "pesos", "XYZ", "123").forEach { monedaInvalida ->
            assertThrows(IllegalArgumentException::class.java) {
                Perfil(
                    nombre = "Empresa",
                    tipo = TipoPerfil.EMPRESA,
                    moneda = monedaInvalida,
                )
            }
        }
    }

    @Test
    fun `lanza excepcion cuando la moneda esta en minusculas`() {
        assertThrows(IllegalArgumentException::class.java) {
            Perfil(
                nombre = "Personal",
                tipo = TipoPerfil.PERSONAL,
                moneda = "cop",
            )
        }
    }
}
