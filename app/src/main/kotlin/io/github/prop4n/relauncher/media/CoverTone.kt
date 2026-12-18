package io.github.prop4n.relauncher.media

import io.github.prop4n.relauncher.ui.ColorMath

/** The color a cover gives the player card: its own hue, dark enough for light text. */
object CoverTone {

    private const val MAX_LIGHTNESS = 0.28f
    private const val MIN_LIGHTNESS = 0.12f
    private const val MAX_SATURATION = 0.55f
    private const val OPAQUE = 128

    /** [pixels] are ARGB. Saturated pixels count more, so a cover's color wins over its grays. */
    fun of(pixels: IntArray): Int? {
        var r = 0.0
        var g = 0.0
        var b = 0.0
        var weight = 0.0
        for (p in pixels) {
            if (p ushr 24 < OPAQUE) continue
            val hsl = ColorMath.toHsl(p or (0xFF shl 24))
            val w = 0.15 + hsl[1] * (1 - kotlin.math.abs(2 * hsl[2] - 1))
            r += (p shr 16 and 0xFF) * w
            g += (p shr 8 and 0xFF) * w
            b += (p and 0xFF) * w
            weight += w
        }
        if (weight == 0.0) return null
        val mean = (0xFF shl 24) or ((r / weight).toInt() shl 16) or ((g / weight).toInt() shl 8) or (b / weight).toInt()
        val hsl = ColorMath.toHsl(mean)
        return ColorMath.fromHsl(
            hsl[0],
            hsl[1].coerceAtMost(MAX_SATURATION),
            hsl[2].coerceIn(MIN_LIGHTNESS, MAX_LIGHTNESS),
        )
    }
}
