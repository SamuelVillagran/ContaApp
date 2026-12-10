package com.contaapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.contaapp.core.ui.theme.ContaAppTheme
import com.contaapp.core.ui.theme.SuperficieOscura
import com.contaapp.core.ui.theme.TextoPrimario
import com.contaapp.core.ui.theme.TextoSecundario
import com.contaapp.feature.transactions.ui.InicioScreen
import com.contaapp.feature.transactions.ui.InicioUiState
import java.time.LocalDate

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

@Composable
private fun ContaAppRoot() {
    val hoy = remember { LocalDate.now() }
    var mostrarNuevoMovimiento by remember { mutableStateOf(false) }

    val state = InicioUiState(
        mes = hoy.monthValue,
        anio = hoy.year,
        mostrarNuevoMovimiento = mostrarNuevoMovimiento,
    )

    InicioScreen(
        state = state,
        onAbrirMenu = {},
        onAbrirPerfil = {},
        onSeleccionarFiltro = {},
        onSeleccionarTransaccion = {},
        onAbrirNuevoMovimiento = { mostrarNuevoMovimiento = true },
    )

    if (mostrarNuevoMovimiento) {
        AlertDialog(
            onDismissRequest = { mostrarNuevoMovimiento = false },
            containerColor = SuperficieOscura,
            titleContentColor = TextoPrimario,
            textContentColor = TextoSecundario,
            title = { Text("Nuevo movimiento") },
            text = { Text("Pantalla de registro en construcción.") },
            confirmButton = {
                TextButton(onClick = { mostrarNuevoMovimiento = false }) {
                    Text("Cerrar")
                }
            },
        )
    }
}
