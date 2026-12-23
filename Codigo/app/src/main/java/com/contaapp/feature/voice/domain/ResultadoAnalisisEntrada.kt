package com.contaapp.feature.voice.domain

import com.contaapp.core.domain.model.BorradorVoz
import java.time.LocalDate

data class ResultadoAnalisisEntrada(
    val borrador: BorradorVoz,
    val descripcionSugerida: String,
    val fechaSugerida: LocalDate? = null,
)
