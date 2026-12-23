package com.contaapp.feature.voice.domain

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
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

    @Test
    fun `parsea correctamente separador de miles con coma punto y espacio`() {
        listOf(
            "gasté 30,000 pesos en una lotería",
            "gasté 30.000 pesos en una lotería",
            "gasté 30 000 pesos en una lotería",
        ).forEach { frase ->
            val resultado = parser.analizar(frase, categorias, hoy)!!
            assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
            assertEquals(3_000_000L, resultado.borrador.montoSugeridoCentavos)
            assertEquals("Lotería", resultado.descripcionSugerida)
            assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, resultado.borrador.categoriaSugeridaId)
        }
    }

    @Test
    fun `parsea miles con coma y centavos decimales con punto`() {
        val resultado = parser.analizar("gasté \$30,000.50 en farmacia", categorias, hoy)!!

        assertEquals(3_000_050L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Farmacia", resultado.descripcionSugerida)
    }

    @Test
    fun `detecta perfil y metodo de pago en frase completa`() {
        val resultado = parser.analizar(
            transcripcion = "anota un gasto de 45,500 pesos en almuerzo con tarjeta en empresa",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
            metodosPago = DatosInicialesDb.metodosPago,
        )!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(4_550_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals("Almuerzo", resultado.descripcionSugerida)
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, resultado.perfilSugeridoId)
        assertEquals(DatosInicialesDb.METODO_TARJETA_ID, resultado.metodoPagoSugeridoId)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `pagar por transferencia es egreso con metodo transferencia y no tipo transferencia`() {
        val resultado = parser.analizar(
            transcripcion = "pagué 80,000 en mercado por transferencia",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
            metodosPago = DatosInicialesDb.metodosPago,
        )!!

        assertEquals(TipoMovimiento.EGRESO, resultado.borrador.tipoSugerido)
        assertEquals(8_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals(DatosInicialesDb.METODO_TRANSFERENCIA_ID, resultado.metodoPagoSugeridoId)
        assertEquals("Mercado", resultado.descripcionSugerida)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `detecta transferencia explicita a ahorro`() {
        val resultado = parser.analizar(
            transcripcion = "transferí 200,000 a ahorro",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
            metodosPago = DatosInicialesDb.metodosPago,
        )!!

        assertEquals(TipoMovimiento.TRANSFERENCIA, resultado.borrador.tipoSugerido)
        assertEquals(20_000_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals(DatosInicialesDb.CATEGORIA_TRANSFERENCIA_AHORRO_ID, resultado.borrador.categoriaSugeridaId)
    }

    @Test
    fun `prefiere el monto monetario sobre cantidades pequenas en la descripcion`() {
        val resultado = parser.analizar(
            transcripcion = "compré 3 cafés por 18,000 en efectivo",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
            metodosPago = DatosInicialesDb.metodosPago,
        )!!

        assertEquals(1_800_000L, resultado.borrador.montoSugeridoCentavos)
        assertEquals(DatosInicialesDb.METODO_EFECTIVO_ID, resultado.metodoPagoSugeridoId)
        assertEquals("3 cafés", resultado.descripcionSugerida)
    }

    @Test
    fun `soporta fecha relativa hace N dias y monto compuesto millon y mil`() {
        val conDias = parser.analizar("gasté 1,500,000 en arriendo hace 2 días", categorias, hoy)!!
        assertEquals(150_000_000L, conDias.borrador.montoSugeridoCentavos)
        assertEquals(hoy.minusDays(2), conDias.fechaSugerida)
        assertEquals("Arriendo", conDias.descripcionSugerida)

        val compuesto = parser.analizar("me pagaron 1 millón 500 mil de sueldo", categorias, hoy)!!
        assertEquals(TipoMovimiento.INGRESO, compuesto.borrador.tipoSugerido)
        assertEquals(150_000_000L, compuesto.borrador.montoSugeridoCentavos)
        assertEquals("Sueldo", compuesto.descripcionSugerida)
    }

    @Test
    fun `detecta perfil explicito con distintas frases incluyendo perfil personalizado multi palabra`() {
        val miNegocio = Perfil(
            nombre = "Mi Negocio",
            tipo = TipoPerfil.EMPRESA,
            moneda = "COP",
        )
        val perfiles = DatosInicialesDb.perfiles + miNegocio

        listOf(
            "gasté 50 mil en almuerzo en el perfil de empresa" to DatosInicialesDb.PERFIL_EMPRESA_ID,
            "gasté 50 mil en almuerzo perfil empresa" to DatosInicialesDb.PERFIL_EMPRESA_ID,
            "gasté 50 mil en almuerzo tipo empresa" to DatosInicialesDb.PERFIL_EMPRESA_ID,
            "gasté 50 mil en almuerzo para el perfil mi negocio" to miNegocio.id,
        ).forEach { (frase, perfilEsperadoId) ->
            val resultado = parser.analizar(
                transcripcion = frase,
                categorias = categorias,
                hoy = hoy,
                perfiles = perfiles,
                metodosPago = DatosInicialesDb.metodosPago,
            )!!

            assertEquals("Falló perfil para: $frase", perfilEsperadoId, resultado.perfilSugeridoId)
            assertEquals("Falló descripción para: $frase", "Almuerzo", resultado.descripcionSugerida)
            assertEquals(5_000_000L, resultado.borrador.montoSugeridoCentavos)
        }
    }

    @Test
    fun `ignora perfil inexistente y conserva monto y categoria`() {
        listOf(
            "gasté 50 mil en almuerzo en el perfil viajes",
            "gasté 50 mil en almuerzo perfil inexistente",
        ).forEach { frase ->
            val resultado = parser.analizar(
                transcripcion = frase,
                categorias = categorias,
                hoy = hoy,
                perfiles = DatosInicialesDb.perfiles,
                metodosPago = DatosInicialesDb.metodosPago,
            )!!

            assertNull("No debería sugerir perfil para: $frase", resultado.perfilSugeridoId)
            assertEquals(5_000_000L, resultado.borrador.montoSugeridoCentavos)
            assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, resultado.borrador.categoriaSugeridaId)
        }
    }

    @Test
    fun `detecta categoria explicita anulando inferencia lexica y limpiando descripcion`() {
        val salud = Categoria(
            nombre = "Salud",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#A78BFA",
        )
        val categoriasConSalud = categorias + salud

        val enCasa = parser.analizar(
            transcripcion = "gasté 50 mil en almuerzo que va en la categoría casa",
            categorias = categoriasConSalud,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, enCasa.borrador.categoriaSugeridaId)
        assertEquals("Almuerzo", enCasa.descripcionSugerida)

        val enEmpresa = parser.analizar(
            transcripcion = "gasté 50 mil en almuerzo va en la categoría de empresa",
            categorias = categoriasConSalud,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID, enEmpresa.borrador.categoriaSugeridaId)
        assertEquals("Almuerzo", enEmpresa.descripcionSugerida)

        val enSalud = parser.analizar(
            transcripcion = "gasté 80 mil en consulta en la categoría salud",
            categorias = categoriasConSalud,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(salud.id, enSalud.borrador.categoriaSugeridaId)
        assertEquals("Consulta", enSalud.descripcionSugerida)
        assertEquals(8_000_000L, enSalud.borrador.montoSugeridoCentavos)
    }

    @Test
    fun `evita colisiones entre perfiles y categorias con el mismo nombre`() {
        val soloCategoriaEmpresa = parser.analizar(
            transcripcion = "gasté 50 mil en almuerzo que va en la categoría de empresa",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_EMPRESA_ID, soloCategoriaEmpresa.borrador.categoriaSugeridaId)
        assertNull(soloCategoriaEmpresa.perfilSugeridoId)
        assertEquals("Almuerzo", soloCategoriaEmpresa.descripcionSugerida)

        val soloPerfilEmpresa = parser.analizar(
            transcripcion = "gasté 50 mil en escritorio en el perfil empresa",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, soloPerfilEmpresa.perfilSugeridoId)
        assertNull(soloPerfilEmpresa.borrador.categoriaSugeridaId)
        assertEquals("Escritorio", soloPerfilEmpresa.descripcionSugerida)

        val ambos = parser.analizar(
            transcripcion = "gasté 50 mil en almuerzo en el perfil empresa y va en la categoría casa",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertEquals(DatosInicialesDb.PERFIL_EMPRESA_ID, ambos.perfilSugeridoId)
        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_CASA_ID, ambos.borrador.categoriaSugeridaId)
        assertEquals("Almuerzo", ambos.descripcionSugerida)
    }

    @Test
    fun `ignora categoria inexistente o de otro tipo de movimiento`() {
        val perfilViajes = Perfil(
            nombre = "Viajes",
            tipo = TipoPerfil.PERSONAL,
            moneda = "COP",
        )
        val categoriaInexistente = parser.analizar(
            transcripcion = "gasté 50 mil en escritorio que va en la categoría viajes",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles + perfilViajes,
        )!!
        assertNull(categoriaInexistente.borrador.categoriaSugeridaId)
        assertNull(categoriaInexistente.perfilSugeridoId)

        val categoriaInexistenteConDe = parser.analizar(
            transcripcion = "gasté 50 mil en escritorio que va en la categoría de viajes",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles + perfilViajes,
        )!!
        assertNull(categoriaInexistenteConDe.borrador.categoriaSugeridaId)
        assertNull(categoriaInexistenteConDe.perfilSugeridoId)

        val categoriaOtroTipo = parser.analizar(
            transcripcion = "gasté 50 mil en escritorio que va en la categoría sueldo",
            categorias = categorias,
            hoy = hoy,
            perfiles = DatosInicialesDb.perfiles,
        )!!
        assertNull(categoriaOtroTipo.borrador.categoriaSugeridaId)
    }

    @Test
    fun `categoria corta Gas no coincide falsamente dentro de gaste`() {
        val gas = Categoria(
            nombre = "Gas",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#F59E0B",
        )
        val resultado = parser.analizar(
            transcripcion = "gasté 50 mil en uber",
            categorias = categorias + gas,
            hoy = hoy,
        )!!

        assertEquals(DatosInicialesDb.CATEGORIA_EGRESO_PERSONAL_ID, resultado.borrador.categoriaSugeridaId)
    }
}
