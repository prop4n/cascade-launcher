package io.github.prop4n.relauncher.icons

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** The outline every icon is cut to. */
enum class IconShape { CIRCLE, SQUIRCLE, ROUNDED, SQUARE }

/** What sits under a themed icon or a glyph. */
enum class IconFill {
    /** A tile in the theme's colors. */
    FILLED,

    /** Only the tile's outline, in the color of the text. */
    OUTLINE,

    /** Nothing: the glyph alone, in the color of the text. */
    BARE,
}

object IconShapes {

    /** The squircle's exponent: 2 is a circle, higher tends to a square. */
    const val SQUIRCLE_POWER = 4.0

    /** Corner radius as a share of the icon's size, for the shapes drawn as rounded squares. */
    fun cornerShare(shape: IconShape): Float = when (shape) {
        IconShape.CIRCLE -> 0.5f
        IconShape.SQUIRCLE -> 0.5f
        IconShape.ROUNDED -> 0.24f
        IconShape.SQUARE -> 0.08f
    }

    /**
     * Points around a superellipse of the given half-size centered on (0, 0), starting on the
     * right and turning counterclockwise in screen terms.
     */
    fun superellipse(halfSize: Float, count: Int = 96, power: Double = SQUIRCLE_POWER): List<Pair<Float, Float>> =
        (0 until count).map { i ->
            val t = 2 * Math.PI * i / count
            val c = cos(t)
            val s = sin(t)
            val x = halfSize * sign(c) * abs(c).pow(2 / power)
            val y = halfSize * sign(s) * abs(s).pow(2 / power)
            x.toFloat() to y.toFloat()
        }
}
