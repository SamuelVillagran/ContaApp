package com.contaapp.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ContaAppDarkColorScheme = darkColorScheme(
    background = FondoOscuro,
    surface = SuperficieOscura,
    surfaceVariant = SuperficieVariante,
    primary = AcentoTealClaro,
    primaryContainer = AcentoTeal,
    onBackground = TextoPrimario,
    onSurface = TextoPrimario,
    onSurfaceVariant = TextoSecundario,
    onPrimaryContainer = TextoPrimario,
    outline = BordeSutil,
    error = ColorEgreso,
)

@Composable
fun ContaAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ContaAppDarkColorScheme,
        content = content,
    )
}
