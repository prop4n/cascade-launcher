package io.github.prop4n.cascade.widgets

import io.github.prop4n.cascade.core.KeyValueStore
import org.junit.Assert.assertEquals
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
    fun widgetsKeepTheOrderTheyWereAddedIn() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(12, 180)
        slots.add(7, 120)
        assertEquals(listOf(WidgetSlot(12, 180), WidgetSlot(7, 120)), slots.slots)
    }

    @Test
    fun aWidgetIsAddedOnlyOnce() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(3, 100)
        slots.add(3, 200)
        assertEquals(listOf(WidgetSlot(3, 100)), slots.slots)
    }

    @Test
    fun heightsStayWithinBounds() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 10)
        assertEquals(WidgetSlots.MIN_HEIGHT_DP, slots.slots.single().heightDp)
        slots.setHeight(1, 10_000)
        assertEquals(WidgetSlots.MAX_HEIGHT_DP, slots.slots.single().heightDp)
    }

    @Test
    fun removingLeavesTheOthers() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(1, 100)
        slots.add(2, 100)
        slots.remove(1)
        assertEquals(listOf(2), slots.slots.map { it.id })
    }

    @Test
    fun aDamagedEntryIsSkipped() {
        val store = MemoryStore()
        store.data["widgets"] = "5:150\nnonsense\n9:x\n8:200"
        assertEquals(listOf(5, 8), WidgetSlots(store).slots.map { it.id })
        assertTrue(WidgetSlots(MemoryStore()).slots.isEmpty())
    }

    @Test
    fun aWidgetCanBeGivenAnyHeightWithinBounds() {
        val slots = WidgetSlots(MemoryStore())
        slots.add(4, 150)
        slots.setHeight(4, 233)
        assertEquals(233, slots.slots.single().heightDp)
        slots.setHeight(4, 5)
        assertEquals(WidgetSlots.MIN_HEIGHT_DP, slots.slots.single().heightDp)
    }
}
