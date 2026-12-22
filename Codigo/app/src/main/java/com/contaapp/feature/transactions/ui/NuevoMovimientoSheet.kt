package com.contaapp.feature.transactions.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.AcentoTealClaro
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.SuperficieVariante
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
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
        )
    }
}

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
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SuperficieOscura)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding(),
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

        Spacer(modifier = Modifier.height(12.dp))

        CampoMontoGrande(
            montoTexto = state.montoTexto,
            onCambiarMonto = onCambiarMonto,
        )

        Spacer(modifier = Modifier.height(20.dp))

        SelectorTipoMovimiento(
            tipoSeleccionado = state.tipo,
            onCambiarTipo = onCambiarTipo,
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.categorias, key = { it.id }) { categoria ->
                val seleccionada = state.categoriaSeleccionadaId == categoria.id
                ChipCategoriaMovimiento(
                    categoria = categoria,
                    seleccionada = seleccionada,
                    onClick = { onSeleccionarCategoria(categoria.id) },
                )
            }
            item(key = "nueva_categoria") {
                ChipNuevaCategoria(onClick = onAbrirNuevaCategoria)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        CampoDescripcionConAcciones(
            descripcion = state.descripcion,
            onCambiarDescripcion = onCambiarDescripcion,
            onAdjuntarComprobante = onAdjuntarComprobante,
            onEntradaVoz = onEntradaVoz,
        )

        if (state.mensajeAviso != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = state.mensajeAviso,
                color = AcentoTealClaro,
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

    if (state.mostrarDialogoNuevaCategoria) {
        DialogoNuevaCategoria(
            tipo = state.tipo,
            mensajeError = state.errorNuevaCategoria,
            onCerrar = onCerrarNuevaCategoria,
            onConfirmar = onCrearCategoria,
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
    mensajeError: String?,
    onCerrar: () -> Unit,
    onConfirmar: (nombre: String, colorHex: String) -> Unit,
) {
    var nombre by remember { mutableStateOf("") }
    var colorSeleccionado by remember { mutableStateOf(COLORES_CATEGORIA_DISPONIBLES.first()) }
    val titulo = if (tipo == TipoMovimiento.INGRESO) {
        "Nueva categoría de ingreso"
    } else {
        "Nueva categoría de gasto"
    }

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
                                val seleccionado = colorSeleccionado == hex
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(nombre, colorSeleccionado) },
                enabled = nombre.trim().isNotEmpty(),
            ) {
                Text(
                    text = "Agregar",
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
    onCambiarMonto: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$",
            color = TextoPrimario,
            fontSize = 32.sp,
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
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = etiqueta,
                color = if (seleccionado) TextoPrimario else TextoSecundario,
                fontSize = 14.sp,
                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ChipCategoriaMovimiento(
    categoria: EtiquetaCategoriaUi,
    seleccionada: Boolean,
    onClick: () -> Unit,
) {
    val colorCategoria = parsearColorHex(categoria.colorHex)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionada) AcentoTeal else SuperficieTarjetaItem,
        border = BorderStroke(1.dp, if (seleccionada) AcentoTealBorde else BordeSutil),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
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
    onCambiarDescripcion: (String) -> Unit,
    onAdjuntarComprobante: () -> Unit,
    onEntradaVoz: () -> Unit,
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
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onAdjuntarComprobante) {
                    IconoCamara(
                        color = TextoSecundario,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onEntradaVoz) {
                    IconoMicrofono(
                        color = TextoSecundario,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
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
