package com.contaapp.core.data.export

import com.contaapp.core.data.storage.AlmacenamientoExportacion
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ExportadorExcel
import com.contaapp.core.domain.repository.ResultadoExportacion
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

class ExportadorFinanzasExcel(
    private val transaccionRepository: TransaccionRepository,
    private val catalogoRepository: CatalogoRepository,
    private val almacenamientoExportacion: AlmacenamientoExportacion,
    private val generadorExcel: GeneradorExcelXlsx = GeneradorExcelXlsx(),
    private val zonaHoraria: ZoneId = ZoneId.systemDefault(),
    private val relojInstante: () -> Instant = Instant::now,
) : ExportadorExcel {

    override suspend fun exportar(): Result<ResultadoExportacion> {
        return runCatching {
            val transacciones = transaccionRepository.observarTodas().first()
            if (transacciones.isEmpty()) {
                return@runCatching ResultadoExportacion.SinMovimientos
            }

            val categoriasPorId = catalogoRepository.observarTodasCategorias().first().associateBy { it.id }
            val perfilesActivos = catalogoRepository.observarPerfiles().first().map { it.nombre }
            val perfilesPorId = catalogoRepository.observarTodosPerfiles().first().associateBy { it.id }
            val metodosPorId = catalogoRepository.observarTodosMetodosPago().first().associateBy { it.id }

            val registros = transacciones.map { tx ->
                RegistroExportacion(
                    fecha = tx.fecha,
                    tipo = tx.tipo,
                    categoriaNombre = categoriasPorId[tx.categoriaId]?.nombre ?: "Sin categoría",
                    descripcion = tx.descripcion,
                    perfilNombre = perfilesPorId[tx.perfilId]?.nombre ?: "Personal",
                    metodoPagoNombre = metodosPorId[tx.metodoPagoId]?.nombre ?: "Efectivo",
                    montoCentavos = tx.montoCentavos,
                    moneda = tx.moneda,
                )
            }

            val cantidadAnios = registros
                .map { it.fecha.atZone(zonaHoraria).year }
                .distinct()
                .size

            val ahoraLocal = relojInstante().atZone(zonaHoraria)
            val bytes = generadorExcel.generarWorkbookBytes(
                registros = registros,
                anioPorDefecto = ahoraLocal.year,
                zonaHoraria = zonaHoraria,
                perfiles = perfilesActivos,
            )
            val nombreArchivo = "ContaApp_Finanzas_${FORMATO_ARCHIVO.format(ahoraLocal)}.xlsx"

            val archivo = almacenamientoExportacion.guardarArchivoExportado(
                nombreArchivo = nombreArchivo,
                mimeType = GeneradorExcelXlsx.MIME_TYPE_XLSX,
                contenido = bytes,
            ).getOrThrow()

            ResultadoExportacion.Exportado(
                nombreArchivo = archivo.nombreArchivo,
                rutaVisible = archivo.rutaVisible,
                uri = archivo.uri,
                cantidadAnios = cantidadAnios,
                cantidadMovimientos = registros.size,
            )
        }
    }

    companion object {
        private val FORMATO_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")
    }
}
