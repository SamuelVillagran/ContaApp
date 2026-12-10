package com.contaapp.core.ui.theme

import androidx.compose.ui.graphics.Color

val FondoOscuro = Color(0xFF111518)
val SuperficieOscura = Color(0xFF1B2227)
val SuperficieVariante = Color(0xFF232B31)
val SuperficieTarjetaItem = Color(0xFF181E23)
val BordeSutil = Color(0xFF2B363E)

val AcentoTeal = Color(0xFF27454D)
val AcentoTealBorde = Color(0xFF3A626C)
val AcentoTealClaro = Color(0xFF4FB3BF)

val TextoPrimario = Color(0xFFF1F5F9)
val TextoSecundario = Color(0xFF8B99A4)

val ColorIngreso = Color(0xFF4ADE80)
val ColorEgreso = Color(0xFFE0635A)
val ColorTransferencia = Color(0xFF38BDF8)

val ColorCasa = Color(0xFF38BDF8)
val ColorPersonal = Color(0xFFE87A5D)
val ColorEmpresa = Color(0xFFF2B84B)
val ColorAhorro = Color(0xFF34D399)

fun parsearColorHex(colorHex: String, respaldo: Color = AcentoTealClaro): Color {
    return runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
        .getOrDefault(respaldo)
}
