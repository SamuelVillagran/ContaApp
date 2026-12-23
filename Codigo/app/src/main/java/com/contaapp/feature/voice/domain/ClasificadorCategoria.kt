package com.contaapp.feature.voice.domain

import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.TipoMovimiento
import java.text.Normalizer
import java.util.UUID

interface ClasificadorCategoria {
    fun clasificar(
        texto: String,
        tipo: TipoMovimiento,
        categorias: List<Categoria>,
    ): Pair<UUID?, Float>
}

class ClasificadorCategoriaLexico : ClasificadorCategoria {

    override fun clasificar(
        texto: String,
        tipo: TipoMovimiento,
        categorias: List<Categoria>,
    ): Pair<UUID?, Float> {
        val candidatas = categorias.filter { it.tipoPermitido == tipo }
        if (candidatas.isEmpty()) return null to 0f

        val normalizado = normalizarTexto(texto)
        val tokens = normalizado.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }.toSet()

        // 1. Coincidencia directa contra nombres de categorías del usuario (incluye personalizadas)
        val coincidenciaDirecta = candidatas
            .sortedByDescending { it.nombre.length }
            .firstOrNull { categoria ->
                val nombreNorm = normalizarTexto(categoria.nombre)
                if (nombreNorm.length < 3) return@firstOrNull false
                val patronNombre = nombreNorm
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                    .joinToString("\\s+") { Regex.escape(it) }
                nombreNorm in tokens || Regex("\\b$patronNombre\\b").containsMatchIn(normalizado)
            }
        if (coincidenciaDirecta != null) {
            return coincidenciaDirecta.id to 0.90f
        }

        // 2. Diccionario semántico financiero en español
        val puntuaciones = mutableMapOf<UUID, Int>()
        candidatas.forEach { categoria ->
            val nombreNorm = normalizarTexto(categoria.nombre)
            val palabrasClave = PALABRAS_CLAVE_POR_CATEGORIA[nombreNorm] ?: return@forEach
            var puntaje = 0
            palabrasClave.forEach { clave ->
                if (clave.contains(' ')) {
                    if (normalizado.contains(clave)) puntaje += 2
                } else if (clave in tokens || (clave.length >= 4 && normalizado.contains(clave))) {
                    puntaje += 1
                }
            }
            if (puntaje > 0) {
                puntuaciones[categoria.id] = puntaje
            }
        }

        val mejor = puntuaciones.maxByOrNull { it.value }
        return if (mejor != null) {
            val confianza = (0.65f + (mejor.value.coerceAtMost(3) * 0.08f)).coerceAtMost(0.89f)
            mejor.key to confianza
        } else {
            null to 0f
        }
    }

    companion object {
        private val PALABRAS_CLAVE_POR_CATEGORIA = mapOf(
            "casa" to listOf(
                "mercado", "supermercado", "tiendas d1", "d1", "ara", "exito", "jumbo",
                "olimpica", "carulla", "arriendo", "alquiler", "renta", "servicios",
                "agua", "luz", "energia", "gas", "internet", "aseo", "hogar", "ferreteria",
                "administracion", "despensa", "verduras", "frutas", "carne", "panaderia",
            ),
            "personal" to listOf(
                "cafe", "almuerzo", "cena", "desayuno", "comida", "restaurante",
                "taxi", "uber", "didi", "indrive", "bus", "metro", "transporte",
                "gasolina", "parqueadero", "peaje", "ropa", "zapatos", "cine", "gimnasio",
                "farmacia", "drogueria", "salud", "medico", "cita", "peluqueria",
                "suscripcion", "netflix", "spotify", "recarga", "domicilio", "rappi",
                "loteria", "chance", "baloto", "juegos", "entretenimiento", "bar",
                "cerveza", "regalo", "regalos", "pelicula",
            ),
            "empresa" to listOf(
                "servidor", "nube", "aws", "cloud", "hosting", "dominio", "oficina",
                "cliente", "proveedor", "software", "licencia", "nomina", "contador",
                "impuesto", "dian", "factura", "materiales", "herramienta", "equipo",
                "publicidad", "marketing", "consultoria", "proyecto", "honorarios",
            ),
            "ahorro" to listOf(
                "ahorro", "ahorre", "cdt", "fondo", "inversion", "reserva", "meta",
                "alcancia", "aportes", "pension",
            ),
            "sueldo" to listOf(
                "sueldo", "salario", "nomina", "quincena", "pago mensual", "desprendible",
                "mensualidad", "pago trabajo",
            ),
            "otros ingresos" to listOf(
                "venta", "vendi", "devolucion", "reembolso", "premio", "regalo",
                "bono", "comision", "propina", "dividendo", "intereses", "abono",
            ),
            "entre cuentas" to listOf(
                "entre cuentas", "otra cuenta", "mi cuenta", "nequi", "bancolombia",
                "daviplata", "banco", "traslado", "cuenta",
            ),
            "a ahorro" to listOf(
                "ahorro", "ahorrar", "bolsillo", "alcancia", "meta", "cdt",
                "fondo", "reserva",
            ),
        )

        internal fun normalizarTexto(texto: String): String {
            val sinAcentos = Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            return sinAcentos.trim()
        }
    }
}
