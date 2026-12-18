package io.github.prop4n.relauncher.settings

import io.github.prop4n.relauncher.core.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrefsTest {

    private class MemoryStore(val data: MutableMap<String, String> = mutableMapOf()) : KeyValueStore {
        override fun get(key: String) = data[key]
        override fun put(key: String, value: String) {
            data[key] = value
        }
    }

    @Test
    fun aFreshInstallLooksLikeTheDefaultHomeScreen() {
        val prefs = Prefs(MemoryStore())
        assertEquals(TextTone.AUTO, prefs.textTone)
        assertEquals(ThemeChoice.WALLPAPER, prefs.theme)
        assertEquals(FavoritesPosition.TOP, prefs.favoritesPosition)
        assertEquals(SearchGesture.SWIPE_DOWN, prefs.searchGesture)
        assertEquals(LabelSize.MEDIUM, prefs.labelSize)
        assertTrue(prefs.showIcons)
        assertEquals(IconStyle.ORIGINAL, prefs.iconStyle)
        assertTrue(prefs.showWave)
        assertTrue(prefs.showStatusBar)
        assertTrue(prefs.showClock)
        assertTrue(prefs.showDate)
        assertTrue(prefs.waveHaptics)
    }

    @Test
    fun choicesSurviveAReload() {
        val store = MemoryStore()
        Prefs(store).apply {
            textTone = TextTone.DARK
            theme = ThemeChoice.FOREST
            favoritesPosition = FavoritesPosition.BOTTOM
            searchGesture = SearchGesture.SWIPE_UP
            labelSize = LabelSize.LARGE
            showIcons = false
            iconStyle = IconStyle.GLYPHS
            showWave = false
            showStatusBar = false
            showClock = false
            showDate = false
            waveHaptics = false
        }
        val reloaded = Prefs(store)
        assertEquals(TextTone.DARK, reloaded.textTone)
        assertEquals(ThemeChoice.FOREST, reloaded.theme)
        assertEquals(FavoritesPosition.BOTTOM, reloaded.favoritesPosition)
        assertEquals(SearchGesture.SWIPE_UP, reloaded.searchGesture)
        assertEquals(LabelSize.LARGE, reloaded.labelSize)
        assertFalse(reloaded.showIcons)
        assertEquals(IconStyle.GLYPHS, reloaded.iconStyle)
        assertFalse(reloaded.showWave)
        assertFalse(reloaded.showStatusBar)
        assertFalse(reloaded.showClock)
        assertFalse(reloaded.showDate)
        assertFalse(reloaded.waveHaptics)
    }

    @Test
    fun unreadableValuesFallBackToDefaults() {
        val store = MemoryStore(mutableMapOf("text_tone" to "NEON", "show_icons" to "maybe", "label_size" to ""))
        val prefs = Prefs(store)
        assertEquals(TextTone.AUTO, prefs.textTone)
        assertTrue(prefs.showIcons)
        assertEquals(LabelSize.MEDIUM, prefs.labelSize)
    }

    @Test
    fun labelSizesGrowInOrder() {
        assertTrue(LabelSize.SMALL.sp < LabelSize.MEDIUM.sp)
        assertTrue(LabelSize.MEDIUM.sp < LabelSize.LARGE.sp)
    }

    @Test
    fun spacingStartsAtItsDefaults() {
        val prefs = Prefs(MemoryStore())
        assertEquals(Prefs.ROW_HEIGHT.default, prefs.rowHeightDp)
        assertEquals(Prefs.SIDE_MARGIN.default, prefs.sideMarginDp)
        assertEquals(Prefs.TOP_SPACE.default, prefs.topSpaceDp)
        assertEquals(Prefs.ICON_GAP.default, prefs.iconGapDp)
    }

    @Test
    fun spacingIsKeptWithinItsBounds() {
        val prefs = Prefs(MemoryStore())
        prefs.sideMarginDp = 500
        prefs.rowHeightDp = 1
        assertEquals(Prefs.SIDE_MARGIN.max, prefs.sideMarginDp)
        assertEquals(Prefs.ROW_HEIGHT.min, prefs.rowHeightDp)
    }

    @Test
    fun storedSpacingOutsideItsBoundsReadsAsTheDefault() {
        val prefs = Prefs(MemoryStore(mutableMapOf("side_margin" to "9999", "icon_gap" to "wide")))
        assertEquals(Prefs.SIDE_MARGIN.default, prefs.sideMarginDp)
        assertEquals(Prefs.ICON_GAP.default, prefs.iconGapDp)
    }

    @Test
    fun notificationsShowButTheirContentStaysPrivateByDefault() {
        val prefs = Prefs(MemoryStore())
        assertTrue(prefs.showNotifications)
        assertFalse(prefs.notificationContent)
    }

    @Test
    fun theMusicPlayerShowsByDefaultAndCanBeTurnedOff() {
        val prefs = Prefs(MemoryStore())
        assertTrue(prefs.showMediaPlayer)
        prefs.showMediaPlayer = false
        assertFalse(prefs.showMediaPlayer)
    }

    @Test
    fun thePlayerStartsSimpleInItsAppsRow() {
        val prefs = Prefs(MemoryStore())
        assertEquals(io.github.prop4n.relauncher.media.PlayerStyle.SIMPLE, prefs.playerStyle)
        assertEquals(io.github.prop4n.relauncher.media.PlayerPosition.IN_ROW, prefs.playerPosition)
    }

    @Test
    fun iconsStartAsFilledCircles() {
        val prefs = Prefs(MemoryStore())
        assertEquals(io.github.prop4n.relauncher.icons.IconShape.CIRCLE, prefs.iconShape)
        assertEquals(io.github.prop4n.relauncher.icons.IconFill.FILLED, prefs.iconFill)
    }

    @Test
    fun theClockStartsClassicAndKeepsItsSizeInRange() {
        val prefs = Prefs(MemoryStore())
        assertEquals(io.github.prop4n.relauncher.clock.ClockStyle.CLASSIC, prefs.clockStyle)
        assertEquals(io.github.prop4n.relauncher.clock.ClockLayout.ROW, prefs.clockLayout)
        assertEquals(76, prefs.clockSize)
        prefs.clockSize = 400
        assertEquals(140, prefs.clockSize)
    }

    @Test
    fun eachClockFaceKeepsItsOwnWeight() {
        val prefs = Prefs(MemoryStore())
        prefs.setClockWeight(io.github.prop4n.relauncher.clock.ClockStyle.BUBBLE, 600)
        assertEquals(600, prefs.clockWeight(io.github.prop4n.relauncher.clock.ClockStyle.BUBBLE))
        assertEquals(800, prefs.clockWeight(io.github.prop4n.relauncher.clock.ClockStyle.GROTESK))
    }

    @Test
    fun theVeilStartsSoftAndStaysInRange() {
        val prefs = Prefs(MemoryStore())
        assertEquals(30, prefs.veil)
        prefs.veil = 90
        assertEquals(60, prefs.veil)
    }

    @Test
    fun theAgendaWaitsToBeAskedForAndTheBatteryShowsWhenItMatters() {
        val prefs = Prefs(MemoryStore())
        assertEquals(io.github.prop4n.relauncher.glance.AgendaRange.OFF, prefs.agendaRange)
        assertEquals(io.github.prop4n.relauncher.glance.BatteryMode.WHEN_IT_MATTERS, prefs.batteryMode)
    }

    @Test
    fun anIconPackCanBeChosenAndCleared() {
        val prefs = Prefs(MemoryStore())
        assertEquals(null, prefs.iconPack)
        prefs.iconPack = "com.example.pack"
        assertEquals("com.example.pack", prefs.iconPack)
        prefs.iconPack = null
        assertEquals(null, prefs.iconPack)
    }

    @Test
    fun updatesAreLookedForUntilTurnedOff() {
        val prefs = Prefs(MemoryStore())
        assertTrue(prefs.autoUpdates)
        assertEquals(0L, prefs.lastUpdateCheck)
        prefs.lastUpdateCheck = 1_700_000_000_000L
        assertEquals(1_700_000_000_000L, prefs.lastUpdateCheck)
    }
}
