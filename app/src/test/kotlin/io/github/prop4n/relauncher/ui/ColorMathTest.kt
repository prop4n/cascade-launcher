package io.github.prop4n.relauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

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
    fun primaryHuesAreWhereTheyShouldBe() {
        assertEquals(0f, ColorMath.toHsl(0xFFFF0000.toInt())[0], 0.01f)
        assertEquals(120f, ColorMath.toHsl(0xFF00FF00.toInt())[0], 0.01f)
        assertEquals(240f, ColorMath.toHsl(0xFF0000FF.toInt())[0], 0.01f)
    }

    @Test
    fun hslRoundTripsThroughRgb() {
        for (color in listOf(0xFF3A7BD5, 0xFFD58A3A, 0xFF8FC4B3, 0xFF2B332F, 0xFF808080)) {
            val hsl = ColorMath.toHsl(color.toInt())
            val back = ColorMath.fromHsl(hsl[0], hsl[1], hsl[2])
            for (shift in listOf(16, 8, 0)) {
                val delta = abs(((color.toInt() shr shift) and 0xFF) - ((back shr shift) and 0xFF))
                assertTrue("channel $shift of ${color.toString(16)} off by $delta", delta <= 2)
            }
        }
    }

    @Test
    fun withAlphaKeepsTheColor() {
        assertEquals(0x80C9D4CE.toInt(), ColorMath.withAlpha(0xFFC9D4CE.toInt(), 0.5f))
    }
}
