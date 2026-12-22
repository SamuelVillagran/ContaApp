package com.contaapp.feature.transactions.data

import com.contaapp.core.data.local.dao.CategoriaDao
import com.contaapp.core.data.local.dao.MetodoPagoDao
import com.contaapp.core.data.local.dao.PerfilDao
import com.contaapp.core.data.local.entity.CategoriaEntity
import com.contaapp.core.data.local.entity.EstadoSincronizacion
import com.contaapp.core.data.local.entity.MetodoPagoEntity
import com.contaapp.core.data.local.entity.PerfilEntity
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.TipoMovimiento
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogoRepositoryRoomTest {

    private class FakePerfilDao : PerfilDao {
        val datos = MutableStateFlow<List<PerfilEntity>>(emptyList())
        override fun observarActivos(): Flow<List<PerfilEntity>> = datos
        override suspend fun obtenerPorId(id: UUID): PerfilEntity? = datos.value.firstOrNull { it.id == id }
        override suspend fun contarActivos(): Int = datos.value.count { it.eliminadoEn == null }
        override suspend fun insertarTodos(perfiles: List<PerfilEntity>) {
            val existentes = datos.value.map { it.id }.toSet()
            datos.value = datos.value + perfiles.filterNot { it.id in existentes }
        }
        override suspend fun guardar(perfil: PerfilEntity) {
            datos.value = datos.value.filterNot { it.id == perfil.id } + perfil
        }
    }

    private class FakeCategoriaDao : CategoriaDao {
        val datos = MutableStateFlow<List<CategoriaEntity>>(emptyList())
        override fun observarActivas(): Flow<List<CategoriaEntity>> =
            datos.map { lista -> lista.filter { it.eliminadoEn == null }.sortedBy { it.nombre } }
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
    }

    private class FakeMetodoPagoDao : MetodoPagoDao {
        val datos = MutableStateFlow<List<MetodoPagoEntity>>(emptyList())
        override fun observarActivos(): Flow<List<MetodoPagoEntity>> = datos
        override suspend fun contarActivos(): Int = datos.value.count { it.eliminadoEn == null }
        override suspend fun insertarTodos(metodos: List<MetodoPagoEntity>) {
            val existentes = datos.value.map { it.id }.toSet()
            datos.value = datos.value + metodos.filterNot { it.id in existentes }
        }
        override suspend fun guardar(metodo: MetodoPagoEntity) {
            datos.value = datos.value.filterNot { it.id == metodo.id } + metodo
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
}
