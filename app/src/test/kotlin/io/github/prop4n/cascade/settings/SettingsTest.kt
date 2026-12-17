package io.github.prop4n.cascade.settings

import io.github.prop4n.cascade.category.AppCategory
import io.github.prop4n.cascade.category.IconChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {

    private class FakeStore(val data: MutableMap<String, String> = mutableMapOf()) : KeyValueStore {
        override fun getString(key: String) = data[key]
        override fun putString(key: String, value: String) {
            data[key] = value
        }

        override fun remove(key: String) {
            data.remove(key)
        }
    }

    @Test
    fun defaultsWhenNothingIsStored() {
        val settings = Settings(FakeStore())
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(emptyList<String>(), settings.favorites)
    }

    @Test
    fun themeModeSurvivesARoundTrip() {
        val store = FakeStore()
        Settings(store).themeMode = ThemeMode.DARK
        assertEquals(ThemeMode.DARK, Settings(store).themeMode)
    }

    @Test
    fun unknownThemeValueFallsBackToSystem() {
        val store = FakeStore(mutableMapOf("theme" to "NEON"))
        assertEquals(ThemeMode.SYSTEM, Settings(store).themeMode)
    }

    @Test
    fun favoritesKeepInsertionOrder() {
        val settings = Settings(FakeStore())
        settings.addFavorite("0/b")
        settings.addFavorite("0/a")
        assertEquals(listOf("0/b", "0/a"), settings.favorites)
    }

    @Test
    fun duplicateFavoriteIsRejected() {
        val settings = Settings(FakeStore())
        assertTrue(settings.addFavorite("0/a"))
        assertFalse(settings.addFavorite("0/a"))
        assertEquals(listOf("0/a"), settings.favorites)
    }

    @Test
    fun favoritesStopAtTheLimit() {
        val settings = Settings(FakeStore())
        repeat(Settings.MAX_FAVORITES) { assertTrue(settings.addFavorite("0/app$it")) }
        assertFalse(settings.addFavorite("0/extra"))
        assertEquals(Settings.MAX_FAVORITES, settings.favorites.size)
    }

    @Test
    fun removingAFavoriteKeepsTheOthers() {
        val settings = Settings(FakeStore())
        settings.addFavorite("0/a")
        settings.addFavorite("0/b")
        settings.removeFavorite("0/a")
        assertEquals(listOf("0/b"), settings.favorites)
    }

    @Test
    fun listenersAreNotifiedOnChange() {
        val settings = Settings(FakeStore())
        var calls = 0
        settings.addListener { calls++ }
        settings.themeMode = ThemeMode.LIGHT
        settings.addFavorite("0/a")
        settings.removeFavorite("0/missing")
        assertEquals(2, calls)
    }

    @Test
    fun appearanceDefaultsMatchTheDocumentedOnes() {
        val settings = Settings(FakeStore())
        assertEquals(FavoritesPosition.BOTTOM, settings.favoritesPosition)
        assertEquals(TextAlignment.LEFT, settings.textAlignment)
        assertEquals(FontFamily.SANS, settings.fontFamily)
        assertEquals(TextCase.AS_IS, settings.textCase)
        assertEquals(500, settings.fontWeight)
        assertEquals(26, settings.favoritesTextSizeSp)
        assertEquals(20, settings.drawerTextSizeSp)
        assertEquals(64, settings.rowHeightDp)
        assertEquals(IconStyle.THEMED, settings.iconStyle)
        assertEquals(44, settings.iconSizeDp)
        assertTrue(settings.showClock)
        assertEquals(28, settings.sideMarginDp)
    }

    @Test
    fun appearanceValuesSurviveARoundTrip() {
        val store = FakeStore()
        Settings(store).apply {
            favoritesPosition = FavoritesPosition.TOP
            textAlignment = TextAlignment.RIGHT
            fontFamily = FontFamily.SERIF
            textCase = TextCase.UPPER
            fontWeight = 700
            letterSpacingPercent = -3
            favoritesTextSizeSp = 40
        }
        val reloaded = Settings(store)
        assertEquals(FavoritesPosition.TOP, reloaded.favoritesPosition)
        assertEquals(TextAlignment.RIGHT, reloaded.textAlignment)
        assertEquals(FontFamily.SERIF, reloaded.fontFamily)
        assertEquals(TextCase.UPPER, reloaded.textCase)
        assertEquals(700, reloaded.fontWeight)
        assertEquals(-3, reloaded.letterSpacingPercent)
        assertEquals(40, reloaded.favoritesTextSizeSp)
    }

    @Test
    fun outOfRangeValuesAreClampedWhenWritten() {
        val settings = Settings(FakeStore())
        settings.favoritesTextSizeSp = 500
        settings.letterSpacingPercent = -90
        assertEquals(48, settings.favoritesTextSizeSp)
        assertEquals(-5, settings.letterSpacingPercent)
    }

    @Test
    fun corruptOrOutOfRangeStoredIntsFallBackToDefaults() {
        val store = FakeStore(mutableMapOf("favorites_text_size" to "huge", "row_height" to "9999"))
        val settings = Settings(store)
        assertEquals(26, settings.favoritesTextSizeSp)
        assertEquals(64, settings.rowHeightDp)
    }

    @Test
    fun resettingAppearanceKeepsPinnedApps() {
        val settings = Settings(FakeStore())
        settings.addFavorite("0/a")
        settings.themeMode = ThemeMode.DARK
        settings.fontWeight = 700
        settings.resetAppearance()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(500, settings.fontWeight)
        assertEquals(listOf("0/a"), settings.favorites)
    }

    @Test
    fun textCaseTransformsLabels() {
        assertEquals("Été", TextCase.AS_IS.apply("Été"))
        assertEquals("été", TextCase.LOWER.apply("Été"))
        assertEquals("ÉTÉ", TextCase.UPPER.apply("Été"))
    }

    @Test
    fun clockAndIconSettingsSurviveARoundTrip() {
        val store = FakeStore()
        Settings(store).apply {
            showClock = false
            iconStyle = IconStyle.NONE
            iconSizeDp = 56
        }
        val reloaded = Settings(store)
        assertFalse(reloaded.showClock)
        assertEquals(IconStyle.NONE, reloaded.iconStyle)
        assertEquals(56, reloaded.iconSizeDp)
    }

    @Test
    fun unreadableBooleanFallsBackToDefault() {
        val store = FakeStore(mutableMapOf("show_clock" to "maybe"))
        assertTrue(Settings(store).showClock)
    }

    @Test
    fun anAppFollowsTheGlobalStyleUntilItGetsAChoice() {
        val settings = Settings(FakeStore())
        assertNull(settings.iconChoice("0/a"))
        settings.setIconChoice("0/a", IconChoice.Glyph(AppCategory.BANK))
        assertEquals(IconChoice.Glyph(AppCategory.BANK), settings.iconChoice("0/a"))
        assertNull(settings.iconChoice("0/b"))
    }

    @Test
    fun iconChoicesSurviveAReloadAndCanBeCleared() {
        val store = FakeStore()
        Settings(store).apply {
            setIconChoice("0/a", IconChoice.Own)
            setIconChoice("0/b", IconChoice.Glyph(AppCategory.GAME))
        }
        val reloaded = Settings(store)
        assertEquals(IconChoice.Own, reloaded.iconChoice("0/a"))
        assertEquals(IconChoice.Glyph(AppCategory.GAME), reloaded.iconChoice("0/b"))
        reloaded.setIconChoice("0/a", null)
        assertNull(reloaded.iconChoice("0/a"))
        assertEquals(IconChoice.Glyph(AppCategory.GAME), reloaded.iconChoice("0/b"))
    }

    @Test
    fun corruptIconChoiceLinesAreIgnored() {
        val store = FakeStore(mutableMapOf("icon_choices" to "garbage\n0/a\tglyph:NOPE\n0/b\town"))
        val settings = Settings(store)
        assertNull(settings.iconChoice("0/a"))
        assertEquals(IconChoice.Own, settings.iconChoice("0/b"))
    }

    @Test
    fun resettingAppearanceKeepsPerAppIconChoices() {
        val settings = Settings(FakeStore())
        settings.setIconChoice("0/a", IconChoice.Own)
        settings.resetAppearance()
        assertEquals(IconChoice.Own, settings.iconChoice("0/a"))
    }

    @Test
    fun paletteAndTileDefaultsAreTheOriginalLook() {
        val settings = Settings(FakeStore())
        assertEquals(ThemePalette.MIST, settings.themePalette)
        assertEquals(TileStyle.FILLED, settings.tileStyle)
        assertEquals(TileShape.ROUNDED, settings.tileShape)
    }

    @Test
    fun paletteAndTileChoicesSurviveAReloadAndAreResetWithTheAppearance() {
        val store = FakeStore()
        Settings(store).apply {
            themePalette = ThemePalette.DUSK
            tileStyle = TileStyle.OUTLINE
            tileShape = TileShape.CIRCLE
        }
        val reloaded = Settings(store)
        assertEquals(ThemePalette.DUSK, reloaded.themePalette)
        assertEquals(TileStyle.OUTLINE, reloaded.tileStyle)
        assertEquals(TileShape.CIRCLE, reloaded.tileShape)
        reloaded.resetAppearance()
        assertEquals(ThemePalette.MIST, reloaded.themePalette)
        assertEquals(TileShape.ROUNDED, reloaded.tileShape)
    }
}
