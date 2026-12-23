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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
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
import com.contaapp.core.ui.theme.ColorIngreso
import com.contaapp.core.ui.theme.ColorTransferencia
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.FondoOscuro
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.SuperficieVariante
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import java.util.UUID

@Composable
fun InicioScreen(
    state: InicioUiState,
    onAbrirMenu: () -> Unit,
    onAbrirPerfil: () -> Unit,
    onSeleccionarFiltro: (UUID?) -> Unit,
    onSeleccionarTransaccion: (UUID) -> Unit,
    onAbrirNuevoMovimiento: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoOscuro,
        floatingActionButton = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AcentoTealBorde),
                color = AcentoTeal,
            ) {
                FloatingActionButton(
                    onClick = onAbrirNuevoMovimiento,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = AcentoTeal,
                    contentColor = TextoPrimario,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nuevo movimiento",
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            BarraSuperiorInicio(
                onAbrirMenu = onAbrirMenu,
                onAbrirPerfil = onAbrirPerfil,
            )

            EncabezadoMes(
                mes = state.mes,
                anio = state.anio,
                esMesActual = state.esMesActual,
            )

            Spacer(modifier = Modifier.height(16.dp))

            TarjetaSaldoConDona(
                saldoDisponibleCentavos = state.saldoDisponibleCentavos,
                moneda = state.moneda,
                distribucion = state.distribucion,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            FilaFiltros(
                filtros = state.filtros,
                filtroSeleccionadoId = state.filtroPerfilId,
                onSeleccionarFiltro = onSeleccionarFiltro,
            )

            Spacer(modifier = Modifier.height(12.dp))

            ListaMovimientos(
                cargando = state.cargando,
                mensajeError = state.mensajeError,
                transacciones = state.transacciones,
                onSeleccionarTransaccion = onSeleccionarTransaccion,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BarraSuperiorInicio(
    onAbrirMenu: () -> Unit,
    onAbrirPerfil: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onAbrirMenu) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Abrir menú",
                tint = TextoPrimario,
            )
        }
        IconButton(onClick = onAbrirPerfil) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = "Perfil",
                tint = TextoPrimario,
            )
        }
    }
}

@Composable
private fun EncabezadoMes(
    mes: Int,
    anio: Int,
    esMesActual: Boolean,
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
    ) {
        Text(
            text = nombreMes(mes),
            color = TextoPrimario,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (esMesActual) "$anio · Mes actual" else "$anio · Histórico",
            color = TextoSecundario,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun TarjetaSaldoConDona(
    saldoDisponibleCentavos: Long,
    moneda: String,
    distribucion: List<DistribucionUi>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saldo disponible",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatearMontoCentavos(saldoDisponibleCentavos, moneda = moneda),
                        color = TextoPrimario,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                GraficoDona(
                    distribucion = distribucion,
                    modifier = Modifier.size(68.dp),
                )
            }

            if (distribucion.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(distribucion) { segmento ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(parsearColorHex(segmento.colorHex)),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = segmento.etiqueta,
                                color = TextoSecundario,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraficoDona(
    distribucion: List<DistribucionUi>,
    modifier: Modifier = Modifier,
) {
    val segmentosActivos = distribucion.filter { it.montoCentavos > 0L }
    val total = segmentosActivos.sumOf { it.montoCentavos }

    Canvas(modifier = modifier) {
        val grosor = 13.dp.toPx()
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

        val separacionGrados = if (segmentosActivos.size > 1) 3f else 0f
        var anguloInicio = -90f

        segmentosActivos.forEach { segmento ->
            val proporcion = segmento.montoCentavos.toFloat() / total.toFloat()
            val barrido = (proporcion * 360f) - separacionGrados
            if (barrido > 0f) {
                drawArc(
                    color = parsearColorHex(segmento.colorHex),
                    startAngle = anguloInicio,
                    sweepAngle = barrido,
                    useCenter = false,
                    style = stroke,
                )
            }
            anguloInicio += proporcion * 360f
        }
    }
}

@Composable
private fun FilaFiltros(
    filtros: List<FiltroPerfilUi>,
    filtroSeleccionadoId: UUID?,
    onSeleccionarFiltro: (UUID?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            ChipFiltro(
                etiqueta = "Todo",
                seleccionado = filtroSeleccionadoId == null,
                onClick = { onSeleccionarFiltro(null) },
            )
        }
        items(filtros, key = { it.id }) { filtro ->
            ChipFiltro(
                etiqueta = filtro.nombre,
                seleccionado = filtroSeleccionadoId == filtro.id,
                onClick = { onSeleccionarFiltro(filtro.id) },
            )
        }
    }
}

@Composable
private fun ChipFiltro(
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ListaMovimientos(
    cargando: Boolean,
    mensajeError: String?,
    transacciones: List<TransaccionItemUi>,
    onSeleccionarTransaccion: (UUID) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        when {
            cargando -> {
                CircularProgressIndicator(
                    color = AcentoTealClaro,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            mensajeError != null -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ColorEgreso.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ColorEgreso.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = mensajeError,
                        color = TextoPrimario,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            transacciones.isEmpty() -> {
                Text(
                    text = "Sin movimientos en este período",
                    color = TextoSecundario,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(transacciones, key = { it.id }) { item ->
                        ItemTransaccion(
                            item = item,
                            onClick = { onSeleccionarTransaccion(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemTransaccion(
    item: TransaccionItemUi,
    onClick: () -> Unit,
) {
    val colorItem = parsearColorHex(item.colorHex)
    val icono = when (item.tipo) {
        TipoMovimiento.EGRESO -> Icons.Rounded.KeyboardArrowDown
        TipoMovimiento.INGRESO -> Icons.Rounded.KeyboardArrowUp
        TipoMovimiento.TRANSFERENCIA -> Icons.Rounded.Refresh
    }
    val colorMonto = when (item.tipo) {
        TipoMovimiento.INGRESO -> ColorIngreso
        TipoMovimiento.TRANSFERENCIA -> ColorTransferencia
        TipoMovimiento.EGRESO -> TextoPrimario
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colorItem.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorItem,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = item.descripcion,
                color = TextoPrimario,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = formatearMontoCentavos(item.montoCentavos, item.tipo, item.moneda),
                color = colorMonto,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun InicioScreenPreview() {
    val casaId = UUID.randomUUID()
    val personalId = UUID.randomUUID()
    val empresaId = UUID.randomUUID()
    val ahorroId = UUID.randomUUID()

    ContaAppTheme {
        InicioScreen(
            state = InicioUiState(
                mes = 12,
                anio = 2026,
                saldoDisponibleCentavos = 100_000_000L,
                filtros = listOf(
                    FiltroPerfilUi(casaId, "Casa"),
                    FiltroPerfilUi(personalId, "Personal"),
                    FiltroPerfilUi(empresaId, "Empresa"),
                    FiltroPerfilUi(ahorroId, "Ahorro"),
                ),
                distribucion = listOf(
                    DistribucionUi("Casa", 40_000_000L, "#38BDF8"),
                    DistribucionUi("Personal", 15_000_000L, "#E87A5D"),
                    DistribucionUi("Empresa", 25_000_000L, "#F2B84B"),
                    DistribucionUi("Ahorro", 20_000_000L, "#34D399"),
                ),
                transacciones = listOf(
                    TransaccionItemUi(
                        id = UUID.randomUUID(),
                        descripcion = "Recarga",
                        montoCentavos = 5_000_000L,
                        tipo = TipoMovimiento.EGRESO,
                        colorHex = "#E0635A",
                    ),
                    TransaccionItemUi(
                        id = UUID.randomUUID(),
                        descripcion = "Sueldo",
                        montoCentavos = 50_000_000L,
                        tipo = TipoMovimiento.INGRESO,
                        colorHex = "#4ADE80",
                    ),
                    TransaccionItemUi(
                        id = UUID.randomUUID(),
                        descripcion = "Ahorro",
                        montoCentavos = 25_000_000L,
                        tipo = TipoMovimiento.INGRESO,
                        colorHex = "#34D399",
                    ),
                ),
            ),
            onAbrirMenu = {},
            onAbrirPerfil = {},
            onSeleccionarFiltro = {},
            onSeleccionarTransaccion = {},
            onAbrirNuevoMovimiento = {},
        )
    }
}
