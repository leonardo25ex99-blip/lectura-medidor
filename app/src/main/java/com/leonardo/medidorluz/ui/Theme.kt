package com.leonardo.medidorluz.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Azul = Color(0xFF0B7A4B)
val VerdeClaro = Color(0xFF14A06A)
val Ambar = Color(0xFFFFC928)
val AzulOscuro = Color(0xFF06402A)
val RojoManecilla = Color(0xFFD32F2F)
val Verde = Color(0xFF2E9D4F)
val GrisBorde = Color(0xFFB8C2CF)

private val colores = lightColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EFE3),
    onPrimaryContainer = AzulOscuro,
    secondary = Color(0xFF3E8E6A),
    background = Color(0xFFF2F5F3),
    surface = Color.White,
    surfaceVariant = Color(0xFFE4EAE6),
)

@Composable
fun MedidorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, content = content)
}
