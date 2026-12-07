package io.github.ritzy0891.musicos.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import io.github.ritzy0891.musicos.AppStyle
import io.github.ritzy0891.musicos.data.AccentColor

/** Colores de la biblioteca según el estilo elegido y el color de la canción. */
data class Look(
    val style: AppStyle,
    val accent: Color,
    val bg: Color,
    val text: Color,
    val subtext: Color,
    val searchBg: Color,
    val searchText: Color,
    val pillSelectedBg: Color,
    val pillSelectedText: Color,
    val pillText: Color,
    val rowPlaying: Color,
    val miniBg: Color,
    val navBg: Color,
    /** true = fondo oscuro (iconos de la barra de estado en blanco). */
    val darkBg: Boolean,
)

fun lookFor(style: AppStyle, accent: Color): Look {
    val accentArgb = accent.toArgb()
    return when (style) {
        AppStyle.CLASICO -> Look(
            style, accent,
            bg = Color.White, text = Color(0xFF111111), subtext = Color(0xFF5F5F5F),
            searchBg = Color(0xFFF1F1F1), searchText = Color(0xFF666666),
            pillSelectedBg = Color(0xFF111111), pillSelectedText = Color.White, pillText = Color(0xFF555555),
            rowPlaying = accent.copy(alpha = 0.12f).compositeOver(Color.White),
            miniBg = accent, navBg = Color.White, darkBg = false,
        )
        AppStyle.COLOR -> {
            val bg = Color(AccentColor.shade(accentArgb, 0.75f))
            Look(
                style, accent,
                bg = bg, text = Color.White, subtext = Color.White.copy(alpha = 0.8f),
                searchBg = Color.Black.copy(alpha = 0.2f), searchText = Color.White.copy(alpha = 0.8f),
                pillSelectedBg = Color.White, pillSelectedText = bg, pillText = Color.White.copy(alpha = 0.8f),
                rowPlaying = Color.White.copy(alpha = 0.14f),
                miniBg = Color(AccentColor.shade(accentArgb, 0.55f)), navBg = bg, darkBg = true,
            )
        }
        AppStyle.OSCURO -> Look(
            style, accent,
            bg = Color(0xFF0E0E10), text = Color(0xFFF2F2F4), subtext = Color(0xFFA9A9B2),
            searchBg = Color(0xFF1C1C20), searchText = Color(0xFFA9A9B2),
            pillSelectedBg = Color(0xFF3A3A44), pillSelectedText = Color.White, pillText = Color(0xFFB5B5BD),
            rowPlaying = Color(0xFF26262B),
            miniBg = accent, navBg = Color(0xFF17171A), darkBg = true,
        )
    }
}
