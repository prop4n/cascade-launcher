package io.github.prop4n.cascade.settings

import io.github.prop4n.cascade.core.KeyValueStore

/** Text on the wallpaper: white for dark wallpapers, ink for pale ones. */
enum class TextTone { LIGHT, DARK }

/** Size of the app names on the home screen, in sp. */
enum class LabelSize(val sp: Float) { SMALL(19f), MEDIUM(22f), LARGE(26f) }

/** The user's choices. Anything missing or unreadable reads as its default. */
class Prefs(private val store: KeyValueStore) {

    var textTone: TextTone
        get() = enumOf(KEY_TONE, TextTone.LIGHT)
        set(value) = store.put(KEY_TONE, value.name)

    var labelSize: LabelSize
        get() = enumOf(KEY_LABEL_SIZE, LabelSize.MEDIUM)
        set(value) = store.put(KEY_LABEL_SIZE, value.name)

    var showIcons: Boolean
        get() = flag(KEY_ICONS, true)
        set(value) = store.put(KEY_ICONS, value.toString())

    var showClock: Boolean
        get() = flag(KEY_CLOCK, true)
        set(value) = store.put(KEY_CLOCK, value.toString())

    var showDate: Boolean
        get() = flag(KEY_DATE, true)
        set(value) = store.put(KEY_DATE, value.toString())

    var waveHaptics: Boolean
        get() = flag(KEY_HAPTICS, true)
        set(value) = store.put(KEY_HAPTICS, value.toString())

    private inline fun <reified E : Enum<E>> enumOf(key: String, default: E): E {
        val stored = store.get(key) ?: return default
        return enumValues<E>().firstOrNull { it.name == stored } ?: default
    }

    private fun flag(key: String, default: Boolean): Boolean =
        store.get(key)?.toBooleanStrictOrNull() ?: default

    private companion object {
        const val KEY_TONE = "text_tone"
        const val KEY_LABEL_SIZE = "label_size"
        const val KEY_ICONS = "show_icons"
        const val KEY_CLOCK = "show_clock"
        const val KEY_DATE = "show_date"
        const val KEY_HAPTICS = "wave_haptics"
    }
}
