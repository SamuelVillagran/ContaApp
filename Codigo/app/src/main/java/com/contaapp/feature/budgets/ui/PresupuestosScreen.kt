package com.contaapp.feature.budgets.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.contaapp.core.ui.theme.AcentoTeal
import com.contaapp.core.ui.theme.AcentoTealBorde
import com.contaapp.core.ui.theme.AcentoTealClaro
import com.contaapp.core.ui.theme.BordeSutil
import com.contaapp.core.ui.theme.ColorEgreso
import com.contaapp.core.ui.theme.ColorEmpresa
import com.contaapp.core.ui.theme.ColorIngreso
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.FondoOscuro
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.SuperficieTarjetaItem
import com.contaapp.core.ui.theme.SuperficieVariante
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.core.ui.theme.parsearColorHex
import com.contaapp.feature.transactions.ui.EtiquetaCategoriaUi
import com.contaapp.feature.transactions.ui.FiltroPerfilUi
import com.contaapp.feature.transactions.ui.OpcionCatalogoUi
import com.contaapp.feature.transactions.ui.formatearCentavosParaEntrada
import com.contaapp.feature.transactions.ui.formatearMontoCentavos
import com.contaapp.feature.transactions.ui.nombreMes
import com.contaapp.feature.transactions.ui.simboloMoneda
import java.util.UUID

private val COLORES_META = listOf(
    "#34D399",
    "#38BDF8",
    "#4FB3BF",
    "#F2B84B",
    "#A78BFA",
    "#E87A5D",
)

@Composable
fun PresupuestosScreen(
    state: PresupuestosUiState,
    onAbrirMenu: () -> Unit,
    onAbrirPerfil: () -> Unit,
    onMesAnterior: () -> Unit,
    onMesSiguiente: () -> Unit,
    onSeleccionarFiltro: (UUID?) -> Unit,
    onAbrirNuevo: () -> Unit,
    onAbrirEditar: (PresupuestoItemUi) -> Unit,
    onCerrarDialogo: () -> Unit,
    onGuardarPresupuesto: (categoriaId: UUID, perfilId: UUID, limiteTexto: String) -> Unit,
    onEliminarPresupuesto: (UUID) -> Unit,
    modifier: Modifier = Modifier,
    onSeleccionarTab: (TabAhorroMetas) -> Unit = {},
    onAbrirNuevaMeta: () -> Unit = {},
    onAbrirEditarMeta: (MetaAhorroItemUi) -> Unit = {},
    onCerrarDialogoMeta: () -> Unit = {},
    onGuardarMeta: (nombre: String, perfilId: UUID, objetivoTexto: String, ahorradoTexto: String, colorHex: String) -> Unit = { _, _, _, _, _ -> },
    onAbrirAporteMeta: (MetaAhorroItemUi) -> Unit = {},
    onCerrarAporteMeta: () -> Unit = {},
    onRegistrarAporteMeta: (metaId: UUID, montoTexto: String, esRetiro: Boolean) -> Unit = { _, _, _ -> },
    onEliminarMeta: (UUID) -> Unit = {},
) {
    var presupuestoPorEliminar by remember { mutableStateOf<PresupuestoItemUi?>(null) }
    var metaPorEliminar by remember { mutableStateOf<MetaAhorroItemUi?>(null) }

    val enMetas = state.tabActiva == TabAhorroMetas.METAS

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
                    onClick = if (enMetas) onAbrirNuevaMeta else onAbrirNuevo,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = AcentoTeal,
                    contentColor = TextoPrimario,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (enMetas) "Nueva meta de ahorro" else "Nuevo presupuesto",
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
                    text = "Ahorro y metas",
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

            SelectorTabAhorroMetas(
                tabActiva = state.tabActiva,
                onSeleccionarTab = onSeleccionarTab,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!enMetas) {
                SelectorPeriodoPresupuesto(
                    mes = state.mes,
                    anio = state.anio,
                    onAnterior = onMesAnterior,
                    onSiguiente = onMesSiguiente,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )

                Spacer(modifier = Modifier.height(14.dp))

                TarjetaResumenPresupuestos(
                    totalPresupuestado = state.totalPresupuestadoCentavos,
                    totalGastado = state.totalGastadoCentavos,
                    moneda = state.moneda,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            } else {
                TarjetaResumenMetas(
                    totalAhorrado = state.totalAhorradoMetasCentavos,
                    totalObjetivo = state.totalObjetivoMetasCentavos,
                    moneda = state.moneda,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "todo") {
                    ChipFiltroPresupuesto(
                        etiqueta = "Todo",
                        seleccionado = state.filtroPerfilId == null,
                        onClick = { onSeleccionarFiltro(null) },
                    )
                }
                items(state.filtros, key = { it.id }) { filtro ->
                    ChipFiltroPresupuesto(
                        etiqueta = filtro.nombre,
                        seleccionado = state.filtroPerfilId == filtro.id,
                        onClick = { onSeleccionarFiltro(filtro.id) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!enMetas) {
                if (state.presupuestos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aún no tienes presupuestos para este mes. Toca + para crear uno.",
                            color = TextoSecundario,
                            fontSize = 14.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.presupuestos, key = { it.id }) { item ->
                            TarjetaPresupuestoItem(
                                item = item,
                                onEditar = { onAbrirEditar(item) },
                                onSolicitarEliminar = { presupuestoPorEliminar = item },
                            )
                        }
                    }
                }
            } else {
                if (state.metas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aún no tienes metas de ahorro. Toca + para crear tu primera meta.",
                            color = TextoSecundario,
                            fontSize = 14.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.metas, key = { it.id }) { meta ->
                            TarjetaMetaAhorroItem(
                                meta = meta,
                                onAportar = { onAbrirAporteMeta(meta) },
                                onEditar = { onAbrirEditarMeta(meta) },
                                onSolicitarEliminar = { metaPorEliminar = meta },
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.mostrarDialogoPresupuesto) {
        DialogoPresupuesto(
            presupuestoEnEdicion = state.presupuestoEnEdicion,
            categorias = state.categoriasEgreso,
            perfiles = state.perfiles,
            perfilInicialId = state.filtroPerfilId,
            moneda = state.moneda,
            mensajeError = state.errorDialogo,
            onCerrar = onCerrarDialogo,
            onGuardar = onGuardarPresupuesto,
        )
    }

    if (state.mostrarDialogoMeta) {
        DialogoMetaAhorro(
            metaEnEdicion = state.metaEnEdicion,
            perfiles = state.perfiles,
            perfilInicialId = state.filtroPerfilId,
            moneda = state.moneda,
            mensajeError = state.errorDialogo,
            onCerrar = onCerrarDialogoMeta,
            onGuardar = onGuardarMeta,
        )
    }

    val metaAporte = state.metaParaAporte
    if (metaAporte != null) {
        DialogoAporteMeta(
            meta = metaAporte,
            mensajeError = state.errorDialogo,
            onCerrar = onCerrarAporteMeta,
            onConfirmar = { montoTexto, esRetiro ->
                onRegistrarAporteMeta(metaAporte.id, montoTexto, esRetiro)
            },
        )
    }

    val porEliminar = presupuestoPorEliminar
    if (porEliminar != null) {
        AlertDialog(
            onDismissRequest = { presupuestoPorEliminar = null },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text("Eliminar presupuesto", fontWeight = FontWeight.SemiBold) },
            text = {
                Text("¿Seguro que deseas eliminar el presupuesto de \"${porEliminar.categoriaNombre}\" (${porEliminar.perfilNombre})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        presupuestoPorEliminar = null
                        onEliminarPresupuesto(porEliminar.id)
                    },
                ) {
                    Text("Eliminar", color = ColorEgreso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { presupuestoPorEliminar = null }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            },
        )
    }

    val metaAEliminar = metaPorEliminar
    if (metaAEliminar != null) {
        AlertDialog(
            onDismissRequest = { metaPorEliminar = null },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text("Eliminar meta de ahorro", fontWeight = FontWeight.SemiBold) },
            text = {
                Text("¿Seguro que deseas eliminar la meta \"${metaAEliminar.nombre}\" (${metaAEliminar.perfilNombre})?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        metaPorEliminar = null
                        onEliminarMeta(metaAEliminar.id)
                    },
                ) {
                    Text("Eliminar", color = ColorEgreso, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { metaPorEliminar = null }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            },
        )
    }
}

@Composable
private fun SelectorTabAhorroMetas(
    tabActiva: TabAhorroMetas,
    onSeleccionarTab: (TabAhorroMetas) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                TabAhorroMetas.PRESUPUESTOS to "Presupuestos",
                TabAhorroMetas.METAS to "Metas de ahorro",
            ).forEach { (tab, etiqueta) ->
                val seleccionada = tabActiva == tab
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (seleccionada) AcentoTeal else Color.Transparent,
                    border = if (seleccionada) BorderStroke(1.dp, AcentoTealBorde) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSeleccionarTab(tab) },
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = etiqueta,
                            color = if (seleccionada) TextoPrimario else TextoSecundario,
                            fontSize = 13.sp,
                            fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorPeriodoPresupuesto(
    mes: Int,
    anio: Int,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onAnterior) {
                IconoChevron(color = TextoPrimario, derecha = false, modifier = Modifier.size(18.dp))
            }
            Text(
                text = "${nombreMes(mes)} $anio",
                color = TextoPrimario,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            IconButton(onClick = onSiguiente) {
                IconoChevron(color = TextoPrimario, derecha = true, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TarjetaResumenPresupuestos(
    totalPresupuestado: Long,
    totalGastado: Long,
    moneda: String,
    modifier: Modifier = Modifier,
) {
    val restante = totalPresupuestado - totalGastado
    val progreso = if (totalPresupuestado > 0L) {
        (totalGastado.toFloat() / totalPresupuestado.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val colorBarra = when {
        totalPresupuestado > 0L && totalGastado > totalPresupuestado -> ColorEgreso
        progreso >= 0.8f -> ColorEmpresa
        else -> AcentoTealClaro
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(text = "Presupuesto total", color = TextoSecundario, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatearMontoCentavos(totalPresupuestado, moneda = moneda),
                    color = TextoPrimario,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (restante >= 0L) {
                        "Disponible ${formatearMontoCentavos(restante, moneda = moneda)}"
                    } else {
                        "Excedido ${formatearMontoCentavos(-restante, moneda = moneda)}"
                    },
                    color = if (restante >= 0L) TextoSecundario else ColorEgreso,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SuperficieVariante),
            ) {
                if (progreso > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progreso)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colorBarra),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Gastado: ${formatearMontoCentavos(totalGastado, moneda = moneda)}",
                color = TextoSecundario,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun TarjetaResumenMetas(
    totalAhorrado: Long,
    totalObjetivo: Long,
    moneda: String,
    modifier: Modifier = Modifier,
) {
    val progreso = if (totalObjetivo > 0L) {
        (totalAhorrado.toFloat() / totalObjetivo.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val faltante = (totalObjetivo - totalAhorrado).coerceAtLeast(0L)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(text = "Ahorro acumulado", color = TextoSecundario, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formatearMontoCentavos(totalAhorrado, moneda = moneda),
                    color = ColorIngreso,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (totalObjetivo > 0L && faltante == 0L) {
                        "¡Todo cumplido!"
                    } else {
                        "Falta ${formatearMontoCentavos(faltante, moneda = moneda)}"
                    },
                    color = if (totalObjetivo > 0L && faltante == 0L) ColorIngreso else TextoSecundario,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SuperficieVariante),
            ) {
                if (progreso > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progreso)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(ColorIngreso),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Objetivo total: ${formatearMontoCentavos(totalObjetivo, moneda = moneda)}",
                color = TextoSecundario,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun TarjetaPresupuestoItem(
    item: PresupuestoItemUi,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit,
) {
    val colorBarra = when {
        item.excedido -> ColorEgreso
        item.progreso >= 0.8f -> ColorEmpresa
        else -> AcentoTealClaro
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(parsearColorHex(item.categoriaColorHex)),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.categoriaNombre,
                            color = TextoPrimario,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.excedido) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ColorEgreso.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "Excedido",
                                    color = ColorEgreso,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(text = item.perfilNombre, color = TextoSecundario, fontSize = 12.sp)
                }
                IconButton(onClick = onEditar, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar presupuesto",
                        tint = TextoSecundario,
                        modifier = Modifier.size(17.dp),
                    )
                }
                IconButton(onClick = onSolicitarEliminar, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Eliminar presupuesto",
                        tint = ColorEgreso,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SuperficieVariante),
            ) {
                val fraccion = item.progreso.coerceIn(0f, 1f)
                if (fraccion > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraccion)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colorBarra),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatearMontoCentavos(item.gastadoCentavos, moneda = item.moneda)} de ${formatearMontoCentavos(item.limiteCentavos, moneda = item.moneda)}",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                )
                Text(
                    text = "${item.porcentaje}%",
                    color = colorBarra,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun TarjetaMetaAhorroItem(
    meta: MetaAhorroItemUi,
    onAportar: () -> Unit,
    onEditar: () -> Unit,
    onSolicitarEliminar: () -> Unit,
) {
    val colorMeta = parsearColorHex(meta.colorHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colorMeta),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = meta.nombre,
                            color = TextoPrimario,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (meta.completada) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ColorIngreso.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "Completada",
                                    color = ColorIngreso,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(text = meta.perfilNombre, color = TextoSecundario, fontSize = 12.sp)
                }
                IconButton(onClick = onEditar, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar meta",
                        tint = TextoSecundario,
                        modifier = Modifier.size(17.dp),
                    )
                }
                IconButton(onClick = onSolicitarEliminar, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Eliminar meta",
                        tint = ColorEgreso,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SuperficieVariante),
            ) {
                val fraccion = meta.progreso.coerceIn(0f, 1f)
                if (fraccion > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraccion)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colorMeta),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatearMontoCentavos(meta.montoAhorradoCentavos, moneda = meta.moneda)} de ${formatearMontoCentavos(meta.montoObjetivoCentavos, moneda = meta.moneda)}",
                        color = TextoSecundario,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${meta.porcentaje}% completado",
                        color = colorMeta,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AcentoTeal,
                    border = BorderStroke(1.dp, AcentoTealBorde),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAportar),
                ) {
                    Text(
                        text = "+ Aportar",
                        color = TextoPrimario,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipFiltroPresupuesto(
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
private fun DialogoPresupuesto(
    presupuestoEnEdicion: PresupuestoItemUi?,
    categorias: List<EtiquetaCategoriaUi>,
    perfiles: List<OpcionCatalogoUi>,
    perfilInicialId: UUID?,
    moneda: String,
    mensajeError: String?,
    onCerrar: () -> Unit,
    onGuardar: (categoriaId: UUID, perfilId: UUID, limiteTexto: String) -> Unit,
) {
    var categoriaId by remember(presupuestoEnEdicion?.id, categorias) {
        mutableStateOf(presupuestoEnEdicion?.categoriaId ?: categorias.firstOrNull()?.id)
    }
    var perfilId by remember(presupuestoEnEdicion?.id, perfiles) {
        mutableStateOf(
            presupuestoEnEdicion?.perfilId
                ?: perfilInicialId?.takeIf { id -> perfiles.any { it.id == id } }
                ?: perfiles.firstOrNull()?.id,
        )
    }
    var limiteTexto by remember(presupuestoEnEdicion?.id) {
        mutableStateOf(
            presupuestoEnEdicion?.let { formatearCentavosParaEntrada(it.limiteCentavos) }.orEmpty(),
        )
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = {
            Text(
                text = if (presupuestoEnEdicion != null) "Editar presupuesto" else "Nuevo presupuesto",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Categoría de gasto", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categorias, key = { it.id }) { cat ->
                        val sel = cat.id == categoriaId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AcentoTeal else SuperficieTarjetaItem,
                            border = BorderStroke(1.dp, if (sel) AcentoTealBorde else BordeSutil),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { categoriaId = cat.id },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(parsearColorHex(cat.colorHex)),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.nombre,
                                    color = if (sel) TextoPrimario else TextoSecundario,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Perfil", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(perfiles, key = { it.id }) { perfil ->
                        val sel = perfil.id == perfilId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AcentoTeal else SuperficieTarjetaItem,
                            border = BorderStroke(1.dp, if (sel) AcentoTealBorde else BordeSutil),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { perfilId = perfil.id },
                        ) {
                            Text(
                                text = perfil.nombre,
                                color = if (sel) TextoPrimario else TextoSecundario,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Límite mensual", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                CampoMontoDialogo(
                    valor = limiteTexto,
                    simbolo = simboloMoneda(moneda),
                    placeholder = "Ej. 500.000",
                    onCambiar = { limiteTexto = it },
                )

                if (mensajeError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = mensajeError, color = ColorEgreso, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            val habilitado = categoriaId != null && perfilId != null && limiteTexto.isNotBlank()
            TextButton(
                onClick = {
                    val cat = categoriaId ?: return@TextButton
                    val perf = perfilId ?: return@TextButton
                    onGuardar(cat, perf, limiteTexto)
                },
                enabled = habilitado,
            ) {
                Text(
                    text = if (presupuestoEnEdicion != null) "Guardar" else "Agregar",
                    color = if (habilitado) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar", color = TextoSecundario)
            }
        },
    )
}

@Composable
private fun DialogoMetaAhorro(
    metaEnEdicion: MetaAhorroItemUi?,
    perfiles: List<OpcionCatalogoUi>,
    perfilInicialId: UUID?,
    moneda: String,
    mensajeError: String?,
    onCerrar: () -> Unit,
    onGuardar: (nombre: String, perfilId: UUID, objetivoTexto: String, ahorradoTexto: String, colorHex: String) -> Unit,
) {
    var nombre by remember(metaEnEdicion?.id) {
        mutableStateOf(metaEnEdicion?.nombre.orEmpty())
    }
    var perfilId by remember(metaEnEdicion?.id, perfiles) {
        mutableStateOf(
            metaEnEdicion?.perfilId
                ?: perfilInicialId?.takeIf { id -> perfiles.any { it.id == id } }
                ?: perfiles.firstOrNull()?.id,
        )
    }
    var objetivoTexto by remember(metaEnEdicion?.id) {
        mutableStateOf(
            metaEnEdicion?.let { formatearCentavosParaEntrada(it.montoObjetivoCentavos) }.orEmpty(),
        )
    }
    var ahorradoTexto by remember(metaEnEdicion?.id) {
        mutableStateOf(
            metaEnEdicion?.takeIf { it.montoAhorradoCentavos > 0L }
                ?.let { formatearCentavosParaEntrada(it.montoAhorradoCentavos) }
                .orEmpty(),
        )
    }
    var colorHex by remember(metaEnEdicion?.id) {
        mutableStateOf(metaEnEdicion?.colorHex ?: COLORES_META.first())
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = {
            Text(
                text = if (metaEnEdicion != null) "Editar meta" else "Nueva meta de ahorro",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Nombre", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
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
                            Text("Ej. Fondo de emergencia", color = TextoSecundario, fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            singleLine = true,
                            cursorBrush = SolidColor(AcentoTealClaro),
                            textStyle = TextStyle(color = TextoPrimario, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Perfil", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(perfiles, key = { it.id }) { perfil ->
                        val sel = perfil.id == perfilId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AcentoTeal else SuperficieTarjetaItem,
                            border = BorderStroke(1.dp, if (sel) AcentoTealBorde else BordeSutil),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { perfilId = perfil.id },
                        ) {
                            Text(
                                text = perfil.nombre,
                                color = if (sel) TextoPrimario else TextoSecundario,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Monto objetivo", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                CampoMontoDialogo(
                    valor = objetivoTexto,
                    simbolo = simboloMoneda(moneda),
                    placeholder = "Ej. 2.000.000",
                    onCambiar = { objetivoTexto = it },
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (metaEnEdicion != null) "Monto ahorrado actual" else "Ahorro inicial (opcional)",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                CampoMontoDialogo(
                    valor = ahorradoTexto,
                    simbolo = simboloMoneda(moneda),
                    placeholder = "0",
                    onCambiar = { ahorradoTexto = it },
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Color", color = TextoSecundario, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    COLORES_META.forEach { hex ->
                        val seleccionado = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(parsearColorHex(hex))
                                .border(
                                    width = if (seleccionado) 2.5.dp else 0.dp,
                                    color = if (seleccionado) TextoPrimario else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = hex },
                        )
                    }
                }

                if (mensajeError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = mensajeError, color = ColorEgreso, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            val habilitado = nombre.isNotBlank() && perfilId != null && objetivoTexto.isNotBlank()
            TextButton(
                onClick = {
                    val perf = perfilId ?: return@TextButton
                    onGuardar(nombre, perf, objetivoTexto, ahorradoTexto, colorHex)
                },
                enabled = habilitado,
            ) {
                Text(
                    text = if (metaEnEdicion != null) "Guardar" else "Crear",
                    color = if (habilitado) AcentoTealClaro else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar", color = TextoSecundario)
            }
        },
    )
}

@Composable
private fun DialogoAporteMeta(
    meta: MetaAhorroItemUi,
    mensajeError: String?,
    onCerrar: () -> Unit,
    onConfirmar: (montoTexto: String, esRetiro: Boolean) -> Unit,
) {
    var esRetiro by remember(meta.id) { mutableStateOf(false) }
    var montoTexto by remember(meta.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = SuperficieOscura,
        titleContentColor = TextoPrimario,
        textContentColor = TextoSecundario,
        title = {
            Text(
                text = meta.nombre,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Ahorrado: ${formatearMontoCentavos(meta.montoAhorradoCentavos, moneda = meta.moneda)} / ${formatearMontoCentavos(meta.montoObjetivoCentavos, moneda = meta.moneda)}",
                    color = TextoSecundario,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuperficieTarjetaItem,
                    border = BorderStroke(1.dp, BordeSutil),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(false to "Aportar", true to "Retirar").forEach { (retiro, etiqueta) ->
                            val sel = esRetiro == retiro
                            val colorActivo = if (retiro) ColorEgreso else AcentoTeal
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) colorActivo else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { esRetiro = retiro },
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = etiqueta,
                                        color = if (sel) TextoPrimario else TextoSecundario,
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                CampoMontoDialogo(
                    valor = montoTexto,
                    simbolo = simboloMoneda(meta.moneda),
                    placeholder = "Ej. 100.000",
                    onCambiar = { montoTexto = it },
                )
                if (mensajeError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = mensajeError, color = ColorEgreso, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            val habilitado = montoTexto.isNotBlank()
            TextButton(
                onClick = { onConfirmar(montoTexto, esRetiro) },
                enabled = habilitado,
            ) {
                Text(
                    text = if (esRetiro) "Retirar" else "Aportar",
                    color = if (habilitado) (if (esRetiro) ColorEgreso else AcentoTealClaro) else TextoSecundario,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar", color = TextoSecundario)
            }
        },
    )
}

@Composable
private fun CampoMontoDialogo(
    valor: String,
    simbolo: String,
    placeholder: String,
    onCambiar: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SuperficieTarjetaItem,
        border = BorderStroke(1.dp, BordeSutil),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(simbolo, color = TextoSecundario, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (valor.isEmpty()) {
                    Text(placeholder, color = TextoSecundario, fontSize = 14.sp)
                }
                BasicTextField(
                    value = valor,
                    onValueChange = onCambiar,
                    singleLine = true,
                    cursorBrush = SolidColor(AcentoTealClaro),
                    textStyle = TextStyle(color = TextoPrimario, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun IconoChevron(
    color: Color,
    derecha: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            if (derecha) {
                moveTo(w * 0.35f, h * 0.20f)
                lineTo(w * 0.65f, h * 0.50f)
                lineTo(w * 0.35f, h * 0.80f)
            } else {
                moveTo(w * 0.65f, h * 0.20f)
                lineTo(w * 0.35f, h * 0.50f)
                lineTo(w * 0.65f, h * 0.80f)
            }
        }
        drawPath(path = path, color = color, style = stroke)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111518)
@Composable
private fun PresupuestosScreenPreview() {
    val catId = UUID.randomUUID()
    val perfId = UUID.randomUUID()
    ContaAppTheme {
        PresupuestosScreen(
            state = PresupuestosUiState(
                mes = 12,
                anio = 2026,
                filtros = listOf(FiltroPerfilUi(perfId, "Personal")),
                totalPresupuestadoCentavos = 100_000_000L,
                totalGastadoCentavos = 72_000_000L,
                presupuestos = listOf(
                    PresupuestoItemUi(
                        id = UUID.randomUUID(),
                        categoriaId = catId,
                        categoriaNombre = "Casa",
                        categoriaColorHex = "#38BDF8",
                        perfilId = perfId,
                        perfilNombre = "Personal",
                        limiteCentavos = 50_000_000L,
                        gastadoCentavos = 54_000_000L,
                    ),
                    PresupuestoItemUi(
                        id = UUID.randomUUID(),
                        categoriaId = UUID.randomUUID(),
                        categoriaNombre = "Personal",
                        categoriaColorHex = "#E87A5D",
                        perfilId = perfId,
                        perfilNombre = "Personal",
                        limiteCentavos = 50_000_000L,
                        gastadoCentavos = 18_000_000L,
                    ),
                ),
            ),
            onAbrirMenu = {},
            onAbrirPerfil = {},
            onMesAnterior = {},
            onMesSiguiente = {},
            onSeleccionarFiltro = {},
            onAbrirNuevo = {},
            onAbrirEditar = {},
            onCerrarDialogo = {},
            onGuardarPresupuesto = { _, _, _ -> },
            onEliminarPresupuesto = {},
        )
    }
}
