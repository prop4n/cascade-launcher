package io.github.prop4n.cascade.settings

/** Typed access to user preferences. Unreadable stored values fall back to defaults. */
class Settings(private val store: KeyValueStore) {

    fun interface Listener {
        fun onSettingsChanged()
    }

    private val listeners = mutableListOf<Listener>()

    var themeMode: ThemeMode
        get() {
            val name = store.getString(KEY_THEME)
            return ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.SYSTEM
        }
        set(value) {
            store.putString(KEY_THEME, value.name)
            notifyChanged()
        }

    /** Keys of the pinned apps, in display order. */
    val favorites: List<String>
        get() = store.getString(KEY_FAVORITES)
            ?.split(SEPARATOR)
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    /** Returns false when [key] is already pinned or the list is full. */
    fun addFavorite(key: String): Boolean {
        val current = favorites
        if (key in current || current.size >= MAX_FAVORITES) return false
        saveFavorites(current + key)
        return true
    }

    fun removeFavorite(key: String) {
        val current = favorites
        if (key !in current) return
        saveFavorites(current - key)
    }

    fun addListener(listener: Listener) {
        listeners += listener
    }

    private fun saveFavorites(keys: List<String>) {
        store.putString(KEY_FAVORITES, keys.joinToString(SEPARATOR))
        notifyChanged()
    }

    private fun notifyChanged() {
        listeners.toList().forEach { it.onSettingsChanged() }
    }

    companion object {
        const val MAX_FAVORITES = 8
        private const val KEY_THEME = "theme"
        private const val KEY_FAVORITES = "favorites"
        private const val SEPARATOR = "\n"
    }
}
