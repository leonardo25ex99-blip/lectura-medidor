package com.leonardo.medidorluz.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Azul = Color(0xFF1E63B5)
val AzulOscuro = Color(0xFF0B2D55)
val RojoManecilla = Color(0xFFD32F2F)
val Verde = Color(0xFF2E9D4F)
val GrisBorde = Color(0xFFB8C2CF)

private val colores = lightColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8F7),
    onPrimaryContainer = AzulOscuro,
    secondary = Color(0xFF4A6FA5),
    background = Color(0xFFF4F6F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFEAEEF3),
)

@Composable
fun MedidorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = content)
}
