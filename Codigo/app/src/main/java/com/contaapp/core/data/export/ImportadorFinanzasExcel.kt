package com.contaapp.core.data.export

import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ImportadorExcel
import com.contaapp.core.domain.repository.ResultadoImportacion
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.first

class ImportadorFinanzasExcel(
    private val transaccionRepository: TransaccionRepository,
    private val catalogoRepository: CatalogoRepository,
    private val almacenamientoExportacion: AlmacenamientoExportacion,
    private val lectorExcel: LectorExcelXlsx = LectorExcelXlsx(),
    private val zonaHoraria: ZoneId = ZoneId.systemDefault(),
) : ImportadorExcel {

    override suspend fun importar(uriArchivo: String): Result<ResultadoImportacion> = runCatching {
        val bytes = almacenamientoExportacion.leerArchivoImportado(uriArchivo).getOrThrow()
        val lectura = lectorExcel.leerWorkbookBytes(
            bytes = bytes,
            zonaHoraria = zonaHoraria,
        ).getOrThrow()

        if (lectura.registros.isEmpty()) {
            return@runCatching ResultadoImportacion.SinMovimientos
        }

        catalogoRepository.asegurarDatosIniciales()

        val perfilesActivosPorNombre = catalogoRepository.observarPerfiles().first()
            .associateBy { claveNombre(it.nombre) }
            .toMutableMap()
        val todosPerfilesPorId = catalogoRepository.observarTodosPerfiles().first()
            .associateBy { it.id }
            .toMutableMap()
        val todosPerfilesPorNombre = todosPerfilesPorId.values
            .associateBy { claveNombre(it.nombre) }
            .toMutableMap()

        val categoriasActivasPorClave = catalogoRepository.observarCategorias().first()
            .associateBy { claveCategoria(it.tipoPermitido, it.nombre) }
            .toMutableMap()
        val todasCategoriasPorId = catalogoRepository.observarTodasCategorias().first()
            .associateBy { it.id }
            .toMutableMap()
        val todasCategoriasPorClave = todasCategoriasPorId.values
            .associateBy { claveCategoria(it.tipoPermitido, it.nombre) }
            .toMutableMap()

        val metodosActivosPorNombre = catalogoRepository.observarMetodosPago().first()
            .associateBy { claveNombre(it.nombre) }
            .toMutableMap()
        val todosMetodosPorId = catalogoRepository.observarTodosMetodosPago().first()
            .associateBy { it.id }
            .toMutableMap()
        val todosMetodosPorNombre = todosMetodosPorId.values
            .associateBy { claveNombre(it.nombre) }
            .toMutableMap()

        val transaccionesExistentes = transaccionRepository.observarTodas().first()
        val conteoExistentes = mutableMapOf<ClaveDeduplicacion, Int>()
        for (tx in transaccionesExistentes) {
            val clave = ClaveDeduplicacion(
                fechaMinuto = truncarAMinuto(tx.fecha),
                tipo = tx.tipo,
                categoriaNombreNorm = claveNombre(todasCategoriasPorId[tx.categoriaId]?.nombre ?: "Sin categoría"),
                descripcionNorm = claveNombre(tx.descripcion),
                perfilNombreNorm = claveNombre(todosPerfilesPorId[tx.perfilId]?.nombre ?: "Personal"),
                metodoPagoNombreNorm = claveNombre(todosMetodosPorId[tx.metodoPagoId]?.nombre ?: "Efectivo"),
                montoCentavos = tx.montoCentavos,
                moneda = tx.moneda.uppercase(Locale.ROOT),
            )
            conteoExistentes[clave] = (conteoExistentes[clave] ?: 0) + 1
        }

        var importados = 0
        var omitidosDuplicados = 0
        var perfilesCreados = 0
        var categoriasCreadas = 0
        var metodosPagoCreados = 0
        var indiceColor = 0

        for (registro in lectura.registros) {
            val clave = ClaveDeduplicacion(
                fechaMinuto = truncarAMinuto(registro.fecha),
                tipo = registro.tipo,
                categoriaNombreNorm = claveNombre(registro.categoriaNombre),
                descripcionNorm = claveNombre(registro.descripcion),
                perfilNombreNorm = claveNombre(registro.perfilNombre),
                metodoPagoNombreNorm = claveNombre(registro.metodoPagoNombre),
                montoCentavos = registro.montoCentavos,
                moneda = registro.moneda.uppercase(Locale.ROOT),
            )

            val disponibles = conteoExistentes[clave] ?: 0
            if (disponibles > 0) {
                conteoExistentes[clave] = disponibles - 1
                omitidosDuplicados++
                continue
            }

            // Resolver o crear/reactivar Perfil
            val clavePerfil = claveNombre(registro.perfilNombre)
            val perfil = perfilesActivosPorNombre[clavePerfil] ?: run {
                val existenteInactivo = todosPerfilesPorNombre[clavePerfil]
                if (existenteInactivo != null) {
                    catalogoRepository.guardarPerfil(existenteInactivo)
                    perfilesActivosPorNombre[clavePerfil] = existenteInactivo
                    existenteInactivo
                } else {
                    val tipoInferido = inferirTipoPerfil(registro.perfilNombre)
                    val nuevo = Perfil(
                        nombre = registro.perfilNombre.trim(),
                        tipo = tipoInferido,
                        moneda = registro.moneda.uppercase(Locale.ROOT),
                    )
                    catalogoRepository.guardarPerfil(nuevo)
                    perfilesActivosPorNombre[clavePerfil] = nuevo
                    todosPerfilesPorNombre[clavePerfil] = nuevo
                    todosPerfilesPorId[nuevo.id] = nuevo
                    perfilesCreados++
                    nuevo
                }
            }

            // Resolver o crear/reactivar Categoría
            val claveCat = claveCategoria(registro.tipo, registro.categoriaNombre)
            val categoria = categoriasActivasPorClave[claveCat] ?: run {
                val existenteInactiva = todasCategoriasPorClave[claveCat]
                if (existenteInactiva != null) {
                    catalogoRepository.guardarCategoria(existenteInactiva)
                    categoriasActivasPorClave[claveCat] = existenteInactiva
                    existenteInactiva
                } else {
                    val colorHex = PALETA_COLORES_CATEGORIA[indiceColor % PALETA_COLORES_CATEGORIA.size]
                    indiceColor++
                    val nueva = Categoria(
                        nombre = registro.categoriaNombre.trim(),
                        tipoPermitido = registro.tipo,
                        colorHex = colorHex,
                    )
                    catalogoRepository.guardarCategoria(nueva)
                    categoriasActivasPorClave[claveCat] = nueva
                    todasCategoriasPorClave[claveCat] = nueva
                    todasCategoriasPorId[nueva.id] = nueva
                    categoriasCreadas++
                    nueva
                }
            }

            // Resolver o crear/reactivar Método de pago
            val claveMetodo = claveNombre(registro.metodoPagoNombre)
            val metodoPago = metodosActivosPorNombre[claveMetodo] ?: run {
                val existenteInactivo = todosMetodosPorNombre[claveMetodo]
                if (existenteInactivo != null) {
                    catalogoRepository.guardarMetodoPago(existenteInactivo)
                    metodosActivosPorNombre[claveMetodo] = existenteInactivo
                    existenteInactivo
                } else {
                    val nuevo = MetodoPago(nombre = registro.metodoPagoNombre.trim())
                    catalogoRepository.guardarMetodoPago(nuevo)
                    metodosActivosPorNombre[claveMetodo] = nuevo
                    todosMetodosPorNombre[claveMetodo] = nuevo
                    todosMetodosPorId[nuevo.id] = nuevo
                    metodosPagoCreados++
                    nuevo
                }
            }

            val transaccion = Transaccion(
                descripcion = registro.descripcion.trim(),
                montoCentavos = registro.montoCentavos,
                tipo = registro.tipo,
                fecha = registro.fecha,
                moneda = registro.moneda.uppercase(Locale.ROOT),
                categoriaId = categoria.id,
                perfilId = perfil.id,
                metodoPagoId = metodoPago.id,
            )
            transaccionRepository.guardar(transaccion)
            importados++
        }

        ResultadoImportacion.Importado(
            cantidadImportados = importados,
            cantidadOmitidosDuplicados = omitidosDuplicados,
            cantidadFilasInvalidas = lectura.cantidadFilasInvalidas,
            perfilesCreados = perfilesCreados,
            categoriasCreadas = categoriasCreadas,
            metodosPagoCreados = metodosPagoCreados,
        )
    }

    private fun truncarAMinuto(instante: Instant): Instant =
        instante.atZone(zonaHoraria).truncatedTo(ChronoUnit.MINUTES).toInstant()

    private fun claveNombre(texto: String): String =
        texto.trim().lowercase(Locale.ROOT)

    private fun claveCategoria(tipo: TipoMovimiento, nombre: String): Pair<TipoMovimiento, String> =
        tipo to claveNombre(nombre)

    private fun inferirTipoPerfil(nombre: String): TipoPerfil {
        val norm = claveNombre(nombre)
        return if (norm.contains("empresa") || norm.contains("negocio")) {
            TipoPerfil.EMPRESA
        } else {
            TipoPerfil.PERSONAL
        }
    }

    private data class ClaveDeduplicacion(
        val fechaMinuto: Instant,
        val tipo: TipoMovimiento,
        val categoriaNombreNorm: String,
        val descripcionNorm: String,
        val perfilNombreNorm: String,
        val metodoPagoNombreNorm: String,
        val montoCentavos: Long,
        val moneda: String,
    )

    companion object {
        private val PALETA_COLORES_CATEGORIA = listOf(
            "#38BDF8",
            "#E87A5D",
            "#F2B84B",
            "#34D399",
            "#A78BFA",
            "#F472B6",
            "#FB923C",
            "#4FB3BF",
        )
    }
}
