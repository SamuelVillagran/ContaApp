package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import kotlinx.coroutines.flow.Flow

interface CatalogoRepository {
    fun observarPerfiles(): Flow<List<Perfil>>
    fun observarCategorias(): Flow<List<Categoria>>
    fun observarMetodosPago(): Flow<List<MetodoPago>>
    suspend fun asegurarDatosIniciales()
    suspend fun guardarCategoria(categoria: Categoria)
}
