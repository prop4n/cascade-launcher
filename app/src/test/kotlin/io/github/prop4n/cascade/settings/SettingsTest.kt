package io.github.prop4n.cascade.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {

    private class FakeStore(val data: MutableMap<String, String> = mutableMapOf()) : KeyValueStore {
        override fun getString(key: String) = data[key]
        override fun putString(key: String, value: String) {
            data[key] = value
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
}
