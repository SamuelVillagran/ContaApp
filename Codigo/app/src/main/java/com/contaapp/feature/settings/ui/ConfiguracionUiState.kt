package com.contaapp.feature.settings.ui

import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import java.util.UUID

data class ConfiguracionUiState(
    val perfiles: List<Perfil> = emptyList(),
    val perfilActivoId: UUID? = null,
    val categoriasGasto: List<Categoria> = emptyList(),
    val categoriasIngreso: List<Categoria> = emptyList(),
    val metodosPago: List<MetodoPago> = emptyList(),
    val rutaExportaciones: String = "Documents/ContaApp",
    val cuentaGoogleVinculada: String? = null,
    val mensajeError: String? = null,
)
