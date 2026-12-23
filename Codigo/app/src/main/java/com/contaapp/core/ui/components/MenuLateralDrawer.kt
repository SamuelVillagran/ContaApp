package com.contaapp.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario

enum class DestinoMenu {
    INICIO,
    REGISTROS,
    GRAFICAS,
    AHORRO_METAS,
    CONFIGURACION,
}

@Composable
fun ContenidoMenuLateral(
    anioActual: Int,
    destinoActual: DestinoMenu,
    onSeleccionarDestino: (DestinoMenu) -> Unit,
    onExportarExcel: () -> Unit,
    onImportarExcel: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(
        modifier = modifier
            .width(296.dp)
            .fillMaxHeight(),
        drawerContainerColor = SuperficieOscura,
        drawerContentColor = TextoPrimario,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconoCarpeta(
                    color = TextoSecundario,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Finanzas · $anioActual",
                    color = TextoPrimario,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            HorizontalDivider(color = BordeSutil, thickness = 1.dp)

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                ItemMenuLateral(
                    etiqueta = "Inicio",
                    seleccionado = destinoActual == DestinoMenu.INICIO,
                    onClick = { onSeleccionarDestino(DestinoMenu.INICIO) },
                    icono = { color, mod ->
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            tint = color,
                            modifier = mod,
                        )
                    },
                )

                Spacer(modifier = Modifier.height(4.dp))

                ItemMenuLateral(
                    etiqueta = "Registros",
                    seleccionado = destinoActual == DestinoMenu.REGISTROS,
                    onClick = { onSeleccionarDestino(DestinoMenu.REGISTROS) },
                    icono = { color, mod -> IconoRegistros(color = color, modifier = mod) },
                )

                Spacer(modifier = Modifier.height(4.dp))

                ItemMenuLateral(
                    etiqueta = "Gráficas",
                    seleccionado = destinoActual == DestinoMenu.GRAFICAS,
                    onClick = { onSeleccionarDestino(DestinoMenu.GRAFICAS) },
                    icono = { color, mod -> IconoGraficas(color = color, modifier = mod) },
                )

                Spacer(modifier = Modifier.height(4.dp))

                ItemMenuLateral(
                    etiqueta = "Ahorro y metas",
                    seleccionado = destinoActual == DestinoMenu.AHORRO_METAS,
                    onClick = { onSeleccionarDestino(DestinoMenu.AHORRO_METAS) },
                    icono = { color, mod -> IconoMetas(color = color, modifier = mod) },
                )

                Spacer(modifier = Modifier.height(4.dp))

                ItemMenuLateral(
                    etiqueta = "Exportar a Excel",
                    seleccionado = false,
                    onClick = onExportarExcel,
                    icono = { color, mod -> IconoExcel(color = color, modifier = mod) },
                )

                Spacer(modifier = Modifier.height(4.dp))

                ItemMenuLateral(
                    etiqueta = "Importar desde Excel",
                    seleccionado = false,
                    onClick = onImportarExcel,
                    icono = { color, mod -> IconoImportarExcel(color = color, modifier = mod) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(color = BordeSutil, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                ItemMenuLateral(
                    etiqueta = "Configuración",
                    seleccionado = destinoActual == DestinoMenu.CONFIGURACION,
                    onClick = { onSeleccionarDestino(DestinoMenu.CONFIGURACION) },
                    icono = { color, mod ->
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = color,
                            modifier = mod,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ItemMenuLateral(
    etiqueta: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    icono: @Composable (Color, Modifier) -> Unit,
) {
    val colorContenido = if (seleccionado) TextoPrimario else TextoSecundario

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (seleccionado) AcentoTeal else Color.Transparent,
        border = if (seleccionado) BorderStroke(1.dp, AcentoTealBorde) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icono(colorContenido, Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = etiqueta,
                color = colorContenido,
                fontSize = 15.sp,
                fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
internal fun IconoCarpeta(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val ruta = Path().apply {
            moveTo(w * 0.12f, h * 0.24f)
            lineTo(w * 0.40f, h * 0.24f)
            lineTo(w * 0.50f, h * 0.36f)
            lineTo(w * 0.88f, h * 0.36f)
            lineTo(w * 0.88f, h * 0.80f)
            lineTo(w * 0.12f, h * 0.80f)
            close()
        }
        drawPath(path = ruta, color = color, style = stroke)
    }
}

@Composable
internal fun IconoRegistros(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.12f),
            size = Size(w * 0.64f, h * 0.76f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.35f),
            end = Offset(w * 0.68f, h * 0.35f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.51f),
            end = Offset(w * 0.68f, h * 0.51f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.67f),
            end = Offset(w * 0.54f, h * 0.67f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun IconoGraficas(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val ejes = Path().apply {
            moveTo(w * 0.16f, h * 0.18f)
            lineTo(w * 0.16f, h * 0.82f)
            lineTo(w * 0.86f, h * 0.82f)
        }
        drawPath(path = ejes, color = color, style = stroke)

        val linea = Path().apply {
            moveTo(w * 0.28f, h * 0.62f)
            lineTo(w * 0.45f, h * 0.46f)
            lineTo(w * 0.60f, h * 0.56f)
            lineTo(w * 0.80f, h * 0.28f)
        }
        drawPath(path = linea, color = color, style = stroke)
    }
}

@Composable
fun IconoMetas(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val centro = Offset(w * 0.48f, h * 0.52f)
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

        drawCircle(color = color, radius = w * 0.34f, center = centro, style = stroke)
        drawCircle(color = color, radius = w * 0.18f, center = centro, style = stroke)
        drawCircle(color = color, radius = w * 0.06f, center = centro)
        drawLine(
            color = color,
            start = centro,
            end = Offset(w * 0.84f, h * 0.18f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun IconoExcel(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val hoja = Path().apply {
            moveTo(w * 0.20f, h * 0.12f)
            lineTo(w * 0.60f, h * 0.12f)
            lineTo(w * 0.80f, h * 0.32f)
            lineTo(w * 0.80f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.88f)
            close()
        }
        drawPath(path = hoja, color = color, style = stroke)

        drawLine(
            color = color,
            start = Offset(w * 0.38f, h * 0.48f),
            end = Offset(w * 0.62f, h * 0.72f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.62f, h * 0.48f),
            end = Offset(w * 0.38f, h * 0.72f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun IconoImportarExcel(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val hoja = Path().apply {
            moveTo(w * 0.20f, h * 0.12f)
            lineTo(w * 0.60f, h * 0.12f)
            lineTo(w * 0.80f, h * 0.32f)
            lineTo(w * 0.80f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.88f)
            close()
        }
        drawPath(path = hoja, color = color, style = stroke)

        // Flecha hacia abajo indicando importación al archivo local
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.40f),
            end = Offset(w * 0.50f, h * 0.74f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        val punta = Path().apply {
            moveTo(w * 0.36f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.74f)
            lineTo(w * 0.64f, h * 0.60f)
        }
        drawPath(path = punta, color = color, style = stroke)
    }
}
