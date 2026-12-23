package com.contaapp.feature.transactions.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.contaapp.AppContainer
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class GraficasViewModel(
    transaccionRepository: TransaccionRepository,
    catalogoRepository: CatalogoRepository,
    private val sesionLocalRepository: SesionLocalRepository,
    fechaActual: () -> LocalDate = LocalDate::now,
    private val zonaHoraria: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val hoy: LocalDate = fechaActual()
    private val anioSeleccionado = MutableStateFlow(hoy.year)
    private val tipoDesglose = MutableStateFlow(TipoMovimiento.EGRESO)

    private val perfilesState = catalogoRepository.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todasCategoriasState = catalogoRepository.observarTodasCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val perfilFiltroEfectivoFlow = combine(
        perfilesState,
        sesionLocalRepository.estadoSesion.map { it.perfilActivoId }.distinctUntilChanged(),
    ) { perfiles, perfilActivoId ->
        if (perfilActivoId != null && perfiles.any { it.id == perfilActivoId }) {
            perfilActivoId
        } else {
            null
        }
    }.distinctUntilChanged()

    private data class DatosSeleccionGraficas(
        val anio: Int,
        val filtroPerfilId: UUID?,
        val tipo: TipoMovimiento,
    )

    val graficasState: StateFlow<GraficasUiState> = combine(
        transaccionRepository.observarTodas(),
        perfilesState,
        todasCategoriasState,
        combine(
            anioSeleccionado,
            perfilFiltroEfectivoFlow,
            tipoDesglose,
        ) { anio, filtroPerfilId, tipo ->
            DatosSeleccionGraficas(anio = anio, filtroPerfilId = filtroPerfilId, tipo = tipo)
        },
    ) { todas, perfiles, categorias, seleccion ->
        val filtradasPorPerfil = if (seleccion.filtroPerfilId == null) {
            todas
        } else {
            todas.filter { it.perfilId == seleccion.filtroPerfilId }
        }

        val aniosDisponibles = (filtradasPorPerfil.map { it.fecha.atZone(zonaHoraria).year } + hoy.year)
            .distinct()
            .sortedDescending()

        val anioEfectivo = if (seleccion.anio in aniosDisponibles) {
            seleccion.anio
        } else {
            aniosDisponibles.first()
        }

        val delAnio = filtradasPorPerfil.filter {
            it.fecha.atZone(zonaHoraria).year == anioEfectivo
        }

        val totalIngresos = delAnio
            .filter { it.tipo == TipoMovimiento.INGRESO }
            .sumOf { it.montoCentavos }
        val totalGastos = delAnio
            .filter { it.tipo == TipoMovimiento.EGRESO }
            .sumOf { it.montoCentavos }
        val balanceNeto = totalIngresos - totalGastos
        val tasaAhorro = if (totalIngresos > 0L) {
            ((balanceNeto * 100L) / totalIngresos).toInt().coerceIn(-100, 100)
        } else {
            0
        }

        val porMes = delAnio.groupBy { it.fecha.atZone(zonaHoraria).monthValue }
        val evolucion = (1..12).map { mes ->
            val grupo = porMes[mes].orEmpty()
            PuntoMensualGraficaUi(
                mes = mes,
                ingresosCentavos = grupo
                    .filter { it.tipo == TipoMovimiento.INGRESO }
                    .sumOf { it.montoCentavos },
                gastosCentavos = grupo
                    .filter { it.tipo == TipoMovimiento.EGRESO }
                    .sumOf { it.montoCentavos },
            )
        }

        val categoriasPorId = categorias.associateBy { it.id }
        val baseDesglose = delAnio.filter { it.tipo == seleccion.tipo }
        val totalBase = baseDesglose.sumOf { it.montoCentavos }
        val desglose = if (totalBase <= 0L) {
            emptyList()
        } else {
            val agrupados = baseDesglose
                .groupBy { it.categoriaId }
                .map { (categoriaId, grupo) ->
                    val categoria = categoriasPorId[categoriaId]
                    val monto = grupo.sumOf { it.montoCentavos }
                    Triple(
                        categoria?.nombre ?: "Otros",
                        categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                        monto,
                    )
                }
                .sortedByDescending { it.third }

            var acumulado = 0
            agrupados.mapIndexed { indice, (nombre, colorHex, monto) ->
                val porcentaje = if (indice == agrupados.lastIndex) {
                    (100 - acumulado).coerceAtLeast(0)
                } else {
                    val calculado = ((monto * 100L) / totalBase).toInt()
                    acumulado += calculado
                    calculado
                }
                CategoriaGraficaUi(
                    nombre = nombre,
                    colorHex = colorHex,
                    montoCentavos = monto,
                    porcentaje = porcentaje,
                )
            }
        }

        val perfilActivo = perfiles.firstOrNull { it.id == seleccion.filtroPerfilId }
        val moneda = perfilActivo?.moneda ?: perfiles.firstOrNull()?.moneda ?: "COP"

        GraficasUiState(
            anioSeleccionado = anioEfectivo,
            aniosDisponibles = aniosDisponibles,
            filtros = perfiles.map { FiltroPerfilUi(id = it.id, nombre = it.nombre) },
            filtroPerfilId = seleccion.filtroPerfilId,
            tipoDesglose = seleccion.tipo,
            totalIngresosCentavos = totalIngresos,
            totalGastosCentavos = totalGastos,
            balanceNetoCentavos = balanceNeto,
            tasaAhorroPorcentaje = tasaAhorro,
            evolucionMensual = evolucion,
            desgloseCategorias = desglose,
            moneda = moneda,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GraficasUiState(
            anioSeleccionado = hoy.year,
            aniosDisponibles = listOf(hoy.year),
            evolucionMensual = (1..12).map { PuntoMensualGraficaUi(it, 0L, 0L) },
        ),
    )

    fun seleccionarAnio(anio: Int) {
        anioSeleccionado.value = anio
    }

    fun seleccionarFiltroPerfil(perfilId: UUID?) {
        sesionLocalRepository.actualizarPerfilActivo(perfilId)
    }

    fun seleccionarTipoDesglose(tipo: TipoMovimiento) {
        if (tipo == TipoMovimiento.EGRESO || tipo == TipoMovimiento.INGRESO) {
            tipoDesglose.value = tipo
        }
    }

    companion object {
        private const val COLOR_RESPALDO_HEX = "#4FB3BF"

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(GraficasViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return GraficasViewModel(
                        transaccionRepository = container.transaccionRepository,
                        catalogoRepository = container.catalogoRepository,
                        sesionLocalRepository = container.sesionLocalRepository,
                    ) as T
                }
            }
    }
}
