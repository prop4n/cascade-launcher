package io.github.prop4n.cascade.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPaletteTest {

    /** Saturated, pale, dark and grey wallpapers: the palette must stay legible for all of them. */
    private val seeds = listOf(
        WallpaperSeed(0xFFFF0000.toInt(), null),
        WallpaperSeed(0xFF00FF00.toInt(), 0xFF0000FF.toInt()),
        WallpaperSeed(0xFFFFFFFF.toInt(), 0xFFFFFF00.toInt()),
        WallpaperSeed(0xFF000000.toInt(), 0xFF111111.toInt()),
        WallpaperSeed(0xFF808080.toInt(), 0xFF808080.toInt()),
        WallpaperSeed(0xFFD4A24C.toInt(), 0xFF2E4A62.toInt()),
    )

    @Test
    fun glyphsAreLegibleOnTheirTileForAnyWallpaper() {
        seeds.forEach { seed ->
            listOf(true, false).forEach { night ->
                val p = WallpaperPalette.derive(seed, night)
                val ratio = ColorMath.contrast(p.onBadge, p.badge or 0xFF000000.toInt())
                assertTrue("seed ${seed.primary.toString(16)} night=$night: glyph contrast $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun theAccentIsVisibleOnTheSheetForAnyWallpaper() {
        seeds.forEach { seed ->
            listOf(true, false).forEach { night ->
                val p = WallpaperPalette.derive(seed, night)
                val ratio = ColorMath.contrast(p.accent, p.sheet)
                assertTrue("seed ${seed.primary.toString(16)} night=$night: accent contrast $ratio", ratio >= 3.0)
            }
        }
    }

    @Test
    fun theDarkSheetIsNearlyBlackWhateverTheWallpaper() {
        seeds.forEach { seed ->
            val sheet = WallpaperPalette.derive(seed, night = true).sheet
            val hsl = ColorMath.toHsl(sheet)
            assertTrue("sheet lightness ${hsl[2]}", hsl[2] <= 0.06f)
        }
    }
}
