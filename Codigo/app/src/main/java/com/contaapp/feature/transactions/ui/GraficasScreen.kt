package com.contaapp.feature.transactions.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ColorIngreso
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.FondoOscuro
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.SuperficieVariante
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import java.util.UUID

private val INICIALES_MESES = listOf("E", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

@Composable
fun GraficasScreen(
    state: GraficasUiState,
    onAbrirMenu: () -> Unit,
    onAbrirPerfil: () -> Unit,
    onSeleccionarAnio: (Int) -> Unit,
    onSeleccionarFiltro: (UUID?) -> Unit,
    onSeleccionarTipoDesglose: (TipoMovimiento) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    text = "Gráficas",
                    color = TextoPrimario,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onAbrirPerfil) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Perfil y configuración",
                        tint = TextoPrimario,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (state.aniosDisponibles.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.aniosDisponibles, key = { "anio_$it" }) { anio ->
                            ChipGrafica(
                                etiqueta = anio.toString(),
                                seleccionado = state.anioSeleccionado == anio,
                                onClick = { onSeleccionarAnio(anio) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "filtro_todo") {
                        ChipGrafica(
                            etiqueta = "Todo",
                            seleccionado = state.filtroPerfilId == null,
                            onClick = { onSeleccionarFiltro(null) },
                        )
                    }
                    items(state.filtros, key = { it.id }) { filtro ->
                        ChipGrafica(
                            etiqueta = filtro.nombre,
                            seleccionado = state.filtroPerfilId == filtro.id,
                            onClick = { onSeleccionarFiltro(filtro.id) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TarjetaResumenKpi(
                    state = state,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Spacer(modifier = Modifier.height(14.dp))

                TarjetaEvolucionMensual(
                    puntos = state.evolucionMensual,
                    anio = state.anioSeleccionado,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Spacer(modifier = Modifier.height(14.dp))

                TarjetaDesgloseCategorias(
                    tipoDesglose = state.tipoDesglose,
                    categorias = state.desgloseCategorias,
                    moneda = state.moneda,
                    onSeleccionarTipo = onSeleccionarTipoDesglose,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun ChipGrafica(
    etiqueta: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionado) AcentoTeal else SuperficieOscura,
        border = BorderStroke(1.dp, if (seleccionado) AcentoTealBorde else BordeSutil),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = etiqueta,
            color = if (seleccionado) TextoPrimario else TextoSecundario,
            fontSize = 13.sp,
            fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun TarjetaResumenKpi(
    state: GraficasUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Resumen ${state.anioSeleccionado}",
                color = TextoSecundario,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CeldaKpi(
                    etiqueta = "Ingresos",
                    valor = formatearMontoCentavos(state.totalIngresosCentavos, moneda = state.moneda),
                    colorValor = ColorIngreso,
                    modifier = Modifier.weight(1f),
                )
                CeldaKpi(
                    etiqueta = "Gastos",
                    valor = formatearMontoCentavos(state.totalGastosCentavos, moneda = state.moneda),
                    colorValor = ColorEgreso,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CeldaKpi(
                    etiqueta = "Balance neto",
                    valor = formatearMontoCentavos(state.balanceNetoCentavos, moneda = state.moneda),
                    colorValor = if (state.balanceNetoCentavos >= 0L) TextoPrimario else ColorEgreso,
                    modifier = Modifier.weight(1f),
                )
                CeldaKpi(
                    etiqueta = "Tasa de ahorro",
                    valor = "${state.tasaAhorroPorcentaje}%",
                    colorValor = if (state.tasaAhorroPorcentaje >= 0) ColorIngreso else ColorEgreso,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CeldaKpi(
    etiqueta: String,
    valor: String,
    colorValor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = etiqueta, color = TextoSecundario, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valor,
                color = colorValor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TarjetaEvolucionMensual(
    puntos: List<PuntoMensualGraficaUi>,
    anio: Int,
    modifier: Modifier = Modifier,
) {
    val maximo = puntos.maxOfOrNull { maxOf(it.ingresosCentavos, it.gastosCentavos) } ?: 0L

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                    text = "Ingresos vs. Gastos",
                    color = TextoPrimario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LeyendaPunto(color = ColorIngreso, texto = "Ingresos")
                    LeyendaPunto(color = ColorEgreso, texto = "Gastos")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (maximo <= 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Sin movimientos para graficar en $anio",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                ) {
                    val anchoGrupo = size.width / 12f
                    val anchoBarra = (anchoGrupo * 0.28f).coerceAtLeast(3.dp.toPx())
                    val separacion = 2.dp.toPx()
                    val radio = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraccion ->
                        val y = size.height * (1f - fraccion)
                        drawLine(
                            color = BordeSutil,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    puntos.forEachIndexed { indice, punto ->
                        val centroX = anchoGrupo * indice + anchoGrupo / 2f
                        val altoIngreso = (punto.ingresosCentavos.toFloat() / maximo.toFloat()) * size.height
                        val altoGasto = (punto.gastosCentavos.toFloat() / maximo.toFloat()) * size.height

                        if (altoIngreso > 0f) {
                            drawRoundRect(
                                color = ColorIngreso,
                                topLeft = Offset(
                                    centroX - anchoBarra - separacion / 2f,
                                    size.height - altoIngreso,
                                ),
                                size = Size(anchoBarra, altoIngreso),
                                cornerRadius = radio,
                            )
                        }
                        if (altoGasto > 0f) {
                            drawRoundRect(
                                color = ColorEgreso,
                                topLeft = Offset(
                                    centroX + separacion / 2f,
                                    size.height - altoGasto,
                                ),
                                size = Size(anchoBarra, altoGasto),
                                cornerRadius = radio,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    INICIALES_MESES.forEach { inicial ->
                        Text(
                            text = inicial,
                            color = TextoSecundario,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeyendaPunto(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = texto, color = TextoSecundario, fontSize = 11.sp)
    }
}

@Composable
private fun TarjetaDesgloseCategorias(
    tipoDesglose: TipoMovimiento,
    categorias: List<CategoriaGraficaUi>,
    moneda: String,
    onSeleccionarTipo: (TipoMovimiento) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                    text = "Por categoría",
                    color = TextoPrimario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuperficieTarjetaItem,
                    border = BorderStroke(1.dp, BordeSutil),
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        MiniToggleTipo(
                            etiqueta = "Gastos",
                            seleccionado = tipoDesglose == TipoMovimiento.EGRESO,
                            colorActivo = ColorEgreso,
                            onClick = { onSeleccionarTipo(TipoMovimiento.EGRESO) },
                        )
                        MiniToggleTipo(
                            etiqueta = "Ingresos",
                            seleccionado = tipoDesglose == TipoMovimiento.INGRESO,
                            colorActivo = AcentoTeal,
                            onClick = { onSeleccionarTipo(TipoMovimiento.INGRESO) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (categorias.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (tipoDesglose == TipoMovimiento.EGRESO) {
                            "Sin gastos registrados en este año"
                        } else {
                            "Sin ingresos registrados en este año"
                        },
                        color = TextoSecundario,
                        fontSize = 13.sp,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    GraficoDonaCategorias(
                        categorias = categorias,
                        modifier = Modifier.size(120.dp),
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    categorias.forEach { cat ->
                        val colorCat = parsearColorHex(cat.colorHex)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colorCat),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = cat.nombre,
                                    color = TextoPrimario,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${formatearMontoCentavos(cat.montoCentavos, moneda = moneda)} · ${cat.porcentaje}%",
                                    color = TextoSecundario,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(SuperficieVariante),
                            ) {
                                val fraccion = (cat.porcentaje / 100f).coerceIn(0.02f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraccion)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(colorCat),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniToggleTipo(
    etiqueta: String,
    seleccionado: Boolean,
    colorActivo: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (seleccionado) colorActivo else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = etiqueta,
            color = if (seleccionado) TextoPrimario else TextoSecundario,
            fontSize = 12.sp,
            fontWeight = if (seleccionado) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun GraficoDonaCategorias(
    categorias: List<CategoriaGraficaUi>,
    modifier: Modifier = Modifier,
) {
    val total = categorias.sumOf { it.montoCentavos }
    Canvas(modifier = modifier) {
        val grosor = 20.dp.toPx()
        val stroke = Stroke(width = grosor, cap = StrokeCap.Butt)
        if (total <= 0L) {
            drawArc(
                color = SuperficieVariante,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            return@Canvas
        }
        val separacion = if (categorias.size > 1) 3f else 0f
        var angulo = -90f
        categorias.forEach { cat ->
            val proporcion = cat.montoCentavos.toFloat() / total.toFloat()
            val barrido = (proporcion * 360f) - separacion
            if (barrido > 0f) {
                drawArc(
                    color = parsearColorHex(cat.colorHex),
                    startAngle = angulo,
                    sweepAngle = barrido,
                    useCenter = false,
                    style = stroke,
                )
            }
            angulo += proporcion * 360f
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun GraficasScreenPreview() {
    ContaAppTheme {
        GraficasScreen(
            state = GraficasUiState(
                anioSeleccionado = 2026,
                aniosDisponibles = listOf(2026, 2025),
                filtros = listOf(FiltroPerfilUi(UUID.randomUUID(), "Personal")),
                totalIngresosCentavos = 1_200_000_000L,
                totalGastosCentavos = 750_000_000L,
                balanceNetoCentavos = 450_000_000L,
                tasaAhorroPorcentaje = 37,
                evolucionMensual = (1..12).map { mes ->
                    PuntoMensualGraficaUi(
                        mes = mes,
                        ingresosCentavos = 100_000_000L,
                        gastosCentavos = (40_000_000L + mes * 3_000_000L),
                    )
                },
                desgloseCategorias = listOf(
                    CategoriaGraficaUi("Casa", "#38BDF8", 400_000_000L, 53),
                    CategoriaGraficaUi("Personal", "#E87A5D", 200_000_000L, 27),
                    CategoriaGraficaUi("Empresa", "#F2B84B", 150_000_000L, 20),
                ),
            ),
            onAbrirMenu = {},
            onAbrirPerfil = {},
            onSeleccionarAnio = {},
            onSeleccionarFiltro = {},
            onSeleccionarTipoDesglose = {},
        )
    }
}
