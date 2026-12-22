package com.contaapp

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contaapp.core.data.export.GeneradorExcelXlsx
import com.contaapp.core.ui.components.ContenidoMenuLateral
import com.contaapp.core.ui.components.DestinoMenu
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.feature.budgets.ui.PresupuestosScreen
import com.contaapp.feature.budgets.ui.PresupuestosViewModel
import com.contaapp.feature.settings.ui.ConfiguracionScreen
import com.contaapp.feature.settings.ui.ConfiguracionViewModel
import com.contaapp.feature.transactions.ui.DetalleTransaccionScreen
import com.contaapp.feature.transactions.ui.GraficasScreen
import com.contaapp.feature.transactions.ui.GraficasViewModel
import com.contaapp.feature.transactions.ui.InicioScreen
import com.contaapp.feature.transactions.ui.InicioViewModel
import com.contaapp.feature.transactions.ui.NuevoMovimientoSheet
import com.contaapp.feature.transactions.ui.RegistrosScreen
import java.time.LocalDate
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            ContaAppTheme {
                ContaAppRoot()
            }
        }
    }
}

@Composable
private fun ContaAppRoot() {
    val contexto = LocalContext.current
    val application = contexto.applicationContext as ContaAppApplication
    val container = application.container

    val inicioViewModel: InicioViewModel = viewModel(factory = InicioViewModel.factory(container))
    val graficasViewModel: GraficasViewModel = viewModel(factory = GraficasViewModel.factory(container))
    val presupuestosViewModel: PresupuestosViewModel = viewModel(factory = PresupuestosViewModel.factory(container))
    val configuracionViewModel: ConfiguracionViewModel = viewModel(factory = ConfiguracionViewModel.factory(container))

    val inicioState by inicioViewModel.inicioState.collectAsStateWithLifecycle()
    val registrosState by inicioViewModel.registrosState.collectAsStateWithLifecycle()
    val detalleState by inicioViewModel.detalleState.collectAsStateWithLifecycle()
    val nuevoMovimientoState by inicioViewModel.nuevoMovimientoState.collectAsStateWithLifecycle()
    val eventoExportacion by inicioViewModel.eventoExportacion.collectAsStateWithLifecycle()
    val graficasState by graficasViewModel.graficasState.collectAsStateWithLifecycle()
    val presupuestosState by presupuestosViewModel.presupuestosState.collectAsStateWithLifecycle()
    val configuracionState by configuracionViewModel.configuracionState.collectAsStateWithLifecycle()

    val anioActual = remember { LocalDate.now().year }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var destinoActual by rememberSaveable { mutableStateOf(DestinoMenu.INICIO) }

    val abrirMenu: () -> Unit = { scope.launch { drawerState.open() } }
    val abrirConfiguracion: () -> Unit = { destinoActual = DestinoMenu.CONFIGURACION }

    LaunchedEffect(eventoExportacion) {
        val evento = eventoExportacion ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val accion = snackbarHostState.showSnackbar(
            message = evento.mensaje,
            actionLabel = if (evento.uriArchivo != null) "Abrir" else null,
            duration = SnackbarDuration.Long,
        )
        if (accion == SnackbarResult.ActionPerformed && evento.uriArchivo != null) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(evento.uriArchivo), GeneradorExcelXlsx.MIME_TYPE_XLSX)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                contexto.startActivity(intent)
            }.onFailure {
                snackbarHostState.showSnackbar("No se encontró una app para abrir archivos Excel")
            }
        }
        inicioViewModel.consumirEventoExportacion()
    }

    val detalleActual = detalleState
    val enSubVistaRegistros = destinoActual == DestinoMenu.REGISTROS &&
        registrosState.anioSeleccionado != null
    val gestosDrawerHabilitados = detalleActual == null && !enSubVistaRegistros

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gestosDrawerHabilitados,
        drawerContent = {
            ContenidoMenuLateral(
                anioActual = anioActual,
                destinoActual = destinoActual,
                onSeleccionarDestino = { destino ->
                    when (destino) {
                        DestinoMenu.INICIO -> inicioViewModel.volverAMesActual()
                        DestinoMenu.REGISTROS -> inicioViewModel.cerrarAnioRegistros()
                        else -> Unit
                    }
                    destinoActual = destino
                    scope.launch { drawerState.close() }
                },
                onExportarExcel = {
                    scope.launch { drawerState.close() }
                    inicioViewModel.exportarAExcel()
                },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }

            if (detalleActual != null) {
                BackHandler(enabled = !drawerState.isOpen, onBack = inicioViewModel::cerrarDetalleTransaccion)
                DetalleTransaccionScreen(
                    state = detalleActual,
                    onVolver = inicioViewModel::cerrarDetalleTransaccion,
                    onEditar = inicioViewModel::abrirEditarMovimiento,
                    onConfirmarEliminar = { inicioViewModel.eliminarTransaccion(detalleActual.id) },
                )
            } else {
                when (destinoActual) {
                    DestinoMenu.INICIO -> {
                        BackHandler(enabled = !drawerState.isOpen && !inicioState.esMesActual) {
                            inicioViewModel.volverAMesActual()
                        }
                        InicioScreen(
                            state = inicioState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = abrirConfiguracion,
                            onSeleccionarFiltro = inicioViewModel::seleccionarFiltroPerfil,
                            onSeleccionarTransaccion = inicioViewModel::abrirDetalleTransaccion,
                            onAbrirNuevoMovimiento = inicioViewModel::abrirNuevoMovimiento,
                        )
                    }

                    DestinoMenu.REGISTROS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            if (registrosState.anioSeleccionado != null) {
                                inicioViewModel.cerrarAnioRegistros()
                            } else {
                                destinoActual = DestinoMenu.INICIO
                            }
                        }
                        RegistrosScreen(
                            state = registrosState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = abrirConfiguracion,
                            onSeleccionarAnio = inicioViewModel::abrirAnioRegistros,
                            onVolverAListaAnios = inicioViewModel::cerrarAnioRegistros,
                            onSeleccionarFiltro = inicioViewModel::seleccionarFiltroPerfil,
                            onSeleccionarMes = { mes, anio ->
                                inicioViewModel.abrirMesEnInicio(mes = mes, anio = anio)
                                destinoActual = DestinoMenu.INICIO
                            },
                        )
                    }

                    DestinoMenu.GRAFICAS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        GraficasScreen(
                            state = graficasState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = abrirConfiguracion,
                            onSeleccionarAnio = graficasViewModel::seleccionarAnio,
                            onSeleccionarFiltro = graficasViewModel::seleccionarFiltroPerfil,
                            onSeleccionarTipoDesglose = graficasViewModel::seleccionarTipoDesglose,
                        )
                    }

                    DestinoMenu.AHORRO_METAS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        PresupuestosScreen(
                            state = presupuestosState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = abrirConfiguracion,
                            onMesAnterior = presupuestosViewModel::mesAnterior,
                            onMesSiguiente = presupuestosViewModel::mesSiguiente,
                            onSeleccionarFiltro = presupuestosViewModel::seleccionarFiltroPerfil,
                            onAbrirNuevo = presupuestosViewModel::abrirNuevoPresupuesto,
                            onAbrirEditar = presupuestosViewModel::abrirEditarPresupuesto,
                            onCerrarDialogo = presupuestosViewModel::cerrarDialogoPresupuesto,
                            onGuardarPresupuesto = presupuestosViewModel::guardarPresupuesto,
                            onEliminarPresupuesto = presupuestosViewModel::eliminarPresupuesto,
                        )
                    }

                    DestinoMenu.CONFIGURACION -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        ConfiguracionScreen(
                            state = configuracionState,
                            onAbrirMenu = abrirMenu,
                            onSeleccionarPerfilActivo = configuracionViewModel::seleccionarPerfilActivo,
                            onGuardarPerfil = configuracionViewModel::guardarPerfil,
                            onEliminarPerfil = configuracionViewModel::eliminarPerfil,
                            onGuardarCategoria = configuracionViewModel::guardarCategoria,
                            onEliminarCategoria = configuracionViewModel::eliminarCategoria,
                            onGuardarMetodoPago = configuracionViewModel::guardarMetodoPago,
                            onEliminarMetodoPago = configuracionViewModel::eliminarMetodoPago,
                            onLimpiarError = configuracionViewModel::limpiarError,
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp),
            )
        }
    }

    if (inicioState.mostrarNuevoMovimiento) {
        NuevoMovimientoSheet(
            state = nuevoMovimientoState,
            onCerrar = inicioViewModel::cerrarNuevoMovimiento,
            onCambiarMonto = inicioViewModel::cambiarMonto,
            onCambiarTipo = inicioViewModel::cambiarTipo,
            onSeleccionarCategoria = inicioViewModel::seleccionarCategoria,
            onCambiarDescripcion = inicioViewModel::cambiarDescripcion,
            onAdjuntarComprobante = {
                inicioViewModel.mostrarAviso("Adjuntar comprobante estará disponible próximamente")
            },
            onEntradaVoz = {
                inicioViewModel.mostrarAviso("Entrada por voz estará disponible próximamente")
            },
            onGuardar = inicioViewModel::guardarNuevoMovimiento,
            onAbrirNuevaCategoria = inicioViewModel::abrirDialogoNuevaCategoria,
            onCerrarNuevaCategoria = inicioViewModel::cerrarDialogoNuevaCategoria,
            onCrearCategoria = inicioViewModel::crearCategoriaPersonalizada,
            onCambiarFecha = inicioViewModel::cambiarFechaMovimiento,
            onSeleccionarPerfil = inicioViewModel::seleccionarPerfilMovimiento,
            onSeleccionarMetodoPago = inicioViewModel::seleccionarMetodoPagoMovimiento,
            onAbrirGestionCategorias = inicioViewModel::abrirGestionCategorias,
            onCerrarGestionCategorias = inicioViewModel::cerrarGestionCategorias,
            onIniciarEditarCategoria = inicioViewModel::abrirEditarCategoria,
            onGuardarCategoriaEditada = inicioViewModel::guardarCategoriaEditada,
            onEliminarCategoria = inicioViewModel::eliminarCategoriaPersonalizada,
        )
    }
}
