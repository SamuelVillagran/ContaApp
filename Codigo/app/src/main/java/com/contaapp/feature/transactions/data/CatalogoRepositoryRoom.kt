package com.contaapp.feature.transactions.data

import com.contaapp.core.data.local.DatosInicialesDb
import com.contaapp.core.data.local.dao.CategoriaDao
import com.contaapp.core.data.local.dao.MetodoPagoDao
import com.contaapp.core.data.local.dao.PerfilDao
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.mapper.aDominio
import com.contaapp.core.data.local.mapper.aEntidad
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.repository.CatalogoRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CatalogoRepositoryRoom(
    private val perfilDao: PerfilDao,
    private val categoriaDao: CategoriaDao,
    private val metodoPagoDao: MetodoPagoDao,
    private val reloj: () -> Long = System::currentTimeMillis,
) : CatalogoRepository {

    override fun observarPerfiles(): Flow<List<Perfil>> =
        perfilDao.observarActivos().map { lista -> lista.map { it.aDominio() } }

    override fun observarTodosPerfiles(): Flow<List<Perfil>> =
        perfilDao.observarTodos().map { lista -> lista.map { it.aDominio() } }

    override fun observarCategorias(): Flow<List<Categoria>> =
        categoriaDao.observarActivas().map { lista -> lista.map { it.aDominio() } }

    override fun observarTodasCategorias(): Flow<List<Categoria>> =
        categoriaDao.observarTodas().map { lista -> lista.map { it.aDominio() } }

    override fun observarMetodosPago(): Flow<List<MetodoPago>> =
        metodoPagoDao.observarActivos().map { lista -> lista.map { it.aDominio() } }

    override fun observarTodosMetodosPago(): Flow<List<MetodoPago>> =
        metodoPagoDao.observarTodos().map { lista -> lista.map { it.aDominio() } }

    override suspend fun asegurarDatosIniciales() {
        // Las semillas iniciales usan timestamp 0L y estado SINCRONIZADO para que
        // nunca ganen sobre ediciones o eliminaciones reales sincronizadas desde otro dispositivo.
        if (perfilDao.contarActivos() == 0) {
            perfilDao.insertarTodos(
                DatosInicialesDb.perfiles.map {
                    it.aEntidad(
                        actualizadoEn = 0L,
                        estadoSync = EstadoSincronizacion.SINCRONIZADO,
                    )
                },
            )
        }
        if (metodoPagoDao.contarActivos() == 0) {
            metodoPagoDao.insertarTodos(
                DatosInicialesDb.metodosPago.map {
                    it.aEntidad(
                        actualizadoEn = 0L,
                        estadoSync = EstadoSincronizacion.SINCRONIZADO,
                    )
                },
            )
        }
        if (categoriaDao.contarActivas() == 0) {
            categoriaDao.insertarTodas(
                DatosInicialesDb.categorias.map {
                    it.aEntidad(
                        actualizadoEn = 0L,
                        estadoSync = EstadoSincronizacion.SINCRONIZADO,
                    )
                },
            )
        } else {
            // Asegurar categorías de transferencia en bases existentes sin resucitar borrados del usuario.
            val tieneCategoriasTransferencia = categoriaDao.observarTodas().first()
                .any { it.tipoPermitido == TipoMovimiento.TRANSFERENCIA }
            if (!tieneCategoriasTransferencia) {
                categoriaDao.insertarTodas(
                    DatosInicialesDb.categorias
                        .filter { it.tipoPermitido == TipoMovimiento.TRANSFERENCIA }
                        .map {
                            it.aEntidad(
                                actualizadoEn = 0L,
                                estadoSync = EstadoSincronizacion.SINCRONIZADO,
                            )
                        },
                )
            }
        }
    }

    override suspend fun guardarPerfil(perfil: Perfil) {
        perfilDao.guardar(
            perfil.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminarPerfil(id: UUID) {
        val ahora = reloj()
        perfilDao.marcarEliminado(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }

    override suspend fun guardarCategoria(categoria: Categoria) {
        categoriaDao.guardar(
            categoria.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminarCategoria(id: UUID) {
        val ahora = reloj()
        categoriaDao.marcarEliminada(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }

    override suspend fun guardarMetodoPago(metodoPago: MetodoPago) {
        metodoPagoDao.guardar(
            metodoPago.aEntidad(
                actualizadoEn = reloj(),
                eliminadoEn = null,
                estadoSync = EstadoSincronizacion.PENDIENTE_SUBIDA,
            ),
        )
    }

    override suspend fun eliminarMetodoPago(id: UUID) {
        val ahora = reloj()
        metodoPagoDao.marcarEliminado(
            id = id,
            eliminadoEn = ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSincronizacion.PENDIENTE_ELIMINACION,
        )
    }
}
