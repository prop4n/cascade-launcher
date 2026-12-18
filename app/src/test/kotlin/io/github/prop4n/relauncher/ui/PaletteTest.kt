package io.github.prop4n.relauncher.ui

import io.github.prop4n.relauncher.settings.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {

    private val white = 0xFFFFFFFF.toInt()

    /** Saturated, pale, dark, grey and mixed wallpapers. */
    private val seeds = listOf(0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFF00, 0xFFFFFFFF, 0xFF000000, 0xFF808080, 0xFFD4A24C, 0xFF2E4A62)
        .map { it.toInt() }

    private fun allPalettes() = ThemeChoice.entries.flatMap { theme -> seeds.map { Palettes.of(theme, it) } }

    @Test
    fun panelTextIsCrispOnEveryPanel() {
        allPalettes().forEach { assertAtLeast(ColorMath.contrast(white, it.panel), 10.0, "white on panel $it") }
    }

    @Test
    fun theAccentStandsOutFromThePanel() {
        allPalettes().forEach { assertAtLeast(ColorMath.contrast(it.accent, it.panel), 4.5, "accent on panel $it") }
    }

    @Test
    fun textOnTheAccentIsReadable() {
        allPalettes().forEach { assertAtLeast(ColorMath.contrast(it.onAccent, it.accent), 4.5, "on-accent $it") }
    }

    @Test
    fun controlsAreDistinguishableFromThePanel() {
        allPalettes().forEach { assertTrue("control equals panel in $it", it.control != it.panel) }
    }

    @Test
    fun theWallpaperThemeFallsBackToGraphiteWithoutAColor() {
        assertEquals(Palettes.GRAPHITE, Palettes.of(ThemeChoice.WALLPAPER, null))
    }

    @Test
    fun theWallpaperThemeTakesTheWallpaperHue() {
        val blue = Palettes.of(ThemeChoice.WALLPAPER, 0xFF2E5BD5.toInt())
        val hue = ColorMath.toHsl(blue.accent)[0]
        assertTrue("accent hue $hue is not blue", hue in 200f..250f)
    }

    private fun assertAtLeast(actual: Double, minimum: Double, what: String) {
        assertTrue("$what: contrast $actual below $minimum", actual >= minimum)
    }
}
