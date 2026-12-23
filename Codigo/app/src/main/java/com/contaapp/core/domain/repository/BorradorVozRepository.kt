package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.BorradorVoz

interface BorradorVozRepository {
    suspend fun guardar(borrador: BorradorVoz)
}
