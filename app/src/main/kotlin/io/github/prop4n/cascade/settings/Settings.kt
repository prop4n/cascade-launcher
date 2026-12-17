package io.github.prop4n.cascade.settings

import io.github.prop4n.cascade.category.IconChoice
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Typed access to user preferences. A stored value that cannot be read, or that is
 * out of range, falls back to the default instead of failing.
 */
class Settings(private val store: KeyValueStore) {

    fun interface Listener {
        fun onSettingsChanged()
    }

    private val listeners = mutableListOf<Listener>()

    /** Keys cleared by [resetAppearance]. Pinned apps are not part of the appearance. */
    private val appearanceKeys = mutableListOf<String>()

    var themeMode by enumPref("theme", ThemeMode.SYSTEM)
    var themePalette by enumPref("theme_palette", ThemePalette.MIST)
    var tileStyle by enumPref("tile_style", TileStyle.FILLED)
    var tileShape by enumPref("tile_shape", TileShape.ROUNDED)
    var favoritesPosition by enumPref("favorites_position", FavoritesPosition.BOTTOM)
    var textAlignment by enumPref("text_alignment", TextAlignment.LEFT)
    var fontFamily by enumPref("font_family", FontFamily.SANS)
    var textCase by enumPref("text_case", TextCase.AS_IS)

    var fontWeight by intPref("font_weight", 500, 100..900)
    var letterSpacingPercent by intPref("letter_spacing", 0, -5..20)
    var favoritesTextSizeSp by intPref("favorites_text_size", 26, 16..48)
    var drawerTextSizeSp by intPref("drawer_text_size", 20, 14..32)
    var rowHeightDp by intPref("row_height", 64, 32..96)
    var sideMarginDp by intPref("side_margin", 28, 0..64)

    var iconStyle by enumPref("icon_style", IconStyle.THEMED)
    var iconSizeDp by intPref("icon_size", 44, 32..64)
    var showClock by boolPref("show_clock", true)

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

    /** The icon the user picked for one app, or null to follow the global icon style. */
    fun iconChoice(appKey: String): IconChoice? = iconChoices()[appKey]

    fun setIconChoice(appKey: String, choice: IconChoice?) {
        val current = iconChoices().toMutableMap()
        if (choice == null) current.remove(appKey) else current[appKey] = choice
        store.putString(KEY_ICON_CHOICES, current.entries.joinToString(SEPARATOR) { (key, value) ->
            "$key$CHOICE_SEPARATOR${value.encode()}"
        })
        notifyChanged()
    }

    private fun iconChoices(): Map<String, IconChoice> =
        store.getString(KEY_ICON_CHOICES)
            ?.split(SEPARATOR)
            ?.mapNotNull { line ->
                val (key, encoded) = line.split(CHOICE_SEPARATOR, limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
                IconChoice.decode(encoded)?.let { key to it }
            }
            ?.toMap()
            .orEmpty()

    fun resetAppearance() {
        appearanceKeys.forEach(store::remove)
        notifyChanged()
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

    private inline fun <reified E : Enum<E>> enumPref(key: String, default: E) =
        EnumPref(key, enumValues<E>(), default)

    private fun intPref(key: String, default: Int, range: IntRange) = IntPref(key, default, range)

    private fun boolPref(key: String, default: Boolean) = BoolPref(key, default)

    private inner class EnumPref<E : Enum<E>>(
        private val key: String,
        private val values: Array<E>,
        private val default: E,
    ) : ReadWriteProperty<Any?, E> {

        init {
            appearanceKeys += key
        }

        override fun getValue(thisRef: Any?, property: KProperty<*>): E {
            val name = store.getString(key)
            return values.firstOrNull { it.name == name } ?: default
        }

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: E) {
            store.putString(key, value.name)
            notifyChanged()
        }
    }

    private inner class IntPref(
        private val key: String,
        private val default: Int,
        private val range: IntRange,
    ) : ReadWriteProperty<Any?, Int> {

        init {
            appearanceKeys += key
        }

        override fun getValue(thisRef: Any?, property: KProperty<*>): Int =
            store.getString(key)?.toIntOrNull()?.takeIf { it in range } ?: default

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
            store.putString(key, value.coerceIn(range).toString())
            notifyChanged()
        }
    }

    private inner class BoolPref(
        private val key: String,
        private val default: Boolean,
    ) : ReadWriteProperty<Any?, Boolean> {

        init {
            appearanceKeys += key
        }

        override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean =
            store.getString(key)?.toBooleanStrictOrNull() ?: default

        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
            store.putString(key, value.toString())
            notifyChanged()
        }
    }

    companion object {
        const val MAX_FAVORITES = 8
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_ICON_CHOICES = "icon_choices"
        private const val CHOICE_SEPARATOR = "\t"
        private const val SEPARATOR = "\n"
    }
}
