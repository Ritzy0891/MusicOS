package io.github.ritzy0891.musicos.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Color Orquídea de la versión de PC. Los demás temas fijos llegan después. */
val Orquidea = Color(0xFFD56199)

private val Light = lightColorScheme(
    primary = Orquidea,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE3EE),
    onPrimaryContainer = Color(0xFF5A1238),
    secondaryContainer = Color(0xFFF6E9EF),
    background = Color.White,
    surface = Color.White,
    surfaceContainer = Color(0xFFF7F2F4),
    surfaceContainerHigh = Color(0xFFF1EAEE),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFF08DBC),
    onPrimary = Color(0xFF4A0D2E),
    primaryContainer = Color(0xFF6E2A4C),
    onPrimaryContainer = Color(0xFFFFD8E8),
    secondaryContainer = Color(0xFF3A2C33),
    background = Color(0xFF121012),
    surface = Color(0xFF121012),
    surfaceContainer = Color(0xFF1E1A1D),
    surfaceContainerHigh = Color(0xFF282226),
)

@Composable
fun MusicTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        content = content,
    )
}
