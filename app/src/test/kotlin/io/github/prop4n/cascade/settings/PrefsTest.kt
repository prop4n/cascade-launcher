package io.github.prop4n.cascade.settings

import io.github.prop4n.cascade.core.KeyValueStore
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
        assertEquals(TextTone.LIGHT, prefs.textTone)
        assertEquals(LabelSize.MEDIUM, prefs.labelSize)
        assertTrue(prefs.showIcons)
        assertTrue(prefs.showClock)
        assertTrue(prefs.showDate)
        assertTrue(prefs.waveHaptics)
    }

    @Test
    fun choicesSurviveAReload() {
        val store = MemoryStore()
        Prefs(store).apply {
            textTone = TextTone.DARK
            labelSize = LabelSize.LARGE
            showIcons = false
            showClock = false
            showDate = false
            waveHaptics = false
        }
        val reloaded = Prefs(store)
        assertEquals(TextTone.DARK, reloaded.textTone)
        assertEquals(LabelSize.LARGE, reloaded.labelSize)
        assertFalse(reloaded.showIcons)
        assertFalse(reloaded.showClock)
        assertFalse(reloaded.showDate)
        assertFalse(reloaded.waveHaptics)
    }

    @Test
    fun unreadableValuesFallBackToDefaults() {
        val store = MemoryStore(mutableMapOf("text_tone" to "NEON", "show_icons" to "maybe", "label_size" to ""))
        val prefs = Prefs(store)
        assertEquals(TextTone.LIGHT, prefs.textTone)
        assertTrue(prefs.showIcons)
        assertEquals(LabelSize.MEDIUM, prefs.labelSize)
    }

    @Test
    fun labelSizesGrowInOrder() {
        assertTrue(LabelSize.SMALL.sp < LabelSize.MEDIUM.sp)
        assertTrue(LabelSize.MEDIUM.sp < LabelSize.LARGE.sp)
    }
}
