package io.github.prop4n.relauncher.widgets

import io.github.prop4n.relauncher.core.KeyValueStore

/**
 * A place on the home screen holding one widget or a stack of them, swiped through sideways.
 * [ids] are the system's ids for the widgets, left to right; [heightDp] is shared by all of them.
 */
data class WidgetSlot(val ids: List<Int>, val heightDp: Int) {
    /** A stack keeps its identity through its first widget's id while it lives. */
    val key: Int get() = ids.first()
}

/** The widget stacks on the home screen, top to bottom. */
class WidgetSlots(private val store: KeyValueStore) {

    val slots: List<WidgetSlot>
        get() = store.get(KEY)?.split(SEPARATOR).orEmpty().mapNotNull(::parse)

    /** The stack holding [id], if any. */
    fun stackOf(id: Int): WidgetSlot? = slots.firstOrNull { id in it.ids }

    /** Puts [id] on the home screen in a stack of its own, under the others. */
    fun add(id: Int, heightDp: Int) {
        val current = slots
        if (current.any { id in it.ids }) return
        save(current + WidgetSlot(listOf(id), clamp(heightDp)))
    }

    /** Adds [id] at the right end of the stack holding [anchor]. */
    fun addTo(anchor: Int, id: Int) {
        val current = slots
        if (current.any { id in it.ids }) return
        save(current.map { if (anchor in it.ids) it.copy(ids = it.ids + id) else it })
    }

    /** Takes [id] out of its stack; a stack left empty goes away. */
    fun remove(id: Int) = save(slots.mapNotNull { slot ->
        val rest = slot.ids - id
        if (rest.isEmpty()) null else slot.copy(ids = rest)
    })

    /** Moves a widget within the stack holding [anchor], from one place to another. */
    fun move(anchor: Int, from: Int, to: Int) = save(slots.map { slot ->
        if (anchor !in slot.ids || from !in slot.ids.indices || to !in slot.ids.indices) return@map slot
        slot.copy(ids = slot.ids.toMutableList().apply { add(to, removeAt(from)) })
    })

    /** Gives the stack holding [anchor] a height of its own, within the allowed heights. */
    fun setHeight(anchor: Int, heightDp: Int) =
        save(slots.map { if (anchor in it.ids) it.copy(heightDp = clamp(heightDp)) else it })

    /** "12,15,9:180": the stack's ids, then its height. A lone "12:180" is a stack of one. */
    private fun parse(entry: String): WidgetSlot? {
        val (ids, height) = entry.split(FIELD).takeIf { it.size == 2 } ?: return null
        val parsed = ids.split(ID_SEPARATOR).mapNotNull { it.trim().toIntOrNull() }.distinct()
        if (parsed.isEmpty()) return null
        return WidgetSlot(parsed, clamp(height.toIntOrNull() ?: return null))
    }

    private fun save(slots: List<WidgetSlot>) = store.put(KEY, slots.joinToString(SEPARATOR) {
        it.ids.joinToString(ID_SEPARATOR) + FIELD + it.heightDp
    })

    companion object {
        const val MIN_HEIGHT_DP = 72
        const val MAX_HEIGHT_DP = 480

        fun clamp(heightDp: Int) = heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)

        private const val KEY = "widgets"
        private const val SEPARATOR = "\n"
        private const val FIELD = ":"
        private const val ID_SEPARATOR = ","
    }
}
