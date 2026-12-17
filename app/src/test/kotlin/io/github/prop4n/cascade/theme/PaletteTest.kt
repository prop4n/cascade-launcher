package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemeMode
import io.github.prop4n.cascade.settings.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {

    @Test
    fun systemModeFollowsTheSystem() {
        assertEquals(Palette.resolve(ThemeMode.DARK, false), Palette.resolve(ThemeMode.SYSTEM, true))
        assertEquals(Palette.resolve(ThemeMode.LIGHT, true), Palette.resolve(ThemeMode.SYSTEM, false))
    }

    @Test
    fun explicitModeIgnoresTheSystem() {
        assertEquals(Palette.resolve(ThemeMode.DARK, false), Palette.resolve(ThemeMode.DARK, true))
        assertNotEquals(Palette.resolve(ThemeMode.DARK, true), Palette.resolve(ThemeMode.LIGHT, true))
    }

    @Test
    fun everyNamedPaletteIsDistinctInBothModes() {
        val named = ThemePalette.entries - ThemePalette.WALLPAPER
        listOf(true, false).forEach { night ->
            val palettes = named.map { Palettes.of(it, night) }
            assertEquals(named.size, palettes.toSet().size)
        }
    }

    @Test
    fun theWallpaperPaletteFallsBackToMistWithoutASeed() {
        assertEquals(Palettes.of(ThemePalette.MIST, true), Palettes.of(ThemePalette.WALLPAPER, true, null))
    }

    @Test
    fun glyphsStayLegibleOnTheirTileInEveryPalette() {
        ThemePalette.entries.forEach { name ->
            listOf(true, false).forEach { night ->
                val p = Palettes.of(name, night, WallpaperSeed(0xFF3A7BD5.toInt(), 0xFFD58A3A.toInt()))
                assertContrast("$name night=$night glyph on tile", p.onBadge, p.badge or 0xFF000000.toInt(), 4.5)
                assertContrast("$name night=$night text on sheet", p.text, p.sheet, 7.0)
            }
        }
    }

    private fun assertContrast(what: String, foreground: Int, background: Int, minimum: Double) {
        val ratio = ColorMath.contrast(foreground, background)
        assertTrue("$what has contrast $ratio, expected at least $minimum", ratio >= minimum)
    }
}
