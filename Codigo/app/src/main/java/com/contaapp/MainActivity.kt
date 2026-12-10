package com.contaapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.contaapp.core.domain.model.TipoMovimiento
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.feature.transactions.ui.DistribucionUi
import com.contaapp.feature.transactions.ui.EtiquetaCategoriaUi
import com.contaapp.feature.transactions.ui.FiltroPerfilUi
import com.contaapp.feature.transactions.ui.InicioScreen
import com.contaapp.feature.transactions.ui.InicioUiState
import com.contaapp.feature.transactions.ui.NuevoMovimientoSheet
import com.contaapp.feature.transactions.ui.NuevoMovimientoUiState
import com.contaapp.feature.transactions.ui.TransaccionItemUi
import java.time.LocalDate
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            ContaAppTheme {
                ContaAppRoot()
            }
        }
    }
}

private data class MovimientoRegistrado(
    val categoria: EtiquetaCategoriaUi,
    val item: TransaccionItemUi,
)

@Composable
private fun ContaAppRoot() {
    val hoy = remember { LocalDate.now() }
    val categoriasBase = remember {
        listOf(
            EtiquetaCategoriaUi(UUID.randomUUID(), "Casa", "#38BDF8"),
            EtiquetaCategoriaUi(UUID.randomUUID(), "Personal", "#E87A5D"),
            EtiquetaCategoriaUi(UUID.randomUUID(), "Empresa", "#F2B84B"),
            EtiquetaCategoriaUi(UUID.randomUUID(), "Ahorro", "#34D399"),
        )
    }

    var movimientosRegistrados by remember { mutableStateOf(emptyList<MovimientoRegistrado>()) }
    var filtroSeleccionadoId by remember { mutableStateOf<UUID?>(null) }
    var mostrarNuevoMovimiento by remember { mutableStateOf(false) }
    var nuevoMovimientoState by remember {
        mutableStateOf(
            NuevoMovimientoUiState(
                categorias = categoriasBase,
                categoriaSeleccionadaId = categoriasBase.first().id,
            ),
        )
    }

    val filtros = remember(movimientosRegistrados) {
        movimientosRegistrados
            .map { it.categoria }
            .distinctBy { it.id }
            .map { FiltroPerfilUi(id = it.id, nombre = it.nombre) }
    }

    val movimientosFiltrados = remember(movimientosRegistrados, filtroSeleccionadoId) {
        if (filtroSeleccionadoId == null) {
            movimientosRegistrados
        } else {
            movimientosRegistrados.filter { it.categoria.id == filtroSeleccionadoId }
        }
    }

    val saldoDisponibleCentavos = remember(movimientosFiltrados) {
        movimientosFiltrados.sumOf { registro ->
            when (registro.item.tipo) {
                TipoMovimiento.INGRESO -> registro.item.montoCentavos
                TipoMovimiento.EGRESO -> -registro.item.montoCentavos
                TipoMovimiento.TRANSFERENCIA -> 0L
            }
        }
    }

    val distribucion = remember(movimientosRegistrados) {
        movimientosRegistrados
            .groupBy { it.categoria }
            .map { (categoria, registros) ->
                DistribucionUi(
                    etiqueta = categoria.nombre,
                    montoCentavos = registros.sumOf { it.item.montoCentavos },
                    colorHex = categoria.colorHex,
                )
            }
    }

    val inicioState = InicioUiState(
        mes = hoy.monthValue,
        anio = hoy.year,
        saldoDisponibleCentavos = saldoDisponibleCentavos,
        filtros = filtros,
        filtroPerfilId = filtroSeleccionadoId,
        distribucion = distribucion,
        transacciones = movimientosFiltrados.map { it.item },
        mostrarNuevoMovimiento = mostrarNuevoMovimiento,
    )

    InicioScreen(
        state = inicioState,
        onAbrirMenu = {},
        onAbrirPerfil = {},
        onSeleccionarFiltro = { filtroSeleccionadoId = it },
        onSeleccionarTransaccion = {},
        onAbrirNuevoMovimiento = {
            nuevoMovimientoState = NuevoMovimientoUiState(
                categorias = categoriasBase,
                categoriaSeleccionadaId = categoriasBase.first().id,
            )
            mostrarNuevoMovimiento = true
        },
    )

    if (mostrarNuevoMovimiento) {
        NuevoMovimientoSheet(
            state = nuevoMovimientoState,
            onCerrar = { mostrarNuevoMovimiento = false },
            onCambiarMonto = { monto ->
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    montoTexto = monto,
                    mensajeAviso = null,
                )
            },
            onCambiarTipo = { tipo ->
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    tipo = tipo,
                    mensajeAviso = null,
                )
            },
            onSeleccionarCategoria = { categoriaId ->
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    categoriaSeleccionadaId = categoriaId,
                    mensajeAviso = null,
                )
            },
            onCambiarDescripcion = { descripcion ->
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    descripcion = descripcion,
                    mensajeAviso = null,
                )
            },
            onAdjuntarComprobante = {
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    mensajeAviso = "Adjuntar comprobante estará disponible próximamente",
                )
            },
            onEntradaVoz = {
                nuevoMovimientoState = nuevoMovimientoState.copy(
                    mensajeAviso = "Entrada por voz estará disponible próximamente",
                )
            },
            onGuardar = {
                val montoCentavos = nuevoMovimientoState.montoCentavos ?: return@NuevoMovimientoSheet
                val categoria = categoriasBase.firstOrNull {
                    it.id == nuevoMovimientoState.categoriaSeleccionadaId
                } ?: return@NuevoMovimientoSheet

                val nuevoRegistro = MovimientoRegistrado(
                    categoria = categoria,
                    item = TransaccionItemUi(
                        id = UUID.randomUUID(),
                        descripcion = nuevoMovimientoState.descripcion.trim(),
                        montoCentavos = montoCentavos,
                        tipo = nuevoMovimientoState.tipo,
                        colorHex = categoria.colorHex,
                    ),
                )
                movimientosRegistrados = listOf(nuevoRegistro) + movimientosRegistrados
                filtroSeleccionadoId = null
                mostrarNuevoMovimiento = false
            },
        )
    }
}
