package com.contaapp.feature.budgets.ui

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
import java.util.UUID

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
) {
    var presupuestoPorEliminar by remember { mutableStateOf<PresupuestoItemUi?>(null) }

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
                    onClick = onAbrirNuevo,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = AcentoTeal,
                    contentColor = TextoPrimario,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nuevo presupuesto",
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
                modifier = Modifier.padding(horizontal = 20.dp),
            )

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

            if (state.presupuestos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Aún no tienes presupuestos para este mes. Toca + para crear una meta.",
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
        }
    }

    if (state.mostrarDialogoPresupuesto) {
        DialogoPresupuesto(
            presupuestoEnEdicion = state.presupuestoEnEdicion,
            categorias = state.categoriasEgreso,
            perfiles = state.perfiles,
            perfilInicialId = state.filtroPerfilId,
            mensajeError = state.errorDialogo,
            onCerrar = onCerrarDialogo,
            onGuardar = onGuardarPresupuesto,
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
                    text = formatearMontoCentavos(totalPresupuestado),
                    color = TextoPrimario,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (restante >= 0L) {
                        "Disponible ${formatearMontoCentavos(restante)}"
                    } else {
                        "Excedido ${formatearMontoCentavos(-restante)}"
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
                text = "Gastado: ${formatearMontoCentavos(totalGastado)}",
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
                    text = "${formatearMontoCentavos(item.gastadoCentavos)} de ${formatearMontoCentavos(item.limiteCentavos)}",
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
                        Text("$", color = TextoSecundario, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (limiteTexto.isEmpty()) {
                                Text("Ej. 500.000", color = TextoSecundario, fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = limiteTexto,
                                onValueChange = { limiteTexto = it },
                                singleLine = true,
                                cursorBrush = SolidColor(AcentoTealClaro),
                                textStyle = TextStyle(color = TextoPrimario, fontSize = 14.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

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
