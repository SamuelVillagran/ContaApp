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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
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
import com.contaapp.core.ui.components.IconoGraficas
import com.contaapp.core.ui.components.IconoMetas
import com.contaapp.core.ui.components.SeccionProximamenteScreen
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.feature.transactions.ui.DetalleTransaccionScreen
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
    val viewModel: InicioViewModel = viewModel(
        factory = InicioViewModel.factory(application.container),
    )

    val inicioState by viewModel.inicioState.collectAsStateWithLifecycle()
    val registrosState by viewModel.registrosState.collectAsStateWithLifecycle()
    val detalleState by viewModel.detalleState.collectAsStateWithLifecycle()
    val nuevoMovimientoState by viewModel.nuevoMovimientoState.collectAsStateWithLifecycle()
    val eventoExportacion by viewModel.eventoExportacion.collectAsStateWithLifecycle()

    val anioActual = remember { LocalDate.now().year }
    val rutaExportaciones = application.container.almacenamientoExportacion.rutaCarpetaVisible
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var destinoActual by rememberSaveable { mutableStateOf(DestinoMenu.INICIO) }

    val abrirMenu: () -> Unit = { scope.launch { drawerState.open() } }
    val mostrarAvisoTemporal: (String) -> Unit = { mensaje ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mensaje)
        }
    }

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
        viewModel.consumirEventoExportacion()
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
                        DestinoMenu.INICIO -> viewModel.volverAMesActual()
                        DestinoMenu.REGISTROS -> viewModel.cerrarAnioRegistros()
                        else -> Unit
                    }
                    destinoActual = destino
                    scope.launch { drawerState.close() }
                },
                onExportarExcel = {
                    scope.launch { drawerState.close() }
                    viewModel.exportarAExcel()
                },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }

            if (detalleActual != null) {
                BackHandler(enabled = !drawerState.isOpen, onBack = viewModel::cerrarDetalleTransaccion)
                DetalleTransaccionScreen(
                    state = detalleActual,
                    onVolver = viewModel::cerrarDetalleTransaccion,
                    onEditar = viewModel::abrirEditarMovimiento,
                    onConfirmarEliminar = { viewModel.eliminarTransaccion(detalleActual.id) },
                )
            } else {
                when (destinoActual) {
                    DestinoMenu.INICIO -> {
                        BackHandler(enabled = !drawerState.isOpen && !inicioState.esMesActual) {
                            viewModel.volverAMesActual()
                        }
                        InicioScreen(
                            state = inicioState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = {
                                mostrarAvisoTemporal("La gestión de perfiles estará disponible próximamente")
                            },
                            onSeleccionarFiltro = viewModel::seleccionarFiltroPerfil,
                            onSeleccionarTransaccion = viewModel::abrirDetalleTransaccion,
                            onAbrirNuevoMovimiento = viewModel::abrirNuevoMovimiento,
                        )
                    }

                    DestinoMenu.REGISTROS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            if (registrosState.anioSeleccionado != null) {
                                viewModel.cerrarAnioRegistros()
                            } else {
                                destinoActual = DestinoMenu.INICIO
                            }
                        }
                        RegistrosScreen(
                            state = registrosState,
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = {
                                mostrarAvisoTemporal("La gestión de perfiles estará disponible próximamente")
                            },
                            onSeleccionarAnio = viewModel::abrirAnioRegistros,
                            onVolverAListaAnios = viewModel::cerrarAnioRegistros,
                            onSeleccionarFiltro = viewModel::seleccionarFiltroPerfil,
                            onSeleccionarMes = { mes, anio ->
                                viewModel.abrirMesEnInicio(mes = mes, anio = anio)
                                destinoActual = DestinoMenu.INICIO
                            },
                        )
                    }

                    DestinoMenu.GRAFICAS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        SeccionProximamenteScreen(
                            titulo = "Gráficas",
                            subtitulo = "Gráficas de gastos e ingresos por categoría",
                            icono = { color, mod -> IconoGraficas(color = color, modifier = mod) },
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = {
                                mostrarAvisoTemporal("La gestión de perfiles estará disponible próximamente")
                            },
                        )
                    }

                    DestinoMenu.AHORRO_METAS -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        SeccionProximamenteScreen(
                            titulo = "Ahorro y metas",
                            subtitulo = "Presupuestos mensuales y metas de ahorro",
                            icono = { color, mod -> IconoMetas(color = color, modifier = mod) },
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = {
                                mostrarAvisoTemporal("La gestión de perfiles estará disponible próximamente")
                            },
                        )
                    }

                    DestinoMenu.CONFIGURACION -> {
                        BackHandler(enabled = !drawerState.isOpen) {
                            destinoActual = DestinoMenu.INICIO
                        }
                        SeccionProximamenteScreen(
                            titulo = "Configuración",
                            subtitulo = "Perfiles, moneda, vinculación con Google y exportaciones en $rutaExportaciones",
                            icono = { color, mod ->
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = mod,
                                )
                            },
                            onAbrirMenu = abrirMenu,
                            onAbrirPerfil = {
                                mostrarAvisoTemporal("La gestión de perfiles estará disponible próximamente")
                            },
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
            onCerrar = viewModel::cerrarNuevoMovimiento,
            onCambiarMonto = viewModel::cambiarMonto,
            onCambiarTipo = viewModel::cambiarTipo,
            onSeleccionarCategoria = viewModel::seleccionarCategoria,
            onCambiarDescripcion = viewModel::cambiarDescripcion,
            onAdjuntarComprobante = {
                viewModel.mostrarAviso("Adjuntar comprobante estará disponible próximamente")
            },
            onEntradaVoz = {
                viewModel.mostrarAviso("Entrada por voz estará disponible próximamente")
            },
            onGuardar = viewModel::guardarNuevoMovimiento,
            onAbrirNuevaCategoria = viewModel::abrirDialogoNuevaCategoria,
            onCerrarNuevaCategoria = viewModel::cerrarDialogoNuevaCategoria,
            onCrearCategoria = viewModel::crearCategoriaPersonalizada,
        )
    }
}
