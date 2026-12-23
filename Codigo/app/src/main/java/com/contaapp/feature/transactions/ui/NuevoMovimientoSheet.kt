package com.contaapp.feature.transactions.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.AcentoTealClaro
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ColorTransferencia
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.SuperficieVariante
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoMovimientoSheet(
    state: NuevoMovimientoUiState,
    onCerrar: () -> Unit,
    onCambiarMonto: (String) -> Unit,
    onCambiarTipo: (TipoMovimiento) -> Unit,
    onSeleccionarCategoria: (UUID) -> Unit,
    onCambiarDescripcion: (String) -> Unit,
    onAdjuntarComprobante: () -> Unit,
    onEntradaVoz: () -> Unit,
    onGuardar: () -> Unit,
    modifier: Modifier = Modifier,
    onAbrirNuevaCategoria: () -> Unit = {},
    onCerrarNuevaCategoria: () -> Unit = {},
    onCrearCategoria: (nombre: String, colorHex: String) -> Unit = { _, _ -> },
    onCambiarFecha: (LocalDate) -> Unit = {},
    onSeleccionarPerfil: (UUID) -> Unit = {},
    onSeleccionarMetodoPago: (UUID) -> Unit = {},
    onAbrirGestionCategorias: () -> Unit = {},
    onCerrarGestionCategorias: () -> Unit = {},
    onIniciarEditarCategoria: (EtiquetaCategoriaUi) -> Unit = {},
    onGuardarCategoriaEditada: (id: UUID, nombre: String, colorHex: String) -> Unit = { _, _, _ -> },
    onEliminarCategoria: (UUID) -> Unit = {},
    onQuitarComprobante: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = sheetState,
        containerColor = SuperficieOscura,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
        modifier = modifier,
    ) {
        NuevoMovimientoContenido(
            state = state,
            onCerrar = onCerrar,
            onCambiarMonto = onCambiarMonto,
            onCambiarTipo = onCambiarTipo,
            onSeleccionarCategoria = onSeleccionarCategoria,
            onCambiarDescripcion = onCambiarDescripcion,
            onAdjuntarComprobante = onAdjuntarComprobante,
            onEntradaVoz = onEntradaVoz,
            onGuardar = onGuardar,
            onAbrirNuevaCategoria = onAbrirNuevaCategoria,
            onCerrarNuevaCategoria = onCerrarNuevaCategoria,
            onCrearCategoria = onCrearCategoria,
            onCambiarFecha = onCambiarFecha,
            onSeleccionarPerfil = onSeleccionarPerfil,
            onSeleccionarMetodoPago = onSeleccionarMetodoPago,
            onAbrirGestionCategorias = onAbrirGestionCategorias,
            onCerrarGestionCategorias = onCerrarGestionCategorias,
            onIniciarEditarCategoria = onIniciarEditarCategoria,
            onGuardarCategoriaEditada = onGuardarCategoriaEditada,
            onEliminarCategoria = onEliminarCategoria,
            onQuitarComprobante = onQuitarComprobante,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoMovimientoContenido(
    state: NuevoMovimientoUiState,
    onCerrar: () -> Unit,
    onCambiarMonto: (String) -> Unit,
    onCambiarTipo: (TipoMovimiento) -> Unit,
    onSeleccionarCategoria: (UUID) -> Unit,
    onCambiarDescripcion: (String) -> Unit,
    onAdjuntarComprobante: () -> Unit,
    onEntradaVoz: () -> Unit,
    onGuardar: () -> Unit,
    modifier: Modifier = Modifier,
    onAbrirNuevaCategoria: () -> Unit = {},
    onCerrarNuevaCategoria: () -> Unit = {},
    onCrearCategoria: (nombre: String, colorHex: String) -> Unit = { _, _ -> },
    onCambiarFecha: (LocalDate) -> Unit = {},
    onSeleccionarPerfil: (UUID) -> Unit = {},
    onSeleccionarMetodoPago: (UUID) -> Unit = {},
    onAbrirGestionCategorias: () -> Unit = {},
    onCerrarGestionCategorias: () -> Unit = {},
    onIniciarEditarCategoria: (EtiquetaCategoriaUi) -> Unit = {},
    onGuardarCategoriaEditada: (id: UUID, nombre: String, colorHex: String) -> Unit = { _, _, _ -> },
    onEliminarCategoria: (UUID) -> Unit = {},
    onQuitarComprobante: () -> Unit = {},
) {
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    var mostrarSelectorPerfil by remember { mutableStateOf(false) }
    var mostrarSelectorMetodo by remember { mutableStateOf(false) }
    var categoriaPorEliminar by remember { mutableStateOf<EtiquetaCategoriaUi?>(null) }

    val fechaActualMostrada = state.fechaSeleccionada ?: LocalDate.now()
    val nombrePerfilActual = state.perfiles
        .firstOrNull { it.id == state.perfilSeleccionadoId }
        ?.nombre
        ?: state.perfiles.firstOrNull()?.nombre
    val nombreMetodoActual = state.metodosPago
        .firstOrNull { it.id == state.metodoPagoSeleccionadoId }
        ?.nombre
        ?: state.metodosPago.firstOrNull()?.nombre

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SuperficieOscura)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.esEdicion) "Editar movimiento" else "Nuevo movimiento",
                color = TextoPrimario,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = onCerrar) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = TextoSecundario,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        CampoMontoGrande(
            montoTexto = state.montoTexto,
            moneda = state.moneda,
            onCambiarMonto = onCambiarMonto,
        )

        Spacer(modifier = Modifier.height(18.dp))

        SelectorTipoMovimiento(
            tipoSeleccionado = state.tipo,
            onCambiarTipo = onCambiarTipo,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Categoría",
                color = TextoSecundario,
                fontSize = 12.sp,
            )
            Text(
                text = "Gestionar",
                color = AcentoTealClaro,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAbrirGestionCategorias)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.categorias, key = { it.id }) { categoria ->
                val seleccionada = state.categoriaSeleccionadaId == categoria.id
                ChipCategoriaMovimiento(
                    categoria = categoria,
                    seleccionada = seleccionada,
                    onClick = { onSeleccionarCategoria(categoria.id) },
                    onMantenerPresionado = { onIniciarEditarCategoria(categoria) },
                )
            }
            item(key = "nueva_categoria") {
                ChipNuevaCategoria(onClick = onAbrirNuevaCategoria)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "selector_fecha") {
                ChipMetadatoMovimiento(
                    etiqueta = formatearFechaCorta(fechaActualMostrada),
                    onClick = { mostrarSelectorFecha = true },
                    icono = { color, mod -> IconoCalendario(color = color, modifier = mod) },
                )
            }
            if (nombrePerfilActual != null) {
                item(key = "selector_perfil") {
                    ChipMetadatoMovimiento(
                        etiqueta = nombrePerfilActual,
                        onClick = { mostrarSelectorPerfil = true },
                        icono = { color, mod ->
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = color,
                                modifier = mod,
                            )
                        },
                    )
                }
            }
            if (nombreMetodoActual != null) {
                item(key = "selector_metodo") {
                    ChipMetadatoMovimiento(
                        etiqueta = nombreMetodoActual,
                        onClick = { mostrarSelectorMetodo = true },
                        icono = { color, mod -> IconoTarjeta(color = color, modifier = mod) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        CampoDescripcionConAcciones(
            descripcion = state.descripcion,
            escuchandoVoz = state.escuchandoVoz,
            procesandoComprobante = state.procesandoComprobante,
            tieneComprobante = state.rutaComprobante != null || state.tieneComprobanteAdjunto,
            onCambiarDescripcion = onCambiarDescripcion,
            onAdjuntarComprobante = onAdjuntarComprobante,
            onEntradaVoz = onEntradaVoz,
            onQuitarComprobante = onQuitarComprobante,
        )

        if (state.procesandoComprobante) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = AcentoTealClaro,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = state.mensajeAviso ?: "Escaneando comprobante...",
                    color = AcentoTealClaro,
                    fontSize = 12.sp,
                )
            }
        } else if (state.mensajeAviso != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = state.mensajeAviso,
                color = if (state.escuchandoVoz) ColorEgreso else AcentoTealClaro,
                fontSize = 12.sp,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onGuardar,
            enabled = state.puedeGuardar,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AcentoTeal,
                contentColor = TextoPrimario,
                disabledContainerColor = SuperficieVariante,
                disabledContentColor = TextoSecundario,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = if (state.esEdicion) "Guardar cambios" else "Guardar",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (mostrarSelectorFecha) {
        val millisInicialUtc = remember(fechaActualMostrada) {
            fechaActualMostrada.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = millisInicialUtc)
        DatePickerDialog(
            onDismissRequest = { mostrarSelectorFecha = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fechaElegida = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onCambiarFecha(fechaElegida)
                        }
                        mostrarSelectorFecha = false
                    },
                ) {
                    Text(text = "Listo", color = AcentoTealClaro, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarSelectorFecha = false }) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (mostrarSelectorPerfil) {
        DialogoSeleccionOpcion(
            titulo = "Seleccionar perfil",
            opciones = state.perfiles,
            seleccionadoId = state.perfilSeleccionadoId,
            onSeleccionar = { id ->
                onSeleccionarPerfil(id)
                mostrarSelectorPerfil = false
            },
            onCerrar = { mostrarSelectorPerfil = false },
        )
    }

    if (mostrarSelectorMetodo) {
        DialogoSeleccionOpcion(
            titulo = "Método de pago",
            opciones = state.metodosPago,
            seleccionadoId = state.metodoPagoSeleccionadoId,
            onSeleccionar = { id ->
                onSeleccionarMetodoPago(id)
                mostrarSelectorMetodo = false
            },
            onCerrar = { mostrarSelectorMetodo = false },
        )
    }

    if (state.mostrarGestionCategorias) {
        DialogoGestionCategorias(
            tipo = state.tipo,
            categorias = state.categorias,
            mensajeError = state.errorGestionCategorias,
            onNueva = {
                onCerrarGestionCategorias()
                onAbrirNuevaCategoria()
            },
            onEditar = onIniciarEditarCategoria,
            onSolicitarEliminar = { categoria -> categoriaPorEliminar = categoria },
            onCerrar = onCerrarGestionCategorias,
        )
    }

    if (state.mostrarDialogoNuevaCategoria) {
        DialogoNuevaCategoria(
            tipo = state.tipo,
            categoriaEnEdicion = state.categoriaEnEdicion,
            mensajeError = state.errorNuevaCategoria,
            onCerrar = onCerrarNuevaCategoria,
            onConfirmar = { nombre, colorHex ->
                val editando = state.categoriaEnEdicion
                if (editando != null) {
                    onGuardarCategoriaEditada(editando.id, nombre, colorHex)
                } else {
                    onCrearCategoria(nombre, colorHex)
                }
            },
            onSolicitarEliminar = state.categoriaEnEdicion?.let { editando ->
                { categoriaPorEliminar = editando }
            },
        )
    }

    val confirmacionEliminar = categoriaPorEliminar
    if (confirmacionEliminar != null) {
        AlertDialog(
            onDismissRequest = { categoriaPorEliminar = null },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text("Eliminar categoría", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "¿Seguro que deseas eliminar \"${confirmacionEliminar.nombre}\"? Los movimientos anteriores conservarán su etiqueta histórica.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        categoriaPorEliminar = null
                        onEliminarCategoria(confirmacionEliminar.id)
                    },
                ) {
                    Text("Eliminar", color = ColorEgreso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoriaPorEliminar = null }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            },
        )
    }
}

private val COLORES_CATEGORIA_DISPONIBLES = listOf(
    "#38BDF8",
    "#E87A5D",
    "#F2B84B",
    "#34D399",
    "#A78BFA",
    "#F472B6",
    "#FB923C",
    "#4FB3BF",
)

@Composable
private fun ChipMetadatoMovimiento(
    etiqueta: String,
    onClick: () -> Unit,
    icono: @Composable (Color, Modifier) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icono(TextoSecundario, Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = etiqueta,
                color = TextoPrimario,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DialogoSeleccionOpcion(
    titulo: String,
    opciones: List<OpcionCatalogoUi>,
    seleccionadoId: UUID?,
    onSeleccionar: (UUID) -> Unit,
    onCerrar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        title = {
            Text(text = titulo, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                opciones.forEach { opcion ->
                    val seleccionado = opcion.id == seleccionadoId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (seleccionado) AcentoTeal else SuperficieTarjetaItem,
                        border = BorderStroke(1.dp, if (seleccionado) AcentoTealBorde else BordeSutil),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSeleccionar(opcion.id) },
                    ) {
                        Text(
                            text = opcion.nombre,
                            color = if (seleccionado) TextoPrimario else TextoSecundario,
                            fontSize = 14.sp,
                            fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) {
                Text("Cerrar", color = TextoSecundario)
            }
        },
    )
}

@Composable
private fun DialogoGestionCategorias(
    tipo: TipoMovimiento,
    categorias: List<EtiquetaCategoriaUi>,
    mensajeError: String?,
    onNueva: () -> Unit,
    onEditar: (EtiquetaCategoriaUi) -> Unit,
    onSolicitarEliminar: (EtiquetaCategoriaUi) -> Unit,
    onCerrar: () -> Unit,
) {
    val titulo = if (tipo == TipoMovimiento.INGRESO) {
        "Categorías de ingreso"
    } else {
        "Categorías de gasto"
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        title = {
            Text(text = titulo, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (mensajeError != null) {
                    Text(
                        text = mensajeError,
                        color = ColorEgreso,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    categorias.forEachIndexed { indice, categoria ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onEditar(categoria) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar categoría",
                                    tint = TextoSecundario,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onSolicitarEliminar(categoria) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Eliminar categoría",
                                    tint = ColorEgreso,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (indice < categorias.lastIndex) {
                            HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onNueva) {
                Text("Nueva", color = AcentoTealClaro, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cerrar", color = TextoSecundario)
            }
        },
    )
}

@Composable
private fun ChipNuevaCategoria(
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, AcentoTealBorde),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = AcentoTealClaro,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Nueva",
                color = AcentoTealClaro,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun DialogoNuevaCategoria(
    tipo: TipoMovimiento,
    categoriaEnEdicion: EtiquetaCategoriaUi?,
    mensajeError: String?,
    onCerrar: () -> Unit,
    onConfirmar: (nombre: String, colorHex: String) -> Unit,
    onSolicitarEliminar: (() -> Unit)? = null,
) {
    var nombre by remember(categoriaEnEdicion?.id) {
        mutableStateOf(categoriaEnEdicion?.nombre.orEmpty())
    }
    var colorSeleccionado by remember(categoriaEnEdicion?.id) {
        mutableStateOf(categoriaEnEdicion?.colorHex ?: COLORES_CATEGORIA_DISPONIBLES.first())
    }
    val titulo = when {
        categoriaEnEdicion != null -> "Editar categoría"
        tipo == TipoMovimiento.INGRESO -> "Nueva categoría de ingreso"
        else -> "Nueva categoría de gasto"
    }
    val textoConfirmar = if (categoriaEnEdicion != null) "Guardar" else "Agregar"

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = {
            Text(
                text = titulo,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                        if (nombre.isEmpty()) {
                            Text(
                                text = "Nombre (ej. Salud, Mascotas)",
                                color = TextoSecundario,
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            singleLine = true,
                            cursorBrush = SolidColor(AcentoTealClaro),
                            textStyle = TextStyle(
                                color = TextoPrimario,
                                fontSize = 14.sp,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (mensajeError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mensajeError,
                        color = ColorEgreso,
                        fontSize = 12.sp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Color",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    COLORES_CATEGORIA_DISPONIBLES.chunked(4).forEach { filaColores ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            filaColores.forEach { hex ->
                                val seleccionado = colorSeleccionado.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parsearColorHex(hex))
                                        .then(
                                            if (seleccionado) {
                                                Modifier.border(2.dp, TextoPrimario, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { colorSeleccionado = hex },
                                )
                            }
                        }
                    }
                }

                if (onSolicitarEliminar != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        onClick = onSolicitarEliminar,
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text(
                            text = "Eliminar categoría",
                            color = ColorEgreso,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(nombre, colorSeleccionado) },
                enabled = nombre.trim().isNotEmpty(),
            ) {
                Text(
                    text = textoConfirmar,
                    color = if (nombre.trim().isNotEmpty()) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(
                    text = "Cancelar",
                    color = TextoSecundario,
                )
            }
        },
    )
}

@Composable
private fun CampoMontoGrande(
    montoTexto: String,
    moneda: String,
    onCambiarMonto: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = simboloMoneda(moneda),
            color = TextoPrimario,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier.width(IntrinsicSize.Min),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (montoTexto.isEmpty()) {
                Text(
                    text = "0",
                    color = TextoSecundario,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            BasicTextField(
                value = montoTexto,
                onValueChange = onCambiarMonto,
                singleLine = true,
                cursorBrush = SolidColor(AcentoTealClaro),
                textStyle = TextStyle(
                    color = TextoPrimario,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }
    }
}

@Composable
private fun SelectorTipoMovimiento(
    tipoSeleccionado: TipoMovimiento,
    onCambiarTipo: (TipoMovimiento) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BotonTipoSegmento(
                etiqueta = "Gasto",
                seleccionado = tipoSeleccionado == TipoMovimiento.EGRESO,
                colorSeleccionado = ColorEgreso,
                colorBordeSeleccionado = ColorEgreso,
                onClick = { onCambiarTipo(TipoMovimiento.EGRESO) },
                modifier = Modifier.weight(1f),
            )
            BotonTipoSegmento(
                etiqueta = "Ingreso",
                seleccionado = tipoSeleccionado == TipoMovimiento.INGRESO,
                colorSeleccionado = AcentoTeal,
                colorBordeSeleccionado = AcentoTealBorde,
                onClick = { onCambiarTipo(TipoMovimiento.INGRESO) },
                modifier = Modifier.weight(1f),
            )
            BotonTipoSegmento(
                etiqueta = "Transferencia",
                seleccionado = tipoSeleccionado == TipoMovimiento.TRANSFERENCIA,
                colorSeleccionado = ColorTransferencia,
                colorBordeSeleccionado = ColorTransferencia,
                onClick = { onCambiarTipo(TipoMovimiento.TRANSFERENCIA) },
                modifier = Modifier.weight(1.25f),
            )
        }
    }
}

@Composable
private fun BotonTipoSegmento(
    etiqueta: String,
    seleccionado: Boolean,
    colorSeleccionado: Color,
    colorBordeSeleccionado: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (seleccionado) colorSeleccionado else Color.Transparent,
        border = if (seleccionado) BorderStroke(1.dp, colorBordeSeleccionado) else null,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = etiqueta,
                color = if (seleccionado) TextoPrimario else TextoSecundario,
                fontSize = 13.sp,
                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChipCategoriaMovimiento(
    categoria: EtiquetaCategoriaUi,
    seleccionada: Boolean,
    onClick: () -> Unit,
    onMantenerPresionado: () -> Unit,
) {
    val colorCategoria = parsearColorHex(categoria.colorHex)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionada) AcentoTeal else SuperficieTarjetaItem,
        border = BorderStroke(1.dp, if (seleccionada) AcentoTealBorde else BordeSutil),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMantenerPresionado,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colorCategoria),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = categoria.nombre,
                color = if (seleccionada) TextoPrimario else TextoSecundario,
                fontSize = 13.sp,
                fontWeight = if (seleccionada) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun CampoDescripcionConAcciones(
    descripcion: String,
    escuchandoVoz: Boolean,
    procesandoComprobante: Boolean,
    tieneComprobante: Boolean,
    onCambiarDescripcion: (String) -> Unit,
    onAdjuntarComprobante: () -> Unit,
    onEntradaVoz: () -> Unit,
    onQuitarComprobante: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (descripcion.isEmpty()) {
                    Text(
                        text = "Nombre o descripción",
                        color = TextoSecundario,
                        fontSize = 14.sp,
                    )
                }
                BasicTextField(
                    value = descripcion,
                    onValueChange = onCambiarDescripcion,
                    minLines = 2,
                    maxLines = 3,
                    cursorBrush = SolidColor(AcentoTealClaro),
                    textStyle = TextStyle(
                        color = TextoPrimario,
                        fontSize = 14.sp,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tieneComprobante) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AcentoTeal,
                        border = BorderStroke(1.dp, AcentoTealBorde),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onQuitarComprobante),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Comprobante adjunto",
                                color = TextoPrimario,
                                fontSize = 11.sp,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Quitar comprobante",
                                tint = TextoPrimario,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAdjuntarComprobante,
                        enabled = !procesandoComprobante,
                    ) {
                        IconoCamara(
                            color = if (tieneComprobante) AcentoTealClaro else TextoSecundario,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onEntradaVoz) {
                        IconoMicrofono(
                            color = if (escuchandoVoz) ColorEgreso else TextoSecundario,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconoCalendario(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.14f, h * 0.42f),
            end = Offset(w * 0.86f, h * 0.42f),
            strokeWidth = stroke.width,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.34f, h * 0.12f),
            end = Offset(w * 0.34f, h * 0.30f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.66f, h * 0.12f),
            end = Offset(w * 0.66f, h * 0.30f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun IconoTarjeta(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.10f, h * 0.42f),
            end = Offset(w * 0.90f, h * 0.42f),
            strokeWidth = stroke.width,
        )
    }
}

@Composable
private fun IconoCamara(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.28f),
            size = Size(w * 0.80f, h * 0.54f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        val visor = Path().apply {
            moveTo(w * 0.34f, h * 0.28f)
            lineTo(w * 0.40f, h * 0.16f)
            lineTo(w * 0.60f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.28f)
        }
        drawPath(path = visor, color = color, style = stroke)
        drawCircle(
            color = color,
            radius = w * 0.14f,
            center = Offset(w * 0.50f, h * 0.55f),
            style = stroke,
        )
    }
}

@Composable
private fun IconoMicrofono(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.36f, h * 0.14f),
            size = Size(w * 0.28f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.34f),
            size = Size(w * 0.52f, h * 0.38f),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.72f),
            end = Offset(w * 0.50f, h * 0.86f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.35f, h * 0.86f),
            end = Offset(w * 0.65f, h * 0.86f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun NuevoMovimientoContenidoPreview() {
    val casaId = UUID.randomUUID()
    val personalId = UUID.randomUUID()
    val empresaId = UUID.randomUUID()
    val ahorroId = UUID.randomUUID()
    val perfilId = UUID.randomUUID()
    val metodoId = UUID.randomUUID()

    ContaAppTheme {
        NuevoMovimientoContenido(
            state = NuevoMovimientoUiState(
                montoTexto = "50.000",
                tipo = TipoMovimiento.EGRESO,
                categorias = listOf(
                    EtiquetaCategoriaUi(casaId, "Casa", "#38BDF8"),
                    EtiquetaCategoriaUi(personalId, "Personal", "#E87A5D"),
                    EtiquetaCategoriaUi(empresaId, "Empresa", "#F2B84B"),
                    EtiquetaCategoriaUi(ahorroId, "Ahorro", "#34D399"),
                ),
                categoriaSeleccionadaId = casaId,
                fechaSeleccionada = LocalDate.of(2026, 12, 22),
                perfiles = listOf(OpcionCatalogoUi(perfilId, "Personal")),
                perfilSeleccionadoId = perfilId,
                metodosPago = listOf(OpcionCatalogoUi(metodoId, "Efectivo")),
                metodoPagoSeleccionadoId = metodoId,
            ),
            onCerrar = {},
            onCambiarMonto = {},
            onCambiarTipo = {},
            onSeleccionarCategoria = {},
            onCambiarDescripcion = {},
            onAdjuntarComprobante = {},
            onEntradaVoz = {},
            onGuardar = {},
        )
    }
}
