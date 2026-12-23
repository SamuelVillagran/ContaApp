package com.contaapp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.contaapp.core.data.export.GeneradorExcelXlsx
import com.contaapp.core.ui.components.ContenidoMenuLateral
import com.contaapp.core.ui.components.DestinoMenu
import com.contaapp.core.ui.theme.AcentoTealClaro
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.feature.budgets.ui.PresupuestosScreen
import com.contaapp.feature.budgets.ui.PresupuestosViewModel
import com.contaapp.feature.settings.ui.ConfiguracionScreen
import com.contaapp.feature.settings.ui.ConfiguracionViewModel
import com.contaapp.feature.sync.data.ResultadoAutorizacionGoogle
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

    var mostrarOrigenComprobante by remember { mutableStateOf(false) }
    var uriCamaraTemporal by remember { mutableStateOf<String?>(null) }
    var ultimoTokenGoogleUsado by remember { mutableStateOf<String?>(null) }
    var reintentoTokenEnCurso by remember { mutableStateOf(false) }
    var solicitarAutorizacionGoogleRef by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val ejecutarSyncConToken: (String, String?) -> Unit = { token, correo ->
        ultimoTokenGoogleUsado = token
        configuracionViewModel.iniciarSincronizacionConToken(
            accessToken = token,
            correo = correo,
            onTokenExpirado = {
                if (!reintentoTokenEnCurso) {
                    reintentoTokenEnCurso = true
                    scope.launch {
                        container.autorizadorGoogleDrive.limpiarTokenCache(token)
                        solicitarAutorizacionGoogleRef?.invoke(false)
                    }
                } else {
                    reintentoTokenEnCurso = false
                    configuracionViewModel.reportarErrorNube(
                        "La sesión de Google expiró. Vuelve a intentar sincronizar.",
                    )
                }
            },
        )
    }

    val launcherAutorizacionGoogle = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            when (val res = container.autorizadorGoogleDrive.extraerResultadoDesdeIntent(data)) {
                is ResultadoAutorizacionGoogle.Autorizado -> {
                    reintentoTokenEnCurso = false
                    ejecutarSyncConToken(res.accessToken, res.correo)
                }

                is ResultadoAutorizacionGoogle.RequiereConsentimiento -> {
                    configuracionViewModel.reportarErrorNube(
                        "Se requiere tu autorización para acceder al respaldo en Google Drive.",
                    )
                }

                is ResultadoAutorizacionGoogle.Error -> {
                    reintentoTokenEnCurso = false
                    configuracionViewModel.reportarErrorNube(res.mensaje)
                }
            }
        } else {
            reintentoTokenEnCurso = false
            configuracionViewModel.reportarErrorNube("Autorización con Google cancelada.")
        }
    }

    val solicitarAutorizacionYSincronizar: (Boolean) -> Unit = { silencioso ->
        scope.launch {
            val correoActual = container.sesionLocalRepository.estadoSesion.value.cuentaGoogleVinculada
            when (val res = container.autorizadorGoogleDrive.solicitarAutorizacion(correoActual)) {
                is ResultadoAutorizacionGoogle.Autorizado -> {
                    reintentoTokenEnCurso = false
                    ejecutarSyncConToken(res.accessToken, res.correo)
                }

                is ResultadoAutorizacionGoogle.RequiereConsentimiento -> {
                    if (!silencioso) {
                        launcherAutorizacionGoogle.launch(
                            IntentSenderRequest.Builder(res.intentSender).build(),
                        )
                    }
                }

                is ResultadoAutorizacionGoogle.Error -> {
                    reintentoTokenEnCurso = false
                    if (!silencioso) {
                        configuracionViewModel.reportarErrorNube(res.mensaje)
                    }
                }
            }
        }
    }
    solicitarAutorizacionGoogleRef = solicitarAutorizacionYSincronizar

    LaunchedEffect(Unit) {
        if (container.sesionLocalRepository.estadoSesion.value.cuentaGoogleVinculada != null) {
            solicitarAutorizacionYSincronizar(true)
        }
    }

    LaunchedEffect(destinoActual) {
        if (destinoActual == DestinoMenu.CONFIGURACION) {
            configuracionViewModel.refrescarPendientesSync()
        }
    }

    // Reconocedor de voz nativo (Android SpeechRecognizer)
    val speechRecognizer = remember(contexto) {
        if (SpeechRecognizer.isRecognitionAvailable(contexto)) {
            SpeechRecognizer.createSpeechRecognizer(contexto)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    inicioViewModel.actualizarEscuchandoVoz(true)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    inicioViewModel.actualizarEscuchandoVoz(false)
                }

                override fun onError(error: Int) {
                    inicioViewModel.actualizarEscuchandoVoz(false)
                    val mensaje = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        -> "No se detectó voz. Intenta hablar de nuevo."
                        SpeechRecognizer.ERROR_AUDIO -> "Error al acceder al micrófono"
                        else -> "No se pudo completar el reconocimiento de voz"
                    }
                    inicioViewModel.mostrarAviso(mensaje)
                }

                override fun onResults(results: Bundle?) {
                    val coincidencias = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val texto = coincidencias?.firstOrNull().orEmpty()
                    inicioViewModel.procesarEntradaVoz(texto)
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            },
        )
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val iniciarDictadoVoz: () -> Unit = {
        if (speechRecognizer == null) {
            inicioViewModel.mostrarAviso("El reconocimiento de voz no está disponible en este dispositivo")
        } else {
            val intentVoz = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CO")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            inicioViewModel.actualizarEscuchandoVoz(true)
            speechRecognizer.startListening(intentVoz)
        }
    }

    val launcherPermisoAudio = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        if (concedido) {
            iniciarDictadoVoz()
        } else {
            inicioViewModel.mostrarAviso("Se requiere permiso de micrófono para usar entrada por voz")
        }
    }

    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            inicioViewModel.procesarComprobanteDesdeUri(uri.toString())
        }
    }

    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { exito ->
        val uriCaptura = uriCamaraTemporal
        uriCamaraTemporal = null
        if (exito && uriCaptura != null) {
            inicioViewModel.procesarComprobanteDesdeUri(uriCaptura)
        }
    }

    val launcherImportarExcel = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            inicioViewModel.importarDesdeExcel(uri.toString())
        }
    }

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
                onImportarExcel = {
                    scope.launch { drawerState.close() }
                    launcherImportarExcel.launch(
                        arrayOf(
                            GeneradorExcelXlsx.MIME_TYPE_XLSX,
                            "application/octet-stream",
                        ),
                    )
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
                            onSeleccionarTab = presupuestosViewModel::seleccionarTab,
                            onAbrirNuevaMeta = presupuestosViewModel::abrirNuevaMeta,
                            onAbrirEditarMeta = presupuestosViewModel::abrirEditarMeta,
                            onCerrarDialogoMeta = presupuestosViewModel::cerrarDialogoMeta,
                            onGuardarMeta = presupuestosViewModel::guardarMeta,
                            onAbrirAporteMeta = presupuestosViewModel::abrirAporteMeta,
                            onCerrarAporteMeta = presupuestosViewModel::cerrarAporteMeta,
                            onRegistrarAporteMeta = presupuestosViewModel::registrarAporteMeta,
                            onEliminarMeta = presupuestosViewModel::eliminarMeta,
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
                            onConectarGoogle = { solicitarAutorizacionYSincronizar(false) },
                            onSincronizarAhora = { solicitarAutorizacionYSincronizar(false) },
                            onDesvincularGoogle = {
                                scope.launch {
                                    val correo = configuracionState.cuentaGoogleVinculada
                                    ultimoTokenGoogleUsado?.let { token ->
                                        container.autorizadorGoogleDrive.limpiarTokenCache(token)
                                    }
                                    ultimoTokenGoogleUsado = null
                                    container.autorizadorGoogleDrive.revocarAcceso(correo)
                                    configuracionViewModel.desvincularCuentaGoogle()
                                }
                            },
                            onLimpiarMensajeNube = configuracionViewModel::limpiarMensajeNube,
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
            onCerrar = {
                speechRecognizer?.cancel()
                inicioViewModel.actualizarEscuchandoVoz(false)
                inicioViewModel.cerrarNuevoMovimiento()
            },
            onCambiarMonto = inicioViewModel::cambiarMonto,
            onCambiarTipo = inicioViewModel::cambiarTipo,
            onSeleccionarCategoria = inicioViewModel::seleccionarCategoria,
            onCambiarDescripcion = inicioViewModel::cambiarDescripcion,
            onAdjuntarComprobante = { mostrarOrigenComprobante = true },
            onEntradaVoz = {
                if (nuevoMovimientoState.escuchandoVoz) {
                    speechRecognizer?.stopListening()
                    inicioViewModel.actualizarEscuchandoVoz(false)
                } else {
                    val tienePermiso = ContextCompat.checkSelfPermission(
                        contexto,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (tienePermiso) {
                        iniciarDictadoVoz()
                    } else {
                        launcherPermisoAudio.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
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
            onQuitarComprobante = inicioViewModel::quitarComprobanteAdjunto,
        )
    }

    if (mostrarOrigenComprobante) {
        AlertDialog(
            onDismissRequest = { mostrarOrigenComprobante = false },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = {
                Text(text = "Escanear comprobante", fontWeight = FontWeight.SemiBold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = {
                            mostrarOrigenComprobante = false
                            container.almacenamientoComprobantes.crearArchivoTemporalCamara()
                                .onSuccess { (_, uriStr) ->
                                    uriCamaraTemporal = uriStr
                                    launcherCamara.launch(Uri.parse(uriStr))
                                }
                                .onFailure { error ->
                                    inicioViewModel.mostrarAviso(
                                        error.message ?: "No se pudo abrir la cámara",
                                    )
                                }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Tomar foto", color = AcentoTealClaro, fontWeight = FontWeight.Medium)
                    }
                    TextButton(
                        onClick = {
                            mostrarOrigenComprobante = false
                            launcherGaleria.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Elegir de la galería", color = TextoPrimario, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarOrigenComprobante = false }) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            },
        )
    }
}
