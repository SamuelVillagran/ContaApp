package com.contaapp.feature.budgets.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.contaapp.AppContainer
import com.contaapp.core.domain.model.MetaAhorro
import com.contaapp.core.domain.model.Presupuesto
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.MetaAhorroRepository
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
import kotlinx.coroutines.flow.flowOf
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
    private val metaAhorroRepository: MetaAhorroRepository? = null,
) : ViewModel() {

    private val hoy: LocalDate = fechaActual()
    private val periodo = MutableStateFlow(YearMonth.from(hoy))
    private val tabActiva = MutableStateFlow(TabAhorroMetas.PRESUPUESTOS)
    private val mostrarDialogo = MutableStateFlow(false)
    private val presupuestoEnEdicion = MutableStateFlow<PresupuestoItemUi?>(null)
    private val errorDialogo = MutableStateFlow<String?>(null)
    private val mostrarDialogoMeta = MutableStateFlow(false)
    private val metaEnEdicion = MutableStateFlow<MetaAhorroItemUi?>(null)
    private val metaParaAporte = MutableStateFlow<MetaAhorroItemUi?>(null)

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

    private val metasActivasFlow = (metaAhorroRepository?.observarActivas() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private data class EstadoDialogos(
        val tab: TabAhorroMetas,
        val mostrarPresupuesto: Boolean,
        val presupuestoEditando: PresupuestoItemUi?,
        val error: String?,
        val mostrarMeta: Boolean,
        val metaEditando: MetaAhorroItemUi?,
        val metaAporte: MetaAhorroItemUi?,
    )

    private val estadoDialogosFlow = combine(
        combine(tabActiva, mostrarDialogo, presupuestoEnEdicion, errorDialogo) { tab, mp, pe, err ->
            Pair(tab to err, mp to pe)
        },
        combine(mostrarDialogoMeta, metaEnEdicion, metaParaAporte) { mm, me, ma ->
            Triple(mm, me, ma)
        },
    ) { (tabErr, pres), (mm, me, ma) ->
        EstadoDialogos(
            tab = tabErr.first,
            mostrarPresupuesto = pres.first,
            presupuestoEditando = pres.second,
            error = tabErr.second,
            mostrarMeta = mm,
            metaEditando = me,
            metaAporte = ma,
        )
    }

    private val datosFinancierosFlow = combine(
        periodo,
        presupuestosPeriodoFlow,
        transaccionesPeriodoFlow,
        metasActivasFlow,
        perfilFiltroEfectivoFlow,
    ) { ym, presupuestos, transacciones, metas, filtroPerfilId ->
        Triple(ym to filtroPerfilId, presupuestos to transacciones, metas)
    }

    private val catalogosFlow = combine(
        perfilesActivosState,
        todosPerfilesState,
        categoriasActivasState,
        todasCategoriasState,
    ) { pActivos, pTodos, cActivas, cTodas ->
        Pair(pActivos to pTodos, cActivas to cTodas)
    }

    val presupuestosState: StateFlow<PresupuestosUiState> = combine(
        datosFinancierosFlow,
        catalogosFlow,
        estadoDialogosFlow,
    ) { (ymFiltro, listas, metasRaw), (perfilesPair, categoriasPair), dialogos ->
        val (ym, filtroPerfilId) = ymFiltro
        val (presupuestos, transacciones) = listas
        val (perfilesActivos, perfilesTodos) = perfilesPair
        val (categoriasActivas, categoriasTodas) = categoriasPair

        val categoriasPorId = categoriasTodas.associateBy { it.id }
        val perfilesPorId = perfilesTodos.associateBy { it.id }
        val perfilActivo = perfilesActivos.firstOrNull { it.id == filtroPerfilId }
        val monedaPrincipal = perfilActivo?.moneda ?: perfilesActivos.firstOrNull()?.moneda ?: MONEDA_RESPALDO

        val gastosPorClave = transacciones
            .filter { it.tipo == TipoMovimiento.EGRESO }
            .groupBy { it.categoriaId to it.perfilId }
            .mapValues { (_, grupo) -> grupo.sumOf { it.montoCentavos } }

        val presupuestosFiltrados = if (filtroPerfilId == null) {
            presupuestos
        } else {
            presupuestos.filter { it.perfilId == filtroPerfilId }
        }

        val itemsPresupuesto = presupuestosFiltrados.map { p ->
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
                moneda = perfil?.moneda ?: monedaPrincipal,
            )
        }.sortedByDescending { it.progreso }

        val metasFiltradas = if (filtroPerfilId == null) {
            metasRaw
        } else {
            metasRaw.filter { it.perfilId == filtroPerfilId }
        }

        val itemsMetas = metasFiltradas.map { m ->
            val perfil = perfilesPorId[m.perfilId]
            MetaAhorroItemUi(
                id = m.id,
                nombre = m.nombre,
                perfilId = m.perfilId,
                perfilNombre = perfil?.nombre ?: "Personal",
                moneda = perfil?.moneda ?: monedaPrincipal,
                montoObjetivoCentavos = m.montoObjetivoCentavos,
                montoAhorradoCentavos = m.montoAhorradoCentavos,
                fechaLimite = m.fechaLimite,
                colorHex = m.colorHex,
            )
        }.sortedWith(compareBy<MetaAhorroItemUi> { it.completada }.thenByDescending { it.progreso })

        PresupuestosUiState(
            mes = ym.monthValue,
            anio = ym.year,
            filtros = perfilesActivos.map { FiltroPerfilUi(it.id, it.nombre) },
            filtroPerfilId = filtroPerfilId,
            presupuestos = itemsPresupuesto,
            totalPresupuestadoCentavos = itemsPresupuesto.sumOf { it.limiteCentavos },
            totalGastadoCentavos = itemsPresupuesto.sumOf { it.gastadoCentavos },
            categoriasEgreso = categoriasActivas
                .filter { it.tipoPermitido == TipoMovimiento.EGRESO }
                .map { EtiquetaCategoriaUi(it.id, it.nombre, it.colorHex) },
            perfiles = perfilesActivos.map { OpcionCatalogoUi(it.id, it.nombre) },
            mostrarDialogoPresupuesto = dialogos.mostrarPresupuesto,
            presupuestoEnEdicion = dialogos.presupuestoEditando,
            errorDialogo = dialogos.error,
            tabActiva = dialogos.tab,
            moneda = monedaPrincipal,
            metas = itemsMetas,
            totalObjetivoMetasCentavos = itemsMetas.sumOf { it.montoObjetivoCentavos },
            totalAhorradoMetasCentavos = itemsMetas.sumOf { it.montoAhorradoCentavos },
            mostrarDialogoMeta = dialogos.mostrarMeta,
            metaEnEdicion = dialogos.metaEditando,
            metaParaAporte = dialogos.metaAporte,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PresupuestosUiState(mes = hoy.monthValue, anio = hoy.year),
    )

    fun seleccionarTab(tab: TabAhorroMetas) {
        tabActiva.value = tab
    }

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

    fun abrirNuevaMeta() {
        metaEnEdicion.value = null
        errorDialogo.value = null
        mostrarDialogoMeta.value = true
    }

    fun abrirEditarMeta(item: MetaAhorroItemUi) {
        metaEnEdicion.value = item
        errorDialogo.value = null
        mostrarDialogoMeta.value = true
    }

    fun cerrarDialogoMeta() {
        mostrarDialogoMeta.value = false
        metaEnEdicion.value = null
        errorDialogo.value = null
    }

    fun guardarMeta(
        nombre: String,
        perfilId: UUID,
        objetivoTexto: String,
        ahorradoTexto: String,
        colorHex: String,
    ) {
        val repo = metaAhorroRepository ?: run {
            errorDialogo.value = "Las metas de ahorro no están configuradas"
            return
        }
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            errorDialogo.value = "Ingresa un nombre para la meta"
            return
        }
        val objetivoCentavos = parsearMontoACentavos(objetivoTexto)
        if (objetivoCentavos == null) {
            errorDialogo.value = "Ingresa un monto objetivo mayor a 0"
            return
        }
        val ahorradoCentavos = if (ahorradoTexto.isBlank()) {
            0L
        } else {
            val textoLimpio = ahorradoTexto.trim()
            if (textoLimpio == "0" || textoLimpio == "0,00") {
                0L
            } else {
                parsearMontoACentavos(textoLimpio) ?: run {
                    errorDialogo.value = "Ingresa un ahorro inicial válido"
                    return
                }
            }
        }

        val edicion = metaEnEdicion.value
        viewModelScope.launch {
            runCatching {
                val meta = MetaAhorro(
                    id = edicion?.id ?: UUID.randomUUID(),
                    nombre = nombreLimpio,
                    montoObjetivoCentavos = objetivoCentavos,
                    montoAhorradoCentavos = ahorradoCentavos,
                    perfilId = perfilId,
                    fechaLimite = edicion?.fechaLimite,
                    colorHex = colorHex,
                )
                repo.guardar(meta)
            }.onSuccess {
                mostrarDialogoMeta.value = false
                metaEnEdicion.value = null
                errorDialogo.value = null
            }.onFailure { error ->
                errorDialogo.value = error.message ?: "No se pudo guardar la meta de ahorro"
            }
        }
    }

    fun abrirAporteMeta(item: MetaAhorroItemUi) {
        metaParaAporte.value = item
        errorDialogo.value = null
    }

    fun cerrarAporteMeta() {
        metaParaAporte.value = null
        errorDialogo.value = null
    }

    fun registrarAporteMeta(
        metaId: UUID,
        montoTexto: String,
        esRetiro: Boolean = false,
    ) {
        val repo = metaAhorroRepository ?: return
        val montoCentavos = parsearMontoACentavos(montoTexto)
        if (montoCentavos == null) {
            errorDialogo.value = "Ingresa un monto mayor a 0"
            return
        }
        val actual = metasActivasFlow.value.firstOrNull { it.id == metaId } ?: return
        val nuevoAhorrado = if (esRetiro) {
            (actual.montoAhorradoCentavos - montoCentavos).coerceAtLeast(0L)
        } else {
            actual.montoAhorradoCentavos + montoCentavos
        }

        viewModelScope.launch {
            runCatching {
                repo.guardar(actual.copy(montoAhorradoCentavos = nuevoAhorrado))
            }.onSuccess {
                metaParaAporte.value = null
                errorDialogo.value = null
            }.onFailure { error ->
                errorDialogo.value = error.message ?: "No se pudo actualizar la meta"
            }
        }
    }

    fun eliminarMeta(id: UUID) {
        val repo = metaAhorroRepository ?: return
        viewModelScope.launch {
            runCatching {
                repo.eliminar(id)
            }.onFailure { error ->
                errorDialogo.value = error.message ?: "No se pudo eliminar la meta"
            }
        }
    }

    companion object {
        private const val COLOR_RESPALDO_HEX = "#4FB3BF"
        private const val MONEDA_RESPALDO = "COP"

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
                        metaAhorroRepository = container.metaAhorroRepository,
                    ) as T
                }
            }
    }
}
