package com.contaapp.feature.transactions.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.io.File
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ColorIngreso
import com.contaapp.core.ui.theme.ColorTransferencia
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.FondoOscuro
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import java.util.UUID

@Composable
fun DetalleTransaccionScreen(
    state: DetalleTransaccionUiState,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onConfirmarEliminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mostrarConfirmacionEliminar by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoOscuro,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            BarraSuperiorDetalle(
                onVolver = onVolver,
                onEditar = onEditar,
                onSolicitarEliminar = { mostrarConfirmacionEliminar = true },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                BloqueMontoPrincipal(state = state)

                Spacer(modifier = Modifier.height(28.dp))

                TarjetaDesgloseDescripcion(state = state)

                Spacer(modifier = Modifier.height(14.dp))

                TarjetaComprobanteAdjunto(rutaComprobante = state.rutaComprobante)

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (mostrarConfirmacionEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacionEliminar = false },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = {
                Text(
                    text = "Eliminar movimiento",
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar \"${state.descripcion}\"? Esta acción se sincronizará al conectar tu cuenta.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacionEliminar = false
                        onConfirmarEliminar()
                    },
                ) {
                    Text(
                        text = "Eliminar",
                        color = ColorEgreso,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarConfirmacionEliminar = false },
                ) {
                    Text(
                        text = "Cancelar",
                        color = TextoSecundario,
                    )
                }
            },
        )
    }
}

@Composable
private fun BarraSuperiorDetalle(
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onVolver) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                tint = TextoPrimario,
            )
        }
        Text(
            text = "Detalle",
            color = TextoPrimario,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onEditar) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Editar movimiento",
                tint = TextoPrimario,
            )
        }
        IconButton(onClick = onSolicitarEliminar) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Eliminar movimiento",
                tint = TextoPrimario,
            )
        }
    }
}

@Composable
private fun BloqueMontoPrincipal(
    state: DetalleTransaccionUiState,
) {
    val colorMonto = when (state.tipo) {
        TipoMovimiento.INGRESO -> ColorIngreso
        TipoMovimiento.EGRESO -> ColorEgreso
        TipoMovimiento.TRANSFERENCIA -> ColorTransferencia
    }
    val colorCategoria = parsearColorHex(state.categoriaColorHex)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = formatearMontoCentavos(state.montoCentavos, state.tipo, state.moneda),
            color = colorMonto,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = SuperficieOscura,
            border = BorderStroke(1.dp, BordeSutil),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colorCategoria),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${state.etiquetaTipo} · ${state.categoriaNombre}",
                    color = TextoPrimario,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = state.fechaFormateada,
            color = TextoSecundario,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun TarjetaDesgloseDescripcion(
    state: DetalleTransaccionUiState,
) {
    val lineasDescripcion = remember(state.descripcion) {
        state.descripcion.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
        ) {
            Text(
                text = "Desglose y descripción",
                color = TextoSecundario,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (lineasDescripcion.size <= 1) {
                Text(
                    text = lineasDescripcion.firstOrNull() ?: state.descripcion,
                    color = TextoPrimario,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
            } else {
                lineasDescripcion.forEachIndexed { indice, linea ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(TextoSecundario),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = linea,
                            color = TextoPrimario,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                        )
                    }
                    if (indice < lineasDescripcion.lastIndex) {
                        HorizontalDivider(color = BordeSutil, thickness = 1.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = BordeSutil, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DatoMetadato(
                    etiqueta = "Perfil",
                    valor = state.perfilNombre,
                    modifier = Modifier.weight(1f),
                )
                DatoMetadato(
                    etiqueta = "Método de pago",
                    valor = state.metodoPagoNombre,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DatoMetadato(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = etiqueta,
            color = TextoSecundario,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            color = TextoPrimario,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TarjetaComprobanteAdjunto(
    rutaComprobante: String?,
) {
    var mostrarPantallaCompleta by remember { mutableStateOf(false) }
    val imagenMiniatura by produceState<ImageBitmap?>(initialValue = null, key1 = rutaComprobante) {
        value = if (rutaComprobante.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                cargarImagenEscalada(rutaComprobante, maxDimension = 1024)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
        ) {
            Text(
                text = "Comprobante adjunto",
                color = TextoSecundario,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(12.dp))

            val bitmap = imagenMiniatura
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Foto del comprobante",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { mostrarPantallaCompleta = true },
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieTarjetaItem,
                    border = BorderStroke(1.dp, BordeSutil),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconoDocumentoComprobante(
                            color = TextoSecundario,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = rutaComprobante?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                                ?: "Sin comprobante adjunto",
                            color = if (rutaComprobante != null) TextoPrimario else TextoSecundario,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (mostrarPantallaCompleta && imagenMiniatura != null) {
        Dialog(onDismissRequest = { mostrarPantallaCompleta = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FondoOscuro,
                border = BorderStroke(1.dp, BordeSutil),
            ) {
                Image(
                    bitmap = imagenMiniatura!!,
                    contentDescription = "Comprobante ampliado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mostrarPantallaCompleta = false }
                        .padding(8.dp),
                )
            }
        }
    }
}

private fun cargarImagenEscalada(ruta: String, maxDimension: Int): ImageBitmap? {
    val archivo = File(ruta)
    if (!archivo.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(archivo.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var inSampleSize = 1
    while (max(bounds.outWidth / inSampleSize, bounds.outHeight / inSampleSize) > maxDimension) {
        inSampleSize *= 2
    }
    val opciones = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
    return BitmapFactory.decodeFile(archivo.absolutePath, opciones)?.asImageBitmap()
}

@Composable
private fun IconoDocumentoComprobante(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.10f),
            size = Size(w * 0.64f, h * 0.80f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.34f),
            end = Offset(w * 0.68f, h * 0.34f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.50f),
            end = Offset(w * 0.68f, h * 0.50f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.66f),
            end = Offset(w * 0.54f, h * 0.66f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun DetalleTransaccionScreenPreview() {
    ContaAppTheme {
        DetalleTransaccionScreen(
            state = DetalleTransaccionUiState(
                id = UUID.randomUUID(),
                descripcion = "$ 100.000 de CxC\n$ 500.000 de Sueldo\n$ 400.000 de Otros",
                montoCentavos = 100_000_000L,
                tipo = TipoMovimiento.INGRESO,
                fechaFormateada = "2 Dic 2026 · 14:30",
                categoriaNombre = "Casa",
                categoriaColorHex = "#38BDF8",
                perfilNombre = "Personal",
                metodoPagoNombre = "Transferencia",
            ),
            onVolver = {},
            onEditar = {},
            onConfirmarEliminar = {},
        )
    }
}
