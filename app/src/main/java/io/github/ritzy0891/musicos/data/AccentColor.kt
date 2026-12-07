package io.github.ritzy0891.musicos.data

import android.graphics.Bitmap
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette

/**
 * «Color de la canción»: color dominante de la carátula, ajustado para que el
 * texto blanco se lea bien encima.
 */
object AccentColor {
    /** Orquídea oscurecida: se usa cuando la canción no tiene carátula. */
    const val DEFAULT: Int = 0xFFA23B52.toInt()

    fun from(bmp: Bitmap?): Int {
        if (bmp == null) return DEFAULT
        val p = Palette.from(bmp).maximumColorCount(16).generate()
        val dominant = p.dominantSwatch
        val vibrant = p.vibrantSwatch ?: p.darkVibrantSwatch
        val sw = when {
            dominant == null -> vibrant
            dominant.hsl[1] < 0.18f && vibrant != null && vibrant.population * 4 > dominant.population -> vibrant
            else -> dominant
        } ?: return DEFAULT
        val hsl = sw.hsl.copyOf()
        hsl[2] = hsl[2].coerceIn(0.22f, 0.42f)
        return ColorUtils.HSLToColor(hsl)
    }

    /** Mismo tono, más oscuro (factor < 1). */
    fun shade(color: Int, factor: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = (hsl[2] * factor).coerceIn(0f, 1f)
        return ColorUtils.HSLToColor(hsl)
    }
}
