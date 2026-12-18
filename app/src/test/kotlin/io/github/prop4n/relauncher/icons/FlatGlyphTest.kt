package io.github.prop4n.relauncher.icons

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlatGlyphTest {

    private val clear = 0x00000000
    private val black = 0xFF000000.toInt()
    private val nearBlack = 0xFF141414.toInt()
    private val red = 0xFFE53935.toInt()
    private val blue = 0xFF1E88E5.toInt()

    /** A 10 by 10 square with [count] pixels of the given colors, cycled, and the rest clear. */
    private fun icon(count: Int, vararg colors: Int) = IntArray(100) { if (it < count) colors[it % colors.size] else clear }

    @Test
    fun aOneColorGlyphIsFlat() {
        assertTrue(FlatGlyph.isFlat(icon(30, black, nearBlack)))
    }

    @Test
    fun aColorfulIconIsNot() {
        assertFalse(FlatGlyph.isFlat(icon(30, red, blue)))
    }

    @Test
    fun aFullTileIsNotAGlyphEvenInOneColor() {
        assertFalse(FlatGlyph.isFlat(icon(100, black)))
    }

    @Test
    fun anEmptyIconIsNot() {
        assertFalse(FlatGlyph.isFlat(icon(0, black)))
    }
}
