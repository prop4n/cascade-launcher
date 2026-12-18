package io.github.prop4n.cascade.settings

import io.github.prop4n.cascade.core.KeyValueStore

/** Text on the wallpaper: chosen from the wallpaper, white for dark ones, ink for pale ones. */
enum class TextTone { AUTO, LIGHT, DARK }

/** The colors of the panels: taken from the wallpaper, or one of the fixed palettes. */
enum class ThemeChoice { WALLPAPER, GRAPHITE, MIDNIGHT, FOREST, SAND, ROSE }

/** Where the pinned apps sit on the home screen. */
enum class FavoritesPosition { TOP, MIDDLE, BOTTOM }

/** How app icons are drawn. */
enum class IconStyle {
    /** The app's own icon. */
    ORIGINAL,

    /** The app's single-color icon on a tile in the theme's colors. */
    THEMED,

    /** A generic glyph for the app's kind (bank, music, maps...) on the same tile. */
    GLYPHS,
}

/** The swipe that opens search. */
enum class SearchGesture { SWIPE_DOWN, SWIPE_UP }

/** Size of the app names on the home screen, in sp. */
enum class LabelSize(val sp: Float) { SMALL(19f), MEDIUM(22f), LARGE(26f) }

/** The user's choices. Anything missing or unreadable reads as its default. */
class Prefs(private val store: KeyValueStore) {

    var textTone: TextTone
        get() = enumOf(KEY_TONE, TextTone.AUTO)
        set(value) = store.put(KEY_TONE, value.name)

    var theme: ThemeChoice
        get() = enumOf(KEY_THEME, ThemeChoice.WALLPAPER)
        set(value) = store.put(KEY_THEME, value.name)

    var favoritesPosition: FavoritesPosition
        get() = enumOf(KEY_POSITION, FavoritesPosition.BOTTOM)
        set(value) = store.put(KEY_POSITION, value.name)

    var searchGesture: SearchGesture
        get() = enumOf(KEY_SEARCH, SearchGesture.SWIPE_DOWN)
        set(value) = store.put(KEY_SEARCH, value.name)

    var labelSize: LabelSize
        get() = enumOf(KEY_LABEL_SIZE, LabelSize.MEDIUM)
        set(value) = store.put(KEY_LABEL_SIZE, value.name)

    var showIcons: Boolean
        get() = flag(KEY_ICONS, true)
        set(value) = store.put(KEY_ICONS, value.toString())

    var iconStyle: IconStyle
        get() = enumOf(KEY_ICON_STYLE, IconStyle.ORIGINAL)
        set(value) = store.put(KEY_ICON_STYLE, value.name)

    var showWave: Boolean
        get() = flag(KEY_WAVE, true)
        set(value) = store.put(KEY_WAVE, value.toString())

    var showStatusBar: Boolean
        get() = flag(KEY_STATUS_BAR, true)
        set(value) = store.put(KEY_STATUS_BAR, value.toString())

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
        const val KEY_THEME = "theme"
        const val KEY_POSITION = "favorites_position"
        const val KEY_SEARCH = "search_gesture"
        const val KEY_LABEL_SIZE = "label_size"
        const val KEY_ICONS = "show_icons"
        const val KEY_ICON_STYLE = "icon_style"
        const val KEY_WAVE = "show_wave"
        const val KEY_STATUS_BAR = "show_status_bar"
        const val KEY_CLOCK = "show_clock"
        const val KEY_DATE = "show_date"
        const val KEY_HAPTICS = "wave_haptics"
    }
}
