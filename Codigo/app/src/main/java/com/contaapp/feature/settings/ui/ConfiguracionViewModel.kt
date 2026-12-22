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
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConfiguracionViewModel(
    private val catalogoRepository: CatalogoRepository,
    private val sesionLocalRepository: SesionLocalRepository,
    rutaExportaciones: String,
) : ViewModel() {

    private val perfilesState = catalogoRepository.observarPerfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val categoriasState = catalogoRepository.observarCategorias()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val metodosPagoState = catalogoRepository.observarMetodosPago()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val mensajeError = MutableStateFlow<String?>(null)

    val configuracionState: StateFlow<ConfiguracionUiState> = combine(
        perfilesState,
        categoriasState,
        metodosPagoState,
        sesionLocalRepository.estadoSesion,
        mensajeError,
    ) { perfiles, categorias, metodosPago, sesion, error ->
        ConfiguracionUiState(
            perfiles = perfiles,
            perfilActivoId = sesion.perfilActivoId?.takeIf { id -> perfiles.any { it.id == id } },
            categoriasGasto = categorias.filter { it.tipoPermitido == TipoMovimiento.EGRESO },
            categoriasIngreso = categorias.filter { it.tipoPermitido == TipoMovimiento.INGRESO },
            metodosPago = metodosPago,
            rutaExportaciones = rutaExportaciones,
            cuentaGoogleVinculada = sesion.cuentaGoogleVinculada,
            mensajeError = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ConfiguracionUiState(rutaExportaciones = rutaExportaciones),
    )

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
            }.onFailure { error ->
                mensajeError.value = error.message ?: "No se pudo eliminar el método de pago"
            }
        }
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
                    ) as T
                }
            }
    }
}
