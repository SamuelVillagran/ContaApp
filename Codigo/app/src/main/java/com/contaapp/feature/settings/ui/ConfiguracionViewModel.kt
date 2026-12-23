package com.contaapp.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.contaapp.AppContainer
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.domain.repository.CatalogoRepository
import com.contaapp.core.domain.repository.SesionLocalRepository
import com.contaapp.feature.sync.domain.FuenteDatosLocalSync
import com.contaapp.feature.sync.domain.SincronizadorCuentaGoogle
import com.contaapp.feature.sync.domain.TokenExpiradoException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class EstadoNubeInterno(
    val sincronizando: Boolean = false,
    val pendientes: Int = 0,
    val mensajeEstado: String? = null,
)

class ConfiguracionViewModel(
    private val catalogoRepository: CatalogoRepository,
    private val sesionLocalRepository: SesionLocalRepository,
    rutaExportaciones: String,
    private val sincronizadorCuentaGoogle: SincronizadorCuentaGoogle? = null,
    private val fuenteDatosLocalSync: FuenteDatosLocalSync? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val perfilesState = catalogoRepository.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val categoriasState = catalogoRepository.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val metodosPagoState = catalogoRepository.observarMetodosPago()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val mensajeError = MutableStateFlow<String?>(null)
    private val sincronizandoNube = MutableStateFlow(false)
    private val cambiosPendientesSync = MutableStateFlow(0)
    private val mensajeEstadoNube = MutableStateFlow<String?>(null)

    private val estadoNubeFlow = combine(
        sincronizandoNube,
        cambiosPendientesSync,
        mensajeEstadoNube,
    ) { sincronizando, pendientes, mensaje ->
        EstadoNubeInterno(
            sincronizando = sincronizando,
            pendientes = pendientes,
            mensajeEstado = mensaje,
        )
    }

    private val sesionYMensajesFlow = combine(
        sesionLocalRepository.estadoSesion,
        mensajeError,
        estadoNubeFlow,
    ) { sesion, error, nube ->
        Triple(sesion, error, nube)
    }

    val configuracionState: StateFlow<ConfiguracionUiState> = combine(
        perfilesState,
        categoriasState,
        metodosPagoState,
        sesionYMensajesFlow,
    ) { perfiles, categorias, metodosPago, (sesion, error, nube) ->
        ConfiguracionUiState(
            perfiles = perfiles,
            perfilActivoId = sesion.perfilActivoId?.takeIf { id -> perfiles.any { it.id == id } },
            categoriasGasto = categorias.filter { it.tipoPermitido == TipoMovimiento.EGRESO },
            categoriasIngreso = categorias.filter { it.tipoPermitido == TipoMovimiento.INGRESO },
            categoriasTransferencia = categorias.filter { it.tipoPermitido == TipoMovimiento.TRANSFERENCIA },
            metodosPago = metodosPago,
            rutaExportaciones = rutaExportaciones,
            cuentaGoogleVinculada = sesion.cuentaGoogleVinculada,
            ultimaSincronizacionMs = sesion.ultimaSincronizacionMs,
            sincronizandoNube = nube.sincronizando,
            cambiosPendientesSync = nube.pendientes,
            mensajeEstadoNube = nube.mensajeEstado,
            mensajeError = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ConfiguracionUiState(rutaExportaciones = rutaExportaciones),
    )

    init {
        refrescarPendientesSync()
    }

    fun seleccionarPerfilActivo(id: UUID?) {
        sesionLocalRepository.actualizarPerfilActivo(id)
    }

    fun guardarPerfil(
        id: UUID?,
        nombre: String,
        tipo: TipoPerfil,
        moneda: String,
    ) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            mensajeError.value = "Ingresa un nombre para el perfil"
            return
        }
        val yaExiste = perfilesState.value.any { perfil ->
            perfil.id != id && perfil.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (yaExiste) {
            mensajeError.value = "Ya existe un perfil con ese nombre"
            return
        }

        viewModelScope.launch {
            runCatching {
                val perfil = Perfil(
                    id = id ?: UUID.randomUUID(),
                    nombre = nombreLimpio,
                    tipo = tipo,
                    moneda = moneda.trim().uppercase(),
                )
                catalogoRepository.guardarPerfil(perfil)
            }.onSuccess {
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo guardar el perfil"
            }
        }
    }

    fun eliminarPerfil(id: UUID) {
        if (perfilesState.value.size <= 1) {
            mensajeError.value = "Debe quedar al menos un perfil activo"
            return
        }

        viewModelScope.launch {
            runCatching {
                catalogoRepository.eliminarPerfil(id)
            }.onSuccess {
                if (sesionLocalRepository.estadoSesion.value.perfilActivoId == id) {
                    sesionLocalRepository.actualizarPerfilActivo(null)
                }
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo eliminar el perfil"
            }
        }
    }

    fun guardarCategoria(
        id: UUID?,
        nombre: String,
        tipo: TipoMovimiento,
        colorHex: String,
    ) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            mensajeError.value = "Ingresa un nombre para la categoría"
            return
        }
        val yaExiste = categoriasState.value.any { cat ->
            cat.id != id &&
                cat.tipoPermitido == tipo &&
                cat.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (yaExiste) {
            mensajeError.value = "Ya existe una categoría con ese nombre"
            return
        }

        viewModelScope.launch {
            runCatching {
                val categoria = Categoria(
                    id = id ?: UUID.randomUUID(),
                    nombre = nombreLimpio,
                    tipoPermitido = tipo,
                    colorHex = colorHex,
                )
                catalogoRepository.guardarCategoria(categoria)
            }.onSuccess {
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo guardar la categoría"
            }
        }
    }

    fun eliminarCategoria(id: UUID) {
        val categoria = categoriasState.value.firstOrNull { it.id == id } ?: return
        val delMismoTipo = categoriasState.value.count { it.tipoPermitido == categoria.tipoPermitido }
        if (delMismoTipo <= 1) {
            mensajeError.value = "Debe quedar al menos una categoría de ese tipo"
            return
        }

        viewModelScope.launch {
            runCatching {
                catalogoRepository.eliminarCategoria(id)
            }.onSuccess {
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo eliminar la categoría"
            }
        }
    }

    fun guardarMetodoPago(
        id: UUID?,
        nombre: String,
    ) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            mensajeError.value = "Ingresa un nombre para el método de pago"
            return
        }
        val yaExiste = metodosPagoState.value.any { metodo ->
            metodo.id != id && metodo.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (yaExiste) {
            mensajeError.value = "Ya existe un método de pago con ese nombre"
            return
        }

        viewModelScope.launch {
            runCatching {
                val metodo = MetodoPago(
                    id = id ?: UUID.randomUUID(),
                    nombre = nombreLimpio,
                )
                catalogoRepository.guardarMetodoPago(metodo)
            }.onSuccess {
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo guardar el método de pago"
            }
        }
    }

    fun eliminarMetodoPago(id: UUID) {
        if (metodosPagoState.value.size <= 1) {
            mensajeError.value = "Debe quedar al menos un método de pago activo"
            return
        }

        viewModelScope.launch {
            runCatching {
                catalogoRepository.eliminarMetodoPago(id)
            }.onSuccess {
                mensajeError.value = null
                refrescarPendientesSync()
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo eliminar el método de pago"
            }
        }
    }

    fun refrescarPendientesSync() {
        val fuente = fuenteDatosLocalSync ?: return
        viewModelScope.launch {
            runCatching {
                withContext(ioDispatcher) { fuente.contarCambiosPendientes() }
            }.onSuccess { cantidad ->
                cambiosPendientesSync.value = cantidad
            }
        }
    }

    fun iniciarSincronizacionConToken(
        accessToken: String,
        correo: String? = null,
        onTokenExpirado: (() -> Unit)? = null,
    ) {
        val sincronizador = sincronizadorCuentaGoogle ?: run {
            mensajeError.value = "La sincronización con Google Drive no está configurada"
            return
        }
        if (sincronizandoNube.value) return

        sincronizandoNube.value = true
        mensajeError.value = null
        mensajeEstadoNube.value = null

        viewModelScope.launch {
            val resultado = withContext(ioDispatcher) {
                sincronizador.sincronizarConToken(
                    accessToken = accessToken,
                    correoConocido = correo,
                )
            }
            sincronizandoNube.value = false
            resultado.onSuccess { resumen ->
                mensajeEstadoNube.value = if (resumen.registrosSubidos == 0 && resumen.registrosDescargados == 0) {
                    "Sincronizado correctamente. Todo está al día."
                } else {
                    "Sincronizado: ${resumen.registrosSubidos} enviados, ${resumen.registrosDescargados} descargados."
                }
                refrescarPendientesSync()
            }.onFailure { error ->
                if (error is TokenExpiradoException && onTokenExpirado != null) {
                    onTokenExpirado()
                } else {
                    mensajeError.value = error.message ?: "No se pudo completar la sincronización con Google Drive."
                }
            }
        }
    }

    fun desvincularCuentaGoogle() {
        val sincronizador = sincronizadorCuentaGoogle
        if (sincronizador != null) {
            sincronizador.desvincularCuenta()
        } else {
            sesionLocalRepository.vincularCuentaGoogle(null)
        }
        sincronizandoNube.value = false
        mensajeError.value = null
        mensajeEstadoNube.value = "Cuenta de Google desvinculada. Tus datos locales se conservan."
    }

    fun reportarErrorNube(mensaje: String) {
        sincronizandoNube.value = false
        mensajeError.value = mensaje
    }

    fun limpiarMensajeNube() {
        mensajeEstadoNube.value = null
    }

    fun limpiarError() {
        mensajeError.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(ConfiguracionViewModel::class.java)) {
                        "ViewModel desconocido: ${modelClass.name}"
                    }
                    return ConfiguracionViewModel(
                        catalogoRepository = container.catalogoRepository,
                        sesionLocalRepository = container.sesionLocalRepository,
                        rutaExportaciones = container.almacenamientoExportacion.rutaCarpetaVisible,
                        sincronizadorCuentaGoogle = container.sincronizadorCuentaGoogle,
                        fuenteDatosLocalSync = container.fuenteDatosLocalSync,
                    ) as T
                }
            }
    }
}
