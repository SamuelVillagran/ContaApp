package com.contaapp.feature.voice.domain

interface ReconocedorOcr {
    suspend fun extraerTexto(rutaArchivo: String): Result<String>
}
