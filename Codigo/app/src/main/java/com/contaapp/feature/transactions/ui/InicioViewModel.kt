package com.contaapp.feature.transactions.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.contaapp.AppContainer
import com.contaapp.core.data.storage.AlmacenamientoComprobantes
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.Transaccion
import com.contaapp.core.domain.repository.BorradorVozRepository
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.ExportadorExcel
import com.contaapp.core.domain.repository.ImportadorExcel
import com.contaapp.core.domain.repository.ResultadoExportacion
import com.contaapp.core.domain.repository.ResultadoImportacion
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.core.domain.repository.TransaccionRepository
import com.contaapp.feature.voice.domain.ParserReciboOcr
import com.contaapp.feature.voice.domain.ParserTextoVoz
import com.contaapp.feature.voice.domain.ReconocedorOcr
import com.contaapp.feature.voice.domain.ResultadoAnalisisEntrada
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EventoExportacionUi(
    val mensaje: String,
    val uriArchivo: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModel(
    private val transaccionRepository: TransaccionRepository,
    private val catalogoRepository: CatalogoRepository,
    private val sesionLocalRepository: SesionLocalRepository,
    private val fechaActual: () -> LocalDate = LocalDate::now,
    private val zonaHoraria: ZoneId = ZoneId.systemDefault(),
    private val exportadorExcel: ExportadorExcel? = null,
    private val importadorExcel: ImportadorExcel? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val borradorVozRepository: BorradorVozRepository? = null,
    private val almacenamientoComprobantes: AlmacenamientoComprobantes? = null,
    private val reconocedorOcr: ReconocedorOcr? = null,
    private val parserTextoVoz: ParserTextoVoz = ParserTextoVoz(),
    private val parserReciboOcr: ParserReciboOcr = ParserReciboOcr(),
) : ViewModel() {

    private val hoy: LocalDate = fechaActual()
    private val periodoActual: YearMonth = YearMonth.from(hoy)
    private val periodoSeleccionado = MutableStateFlow(periodoActual)
    private val anioRegistrosSeleccionado = MutableStateFlow<Int?>(null)

    private val perfilesState = catalogoRepository.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todosPerfilesState = catalogoRepository.observarTodosPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val categoriasState = catalogoRepository.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todasCategoriasState = catalogoRepository.observarTodasCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val metodosPagoState = catalogoRepository.observarMetodosPago()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val todosMetodosPagoState = catalogoRepository.observarTodosMetodosPago()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val mostrarNuevoMovimiento = MutableStateFlow(false)
    private val cargando = MutableStateFlow(true)
    private val mensajeError = MutableStateFlow<String?>(null)
    private val transaccionDetalleId = MutableStateFlow<UUID?>(null)
    private var transaccionEnEdicion: Transaccion? = null

    private val _nuevoMovimientoState = MutableStateFlow(NuevoMovimientoUiState())
    val nuevoMovimientoState: StateFlow<NuevoMovimientoUiState> = _nuevoMovimientoState.asStateFlow()

    private val _eventoExportacion = MutableStateFlow<EventoExportacionUi?>(null)
    val eventoExportacion: StateFlow<EventoExportacionUi?> = _eventoExportacion.asStateFlow()

    private val transaccionDetalleActual: StateFlow<Transaccion?> = transaccionDetalleId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else transaccionRepository.observarPorId(id)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val detalleState: StateFlow<DetalleTransaccionUiState?> = combine(
        transaccionDetalleActual,
        todasCategoriasState,
        todosPerfilesState,
        todosMetodosPagoState,
    ) { transaccion, categorias, perfiles, metodosPago ->
        transaccion?.let { tx ->
            val categoria = categorias.firstOrNull { it.id == tx.categoriaId }
            val perfil = perfiles.firstOrNull { it.id == tx.perfilId }
            val metodoPago = metodosPago.firstOrNull { it.id == tx.metodoPagoId }
            DetalleTransaccionUiState(
                id = tx.id,
                descripcion = tx.descripcion,
                montoCentavos = tx.montoCentavos,
                tipo = tx.tipo,
                fechaFormateada = formatearFechaHoraDetalle(tx.fecha, zonaHoraria),
                categoriaNombre = categoria?.nombre ?: "Sin categoría",
                categoriaColorHex = categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                perfilNombre = perfil?.nombre ?: "Personal",
                metodoPagoNombre = metodoPago?.nombre ?: "Efectivo",
                moneda = tx.moneda,
                rutaComprobante = tx.rutaComprobante,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    private val transaccionesDelMesFlow = combine(
        periodoSeleccionado,
        perfilFiltroEfectivoFlow,
    ) { periodo, perfilId ->
        periodo to perfilId
    }.flatMapLatest { (periodo, perfilId) ->
        transaccionRepository.observarDelMes(
            mes = periodo.monthValue,
            anio = periodo.year,
            perfilId = perfilId,
        )
    }

    private data class DatosBaseInicio(
        val periodo: YearMonth,
        val perfiles: List<Perfil>,
        val categorias: List<Categoria>,
        val filtroPerfilId: UUID?,
        val transacciones: List<Transaccion>,
    )

    private data class EstadoControlInicio(
        val mostrarNuevoMovimiento: Boolean,
        val cargando: Boolean,
        val mensajeError: String?,
    )

    val inicioState: StateFlow<InicioUiState> = combine(
        combine(
            periodoSeleccionado,
            perfilesState,
            todasCategoriasState,
            perfilFiltroEfectivoFlow,
            transaccionesDelMesFlow,
        ) { periodo, perfiles, categorias, filtroPerfilId, transacciones ->
            DatosBaseInicio(
                periodo = periodo,
                perfiles = perfiles,
                categorias = categorias,
                filtroPerfilId = filtroPerfilId,
                transacciones = transacciones,
            )
        },
        combine(
            mostrarNuevoMovimiento,
            cargando,
            mensajeError,
        ) { mostrarSheet, estaCargando, error ->
            EstadoControlInicio(
                mostrarNuevoMovimiento = mostrarSheet,
                cargando = estaCargando,
                mensajeError = error,
            )
        },
    ) { datos, control ->
        val categoriasPorId = datos.categorias.associateBy { it.id }
        val perfilActivo = datos.perfiles.firstOrNull { it.id == datos.filtroPerfilId }
        val moneda = perfilActivo?.moneda ?: datos.perfiles.firstOrNull()?.moneda ?: MONEDA_RESPALDO

        val saldoDisponibleCentavos = datos.transacciones.sumOf { transaccion ->
            when (transaccion.tipo) {
                TipoMovimiento.INGRESO -> transaccion.montoCentavos
                TipoMovimiento.EGRESO -> -transaccion.montoCentavos
                TipoMovimiento.TRANSFERENCIA -> 0L
            }
        }

        val distribucion = calcularDistribucion(
            transacciones = datos.transacciones,
            categoriasPorId = categoriasPorId,
        )

        val items = datos.transacciones.map { transaccion ->
            val categoria = categoriasPorId[transaccion.categoriaId]
            TransaccionItemUi(
                id = transaccion.id,
                descripcion = transaccion.descripcion,
                montoCentavos = transaccion.montoCentavos,
                tipo = transaccion.tipo,
                colorHex = categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                moneda = transaccion.moneda,
            )
        }

        InicioUiState(
            mes = datos.periodo.monthValue,
            anio = datos.periodo.year,
            saldoDisponibleCentavos = saldoDisponibleCentavos,
            moneda = moneda,
            filtros = datos.perfiles.map { FiltroPerfilUi(id = it.id, nombre = it.nombre) },
            filtroPerfilId = datos.filtroPerfilId,
            distribucion = distribucion,
            transacciones = items,
            mostrarNuevoMovimiento = control.mostrarNuevoMovimiento,
            cargando = control.cargando,
            mensajeError = control.mensajeError,
            esMesActual = datos.periodo == periodoActual,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = InicioUiState(
            mes = periodoActual.monthValue,
            anio = periodoActual.year,
            cargando = true,
            esMesActual = true,
        ),
    )

    val registrosState: StateFlow<RegistrosUiState> = combine(
        transaccionRepository.observarTodas(),
        perfilesState,
        todasCategoriasState,
        perfilFiltroEfectivoFlow,
        anioRegistrosSeleccionado,
    ) { todas, perfiles, categorias, filtroPerfilId, anioSeleccionado ->
        val filtradas = if (filtroPerfilId == null) {
            todas
        } else {
            todas.filter { it.perfilId == filtroPerfilId }
        }

        val porAnio = filtradas.groupBy { it.fecha.atZone(zonaHoraria).year }
        val listaAnios = (porAnio.keys + hoy.year)
            .distinct()
            .sortedDescending()
            .map { anio ->
                val delAnio = porAnio[anio].orEmpty()
                val mesesDistintos = delAnio
                    .map { it.fecha.atZone(zonaHoraria).monthValue }
                    .distinct()
                    .size
                val totalGastos = delAnio
                    .filter { it.tipo == TipoMovimiento.EGRESO }
                    .sumOf { it.montoCentavos }
                ResumenAnioUi(
                    anio = anio,
                    cantidadMesesConMovimientos = mesesDistintos,
                    totalGastosCentavos = totalGastos,
                    esAnioActual = anio == hoy.year,
                )
            }

        val categoriasPorId = categorias.associateBy { it.id }
        val delAnioSeleccionado = anioSeleccionado?.let { porAnio[it].orEmpty() }.orEmpty()
        val egresosAnio = delAnioSeleccionado.filter { it.tipo == TipoMovimiento.EGRESO }
        val totalGastosAnio = egresosAnio.sumOf { it.montoCentavos }
        val distribucionAnio = egresosAnio
            .groupBy { it.categoriaId }
            .map { (categoriaId, grupo) ->
                val categoria = categoriasPorId[categoriaId]
                DistribucionUi(
                    etiqueta = categoria?.nombre ?: "Otros",
                    montoCentavos = grupo.sumOf { it.montoCentavos },
                    colorHex = categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                )
            }
            .sortedByDescending { it.montoCentavos }

        val mesesDelAnio = if (anioSeleccionado == null) {
            emptyList()
        } else {
            delAnioSeleccionado
                .groupBy { it.fecha.atZone(zonaHoraria).monthValue }
                .entries
                .sortedByDescending { it.key }
                .map { (mes, grupo) ->
                    ResumenMesUi(
                        mes = mes,
                        anio = anioSeleccionado,
                        totalGastosCentavos = grupo
                            .filter { it.tipo == TipoMovimiento.EGRESO }
                            .sumOf { it.montoCentavos },
                        cantidadMovimientos = grupo.size,
                    )
                }
        }

        val perfilActivoRegistros = perfiles.firstOrNull { it.id == filtroPerfilId }
        val monedaRegistros = perfilActivoRegistros?.moneda ?: perfiles.firstOrNull()?.moneda ?: MONEDA_RESPALDO

        RegistrosUiState(
            anios = listaAnios,
            anioSeleccionado = anioSeleccionado,
            totalGastosAnioCentavos = totalGastosAnio,
            distribucionAnio = distribucionAnio,
            filtros = perfiles.map { FiltroPerfilUi(id = it.id, nombre = it.nombre) },
            filtroPerfilId = filtroPerfilId,
            mesesDelAnio = mesesDelAnio,
            moneda = monedaRegistros,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = RegistrosUiState(
            anios = listOf(
                ResumenAnioUi(
                    anio = hoy.year,
                    cantidadMesesConMovimientos = 0,
                    totalGastosCentavos = 0L,
                    esAnioActual = true,
                ),
            ),
        ),
    )

    init {
        viewModelScope.launch {
            runCatching {
                catalogoRepository.asegurarDatosIniciales()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudieron cargar los datos iniciales"
            }
            cargando.value = false
        }

        viewModelScope.launch {
            categoriasState.collect { categorias ->
                if (!mostrarNuevoMovimiento.value) return@collect
                _nuevoMovimientoState.update { actual ->
                    val actualizadas = categorias
                        .filter { it.tipoPermitido == actual.tipo }
                        .map { categoria ->
                            EtiquetaCategoriaUi(
                                id = categoria.id,
                                nombre = categoria.nombre,
                                colorHex = categoria.colorHex,
                            )
                        }
                    val seleccion = actualizadas
                        .firstOrNull { it.id == actual.categoriaSeleccionadaId }
                        ?.id
                        ?: actualizadas.firstOrNull()?.id
                    actual.copy(
                        categorias = actualizadas,
                        categoriaSeleccionadaId = seleccion,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(perfilesState, metodosPagoState) { perfiles, metodos -> perfiles to metodos }
                .collect { (perfiles, metodos) ->
                    if (!mostrarNuevoMovimiento.value) return@collect
                    _nuevoMovimientoState.update { actual ->
                        val opcionesPerfiles = perfiles.map { OpcionCatalogoUi(it.id, it.nombre) }
                        val opcionesMetodos = metodos.map { OpcionCatalogoUi(it.id, it.nombre) }
                        actual.copy(
                            perfiles = opcionesPerfiles,
                            perfilSeleccionadoId = actual.perfilSeleccionadoId
                                ?.takeIf { id -> opcionesPerfiles.any { it.id == id } }
                                ?: opcionesPerfiles.firstOrNull()?.id,
                            metodosPago = opcionesMetodos,
                            metodoPagoSeleccionadoId = actual.metodoPagoSeleccionadoId
                                ?.takeIf { id -> opcionesMetodos.any { it.id == id } }
                                ?: opcionesMetodos.firstOrNull()?.id,
                        )
                    }
                }
        }
    }

    fun seleccionarFiltroPerfil(perfilId: UUID?) {
        sesionLocalRepository.actualizarPerfilActivo(perfilId)
    }

    fun abrirAnioRegistros(anio: Int) {
        anioRegistrosSeleccionado.value = anio
    }

    fun cerrarAnioRegistros() {
        anioRegistrosSeleccionado.value = null
    }

    fun abrirMesEnInicio(mes: Int, anio: Int) {
        periodoSeleccionado.value = YearMonth.of(anio, mes)
    }

    fun volverAMesActual() {
        periodoSeleccionado.value = periodoActual
    }

    fun exportarAExcel() {
        val exportador = exportadorExcel ?: run {
            _eventoExportacion.value = EventoExportacionUi(
                mensaje = "El exportador de Excel no está configurado",
            )
            return
        }

        viewModelScope.launch {
            val resultado = withContext(ioDispatcher) { exportador.exportar() }
            resultado.onSuccess { estado ->
                _eventoExportacion.value = when (estado) {
                    ResultadoExportacion.SinMovimientos -> EventoExportacionUi(
                        mensaje = "No hay movimientos para exportar",
                    )

                    is ResultadoExportacion.Exportado -> {
                        val etiquetaHojas = if (estado.cantidadAnios == 1) "hoja" else "hojas"
                        EventoExportacionUi(
                            mensaje = "Excel guardado en ${estado.rutaVisible} (${estado.cantidadAnios} $etiquetaHojas)",
                            uriArchivo = estado.uri,
                        )
                    }
                }
            }.onFailure { error ->
                _eventoExportacion.value = EventoExportacionUi(
                    mensaje = error.message ?: "No se pudo exportar el archivo Excel",
                )
            }
        }
    }

    fun importarDesdeExcel(uriArchivo: String) {
        val importador = importadorExcel ?: run {
            _eventoExportacion.value = EventoExportacionUi(
                mensaje = "El importador de Excel no está configurado",
            )
            return
        }

        viewModelScope.launch {
            val resultado = withContext(ioDispatcher) { importador.importar(uriArchivo) }
            resultado.onSuccess { estado ->
                val mensaje = when (estado) {
                    ResultadoImportacion.SinMovimientos ->
                        "El archivo Excel no contiene movimientos válidos para importar"

                    is ResultadoImportacion.Importado -> {
                        if (estado.cantidadImportados == 0 && estado.cantidadOmitidosDuplicados > 0) {
                            "No había movimientos nuevos (${estado.cantidadOmitidosDuplicados} ya registrados)"
                        } else {
                            val etiqueta = if (estado.cantidadImportados == 1) "movimiento" else "movimientos"
                            val detalles = buildList {
                                if (estado.cantidadOmitidosDuplicados > 0) {
                                    add("${estado.cantidadOmitidosDuplicados} omitidos por duplicado")
                                }
                                if (estado.cantidadFilasInvalidas > 0) {
                                    add("${estado.cantidadFilasInvalidas} filas inválidas")
                                }
                            }
                            if (detalles.isEmpty()) {
                                "Se importaron ${estado.cantidadImportados} $etiqueta"
                            } else {
                                "Se importaron ${estado.cantidadImportados} $etiqueta (${detalles.joinToString(", ")})"
                            }
                        }
                    }
                }
                _eventoExportacion.value = EventoExportacionUi(
                    mensaje = mensaje,
                    uriArchivo = null,
                )
            }.onFailure { error ->
                _eventoExportacion.value = EventoExportacionUi(
                    mensaje = error.message ?: "No se pudo importar el archivo Excel",
                )
            }
        }
    }

    fun consumirEventoExportacion() {
        _eventoExportacion.value = null
    }

    fun abrirDetalleTransaccion(transaccionId: UUID) {
        transaccionDetalleId.value = transaccionId
    }

    fun cerrarDetalleTransaccion() {
        transaccionDetalleId.value = null
    }

    fun abrirEditarMovimiento() {
        val transaccion = transaccionDetalleActual.value ?: return
        transaccionEnEdicion = transaccion
        val categoriasUi = obtenerCategoriasUi(transaccion.tipo)
        val categoriaSeleccionadaId = categoriasUi
            .firstOrNull { it.id == transaccion.categoriaId }
            ?.id
            ?: categoriasUi.firstOrNull()?.id
        val opcionesPerfiles = perfilesState.value.map { OpcionCatalogoUi(it.id, it.nombre) }
        val opcionesMetodos = metodosPagoState.value.map { OpcionCatalogoUi(it.id, it.nombre) }

        _nuevoMovimientoState.value = NuevoMovimientoUiState(
            montoTexto = formatearCentavosParaEntrada(transaccion.montoCentavos),
            tipo = transaccion.tipo,
            categorias = categoriasUi,
            categoriaSeleccionadaId = categoriaSeleccionadaId,
            descripcion = transaccion.descripcion,
            transaccionEditandoId = transaccion.id,
            fechaSeleccionada = transaccion.fecha.atZone(zonaHoraria).toLocalDate(),
            perfiles = opcionesPerfiles,
            perfilSeleccionadoId = transaccion.perfilId
                .takeIf { id -> opcionesPerfiles.any { it.id == id } }
                ?: opcionesPerfiles.firstOrNull()?.id,
            metodosPago = opcionesMetodos,
            metodoPagoSeleccionadoId = transaccion.metodoPagoId
                .takeIf { id -> opcionesMetodos.any { it.id == id } }
                ?: opcionesMetodos.firstOrNull()?.id,
            rutaComprobante = transaccion.rutaComprobante,
            tieneComprobanteAdjunto = transaccion.rutaComprobante != null,
            moneda = transaccion.moneda,
        )
        mostrarNuevoMovimiento.value = true
    }

    fun abrirNuevoMovimiento() {
        transaccionEnEdicion = null
        val tipoInicial = TipoMovimiento.EGRESO
        val categoriasUi = obtenerCategoriasUi(tipoInicial)
        val opcionesPerfiles = perfilesState.value.map { OpcionCatalogoUi(it.id, it.nombre) }
        val opcionesMetodos = metodosPagoState.value.map { OpcionCatalogoUi(it.id, it.nombre) }
        val perfilInicialId = sesionLocalRepository.estadoSesion.value.perfilActivoId
            ?.takeIf { id -> opcionesPerfiles.any { it.id == id } }
            ?: opcionesPerfiles.firstOrNull()?.id
        val monedaInicial = perfilesState.value
            .firstOrNull { it.id == perfilInicialId }
            ?.moneda
            ?: MONEDA_RESPALDO

        _nuevoMovimientoState.value = NuevoMovimientoUiState(
            tipo = tipoInicial,
            categorias = categoriasUi,
            categoriaSeleccionadaId = categoriasUi.firstOrNull()?.id,
            fechaSeleccionada = fechaActual(),
            perfiles = opcionesPerfiles,
            perfilSeleccionadoId = perfilInicialId,
            metodosPago = opcionesMetodos,
            metodoPagoSeleccionadoId = opcionesMetodos.firstOrNull()?.id,
            moneda = monedaInicial,
        )
        mostrarNuevoMovimiento.value = true
    }

    fun cerrarNuevoMovimiento() {
        mostrarNuevoMovimiento.value = false
        transaccionEnEdicion = null
    }

    fun cambiarMonto(monto: String) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(montoTexto = monto, mensajeAviso = null)
        }
    }

    fun cambiarTipo(tipo: TipoMovimiento) {
        val categoriasUi = obtenerCategoriasUi(tipo)
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                tipo = tipo,
                categorias = categoriasUi,
                categoriaSeleccionadaId = categoriasUi.firstOrNull()?.id,
                mensajeAviso = null,
            )
        }
    }

    fun seleccionarCategoria(categoriaId: UUID) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(categoriaSeleccionadaId = categoriaId, mensajeAviso = null)
        }
    }

    fun cambiarFechaMovimiento(fecha: LocalDate) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(fechaSeleccionada = fecha, mensajeAviso = null)
        }
    }

    fun seleccionarPerfilMovimiento(perfilId: UUID) {
        val monedaPerfil = perfilesState.value.firstOrNull { it.id == perfilId }?.moneda ?: MONEDA_RESPALDO
        _nuevoMovimientoState.update { actual ->
            actual.copy(perfilSeleccionadoId = perfilId, moneda = monedaPerfil, mensajeAviso = null)
        }
    }

    fun seleccionarMetodoPagoMovimiento(metodoPagoId: UUID) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(metodoPagoSeleccionadoId = metodoPagoId, mensajeAviso = null)
        }
    }

    fun abrirGestionCategorias() {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                mostrarGestionCategorias = true,
                errorGestionCategorias = null,
            )
        }
    }

    fun cerrarGestionCategorias() {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                mostrarGestionCategorias = false,
                errorGestionCategorias = null,
            )
        }
    }

    fun abrirDialogoNuevaCategoria() {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                categoriaEnEdicion = null,
                mostrarDialogoNuevaCategoria = true,
                errorNuevaCategoria = null,
            )
        }
    }

    fun abrirEditarCategoria(categoria: EtiquetaCategoriaUi) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                categoriaEnEdicion = categoria,
                mostrarDialogoNuevaCategoria = true,
                mostrarGestionCategorias = false,
                errorNuevaCategoria = null,
                errorGestionCategorias = null,
            )
        }
    }

    fun cerrarDialogoNuevaCategoria() {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                categoriaEnEdicion = null,
                mostrarDialogoNuevaCategoria = false,
                errorNuevaCategoria = null,
            )
        }
    }

    fun crearCategoriaPersonalizada(nombre: String, colorHex: String) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            _nuevoMovimientoState.update {
                it.copy(errorNuevaCategoria = "Ingresa un nombre para la categoría")
            }
            return
        }

        val tipoActual = _nuevoMovimientoState.value.tipo
        val yaExiste = categoriasState.value.any { categoria ->
            categoria.tipoPermitido == tipoActual &&
                categoria.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (yaExiste) {
            _nuevoMovimientoState.update {
                it.copy(errorNuevaCategoria = "Ya existe una categoría con ese nombre")
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                val nueva = Categoria(
                    nombre = nombreLimpio,
                    tipoPermitido = tipoActual,
                    colorHex = colorHex,
                )
                catalogoRepository.guardarCategoria(nueva)
                nueva
            }.onSuccess { nueva ->
                val actualizadas = (
                    categoriasState.value.filter { it.tipoPermitido == tipoActual } + nueva
                    )
                    .distinctBy { it.id }
                    .sortedBy { it.nombre.lowercase() }
                    .map { categoria ->
                        EtiquetaCategoriaUi(
                            id = categoria.id,
                            nombre = categoria.nombre,
                            colorHex = categoria.colorHex,
                        )
                    }

                _nuevoMovimientoState.update { actual ->
                    actual.copy(
                        categorias = actualizadas,
                        categoriaSeleccionadaId = nueva.id,
                        categoriaEnEdicion = null,
                        mostrarDialogoNuevaCategoria = false,
                        errorNuevaCategoria = null,
                        mensajeAviso = null,
                    )
                }
            }.onFailure { error ->
                _nuevoMovimientoState.update {
                    it.copy(
                        errorNuevaCategoria = error.message ?: "No se pudo crear la categoría",
                    )
                }
            }
        }
    }

    fun guardarCategoriaEditada(id: UUID, nombre: String, colorHex: String) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            _nuevoMovimientoState.update {
                it.copy(errorNuevaCategoria = "Ingresa un nombre para la categoría")
            }
            return
        }

        val tipoActual = _nuevoMovimientoState.value.tipo
        val yaExiste = categoriasState.value.any { categoria ->
            categoria.id != id &&
                categoria.tipoPermitido == tipoActual &&
                categoria.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (yaExiste) {
            _nuevoMovimientoState.update {
                it.copy(errorNuevaCategoria = "Ya existe una categoría con ese nombre")
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                val editada = Categoria(
                    id = id,
                    nombre = nombreLimpio,
                    tipoPermitido = tipoActual,
                    colorHex = colorHex,
                )
                catalogoRepository.guardarCategoria(editada)
                editada
            }.onSuccess { editada ->
                val actualizadas = categoriasState.value
                    .filter { it.tipoPermitido == tipoActual && it.id != id }
                    .plus(editada)
                    .sortedBy { it.nombre.lowercase() }
                    .map { EtiquetaCategoriaUi(it.id, it.nombre, it.colorHex) }

                _nuevoMovimientoState.update { actual ->
                    actual.copy(
                        categorias = actualizadas,
                        categoriaSeleccionadaId = editada.id,
                        categoriaEnEdicion = null,
                        mostrarDialogoNuevaCategoria = false,
                        errorNuevaCategoria = null,
                    )
                }
            }.onFailure { error ->
                _nuevoMovimientoState.update {
                    it.copy(
                        errorNuevaCategoria = error.message ?: "No se pudo actualizar la categoría",
                    )
                }
            }
        }
    }

    fun eliminarCategoriaPersonalizada(id: UUID) {
        val tipoActual = _nuevoMovimientoState.value.tipo
        val activasDelTipo = categoriasState.value.filter { it.tipoPermitido == tipoActual }
        if (activasDelTipo.size <= 1) {
            _nuevoMovimientoState.update {
                it.copy(
                    errorGestionCategorias = "Debe quedar al menos una categoría disponible",
                    errorNuevaCategoria = "Debe quedar al menos una categoría disponible",
                )
            }
            return
        }

        viewModelScope.launch {
            runCatching {
                catalogoRepository.eliminarCategoria(id)
            }.onSuccess {
                val restantes = activasDelTipo
                    .filterNot { it.id == id }
                    .sortedBy { it.nombre.lowercase() }
                    .map { EtiquetaCategoriaUi(it.id, it.nombre, it.colorHex) }

                _nuevoMovimientoState.update { actual ->
                    val seleccion = if (actual.categoriaSeleccionadaId == id) {
                        restantes.firstOrNull()?.id
                    } else {
                        actual.categoriaSeleccionadaId
                    }
                    val editabaEsta = actual.categoriaEnEdicion?.id == id
                    actual.copy(
                        categorias = restantes,
                        categoriaSeleccionadaId = seleccion,
                        categoriaEnEdicion = if (editabaEsta) null else actual.categoriaEnEdicion,
                        mostrarDialogoNuevaCategoria = if (editabaEsta) false else actual.mostrarDialogoNuevaCategoria,
                        errorGestionCategorias = null,
                        errorNuevaCategoria = null,
                    )
                }
            }.onFailure { error ->
                _nuevoMovimientoState.update {
                    it.copy(
                        errorGestionCategorias = error.message ?: "No se pudo eliminar la categoría",
                        errorNuevaCategoria = error.message ?: "No se pudo eliminar la categoría",
                    )
                }
            }
        }
    }

    fun cambiarDescripcion(descripcion: String) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(descripcion = descripcion, mensajeAviso = null)
        }
    }

    fun mostrarAviso(mensaje: String) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(mensajeAviso = mensaje)
        }
    }

    fun actualizarEscuchandoVoz(escuchando: Boolean) {
        _nuevoMovimientoState.update { actual ->
            actual.copy(
                escuchandoVoz = escuchando,
                mensajeAviso = if (escuchando) {
                    "Escuchando... di por ejemplo: gasté 50.000 en mercado"
                } else {
                    actual.mensajeAviso
                },
            )
        }
    }

    fun procesarEntradaVoz(transcripcion: String) {
        val analisis = parserTextoVoz.analizar(
            transcripcion = transcripcion,
            categorias = categoriasState.value,
            hoy = fechaActual(),
            perfiles = perfilesState.value,
            metodosPago = metodosPagoState.value,
        ) ?: run {
            _nuevoMovimientoState.update {
                it.copy(
                    escuchandoVoz = false,
                    mensajeAviso = "No se reconoció texto. Intenta de nuevo.",
                )
            }
            return
        }

        borradorVozRepository?.let { repo ->
            viewModelScope.launch {
                runCatching { repo.guardar(analisis.borrador) }
            }
        }

        aplicarAnalisisAlFormulario(
            analisis = analisis,
            mensajeExito = "Borrador por voz detectado. Revisa y guarda.",
            escuchandoVoz = false,
        )
    }

    fun procesarComprobanteDesdeUri(uriString: String) {
        val almacenamiento = almacenamientoComprobantes ?: run {
            mostrarAviso("El almacenamiento de comprobantes no está configurado")
            return
        }

        _nuevoMovimientoState.update {
            it.copy(procesandoComprobante = true, mensajeAviso = "Escaneando comprobante...")
        }

        viewModelScope.launch {
            val rutaResult = withContext(ioDispatcher) {
                almacenamiento.guardarDesdeUri(uriString)
            }
            val rutaGuardada = rutaResult.getOrElse { error ->
                _nuevoMovimientoState.update {
                    it.copy(
                        procesandoComprobante = false,
                        mensajeAviso = error.message ?: "No se pudo guardar la foto del comprobante",
                    )
                }
                return@launch
            }

            val ocr = reconocedorOcr
            if (ocr == null) {
                _nuevoMovimientoState.update {
                    it.copy(
                        rutaComprobante = rutaGuardada,
                        tieneComprobanteAdjunto = true,
                        procesandoComprobante = false,
                        mensajeAviso = "Comprobante adjunto. Completa los datos manualmente.",
                    )
                }
                return@launch
            }

            val textoOcr = withContext(ioDispatcher) { ocr.extraerTexto(rutaGuardada) }
                .getOrDefault("")
            procesarComprobanteTextoDirecto(rutaGuardada = rutaGuardada, textoOcr = textoOcr)
        }
    }

    fun procesarComprobanteTextoDirecto(rutaGuardada: String, textoOcr: String) {
        val analisis = parserReciboOcr.analizar(
            textoOcr = textoOcr,
            categorias = categoriasState.value,
        )

        if (analisis == null) {
            _nuevoMovimientoState.update {
                it.copy(
                    rutaComprobante = rutaGuardada,
                    tieneComprobanteAdjunto = true,
                    procesandoComprobante = false,
                    mensajeAviso = "Comprobante adjunto (no se detectó texto legible).",
                )
            }
            return
        }

        _nuevoMovimientoState.update {
            it.copy(
                rutaComprobante = rutaGuardada,
                tieneComprobanteAdjunto = true,
                procesandoComprobante = false,
            )
        }

        val mensaje = if (analisis.borrador.montoSugeridoCentavos != null) {
            "Comprobante escaneado. Revisa y guarda."
        } else {
            "Comprobante adjunto. Verifica el monto antes de guardar."
        }
        aplicarAnalisisAlFormulario(
            analisis = analisis,
            mensajeExito = mensaje,
            escuchandoVoz = false,
        )
    }

    fun quitarComprobanteAdjunto() {
        _nuevoMovimientoState.update {
            it.copy(
                rutaComprobante = null,
                tieneComprobanteAdjunto = false,
            )
        }
    }

    private fun aplicarAnalisisAlFormulario(
        analisis: ResultadoAnalisisEntrada,
        mensajeExito: String,
        escuchandoVoz: Boolean,
    ) {
        _nuevoMovimientoState.update { actual ->
            val tipoFinal = analisis.borrador.tipoSugerido ?: actual.tipo
            val categoriasTipo = obtenerCategoriasUi(tipoFinal)
            val categoriaIdFinal = analisis.borrador.categoriaSugeridaId
                ?.takeIf { id -> categoriasTipo.any { it.id == id } }
                ?: actual.categoriaSeleccionadaId?.takeIf { id -> categoriasTipo.any { it.id == id } }
                ?: categoriasTipo.firstOrNull()?.id
            val montoFinal = analisis.borrador.montoSugeridoCentavos
                ?.let(::formatearCentavosParaEntrada)
                ?: actual.montoTexto
            val descripcionFinal = analisis.descripcionSugerida.ifBlank { actual.descripcion }
            val perfilIdFinal = analisis.perfilSugeridoId
                ?.takeIf { id -> perfilesState.value.any { it.id == id } }
                ?: actual.perfilSeleccionadoId
            val monedaFinal = perfilesState.value
                .firstOrNull { it.id == perfilIdFinal }
                ?.moneda
                ?: actual.moneda
            val metodoPagoIdFinal = analisis.metodoPagoSugeridoId
                ?.takeIf { id -> metodosPagoState.value.any { it.id == id } }
                ?: actual.metodoPagoSeleccionadoId

            actual.copy(
                tipo = tipoFinal,
                categorias = categoriasTipo,
                categoriaSeleccionadaId = categoriaIdFinal,
                montoTexto = montoFinal,
                descripcion = descripcionFinal,
                fechaSeleccionada = analisis.fechaSugerida ?: actual.fechaSeleccionada,
                perfilSeleccionadoId = perfilIdFinal,
                moneda = monedaFinal,
                metodoPagoSeleccionadoId = metodoPagoIdFinal,
                escuchandoVoz = escuchandoVoz,
                procesandoComprobante = false,
                mensajeAviso = mensajeExito,
            )
        }
    }

    fun guardarNuevoMovimiento() {
        val formulario = _nuevoMovimientoState.value
        val montoCentavos = formulario.montoCentavos ?: return
        val categoriaId = formulario.categoriaSeleccionadaId ?: return
        val descripcion = formulario.descripcion.trim()
        if (descripcion.isEmpty()) return

        val perfiles = perfilesState.value
        val edicion = transaccionEnEdicion?.takeIf { it.id == formulario.transaccionEditandoId }
        val perfil = perfiles.firstOrNull { it.id == formulario.perfilSeleccionadoId }
            ?: perfiles.firstOrNull { it.id == sesionLocalRepository.estadoSesion.value.perfilActivoId }
            ?: perfiles.firstOrNull()
            ?: run {
                _nuevoMovimientoState.update {
                    it.copy(mensajeAviso = "No hay un perfil disponible para guardar el movimiento")
                }
                return
            }

        val metodoPago: MetodoPago = metodosPagoState.value
            .firstOrNull { it.id == formulario.metodoPagoSeleccionadoId }
            ?: metodosPagoState.value.firstOrNull()
            ?: run {
                _nuevoMovimientoState.update {
                    it.copy(mensajeAviso = "No hay un método de pago disponible para guardar el movimiento")
                }
                return
            }

        val transaccion = if (edicion != null) {
            val fechaOriginalLocal = edicion.fecha.atZone(zonaHoraria)
            val fechaElegida = formulario.fechaSeleccionada
            val nuevaFecha = if (fechaElegida == null || fechaElegida == fechaOriginalLocal.toLocalDate()) {
                edicion.fecha
            } else {
                fechaElegida.atTime(fechaOriginalLocal.toLocalTime()).atZone(zonaHoraria).toInstant()
            }
            edicion.copy(
                descripcion = descripcion,
                montoCentavos = montoCentavos,
                tipo = formulario.tipo,
                fecha = nuevaFecha,
                moneda = perfil.moneda,
                categoriaId = categoriaId,
                perfilId = perfil.id,
                metodoPagoId = metodoPago.id,
                rutaComprobante = formulario.rutaComprobante,
            )
        } else {
            val fechaElegida = formulario.fechaSeleccionada
            val fechaFinal = if (fechaElegida == null || fechaElegida == fechaActual()) {
                Instant.now()
            } else {
                fechaElegida.atTime(LocalTime.NOON).atZone(zonaHoraria).toInstant()
            }
            Transaccion(
                descripcion = descripcion,
                montoCentavos = montoCentavos,
                tipo = formulario.tipo,
                fecha = fechaFinal,
                moneda = perfil.moneda,
                categoriaId = categoriaId,
                perfilId = perfil.id,
                metodoPagoId = metodoPago.id,
                rutaComprobante = formulario.rutaComprobante,
            )
        }

        viewModelScope.launch {
            runCatching {
                transaccionRepository.guardar(transaccion)
            }.onSuccess {
                mostrarNuevoMovimiento.value = false
                transaccionEnEdicion = null
                mensajeError.value = null
            }.onFailure { error ->
                _nuevoMovimientoState.update {
                    it.copy(mensajeAviso = error.message ?: "No se pudo guardar el movimiento")
                }
            }
        }
    }

    fun eliminarTransaccion(id: UUID) {
        viewModelScope.launch {
            runCatching {
                transaccionRepository.eliminar(id)
            }.onSuccess {
                if (transaccionDetalleId.value == id) {
                    transaccionDetalleId.value = null
                }
                mensajeError.value = null
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo eliminar el movimiento"
            }
        }
    }

    private fun obtenerCategoriasUi(tipo: TipoMovimiento): List<EtiquetaCategoriaUi> {
        return categoriasState.value
            .filter { it.tipoPermitido == tipo }
            .map { categoria ->
                EtiquetaCategoriaUi(
                    id = categoria.id,
                    nombre = categoria.nombre,
                    colorHex = categoria.colorHex,
                )
            }
    }

    private fun calcularDistribucion(
        transacciones: List<Transaccion>,
        categoriasPorId: Map<UUID, Categoria>,
    ): List<DistribucionUi> {
        val egresos = transacciones.filter { it.tipo == TipoMovimiento.EGRESO }
        val base = if (egresos.isNotEmpty()) {
            egresos
        } else {
            transacciones.filter { it.tipo == TipoMovimiento.INGRESO }
        }
        if (base.isEmpty()) return emptyList()

        return base
            .groupBy { it.categoriaId }
            .map { (categoriaId, grupo) ->
                val categoria = categoriasPorId[categoriaId]
                DistribucionUi(
                    etiqueta = categoria?.nombre ?: "Otros",
                    montoCentavos = grupo.sumOf { it.montoCentavos },
                    colorHex = categoria?.colorHex ?: COLOR_RESPALDO_HEX,
                )
            }
            .sortedByDescending { it.montoCentavos }
    }

    companion object {
        private const val MONEDA_RESPALDO = "COP"
        private const val COLOR_RESPALDO_HEX = "#4FB3BF"

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(InicioViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return InicioViewModel(
                        transaccionRepository = container.transaccionRepository,
                        catalogoRepository = container.catalogoRepository,
                        sesionLocalRepository = container.sesionLocalRepository,
                        exportadorExcel = container.exportadorExcel,
                        importadorExcel = container.importadorExcel,
                        borradorVozRepository = container.borradorVozRepository,
                        almacenamientoComprobantes = container.almacenamientoComprobantes,
                        reconocedorOcr = container.reconocedorOcr,
                        parserTextoVoz = container.parserTextoVoz,
                        parserReciboOcr = container.parserReciboOcr,
                    ) as T
                }
            }
    }
}
