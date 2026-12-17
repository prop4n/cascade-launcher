package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
}
