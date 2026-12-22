package com.contaapp.core.domain.repository

import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import java.util.UUID
import kotlinx.coroutines.flow.Flow

interface CatalogoRepository {
    fun observarPerfiles(): Flow<List<Perfil>>
    fun observarTodosPerfiles(): Flow<List<Perfil>>
    fun observarCategorias(): Flow<List<Categoria>>
    fun observarTodasCategorias(): Flow<List<Categoria>>
    fun observarMetodosPago(): Flow<List<MetodoPago>>
    fun observarTodosMetodosPago(): Flow<List<MetodoPago>>
    suspend fun asegurarDatosIniciales()
    suspend fun guardarPerfil(perfil: Perfil)
    suspend fun eliminarPerfil(id: UUID)
    suspend fun guardarCategoria(categoria: Categoria)
    suspend fun eliminarCategoria(id: UUID)
    suspend fun guardarMetodoPago(metodoPago: MetodoPago)
    suspend fun eliminarMetodoPago(id: UUID)
}
