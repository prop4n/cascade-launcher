package io.github.prop4n.cascade.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMathTest {

    @Test
    fun blackOnWhiteHasTheMaximumContrast() {
        assertEquals(21.0, ColorMath.contrast(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
    }

    @Test
    fun aColorAgainstItselfHasNoContrast() {
        assertEquals(1.0, ColorMath.contrast(0xFF3A7BD5.toInt(), 0xFF3A7BD5.toInt()), 0.0001)
    }

    @Test
    fun hslConvertsKnownColors() {
        val red = ColorMath.toHsl(0xFFFF0000.toInt())
        assertEquals(0f, red[0], 0.01f)
        assertEquals(1f, red[1], 0.01f)
        assertEquals(0.5f, red[2], 0.01f)
        assertEquals(120f, ColorMath.toHsl(0xFF00FF00.toInt())[0], 0.01f)
        assertEquals(240f, ColorMath.toHsl(0xFF0000FF.toInt())[0], 0.01f)
    }

    @Test
    fun hslRoundTripsThroughRgb() {
        for (color in listOf(0xFF3A7BD5, 0xFFD58A3A, 0xFF8FC4B3, 0xFF2B332F)) {
            val hsl = ColorMath.toHsl(color.toInt())
            val back = ColorMath.fromHsl(hsl[0], hsl[1], hsl[2])
            for (shift in listOf(16, 8, 0)) {
                val expected = (color.toInt() shr shift) and 0xFF
                val actual = (back shr shift) and 0xFF
                assertTrue("channel at $shift: $expected vs $actual", kotlin.math.abs(expected - actual) <= 2)
            }
        }
    }

    @Test
    fun withAlphaKeepsTheColorAndReplacesTheAlpha() {
        assertEquals(0x80C9D4CE.toInt(), ColorMath.withAlpha(0xFFC9D4CE.toInt(), 0x80))
    }
}
