package io.github.prop4n.relauncher.media

import io.github.prop4n.relauncher.ui.ColorMath
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverToneTest {

    private val white = 0xFFFFFFFF.toInt()

    private fun cover(vararg colors: Int) = IntArray(400) { colors[it % colors.size] }

    @Test
    fun lightTextStaysReadableOnAnyCover() {
        val covers = listOf(cover(white), cover(0xFFFFEB3B.toInt()), cover(0xFF000000.toInt()), cover(0xFF4FC3F7.toInt(), white))
        covers.forEach { pixels ->
            val tone = CoverTone.of(pixels)!!
            assertTrue(ColorMath.contrast(tone, white) >= 4.5)
        }
    }

    @Test
    fun theCoversHueCarriesOver() {
        val tone = CoverTone.of(cover(0xFFE53935.toInt(), 0xFF9E9E9E.toInt()))!!
        val hue = ColorMath.toHsl(tone)[0]
        assertTrue("hue $hue should stay red", hue < 20f || hue > 340f)
    }

    @Test
    fun aClearImageHasNoTone() {
        assertNull(CoverTone.of(IntArray(16)))
    }
}
