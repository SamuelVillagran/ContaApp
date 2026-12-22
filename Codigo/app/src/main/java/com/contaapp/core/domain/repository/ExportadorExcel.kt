package com.contaapp.core.domain.repository

sealed interface ResultadoExportacion {
    data object SinMovimientos : ResultadoExportacion
    data class Exportado(
        val nombreArchivo: String,
        val rutaVisible: String,
        val uri: String,
        val cantidadAnios: Int,
        val cantidadMovimientos: Int,
    ) : ResultadoExportacion
}

interface ExportadorExcel {
    suspend fun exportar(): Result<ResultadoExportacion>
}
