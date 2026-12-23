package com.contaapp.feature.transactions.data

import com.contaapp.core.data.local.dao.CategoriaDao
import com.contaapp.core.data.local.dao.MetodoPagoDao
import com.contaapp.core.data.local.dao.PerfilDao
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import com.contaapp.core.data.local.entity.PerfilEntity
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoRepositoryRoomTest {

    private class FakePerfilDao : PerfilDao {
        val datos = MutableStateFlow<List<PerfilEntity>>(emptyList())
        override fun observarActivos(): Flow<List<PerfilEntity>> =
            datos.map { lista -> lista.filter { it.eliminadoEn == null }.sortedBy { it.nombre } }
        override fun observarTodos(): Flow<List<PerfilEntity>> =
            datos.map { lista -> lista.sortedBy { it.nombre } }
        override suspend fun obtenerPorId(id: UUID): PerfilEntity? = datos.value.firstOrNull { it.id == id }
        override suspend fun contarActivos(): Int = datos.value.count { it.eliminadoEn == null }
        override suspend fun insertarTodos(perfiles: List<PerfilEntity>) {
            val existentes = datos.value.map { it.id }.toSet()
            datos.value = datos.value + perfiles.filterNot { it.id in existentes }
        }
        override suspend fun guardar(perfil: PerfilEntity) {
            datos.value = datos.value.filterNot { it.id == perfil.id } + perfil
        }
        override suspend fun guardarTodos(perfiles: List<PerfilEntity>) {
            val ids = perfiles.map { it.id }.toSet()
            datos.value = datos.value.filterNot { it.id in ids } + perfiles
        }
        override suspend fun obtenerTodosParaSync(): List<PerfilEntity> = datos.value
        override suspend fun contarPendientesSync(estadoSincronizado: EstadoSincronizacion): Int =
            datos.value.count { it.estadoSync != estadoSincronizado }
        override suspend fun marcarEliminado(
            id: UUID,
            eliminadoEn: Long,
            actualizadoEn: Long,
            estadoSync: EstadoSincronizacion,
        ) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(eliminadoEn = eliminadoEn, actualizadoEn = actualizadoEn, estadoSync = estadoSync) else it
            }
        }
    }

    private class FakeCategoriaDao : CategoriaDao {
        val datos = MutableStateFlow<List<CategoriaEntity>>(emptyList())
        override fun observarActivas(): Flow<List<CategoriaEntity>> =
            datos.map { lista -> lista.filter { it.eliminadoEn == null }.sortedBy { it.nombre } }
        override fun observarTodas(): Flow<List<CategoriaEntity>> =
            datos.map { lista -> lista.sortedBy { it.nombre } }
        override fun observarPorTipo(tipo: TipoMovimiento): Flow<List<CategoriaEntity>> =
            datos.map { lista -> lista.filter { it.eliminadoEn == null && it.tipoPermitido == tipo } }
        override suspend fun contarActivas(): Int = datos.value.count { it.eliminadoEn == null }
        override suspend fun insertarTodas(categorias: List<CategoriaEntity>) {
            val existentes = datos.value.map { it.id }.toSet()
            datos.value = datos.value + categorias.filterNot { it.id in existentes }
        }
        override suspend fun guardar(categoria: CategoriaEntity) {
            datos.value = datos.value.filterNot { it.id == categoria.id } + categoria
        }
        override suspend fun guardarTodos(categorias: List<CategoriaEntity>) {
            val ids = categorias.map { it.id }.toSet()
            datos.value = datos.value.filterNot { it.id in ids } + categorias
        }
        override suspend fun obtenerTodosParaSync(): List<CategoriaEntity> = datos.value
        override suspend fun contarPendientesSync(estadoSincronizado: EstadoSincronizacion): Int =
            datos.value.count { it.estadoSync != estadoSincronizado }
        override suspend fun marcarEliminada(
            id: UUID,
            eliminadoEn: Long,
            actualizadoEn: Long,
            estadoSync: EstadoSincronizacion,
        ) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(eliminadoEn = eliminadoEn, actualizadoEn = actualizadoEn, estadoSync = estadoSync) else it
            }
        }
    }

    private class FakeMetodoPagoDao : MetodoPagoDao {
        val datos = MutableStateFlow<List<MetodoPagoEntity>>(emptyList())
        override fun observarActivos(): Flow<List<MetodoPagoEntity>> =
            datos.map { lista -> lista.filter { it.eliminadoEn == null }.sortedBy { it.nombre } }
        override fun observarTodos(): Flow<List<MetodoPagoEntity>> =
            datos.map { lista -> lista.sortedBy { it.nombre } }
        override suspend fun contarActivos(): Int = datos.value.count { it.eliminadoEn == null }
        override suspend fun insertarTodos(metodos: List<MetodoPagoEntity>) {
            val existentes = datos.value.map { it.id }.toSet()
            datos.value = datos.value + metodos.filterNot { it.id in existentes }
        }
        override suspend fun guardar(metodo: MetodoPagoEntity) {
            datos.value = datos.value.filterNot { it.id == metodo.id } + metodo
        }
        override suspend fun guardarTodos(metodos: List<MetodoPagoEntity>) {
            val ids = metodos.map { it.id }.toSet()
            datos.value = datos.value.filterNot { it.id in ids } + metodos
        }
        override suspend fun obtenerTodosParaSync(): List<MetodoPagoEntity> = datos.value
        override suspend fun contarPendientesSync(estadoSincronizado: EstadoSincronizacion): Int =
            datos.value.count { it.estadoSync != estadoSincronizado }
        override suspend fun marcarEliminado(
            id: UUID,
            eliminadoEn: Long,
            actualizadoEn: Long,
            estadoSync: EstadoSincronizacion,
        ) {
            datos.value = datos.value.map {
                if (it.id == id) it.copy(eliminadoEn = eliminadoEn, actualizadoEn = actualizadoEn, estadoSync = estadoSync) else it
            }
        }
    }

    @Test
    fun `guardarCategoria persiste categoria con metadatos sync PENDIENTE_SUBIDA`() = runTest {
        val categoriaDao = FakeCategoriaDao()
        val repositorio = CatalogoRepositoryRoom(
            perfilDao = FakePerfilDao(),
            categoriaDao = categoriaDao,
            metodoPagoDao = FakeMetodoPagoDao(),
            reloj = { 77_777L },
        )

        val personalizada = Categoria(
            nombre = "Mascotas",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#A78BFA",
        )

        repositorio.guardarCategoria(personalizada)

        val guardada = categoriaDao.datos.value.single()
        assertEquals("Mascotas", guardada.nombre)
        assertEquals(TipoMovimiento.EGRESO, guardada.tipoPermitido)
        assertEquals("#A78BFA", guardada.colorHex)
        assertEquals(77_777L, guardada.actualizadoEn)
        assertNull(guardada.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_SUBIDA, guardada.estadoSync)
        assertEquals(listOf(personalizada), repositorio.observarCategorias().first())
    }

    @Test
    fun `eliminarCategoria realiza borrado logico manteniendo lectura historica`() = runTest {
        val categoriaDao = FakeCategoriaDao()
        val repositorio = CatalogoRepositoryRoom(
            perfilDao = FakePerfilDao(),
            categoriaDao = categoriaDao,
            metodoPagoDao = FakeMetodoPagoDao(),
            reloj = { 88_888L },
        )

        val categoria = Categoria(
            nombre = "Viajes",
            tipoPermitido = TipoMovimiento.EGRESO,
            colorHex = "#38BDF8",
        )
        repositorio.guardarCategoria(categoria)
        repositorio.eliminarCategoria(categoria.id)

        val entity = categoriaDao.datos.value.single()
        assertEquals(88_888L, entity.eliminadoEn)
        assertEquals(EstadoSincronizacion.PENDIENTE_ELIMINACION, entity.estadoSync)
        assertTrue(repositorio.observarCategorias().first().isEmpty())
        assertEquals(listOf(categoria), repositorio.observarTodasCategorias().first())
    }

    @Test
    fun `guardar y eliminar perfil y metodoPago marcan PENDIENTE_ELIMINACION y conservan historico`() = runTest {
        val perfilDao = FakePerfilDao()
        val metodoDao = FakeMetodoPagoDao()
        val repositorio = CatalogoRepositoryRoom(
            perfilDao = perfilDao,
            categoriaDao = FakeCategoriaDao(),
            metodoPagoDao = metodoDao,
            reloj = { 55_555L },
        )

        val perfil = Perfil(nombre = "Negocio", tipo = TipoPerfil.EMPRESA, moneda = "USD")
        val metodo = MetodoPago(nombre = "Nequi")

        repositorio.guardarPerfil(perfil)
        repositorio.guardarMetodoPago(metodo)
        repositorio.eliminarPerfil(perfil.id)
        repositorio.eliminarMetodoPago(metodo.id)

        assertTrue(repositorio.observarPerfiles().first().isEmpty())
        assertEquals(listOf(perfil), repositorio.observarTodosPerfiles().first())
        assertEquals(EstadoSincronizacion.PENDIENTE_ELIMINACION, perfilDao.datos.value.single().estadoSync)

        assertTrue(repositorio.observarMetodosPago().first().isEmpty())
        assertEquals(listOf(metodo), repositorio.observarTodosMetodosPago().first())
        assertEquals(EstadoSincronizacion.PENDIENTE_ELIMINACION, metodoDao.datos.value.single().estadoSync)
    }

    @Test
    fun `asegurarDatosIniciales siembra solo una vez de forma idempotente`() = runTest {
        val perfilDao = FakePerfilDao()
        val categoriaDao = FakeCategoriaDao()
        val metodoDao = FakeMetodoPagoDao()
        val repositorio = CatalogoRepositoryRoom(
            perfilDao = perfilDao,
            categoriaDao = categoriaDao,
            metodoPagoDao = metodoDao,
        )

        repositorio.asegurarDatosIniciales()
        val totalCategoriasInicial = categoriaDao.datos.value.size
        val totalPerfilesInicial = perfilDao.datos.value.size
        val totalMetodosInicial = metodoDao.datos.value.size

        repositorio.asegurarDatosIniciales()

        assertEquals(totalCategoriasInicial, categoriaDao.datos.value.size)
        assertEquals(totalPerfilesInicial, perfilDao.datos.value.size)
        assertEquals(totalMetodosInicial, metodoDao.datos.value.size)
    }

    @Test
    fun `asegurarDatosIniciales agrega categorias de transferencia si faltan y no resucita borradas`() = runTest {
        val categoriaDao = FakeCategoriaDao()
        val repositorio = CatalogoRepositoryRoom(
            perfilDao = FakePerfilDao(),
            categoriaDao = categoriaDao,
            metodoPagoDao = FakeMetodoPagoDao(),
        )

        // Simula base existente solo con categorías de egreso/ingreso
        val existentes = com.contaapp.core.data.local.DatosInicialesDb.categorias
            .filter { it.tipoPermitido != TipoMovimiento.TRANSFERENCIA }
            .map {
                CategoriaEntity(
                    id = it.id,
                    nombre = it.nombre,
                    tipoPermitido = it.tipoPermitido,
                    colorHex = it.colorHex,
                    actualizadoEn = 0L,
                    estadoSync = EstadoSincronizacion.SINCRONIZADO,
                )
            }
        categoriaDao.insertarTodas(existentes)

        repositorio.asegurarDatosIniciales()

        val transferencias = categoriaDao.datos.value.filter { it.tipoPermitido == TipoMovimiento.TRANSFERENCIA }
        assertEquals(2, transferencias.size)
        assertTrue(transferencias.all { it.actualizadoEn == 0L && it.estadoSync == EstadoSincronizacion.SINCRONIZADO })

        // Si el usuario las borra lógicamente, no deben resucitarse
        transferencias.forEach { repositorio.eliminarCategoria(it.id) }
        repositorio.asegurarDatosIniciales()
        assertTrue(
            repositorio.observarCategorias().first().none { it.tipoPermitido == TipoMovimiento.TRANSFERENCIA },
        )
    }
}
