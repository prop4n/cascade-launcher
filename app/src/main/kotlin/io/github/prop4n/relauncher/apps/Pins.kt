package io.github.prop4n.relauncher.apps

import io.github.prop4n.relauncher.core.KeyValueStore

/** The apps pinned to the home screen, by key, in the order they were pinned. */
class Pins(private val store: KeyValueStore) {

    val keys: List<String>
        get() = store.get(KEY)?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()

    operator fun contains(key: String): Boolean = key in keys

    /** Returns false when [key] is already pinned or the home screen is full. */
    fun pin(key: String): Boolean {
        val current = keys
        if (key in current || current.size >= MAX) return false
        save(current + key)
        return true
    }

    fun unpin(key: String) {
        val current = keys
        if (key in current) save(current - key)
    }

    /** Moves the pin at [from] to [to], shifting the ones in between. Out-of-range moves are ignored. */
    fun move(from: Int, to: Int) {
        val current = keys.toMutableList()
        if (from !in current.indices || to !in current.indices || from == to) return
        current.add(to, current.removeAt(from))
        save(current)
    }

    private fun save(keys: List<String>) = store.put(KEY, keys.joinToString(SEPARATOR))

    companion object {
        const val MAX = 9
        private const val KEY = "pins"
        private const val SEPARATOR = "\n"
    }
}
