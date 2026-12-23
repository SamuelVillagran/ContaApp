package com.contaapp.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.domain.model.Categoria
import com.contaapp.core.domain.model.MetodoPago
import com.contaapp.core.domain.model.Perfil
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.domain.model.TipoPerfil
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.AcentoTealClaro
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ColorTransferencia
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.FondoOscuro
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val MONEDAS_SOPORTADAS = listOf("COP", "USD", "EUR", "MXN", "ARS", "PEN", "CLP")
private val COLORES_CATEGORIA_CONFIG = listOf(
    "#38BDF8",
    "#E87A5D",
    "#F2B84B",
    "#34D399",
    "#A78BFA",
    "#F472B6",
    "#FB923C",
    "#4FB3BF",
)

private sealed interface ConfirmacionEliminacion {
    data class EliminarPerfil(val perfil: Perfil) : ConfirmacionEliminacion
    data class EliminarCategoria(val categoria: Categoria) : ConfirmacionEliminacion
    data class EliminarMetodo(val metodo: MetodoPago) : ConfirmacionEliminacion
}

@Composable
fun ConfiguracionScreen(
    state: ConfiguracionUiState,
    onAbrirMenu: () -> Unit,
    onSeleccionarPerfilActivo: (UUID?) -> Unit,
    onGuardarPerfil: (id: UUID?, nombre: String, tipo: TipoPerfil, moneda: String) -> Unit,
    onEliminarPerfil: (UUID) -> Unit,
    onGuardarCategoria: (id: UUID?, nombre: String, tipo: TipoMovimiento, colorHex: String) -> Unit,
    onEliminarCategoria: (UUID) -> Unit,
    onGuardarMetodoPago: (id: UUID?, nombre: String) -> Unit,
    onEliminarMetodoPago: (UUID) -> Unit,
    onLimpiarError: () -> Unit,
    modifier: Modifier = Modifier,
    onConectarGoogle: () -> Unit = {},
    onSincronizarAhora: () -> Unit = {},
    onDesvincularGoogle: () -> Unit = {},
    onLimpiarMensajeNube: () -> Unit = {},
) {
    var mostrarDialogoPerfil by remember { mutableStateOf(false) }
    var perfilEnEdicion by remember { mutableStateOf<Perfil?>(null) }

    var tipoCategoriasTab by remember { mutableStateOf(TipoMovimiento.EGRESO) }
    var mostrarDialogoCategoria by remember { mutableStateOf(false) }
    var categoriaEnEdicion by remember { mutableStateOf<Categoria?>(null) }

    var mostrarDialogoMetodo by remember { mutableStateOf(false) }
    var metodoEnEdicion by remember { mutableStateOf<MetodoPago?>(null) }

    var confirmacion by remember { mutableStateOf<ConfirmacionEliminacion?>(null) }
    var confirmarDesvincularGoogle by remember { mutableStateOf(false) }

    val categoriasMostradas = when (tipoCategoriasTab) {
        TipoMovimiento.EGRESO -> state.categoriasGasto
        TipoMovimiento.INGRESO -> state.categoriasIngreso
        TipoMovimiento.TRANSFERENCIA -> state.categoriasTransferencia
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoOscuro,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onAbrirMenu) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Abrir menú",
                        tint = TextoPrimario,
                    )
                }
                Text(
                    text = "Configuración",
                    color = TextoPrimario,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.mensajeError != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ColorEgreso.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ColorEgreso.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.mensajeError,
                                color = TextoPrimario,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onLimpiarError) {
                                Text("OK", color = AcentoTealClaro, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Sección 1: Perfiles
                TarjetaSeccionConfig(
                    titulo = "Perfiles",
                    textoBotonAgregar = "Nuevo",
                    onAgregar = {
                        perfilEnEdicion = null
                        mostrarDialogoPerfil = true
                    },
                ) {
                    state.perfiles.forEachIndexed { indice, perfil ->
                        val activo = state.perfilActivoId == perfil.id
                        val etiquetaTipo = if (perfil.tipo == TipoPerfil.EMPRESA) "Empresa" else "Personal"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSeleccionarPerfilActivo(if (activo) null else perfil.id)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = perfil.nombre,
                                        color = TextoPrimario,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (activo) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = AcentoTeal,
                                            border = BorderStroke(1.dp, AcentoTealBorde),
                                        ) {
                                            Text(
                                                text = "Activo",
                                                color = TextoPrimario,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "$etiquetaTipo · ${perfil.moneda}",
                                    color = TextoSecundario,
                                    fontSize = 12.sp,
                                )
                            }
                            IconButton(
                                onClick = {
                                    perfilEnEdicion = perfil
                                    mostrarDialogoPerfil = true
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar perfil",
                                    tint = TextoSecundario,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = { confirmacion = ConfirmacionEliminacion.EliminarPerfil(perfil) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar perfil",
                                    tint = ColorEgreso,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (indice < state.perfiles.lastIndex) {
                            HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                        }
                    }
                }

                // Sección 2: Categorías
                TarjetaSeccionConfig(
                    titulo = "Categorías",
                    textoBotonAgregar = "Nueva",
                    onAgregar = {
                        categoriaEnEdicion = null
                        mostrarDialogoCategoria = true
                    },
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuperficieTarjetaItem,
                        border = BorderStroke(1.dp, BordeSutil),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            ToggleTabConfig(
                                etiqueta = "Gastos",
                                seleccionado = tipoCategoriasTab == TipoMovimiento.EGRESO,
                                colorActivo = ColorEgreso,
                                onClick = { tipoCategoriasTab = TipoMovimiento.EGRESO },
                                modifier = Modifier.weight(1f),
                            )
                            ToggleTabConfig(
                                etiqueta = "Ingresos",
                                seleccionado = tipoCategoriasTab == TipoMovimiento.INGRESO,
                                colorActivo = AcentoTeal,
                                onClick = { tipoCategoriasTab = TipoMovimiento.INGRESO },
                                modifier = Modifier.weight(1f),
                            )
                            ToggleTabConfig(
                                etiqueta = "Transfer.",
                                seleccionado = tipoCategoriasTab == TipoMovimiento.TRANSFERENCIA,
                                colorActivo = ColorTransferencia,
                                onClick = { tipoCategoriasTab = TipoMovimiento.TRANSFERENCIA },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    categoriasMostradas.forEachIndexed { indice, categoria ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parsearColorHex(categoria.colorHex)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = categoria.nombre,
                                color = TextoPrimario,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    categoriaEnEdicion = categoria
                                    mostrarDialogoCategoria = true
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar categoría",
                                    tint = TextoSecundario,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = { confirmacion = ConfirmacionEliminacion.EliminarCategoria(categoria) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar categoría",
                                    tint = ColorEgreso,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (indice < categoriasMostradas.lastIndex) {
                            HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                        }
                    }
                }

                // Sección 3: Métodos de pago
                TarjetaSeccionConfig(
                    titulo = "Métodos de pago",
                    textoBotonAgregar = "Nuevo",
                    onAgregar = {
                        metodoEnEdicion = null
                        mostrarDialogoMetodo = true
                    },
                ) {
                    state.metodosPago.forEachIndexed { indice, metodo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = metodo.nombre,
                                color = TextoPrimario,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    metodoEnEdicion = metodo
                                    mostrarDialogoMetodo = true
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar método de pago",
                                    tint = TextoSecundario,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = { confirmacion = ConfirmacionEliminacion.EliminarMetodo(metodo) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar método de pago",
                                    tint = ColorEgreso,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (indice < state.metodosPago.lastIndex) {
                            HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                        }
                    }
                }

                // Sección 4: Almacenamiento y nube
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SuperficieOscura,
                    border = BorderStroke(1.dp, BordeSutil),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Almacenamiento y nube",
                            color = TextoPrimario,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Carpeta de exportaciones Excel",
                            color = TextoSecundario,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = state.rutaExportaciones,
                            color = AcentoTealClaro,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Cuenta de Google y respaldo en Drive",
                            color = TextoSecundario,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val cuentaVinculada = state.cuentaGoogleVinculada
                        if (cuentaVinculada == null) {
                            Text(
                                text = "Modo local activo · Conecta tu cuenta de Google para respaldar y sincronizar tus datos en una carpeta privada de tu Google Drive.",
                                color = TextoPrimario,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.sincronizandoNube) AcentoTeal.copy(alpha = 0.6f) else AcentoTeal,
                                border = BorderStroke(1.dp, AcentoTealBorde),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !state.sincronizandoNube, onClick = onConectarGoogle),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (state.sincronizandoNube) {
                                        CircularProgressIndicator(
                                            color = TextoPrimario,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (state.sincronizandoNube) "Conectando..." else "Conectar con Google",
                                        color = TextoPrimario,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cuentaVinculada,
                                        color = TextoPrimario,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = state.ultimaSincronizacionMs?.let { ts ->
                                            "Última sincronización: ${formatearFechaHoraSync(ts)}"
                                        } ?: "Pendiente de primera sincronización",
                                        color = TextoSecundario,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (state.cambiosPendientesSync > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AcentoTeal.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, AcentoTealBorde),
                                    ) {
                                        val etiquetaPendientes = if (state.cambiosPendientesSync == 1) {
                                            "1 pendiente"
                                        } else {
                                            "${state.cambiosPendientesSync} pendientes"
                                        }
                                        Text(
                                            text = etiquetaPendientes,
                                            color = AcentoTealClaro,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (state.sincronizandoNube) AcentoTeal.copy(alpha = 0.6f) else AcentoTeal,
                                    border = BorderStroke(1.dp, AcentoTealBorde),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !state.sincronizandoNube, onClick = onSincronizarAhora),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 11.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (state.sincronizandoNube) {
                                            CircularProgressIndicator(
                                                color = TextoPrimario,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (state.sincronizandoNube) "Sincronizando..." else "Sincronizar ahora",
                                            color = TextoPrimario,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuperficieTarjetaItem,
                                    border = BorderStroke(1.dp, ColorEgreso.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !state.sincronizandoNube) {
                                            confirmarDesvincularGoogle = true
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Desvincular",
                                            color = ColorEgreso,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }

                        if (state.mensajeEstadoNube != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AcentoTeal.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AcentoTealBorde),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = state.mensajeEstadoNube,
                                        color = TextoPrimario,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onLimpiarMensajeNube) {
                                        Text("OK", color = AcentoTealClaro, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (mostrarDialogoPerfil) {
        DialogoPerfilConfig(
            perfil = perfilEnEdicion,
            onCerrar = { mostrarDialogoPerfil = false },
            onGuardar = { nombre, tipo, moneda ->
                onGuardarPerfil(perfilEnEdicion?.id, nombre, tipo, moneda)
                mostrarDialogoPerfil = false
            },
        )
    }

    if (mostrarDialogoCategoria) {
        DialogoCategoriaConfig(
            categoria = categoriaEnEdicion,
            tipo = tipoCategoriasTab,
            onCerrar = { mostrarDialogoCategoria = false },
            onGuardar = { nombre, colorHex ->
                onGuardarCategoria(categoriaEnEdicion?.id, nombre, tipoCategoriasTab, colorHex)
                mostrarDialogoCategoria = false
            },
        )
    }

    if (mostrarDialogoMetodo) {
        DialogoMetodoPagoConfig(
            metodo = metodoEnEdicion,
            onCerrar = { mostrarDialogoMetodo = false },
            onGuardar = { nombre ->
                onGuardarMetodoPago(metodoEnEdicion?.id, nombre)
                mostrarDialogoMetodo = false
            },
        )
    }

    val confirmacionActual = confirmacion
    if (confirmacionActual != null) {
        val (titulo, mensaje, accion) = when (confirmacionActual) {
            is ConfirmacionEliminacion.EliminarPerfil -> Triple(
                "Eliminar perfil",
                "¿Seguro que deseas eliminar el perfil \"${confirmacionActual.perfil.nombre}\"?",
                { onEliminarPerfil(confirmacionActual.perfil.id) },
            )

            is ConfirmacionEliminacion.EliminarCategoria -> Triple(
                "Eliminar categoría",
                "¿Seguro que deseas eliminar la categoría \"${confirmacionActual.categoria.nombre}\"? Los movimientos anteriores conservarán su etiqueta.",
                { onEliminarCategoria(confirmacionActual.categoria.id) },
            )

            is ConfirmacionEliminacion.EliminarMetodo -> Triple(
                "Eliminar método de pago",
                "¿Seguro que deseas eliminar \"${confirmacionActual.metodo.nombre}\"?",
                { onEliminarMetodoPago(confirmacionActual.metodo.id) },
            )
        }
        AlertDialog(
            onDismissRequest = { confirmacion = null },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text(titulo, fontWeight = FontWeight.SemiBold) },
            text = { Text(mensaje) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmacion = null
                        accion()
                    },
                ) {
                    Text("Eliminar", color = ColorEgreso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmacion = null }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            },
        )
    }

    if (confirmarDesvincularGoogle) {
        AlertDialog(
            onDismissRequest = { confirmarDesvincularGoogle = false },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text("Desvincular cuenta de Google", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "Se cerrará la conexión con Google Drive en este dispositivo. Tus datos locales se conservarán intactos y podrás volver a vincular la cuenta cuando quieras.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDesvincularGoogle = false
                        onDesvincularGoogle()
                    },
                ) {
                    Text("Desvincular", color = ColorEgreso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDesvincularGoogle = false }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            },
        )
    }
}

private fun formatearFechaHoraSync(timestampMs: Long): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-CO"))
    return Instant.ofEpochMilli(timestampMs)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
        .replace(".", "")
}

@Composable
private fun TarjetaSeccionConfig(
    titulo: String,
    textoBotonAgregar: String,
    onAgregar: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = titulo,
                    color = TextoPrimario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onAgregar)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = AcentoTealClaro,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = textoBotonAgregar,
                        color = AcentoTealClaro,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            contenido()
        }
    }
}

@Composable
private fun ToggleTabConfig(
    etiqueta: String,
    seleccionado: Boolean,
    colorActivo: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (seleccionado) colorActivo else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = etiqueta,
                color = if (seleccionado) TextoPrimario else TextoSecundario,
                fontSize = 13.sp,
                fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun CampoTextoDialogo(
    valor: String,
    onCambiar: (String) -> Unit,
    placeholder: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            if (valor.isEmpty()) {
                Text(text = placeholder, color = TextoSecundario, fontSize = 14.sp)
            }
            BasicTextField(
                value = valor,
                onValueChange = onCambiar,
                singleLine = true,
                cursorBrush = SolidColor(AcentoTealClaro),
                textStyle = TextStyle(color = TextoPrimario, fontSize = 14.sp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DialogoPerfilConfig(
    perfil: Perfil?,
    onCerrar: () -> Unit,
    onGuardar: (nombre: String, tipo: TipoPerfil, moneda: String) -> Unit,
) {
    var nombre by remember(perfil?.id) { mutableStateOf(perfil?.nombre.orEmpty()) }
    var tipo by remember(perfil?.id) { mutableStateOf(perfil?.tipo ?: TipoPerfil.PERSONAL) }
    var moneda by remember(perfil?.id) { mutableStateOf(perfil?.moneda ?: "COP") }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = { Text(if (perfil != null) "Editar perfil" else "Nuevo perfil", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CampoTextoDialogo(valor = nombre, onCambiar = { nombre = it }, placeholder = "Nombre (ej. Hogar, Negocio)")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Tipo", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoPerfil.entries.forEach { opcion ->
                        val sel = tipo == opcion
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AcentoTeal else SuperficieTarjetaItem,
                            border = BorderStroke(1.dp, if (sel) AcentoTealBorde else BordeSutil),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { tipo = opcion },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (opcion == TipoPerfil.EMPRESA) "Empresa" else "Personal",
                                    color = if (sel) TextoPrimario else TextoSecundario,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Moneda", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MONEDAS_SOPORTADAS) { codigo ->
                        val sel = moneda == codigo
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AcentoTeal else SuperficieTarjetaItem,
                            border = BorderStroke(1.dp, if (sel) AcentoTealBorde else BordeSutil),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { moneda = codigo },
                        ) {
                            Text(
                                text = codigo,
                                color = if (sel) TextoPrimario else TextoSecundario,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre, tipo, moneda) }, enabled = nombre.trim().isNotEmpty()) {
                Text(
                    text = if (perfil != null) "Guardar" else "Agregar",
                    color = if (nombre.trim().isNotEmpty()) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = TextoSecundario) }
        },
    )
}

@Composable
private fun DialogoCategoriaConfig(
    categoria: Categoria?,
    tipo: TipoMovimiento,
    onCerrar: () -> Unit,
    onGuardar: (nombre: String, colorHex: String) -> Unit,
) {
    var nombre by remember(categoria?.id) { mutableStateOf(categoria?.nombre.orEmpty()) }
    var colorHex by remember(categoria?.id) {
        mutableStateOf(categoria?.colorHex ?: COLORES_CATEGORIA_CONFIG.first())
    }
    val titulo = when {
        categoria != null -> "Editar categoría"
        tipo == TipoMovimiento.INGRESO -> "Nueva categoría de ingreso"
        else -> "Nueva categoría de gasto"
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = { Text(titulo, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CampoTextoDialogo(valor = nombre, onCambiar = { nombre = it }, placeholder = "Nombre de categoría")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Color", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    COLORES_CATEGORIA_CONFIG.chunked(4).forEach { fila ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            fila.forEach { hex ->
                                val sel = colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parsearColorHex(hex))
                                        .then(
                                            if (sel) Modifier.border(2.dp, TextoPrimario, CircleShape) else Modifier,
                                        )
                                        .clickable { colorHex = hex },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre, colorHex) }, enabled = nombre.trim().isNotEmpty()) {
                Text(
                    text = if (categoria != null) "Guardar" else "Agregar",
                    color = if (nombre.trim().isNotEmpty()) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = TextoSecundario) }
        },
    )
}

@Composable
private fun DialogoMetodoPagoConfig(
    metodo: MetodoPago?,
    onCerrar: () -> Unit,
    onGuardar: (nombre: String) -> Unit,
) {
    var nombre by remember(metodo?.id) { mutableStateOf(metodo?.nombre.orEmpty()) }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = {
            Text(
                text = if (metodo != null) "Editar método de pago" else "Nuevo método de pago",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            CampoTextoDialogo(
                valor = nombre,
                onCambiar = { nombre = it },
                placeholder = "Nombre (ej. Nequi, Débito)",
            )
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre) }, enabled = nombre.trim().isNotEmpty()) {
                Text(
                    text = if (metodo != null) "Guardar" else "Agregar",
                    color = if (nombre.trim().isNotEmpty()) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = TextoSecundario) }
        },
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun ConfiguracionScreenPreview() {
    val personalId = UUID.randomUUID()
    ContaAppTheme {
        ConfiguracionScreen(
            state = ConfiguracionUiState(
                perfiles = listOf(
                    Perfil(personalId, "Personal", TipoPerfil.PERSONAL, "COP"),
                    Perfil(UUID.randomUUID(), "Empresa", TipoPerfil.EMPRESA, "USD"),
                ),
                perfilActivoId = personalId,
                categoriasGasto = listOf(
                    Categoria(UUID.randomUUID(), "Casa", TipoMovimiento.EGRESO, "#38BDF8"),
                    Categoria(UUID.randomUUID(), "Personal", TipoMovimiento.EGRESO, "#E87A5D"),
                ),
                metodosPago = listOf(
                    MetodoPago(UUID.randomUUID(), "Efectivo"),
                    MetodoPago(UUID.randomUUID(), "Tarjeta"),
                ),
            ),
            onAbrirMenu = {},
            onSeleccionarPerfilActivo = {},
            onGuardarPerfil = { _, _, _, _ -> },
            onEliminarPerfil = {},
            onGuardarCategoria = { _, _, _, _ -> },
            onEliminarCategoria = {},
            onGuardarMetodoPago = { _, _ -> },
            onEliminarMetodoPago = {},
            onLimpiarError = {},
        )
    }
}
