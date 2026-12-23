package com.contaapp.core.domain.repository

sealed interface ResultadoImportacion {
    data object SinMovimientos : ResultadoImportacion
    data class Importado(
        val cantidadImportados: Int,
        val cantidadOmitidosDuplicados: Int,
        val cantidadFilasInvalidas: Int,
        val perfilesCreados: Int,
        val categoriasCreadas: Int,
        val metodosPagoCreados: Int,
    ) : ResultadoImportacion
}

interface ImportadorExcel {
    suspend fun importar(uriArchivo: String): Result<ResultadoImportacion>
}
