package io.github.prop4n.relauncher.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutOrderTest {

    private data class Shortcut(val name: String, val declared: Boolean, val rank: Int)

    private fun pick(vararg items: Shortcut, limit: Int = ShortcutOrder.LIMIT) =
        ShortcutOrder.pick(items.toList(), { it.declared }, { it.rank }, limit).map { it.name }

    @Test
    fun declaredShortcutsComeFirstThenEachByRank() {
        val order = pick(
            Shortcut("recent chat", declared = false, rank = 0),
            Shortcut("new message", declared = true, rank = 1),
            Shortcut("camera", declared = true, rank = 0),
        )
        assertEquals(listOf("camera", "new message", "recent chat"), order)
    }

    @Test
    fun onlyAFewAreOffered() {
        val many = (0 until 9).map { Shortcut("s$it", declared = true, rank = it) }.toTypedArray()
        assertEquals(listOf("s0", "s1", "s2"), pick(*many, limit = 3))
    }
}
