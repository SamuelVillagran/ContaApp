package com.contaapp.feature.voice.data

import com.contaapp.core.data.local.dao.BorradorVozDao
import com.contaapp.core.data.local.mapper.aEntidad
import com.contaapp.core.domain.model.BorradorVoz
import com.contaapp.core.domain.repository.BorradorVozRepository

class BorradorVozRepositoryRoom(
    private val borradorVozDao: BorradorVozDao,
    private val reloj: () -> Long = System::currentTimeMillis,
) : BorradorVozRepository {

    override suspend fun guardar(borrador: BorradorVoz) {
        borradorVozDao.guardar(borrador.aEntidad(creadoEn = reloj()))
    }
}
