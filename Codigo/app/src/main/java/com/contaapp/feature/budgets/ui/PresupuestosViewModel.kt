package com.contaapp.feature.budgets.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.contaapp.AppContainer
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.PresupuestoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import com.contaapp.feature.transactions.ui.EtiquetaCategoriaUi
import com.contaapp.feature.transactions.ui.FiltroPerfilUi
import com.contaapp.feature.transactions.ui.OpcionCatalogoUi
import com.contaapp.feature.transactions.ui.parsearMontoACentavos
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PresupuestosViewModel(
    private val presupuestoRepository: PresupuestoRepository,
    private val transaccionRepository: TransaccionRepository,
    catalogoRepository: CatalogoRepository,
    private val sesionLocalRepository: SesionLocalRepository,
    fechaActual: () -> LocalDate = LocalDate::now,
) : ViewModel() {

    private val hoy: LocalDate = fechaActual()
    private val periodo = MutableStateFlow(YearMonth.from(hoy))
    private val mostrarDialogo = MutableStateFlow(false)
    private val presupuestoEnEdicion = MutableStateFlow<PresupuestoItemUi?>(null)
    private val errorDialogo = MutableStateFlow<String?>(null)

    private val perfilesActivosState = catalogoRepository.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todosPerfilesState = catalogoRepository.observarTodosPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val categoriasActivasState = catalogoRepository.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todasCategoriasState = catalogoRepository.observarTodasCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val perfilFiltroEfectivoFlow = combine(
        perfilesActivosState,
        sesionLocalRepository.estadoSesion.map { it.perfilActivoId }.distinctUntilChanged(),
    ) { perfiles, perfilActivoId ->
        if (perfilActivoId != null && perfiles.any { it.id == perfilActivoId }) {
            perfilActivoId
        } else {
            null
        }
    }.distinctUntilChanged()

    private val presupuestosPeriodoFlow = periodo.flatMapLatest { ym ->
        presupuestoRepository.observarPorPeriodo(ym.monthValue, ym.year)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val transaccionesPeriodoFlow = periodo.flatMapLatest { ym ->
        transaccionRepository.observarDelMes(ym.monthValue, ym.year, perfilId = null)
    }

    private data class EstadoDialogoPresupuesto(
        val mostrar: Boolean,
        val enEdicion: PresupuestoItemUi?,
        val error: String?,
    )

    val presupuestosState: StateFlow<PresupuestosUiState> = combine(
        combine(
            periodo,
            presupuestosPeriodoFlow,
            transaccionesPeriodoFlow,
            perfilFiltroEfectivoFlow,
        ) { ym, presupuestos, transacciones, filtroPerfilId ->
            Triple(ym, presupuestos to transacciones, filtroPerfilId)
        },
        combine(
            perfilesActivosState,
            todosPerfilesState,
            categoriasActivasState,
            todasCategoriasState,
        ) { pActivos, pTodos, cActivas, cTodas ->
            Pair(pActivos to pTodos, cActivas to cTodas)
        },
        combine(
            mostrarDialogo,
            presupuestoEnEdicion,
            errorDialogo,
        ) { mostrar, enEdicion, error ->
            EstadoDialogoPresupuesto(mostrar, enEdicion, error)
        },
    ) { (ym, listas, filtroPerfilId), (perfilesPair, categoriasPair), dialogo ->
        val (presupuestos, transacciones) = listas
        val (perfilesActivos, perfilesTodos) = perfilesPair
        val (categoriasActivas, categoriasTodas) = categoriasPair

        val categoriasPorId = categoriasTodas.associateBy { it.id }
        val perfilesPorId = perfilesTodos.associateBy { it.id }

        val gastosPorClave = transacciones
            .filter { it.tipo == TipoMovimiento.EGRESO }
            .groupBy { it.categoriaId to it.perfilId }
            .mapValues { (_, grupo) -> grupo.sumOf { it.montoCentavos } }

        val filtrados = if (filtroPerfilId == null) {
            presupuestos
        } else {
            presupuestos.filter { it.perfilId == filtroPerfilId }
        }

        val items = filtrados.map { p ->
            val categoria = categoriasPorId[p.categoriaId]
            val perfil = perfilesPorId[p.perfilId]
            val gastado = gastosPorClave[p.categoriaId to p.perfilId] ?: 0L
            PresupuestoItemUi(
                id = p.id,
                categoriaId = p.categoriaId,
                categoriaNombre = categoria?.nombre ?: "Sin categoría",
                categoriaColorHex = categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                perfilId = p.perfilId,
                perfilNombre = perfil?.nombre ?: "Personal",
                limiteCentavos = p.limiteCentavos,
                gastadoCentavos = gastado,
            )
        }.sortedByDescending { it.progreso }

        PresupuestosUiState(
            mes = ym.monthValue,
            anio = ym.year,
            filtros = perfilesActivos.map { FiltroPerfilUi(it.id, it.nombre) },
            filtroPerfilId = filtroPerfilId,
            presupuestos = items,
            totalPresupuestadoCentavos = items.sumOf { it.limiteCentavos },
            totalGastadoCentavos = items.sumOf { it.gastadoCentavos },
            categoriasEgreso = categoriasActivas
                .filter { it.tipoPermitido == TipoMovimiento.EGRESO }
                .map { EtiquetaCategoriaUi(it.id, it.nombre, it.colorHex) },
            perfiles = perfilesActivos.map { OpcionCatalogoUi(it.id, it.nombre) },
            mostrarDialogoPresupuesto = dialogo.mostrar,
            presupuestoEnEdicion = dialogo.enEdicion,
            errorDialogo = dialogo.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PresupuestosUiState(mes = hoy.monthValue, anio = hoy.year),
    )

    fun mesAnterior() {
        val actual = periodo.value
        val anterior = actual.minusMonths(1)
        if (anterior.year >= 2000) {
            periodo.value = anterior
        }
    }

    fun mesSiguiente() {
        periodo.value = periodo.value.plusMonths(1)
    }

    fun seleccionarFiltroPerfil(perfilId: UUID?) {
        sesionLocalRepository.actualizarPerfilActivo(perfilId)
    }

    fun abrirNuevoPresupuesto() {
        presupuestoEnEdicion.value = null
        errorDialogo.value = null
        mostrarDialogo.value = true
    }

    fun abrirEditarPresupuesto(item: PresupuestoItemUi) {
        presupuestoEnEdicion.value = item
        errorDialogo.value = null
        mostrarDialogo.value = true
    }

    fun cerrarDialogoPresupuesto() {
        mostrarDialogo.value = false
        presupuestoEnEdicion.value = null
        errorDialogo.value = null
    }

    fun guardarPresupuesto(
        categoriaId: UUID,
        perfilId: UUID,
        limiteTexto: String,
    ) {
        val limiteCentavos = parsearMontoACentavos(limiteTexto)
        if (limiteCentavos == null) {
            errorDialogo.value = "Ingresa un monto límite mayor a 0"
            return
        }

        val ym = periodo.value
        val idEdicion = presupuestoEnEdicion.value?.id
        val yaExiste = presupuestosPeriodoFlow.value.any { p ->
            p.id != idEdicion &&
                p.mes == ym.monthValue &&
                p.anio == ym.year &&
                p.categoriaId == categoriaId &&
                p.perfilId == perfilId
        }
        if (yaExiste) {
            errorDialogo.value = "Ya existe un presupuesto para esa categoría y perfil en este mes"
            return
        }

        viewModelScope.launch {
            runCatching {
                val presupuesto = Presupuesto(
                    id = idEdicion ?: UUID.randomUUID(),
                    mes = ym.monthValue,
                    anio = ym.year,
                    limiteCentavos = limiteCentavos,
                    categoriaId = categoriaId,
                    perfilId = perfilId,
                )
                presupuestoRepository.guardar(presupuesto)
            }.onSuccess {
                mostrarDialogo.value = false
                presupuestoEnEdicion.value = null
                errorDialogo.value = null
            }.onFailure { error ->
                errorDialogo.value = error.message ?: "No se pudo guardar el presupuesto"
            }
        }
    }

    fun eliminarPresupuesto(id: UUID) {
        viewModelScope.launch {
            runCatching {
                presupuestoRepository.eliminar(id)
            }.onFailure { error ->
                errorDialogo.value = error.message ?: "No se pudo eliminar el presupuesto"
            }
        }
    }

    companion object {
        private const val COLOR_RESPALDO_HEX = "#4FB3BF"

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(PresupuestosViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return PresupuestosViewModel(
                        presupuestoRepository = container.presupuestoRepository,
                        transaccionRepository = container.transaccionRepository,
                        catalogoRepository = container.catalogoRepository,
                        sesionLocalRepository = container.sesionLocalRepository,
                    ) as T
                }
            }
    }
}
