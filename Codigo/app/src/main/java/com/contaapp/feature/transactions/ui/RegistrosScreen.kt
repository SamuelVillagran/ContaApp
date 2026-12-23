package com.contaapp.feature.transactions.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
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
fun RegistrosScreen(
    state: RegistrosUiState,
    onAbrirMenu: () -> Unit,
    onAbrirPerfil: () -> Unit,
    onSeleccionarAnio: (Int) -> Unit,
    onVolverAListaAnios: () -> Unit,
    onSeleccionarFiltro: (UUID?) -> Unit,
    onSeleccionarMes: (mes: Int, anio: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val anioSeleccionado = state.anioSeleccionado
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FondoOscuro,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (anioSeleccionado == null) {
                BarraSuperiorRegistrosAnios(
                    onAbrirMenu = onAbrirMenu,
                    onAbrirPerfil = onAbrirPerfil,
                )
                VistaListaAnios(
                    anios = state.anios,
                    moneda = state.moneda,
                    onSeleccionarAnio = onSeleccionarAnio,
                    modifier = Modifier.weight(1f),
                )
            } else {
                BarraSuperiorRegistrosMeses(
                    anio = anioSeleccionado,
                    onVolver = onVolverAListaAnios,
                    onAbrirPerfil = onAbrirPerfil,
                )
                VistaDetalleAnio(
                    anio = anioSeleccionado,
                    totalGastosCentavos = state.totalGastosAnioCentavos,
                    moneda = state.moneda,
                    distribucion = state.distribucionAnio,
                    filtros = state.filtros,
                    filtroPerfilId = state.filtroPerfilId,
                    meses = state.mesesDelAnio,
                    onSeleccionarFiltro = onSeleccionarFiltro,
                    onSeleccionarMes = onSeleccionarMes,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BarraSuperiorRegistrosAnios(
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
private fun BarraSuperiorRegistrosMeses(
    anio: Int,
    onVolver: () -> Unit,
    onAbrirPerfil: () -> Unit,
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
                contentDescription = "Volver a años",
                tint = TextoPrimario,
            )
        }
        Text(
            text = "Gastos · $anio",
            color = TextoPrimario,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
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
private fun VistaListaAnios(
    anios: List<ResumenAnioUi>,
    moneda: String,
    onSeleccionarAnio: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "Registros",
                color = TextoPrimario,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Selecciona un año",
                color = TextoSecundario,
                fontSize = 13.sp,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(anios, key = { it.anio }) { resumen ->
                TarjetaResumenAnio(
                    resumen = resumen,
                    moneda = moneda,
                    onClick = { onSeleccionarAnio(resumen.anio) },
                )
            }
        }
    }
}

@Composable
private fun TarjetaResumenAnio(
    resumen: ResumenAnioUi,
    moneda: String,
    onClick: () -> Unit,
) {
    val etiquetaMeses = if (resumen.cantidadMesesConMovimientos == 1) "mes" else "meses"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieOscura,
        border = BorderStroke(
            width = 1.dp,
            color = if (resumen.esAnioActual) AcentoTealBorde else BordeSutil,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = resumen.anio.toString(),
                        color = TextoPrimario,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (resumen.esAnioActual) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AcentoTeal,
                            border = BorderStroke(1.dp, AcentoTealBorde),
                        ) {
                            Text(
                                text = "Actual",
                                color = TextoPrimario,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${resumen.cantidadMesesConMovimientos} $etiquetaMeses · Gastos ${formatearMontoCentavos(resumen.totalGastosCentavos, moneda = moneda)}",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextoSecundario,
            )
        }
    }
}

@Composable
private fun VistaDetalleAnio(
    anio: Int,
    totalGastosCentavos: Long,
    moneda: String,
    distribucion: List<DistribucionUi>,
    filtros: List<FiltroPerfilUi>,
    filtroPerfilId: UUID?,
    meses: List<ResumenMesUi>,
    onSeleccionarFiltro: (UUID?) -> Unit,
    onSeleccionarMes: (mes: Int, anio: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(8.dp))

        TarjetaTotalAnio(
            anio = anio,
            totalGastosCentavos = totalGastosCentavos,
            moneda = moneda,
            distribucion = distribucion,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ChipFiltroRegistros(
                    etiqueta = "Todo",
                    seleccionado = filtroPerfilId == null,
                    onClick = { onSeleccionarFiltro(null) },
                )
            }
            items(filtros, key = { it.id }) { filtro ->
                ChipFiltroRegistros(
                    etiqueta = filtro.nombre,
                    seleccionado = filtroPerfilId == filtro.id,
                    onClick = { onSeleccionarFiltro(filtro.id) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (meses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sin gastos registrados en $anio",
                    color = TextoSecundario,
                    fontSize = 14.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(meses, key = { "${it.anio}-${it.mes}" }) { resumenMes ->
                    ItemResumenMes(
                        resumen = resumenMes,
                        moneda = moneda,
                        onClick = { onSeleccionarMes(resumenMes.mes, resumenMes.anio) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaTotalAnio(
    anio: Int,
    totalGastosCentavos: Long,
    moneda: String,
    distribucion: List<DistribucionUi>,
    modifier: Modifier = Modifier,
) {
    val segmentosActivos = distribucion.filter { it.montoCentavos > 0L }
    val totalSegmentos = segmentosActivos.sumOf { it.montoCentavos }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Total gastos $anio",
                color = TextoSecundario,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatearMontoCentavos(totalGastosCentavos, moneda = moneda),
                color = TextoPrimario,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SuperficieVariante),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (totalSegmentos > 0L) {
                    segmentosActivos.forEach { segmento ->
                        val peso = (segmento.montoCentavos.toFloat() / totalSegmentos.toFloat())
                            .coerceAtLeast(0.02f)
                        Box(
                            modifier = Modifier
                                .weight(peso)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(parsearColorHex(segmento.colorHex)),
                        )
                    }
                }
            }

            if (segmentosActivos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(segmentosActivos) { segmento ->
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
private fun ChipFiltroRegistros(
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
private fun ItemResumenMes(
    resumen: ResumenMesUi,
    moneda: String,
    onClick: () -> Unit,
) {
    val textoMonto = if (resumen.totalGastosCentavos > 0L) {
        formatearMontoCentavos(resumen.totalGastosCentavos, TipoMovimiento.EGRESO, moneda)
    } else {
        formatearMontoCentavos(0L, moneda = moneda)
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
                    .background(ColorEgreso.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ColorEgreso,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = nombreMes(resumen.mes),
                color = TextoPrimario,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )

            Text(
                text = textoMonto,
                color = TextoPrimario,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextoSecundario,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun RegistrosAniosPreview() {
    ContaAppTheme {
        RegistrosScreen(
            state = RegistrosUiState(
                anios = listOf(
                    ResumenAnioUi(2026, 12, 845_000_000L, true),
                    ResumenAnioUi(2025, 12, 912_000_000L, false),
                    ResumenAnioUi(2024, 12, 780_000_000L, false),
                ),
            ),
            onAbrirMenu = {},
            onAbrirPerfil = {},
            onSeleccionarAnio = {},
            onVolverAListaAnios = {},
            onSeleccionarFiltro = {},
            onSeleccionarMes = { _, _ -> },
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun RegistrosMesesPreview() {
    ContaAppTheme {
        RegistrosScreen(
            state = RegistrosUiState(
                anioSeleccionado = 2025,
                totalGastosAnioCentavos = 912_000_000L,
                distribucionAnio = listOf(
                    DistribucionUi("Casa", 400_000_000L, "#38BDF8"),
                    DistribucionUi("Personal", 280_000_000L, "#E87A5D"),
                    DistribucionUi("Empresa", 232_000_000L, "#F2B84B"),
                ),
                filtros = listOf(
                    FiltroPerfilUi(UUID.randomUUID(), "Personal"),
                    FiltroPerfilUi(UUID.randomUUID(), "Empresa"),
                ),
                mesesDelAnio = listOf(
                    ResumenMesUi(12, 2025, 82_000_000L, 14),
                    ResumenMesUi(11, 2025, 76_000_000L, 10),
                    ResumenMesUi(10, 2025, 79_000_000L, 11),
                ),
            ),
            onAbrirMenu = {},
            onAbrirPerfil = {},
            onSeleccionarAnio = {},
            onVolverAListaAnios = {},
            onSeleccionarFiltro = {},
            onSeleccionarMes = { _, _ -> },
        )
    }
}
