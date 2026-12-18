package io.github.prop4n.relauncher.ui

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Color arithmetic on ARGB ints, free of Android so palettes can be tested on the JVM. */
object ColorMath {

    fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha * 255f + 0.5f).toInt().coerceIn(0, 255) shl 24)

    /** Hue in degrees, saturation and lightness from 0 to 1. */
    fun toHsl(color: Int): FloatArray {
        val r = channel(color, 16)
        val g = channel(color, 8)
        val b = channel(color, 0)
        val high = max(r, max(g, b))
        val low = min(r, min(g, b))
        val lightness = (high + low) / 2f
        val delta = high - low
        if (delta == 0f) return floatArrayOf(0f, 0f, lightness)
        val saturation = delta / (1f - abs(2f * lightness - 1f))
        val hue = when (high) {
            r -> ((g - b) / delta).mod(6f)
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        } * 60f
        return floatArrayOf(hue, saturation, lightness)
    }

    fun fromHsl(hue: Float, saturation: Float, lightness: Float): Int {
        val chroma = (1f - abs(2f * lightness - 1f)) * saturation
        val x = chroma * (1f - abs((hue / 60f).mod(2f) - 1f))
        val m = lightness - chroma / 2f
        val (r, g, b) = when ((hue / 60f).toInt().mod(6)) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        fun byte(v: Float) = ((v + m) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (byte(r) shl 16) or (byte(g) shl 8) or byte(b)
    }

    /** WCAG relative luminance, 0 for black to 1 for white. */
    fun luminance(color: Int): Double {
        fun linear(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(channel(color, 16)) + 0.7152 * linear(channel(color, 8)) +
            0.0722 * linear(channel(color, 0))
    }

    /** WCAG contrast ratio, from 1 (none) to 21 (black on white). */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun channel(color: Int, shift: Int): Float = ((color shr shift) and 0xFF) / 255f
}
