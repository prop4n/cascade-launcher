package io.github.prop4n.relauncher.ui

import io.github.prop4n.relauncher.settings.TextTone
import io.github.prop4n.relauncher.settings.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class LookTest {

    private val pale = WallpaperLook(seed = 0xFFEDE6D3.toInt(), prefersDarkText = true)
    private val dark = WallpaperLook(seed = 0xFF1B2330.toInt(), prefersDarkText = false)

    @Test
    fun automaticTextFollowsTheWallpaper() {
        assertEquals(WallpaperInk.DARK, Look.resolve(TextTone.AUTO, ThemeChoice.GRAPHITE, pale).ink)
        assertEquals(WallpaperInk.LIGHT, Look.resolve(TextTone.AUTO, ThemeChoice.GRAPHITE, dark).ink)
    }

    @Test
    fun anExplicitToneIgnoresTheWallpaper() {
        assertEquals(WallpaperInk.LIGHT, Look.resolve(TextTone.LIGHT, ThemeChoice.GRAPHITE, pale).ink)
        assertEquals(WallpaperInk.DARK, Look.resolve(TextTone.DARK, ThemeChoice.GRAPHITE, dark).ink)
    }

    @Test
    fun theThemePicksThePalette() {
        assertEquals(Palettes.FOREST, Look.resolve(TextTone.AUTO, ThemeChoice.FOREST, dark).palette)
        assertEquals(Palettes.fromSeed(dark.seed!!), Look.resolve(TextTone.AUTO, ThemeChoice.WALLPAPER, dark).palette)
    }
}
