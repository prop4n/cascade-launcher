package io.github.prop4n.relauncher.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterTest {

    private fun tag(name: String, vararg attributes: Pair<String, String>) = FilterTag(name, attributes.toMap())

    @Test
    fun itemsMapComponentsToDrawables() {
        val filter = AppFilter.parse(sequenceOf(
            tag("item", "component" to "ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}", "drawable" to "chrome"),
            tag("item", "component" to "ComponentInfo{com.spotify.music/.MainActivity}", "drawable" to "spotify"),
        ))
        assertEquals("chrome", filter.iconFor("com.android.chrome", "com.google.android.apps.chrome.Main"))
        assertEquals("spotify", filter.iconFor("com.spotify.music", "com.spotify.music.MainActivity"))
        assertNull(filter.iconFor("com.other", "com.other.Main"))
    }

    @Test
    fun theFirstMappingOfAComponentWins() {
        val filter = AppFilter.parse(sequenceOf(
            tag("item", "component" to "ComponentInfo{a/a.B}", "drawable" to "first"),
            tag("item", "component" to "ComponentInfo{a/a.B}", "drawable" to "second"),
        ))
        assertEquals("first", filter.iconFor("a", "a.B"))
    }

    @Test
    fun brokenItemsAreSkipped() {
        val filter = AppFilter.parse(sequenceOf(
            tag("item", "component" to ":LAUNCHER_ACTION_APP_DRAWER", "drawable" to "drawer"),
            tag("item", "component" to "ComponentInfo{a/a.B}", "drawable" to ""),
            tag("item", "drawable" to "lonely"),
        ))
        assertTrue(filter.icons.isEmpty())
    }

    @Test
    fun theDressForOtherAppsIsRead() {
        val filter = AppFilter.parse(sequenceOf(
            tag("iconback", "img2" to "back_b", "img1" to "back_a"),
            tag("iconmask", "img1" to "mask"),
            tag("iconupon", "img1" to "shine"),
            tag("scale", "factor" to "0.72"),
        ))
        assertEquals(listOf("back_a", "back_b"), filter.backs)
        assertEquals("mask", filter.mask)
        assertEquals("shine", filter.upon)
        assertEquals(0.72f, filter.scale, 0.0001f)
        assertTrue(filter.dressesOthers)
    }

    @Test
    fun anAppAlwaysGetsTheSameBackground() {
        val filter = AppFilter(emptyMap(), backs = listOf("a", "b", "c"))
        assertEquals(filter.backFor("com.example.app"), filter.backFor("com.example.app"))
        assertFalse(AppFilter(emptyMap()).dressesOthers)
        assertNull(AppFilter(emptyMap()).backFor("x"))
    }
}
