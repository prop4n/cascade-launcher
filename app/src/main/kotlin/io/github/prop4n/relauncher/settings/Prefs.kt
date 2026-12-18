package io.github.prop4n.relauncher.settings

import io.github.prop4n.relauncher.clock.ClockLayout
import io.github.prop4n.relauncher.clock.ClockStyle
import io.github.prop4n.relauncher.core.KeyValueStore
import io.github.prop4n.relauncher.glance.AgendaRange
import io.github.prop4n.relauncher.glance.BatteryMode
import io.github.prop4n.relauncher.icons.IconFill
import io.github.prop4n.relauncher.icons.IconShape
import io.github.prop4n.relauncher.media.PlayerPosition
import io.github.prop4n.relauncher.media.PlayerStyle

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

    var iconShape: IconShape
        get() = enumOf(KEY_ICON_SHAPE, IconShape.CIRCLE)
        set(value) = store.put(KEY_ICON_SHAPE, value.name)

    var iconFill: IconFill
        get() = enumOf(KEY_ICON_FILL, IconFill.FILLED)
        set(value) = store.put(KEY_ICON_FILL, value.name)

    /** The package of the icon pack in use; null for the launcher's own icons. */
    var iconPack: String?
        get() = store.get(KEY_ICON_PACK)?.takeIf { it.isNotEmpty() }
        set(value) = store.put(KEY_ICON_PACK, value.orEmpty())

    var showWave: Boolean
        get() = flag(KEY_WAVE, true)
        set(value) = store.put(KEY_WAVE, value.toString())

    var showStatusBar: Boolean
        get() = flag(KEY_STATUS_BAR, true)
        set(value) = store.put(KEY_STATUS_BAR, value.toString())

    var rowHeightDp: Int
        get() = number(KEY_ROW_HEIGHT, ROW_HEIGHT)
        set(value) = putNumber(KEY_ROW_HEIGHT, value, ROW_HEIGHT)

    var sideMarginDp: Int
        get() = number(KEY_SIDE_MARGIN, SIDE_MARGIN)
        set(value) = putNumber(KEY_SIDE_MARGIN, value, SIDE_MARGIN)

    var topSpaceDp: Int
        get() = number(KEY_TOP_SPACE, TOP_SPACE)
        set(value) = putNumber(KEY_TOP_SPACE, value, TOP_SPACE)

    var iconGapDp: Int
        get() = number(KEY_ICON_GAP, ICON_GAP)
        set(value) = putNumber(KEY_ICON_GAP, value, ICON_GAP)

    /** Show a line under apps that have notifications (needs notification access). */
    var showNotifications: Boolean
        get() = flag(KEY_NOTIFICATIONS, true)
        set(value) = store.put(KEY_NOTIFICATIONS, value.toString())

    /** Show who wrote and what, rather than only how many. Off by default: the home screen is seen by others. */
    var notificationContent: Boolean
        get() = flag(KEY_NOTIFICATION_CONTENT, false)
        set(value) = store.put(KEY_NOTIFICATION_CONTENT, value.toString())

    /** Turn the row of the app that plays music into a small player. */
    var showMediaPlayer: Boolean
        get() = flag(KEY_MEDIA, true)
        set(value) = store.put(KEY_MEDIA, value.toString())

    var playerStyle: PlayerStyle
        get() = enumOf(KEY_PLAYER_STYLE, PlayerStyle.SIMPLE)
        set(value) = store.put(KEY_PLAYER_STYLE, value.name)

    var playerPosition: PlayerPosition
        get() = enumOf(KEY_PLAYER_POSITION, PlayerPosition.IN_ROW)
        set(value) = store.put(KEY_PLAYER_POSITION, value.name)

    var clockStyle: ClockStyle
        get() = enumOf(KEY_CLOCK_STYLE, ClockStyle.CLASSIC)
        set(value) = store.put(KEY_CLOCK_STYLE, value.name)

    var clockLayout: ClockLayout
        get() = enumOf(KEY_CLOCK_LAYOUT, ClockLayout.ROW)
        set(value) = store.put(KEY_CLOCK_LAYOUT, value.name)

    /** The clock's size, as the text size in sp. */
    var clockSize: Int
        get() = number(KEY_CLOCK_SIZE, CLOCK_SIZE)
        set(value) = putNumber(KEY_CLOCK_SIZE, value, CLOCK_SIZE)

    /** Each face keeps its own weight, since their ranges differ. */
    fun clockWeight(style: ClockStyle): Int = style.weightOf(store.get(KEY_CLOCK_WEIGHT + style.name)?.toIntOrNull())

    fun setClockWeight(style: ClockStyle, weight: Int) = store.put(KEY_CLOCK_WEIGHT + style.name, style.weightOf(weight).toString())

    /** How strongly the wallpaper is shaded behind the text, in percent at the left edge. */
    var veil: Int
        get() = number(KEY_VEIL, VEIL)
        set(value) = putNumber(KEY_VEIL, value, VEIL)

    var agendaRange: AgendaRange
        get() = enumOf(KEY_AGENDA, AgendaRange.OFF)
        set(value) = store.put(KEY_AGENDA, value.name)

    var batteryMode: BatteryMode
        get() = enumOf(KEY_BATTERY, BatteryMode.WHEN_IT_MATTERS)
        set(value) = store.put(KEY_BATTERY, value.name)

    /** Look for a newer release now and then, and offer it. */
    var autoUpdates: Boolean
        get() = flag(KEY_AUTO_UPDATES, true)
        set(value) = store.put(KEY_AUTO_UPDATES, value.toString())

    /** When updates were last looked for, in epoch milliseconds. */
    var lastUpdateCheck: Long
        get() = store.get(KEY_LAST_UPDATE_CHECK)?.toLongOrNull() ?: 0L
        set(value) = store.put(KEY_LAST_UPDATE_CHECK, value.toString())

    /** Whether reLauncher already asked to post notifications, so it asks only once. */
    var askedNotifications: Boolean
        get() = flag(KEY_ASKED_NOTIFICATIONS, false)
        set(value) = store.put(KEY_ASKED_NOTIFICATIONS, value.toString())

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

    private fun number(key: String, range: Range): Int =
        store.get(key)?.toIntOrNull()?.takeIf { it in range.min..range.max } ?: range.default

    private fun putNumber(key: String, value: Int, range: Range) =
        store.put(key, value.coerceIn(range.min, range.max).toString())

    private fun flag(key: String, default: Boolean): Boolean =
        store.get(key)?.toBooleanStrictOrNull() ?: default

    /** The bounds and the default of a numeric setting, in dp. */
    class Range(val min: Int, val max: Int, val default: Int)

    companion object {
        val ROW_HEIGHT = Range(min = 44, max = 88, default = 60)
        val SIDE_MARGIN = Range(min = 8, max = 64, default = 28)
        val TOP_SPACE = Range(min = 0, max = 200, default = 0)
        val ICON_GAP = Range(min = 8, max = 36, default = 18)
        val CLOCK_SIZE = Range(min = 48, max = 140, default = 76)
        val VEIL = Range(min = 0, max = 60, default = 30)

        private const val KEY_ROW_HEIGHT = "row_height"
        private const val KEY_SIDE_MARGIN = "side_margin"
        private const val KEY_TOP_SPACE = "top_space"
        private const val KEY_ICON_GAP = "icon_gap"
        private const val KEY_TONE = "text_tone"
        private const val KEY_THEME = "theme"
        private const val KEY_POSITION = "favorites_position"
        private const val KEY_SEARCH = "search_gesture"
        private const val KEY_LABEL_SIZE = "label_size"
        private const val KEY_ICONS = "show_icons"
        private const val KEY_NOTIFICATIONS = "show_notifications"
        private const val KEY_MEDIA = "show_media_player"
        private const val KEY_PLAYER_STYLE = "player_style"
        private const val KEY_PLAYER_POSITION = "player_position"
        private const val KEY_NOTIFICATION_CONTENT = "notification_content"
        private const val KEY_ICON_STYLE = "icon_style"
        private const val KEY_ICON_SHAPE = "icon_shape"
        private const val KEY_ICON_PACK = "icon_pack"
        private const val KEY_ICON_FILL = "icon_fill"
        private const val KEY_WAVE = "show_wave"
        private const val KEY_STATUS_BAR = "show_status_bar"
        private const val KEY_CLOCK = "show_clock"
        private const val KEY_AUTO_UPDATES = "auto_updates"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check"
        private const val KEY_ASKED_NOTIFICATIONS = "asked_notifications"
        private const val KEY_AGENDA = "agenda_range"
        private const val KEY_BATTERY = "battery_mode"
        private const val KEY_VEIL = "veil"
        private const val KEY_CLOCK_STYLE = "clock_style"
        private const val KEY_CLOCK_SIZE = "clock_size"
        private const val KEY_CLOCK_WEIGHT = "clock_weight_"
        private const val KEY_CLOCK_LAYOUT = "clock_layout"
        private const val KEY_DATE = "show_date"
        private const val KEY_HAPTICS = "wave_haptics"
    }
}
