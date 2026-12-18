package io.github.prop4n.relauncher.apps

import io.github.prop4n.relauncher.core.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinsTest {

    private class MemoryStore : KeyValueStore {
        val data = mutableMapOf<String, String>()
        override fun get(key: String) = data[key]
        override fun put(key: String, value: String) {
            data[key] = value
        }
    }

    @Test
    fun nothingIsPinnedAtFirst() {
        assertEquals(emptyList<String>(), Pins(MemoryStore()).keys)
    }

    @Test
    fun pinsKeepTheirOrderAndSurviveAReload() {
        val store = MemoryStore()
        Pins(store).apply {
            pin("0/b")
            pin("0/a")
        }
        assertEquals(listOf("0/b", "0/a"), Pins(store).keys)
    }

    @Test
    fun anAppIsPinnedOnlyOnce() {
        val pins = Pins(MemoryStore())
        assertTrue(pins.pin("0/a"))
        assertFalse(pins.pin("0/a"))
        assertEquals(listOf("0/a"), pins.keys)
    }

    @Test
    fun theHomeScreenHasALimit() {
        val pins = Pins(MemoryStore())
        repeat(Pins.MAX) { assertTrue(pins.pin("0/app$it")) }
        assertFalse(pins.pin("0/one-too-many"))
    }

    @Test
    fun unpinningRemovesOnlyThatApp() {
        val pins = Pins(MemoryStore())
        pins.pin("0/a")
        pins.pin("0/b")
        pins.unpin("0/a")
        assertEquals(listOf("0/b"), pins.keys)
        assertTrue("0/b" in pins)
        assertFalse("0/a" in pins)
    }

    @Test
    fun aPinCanBeMovedUpOrDownAndTheOrderIsKept() {
        val store = MemoryStore()
        val pins = Pins(store)
        listOf("0/a", "0/b", "0/c", "0/d").forEach { pins.pin(it) }
        pins.move(from = 3, to = 0)
        assertEquals(listOf("0/d", "0/a", "0/b", "0/c"), Pins(store).keys)
        pins.move(from = 1, to = 3)
        assertEquals(listOf("0/d", "0/b", "0/c", "0/a"), Pins(store).keys)
    }

    @Test
    fun movesOutsideTheListChangeNothing() {
        val pins = Pins(MemoryStore())
        listOf("0/a", "0/b").forEach { pins.pin(it) }
        pins.move(from = 0, to = 5)
        pins.move(from = -1, to = 0)
        assertEquals(listOf("0/a", "0/b"), pins.keys)
    }
}
