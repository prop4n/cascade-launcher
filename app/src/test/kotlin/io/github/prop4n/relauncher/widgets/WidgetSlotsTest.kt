package io.github.prop4n.relauncher.widgets

import io.github.prop4n.relauncher.core.KeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSlotsTest {

    private class MemoryStore : KeyValueStore {
        val data = mutableMapOf<String, String>()
        override fun get(key: String) = data[key]
        override fun put(key: String, value: String) {
            data[key] = value
        }
    }

    @Test
    fun eachNewWidgetStartsItsOwnStackUnderTheOthers() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(12, 180)
        slots.add(7, 120)
        assertEquals(listOf(WidgetSlot(listOf(12), 180), WidgetSlot(listOf(7), 120)), slots.slots)
    }

    @Test
    fun aWidgetIsAddedOnlyOnce() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(3, 100)
        slots.add(3, 200)
        slots.addTo(3, 3)
        assertEquals(listOf(WidgetSlot(listOf(3), 100)), slots.slots)
    }

    @Test
    fun widgetsAddedToAStackGoToItsRight() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 150)
        slots.add(2, 150)
        slots.addTo(1, 5)
        slots.addTo(5, 6)
        assertEquals(listOf(1, 5, 6), slots.stackOf(6)?.ids)
        assertEquals(listOf(2), slots.stackOf(2)?.ids)
    }

    @Test
    fun widgetsMoveWithinTheirStack() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 150)
        slots.addTo(1, 2)
        slots.addTo(1, 3)
        slots.move(2, 2, 0)
        assertEquals(listOf(3, 1, 2), slots.stackOf(1)?.ids)
        slots.move(1, 0, 9)
        assertEquals(listOf(3, 1, 2), slots.stackOf(1)?.ids)
    }

    @Test
    fun removingTheLastWidgetOfAStackRemovesTheStack() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 100)
        slots.addTo(1, 2)
        slots.add(9, 100)
        slots.remove(1)
        assertEquals(listOf(2), slots.stackOf(2)?.ids)
        slots.remove(2)
        assertNull(slots.stackOf(2))
        assertEquals(listOf(9), slots.slots.single().ids)
    }

    @Test
    fun aStackSharesOneHeightWithinBounds() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 10)
        assertEquals(WidgetSlots.MIN_HEIGHT_DP, slots.slots.single().heightDp)
        slots.addTo(1, 2)
        slots.setHeight(2, 233)
        assertEquals(233, slots.slots.single().heightDp)
        slots.setHeight(1, 10_000)
        assertEquals(WidgetSlots.MAX_HEIGHT_DP, slots.slots.single().heightDp)
    }

    @Test
    fun widgetsSavedBeforeStacksReadAsStacksOfOne() {
        val store = MemoryStore()
        store.data["widgets"] = "5:150\nnonsense\n9:x\n8,4:200"
        assertEquals(listOf(WidgetSlot(listOf(5), 150), WidgetSlot(listOf(8, 4), 200)), WidgetSlots(store).slots)
        assertTrue(WidgetSlots(MemoryStore()).slots.isEmpty())
    }
}
