package io.github.prop4n.cascade.widgets

import io.github.prop4n.cascade.core.KeyValueStore

/** A widget on the home screen: the system's id for it and the height it was given, in dp. */
data class WidgetSlot(val id: Int, val heightDp: Int)

/** The widgets on the home screen, top to bottom, with their heights. */
class WidgetSlots(private val store: KeyValueStore) {

    val slots: List<WidgetSlot>
        get() = store.get(KEY)?.split(SEPARATOR).orEmpty().mapNotNull(::parse)

    fun add(id: Int, heightDp: Int) {
        val current = slots
        if (current.any { it.id == id }) return
        save(current + WidgetSlot(id, clamp(heightDp)))
    }

    fun remove(id: Int) = save(slots.filter { it.id != id })

    /** Grows or shrinks a widget by [deltaDp], within the allowed heights. */
    fun resize(id: Int, deltaDp: Int) =
        save(slots.map { if (it.id == id) it.copy(heightDp = clamp(it.heightDp + deltaDp)) else it })

    private fun parse(entry: String): WidgetSlot? {
        val (id, height) = entry.split(FIELD).takeIf { it.size == 2 } ?: return null
        return WidgetSlot(id.toIntOrNull() ?: return null, clamp(height.toIntOrNull() ?: return null))
    }

    private fun save(slots: List<WidgetSlot>) = store.put(KEY, slots.joinToString(SEPARATOR) { "${it.id}$FIELD${it.heightDp}" })

    companion object {
        const val MIN_HEIGHT_DP = 72
        const val MAX_HEIGHT_DP = 480
        const val STEP_DP = 40

        fun clamp(heightDp: Int) = heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)

        private const val KEY = "widgets"
        private const val SEPARATOR = "\n"
        private const val FIELD = ":"
    }
}
