package io.github.prop4n.relauncher.icons

/**
 * Tells a one-color glyph (a black music note, say) from a real icon. Some apps ship their
 * shortcut icons as bare glyphs meant to sit on a light disc; on a dark panel they vanish, so
 * the panel draws them in its own ink instead.
 */
object FlatGlyph {

    private const val OPAQUE = 128
    private const val MAX_COVER = 0.6f
    private const val MAX_SPREAD = 40

    /** [pixels] are ARGB values. A glyph leaves most of its square empty and uses one color. */
    fun isFlat(pixels: IntArray): Boolean {
        var opaque = 0
        var minR = 255; var maxR = 0
        var minG = 255; var maxG = 0
        var minB = 255; var maxB = 0
        for (p in pixels) {
            if (p ushr 24 < OPAQUE) continue
            opaque++
            val r = p shr 16 and 0xFF
            val g = p shr 8 and 0xFF
            val b = p and 0xFF
            if (r < minR) minR = r
            if (r > maxR) maxR = r
            if (g < minG) minG = g
            if (g > maxG) maxG = g
            if (b < minB) minB = b
            if (b > maxB) maxB = b
        }
        if (opaque == 0 || opaque > pixels.size * MAX_COVER) return false
        return maxR - minR <= MAX_SPREAD && maxG - minG <= MAX_SPREAD && maxB - minB <= MAX_SPREAD
    }
}
