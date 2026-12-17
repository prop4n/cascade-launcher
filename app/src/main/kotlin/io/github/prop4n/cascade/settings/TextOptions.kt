package io.github.prop4n.cascade.settings

enum class FavoritesPosition { TOP, CENTER, BOTTOM }

enum class TextAlignment { LEFT, CENTER, RIGHT }

/** Families shipped with Android, so nothing has to be bundled. */
enum class FontFamily(val systemName: String) {
    SANS("sans-serif"),
    NARROW("sans-serif-condensed"),
    SERIF("serif"),
    MONO("monospace"),
    CASUAL("casual"),
}

enum class TextCase {
    AS_IS,
    LOWER,
    UPPER;

    fun apply(text: String): String = when (this) {
        AS_IS -> text
        LOWER -> text.lowercase()
        UPPER -> text.uppercase()
    }
}

enum class IconStyle {
    NONE,

    /** The app's own icon, cut to a common rounded square. */
    ORIGINAL,

    /** A single-color glyph on a tinted square, when the app provides one. */
    THEMED,

    /** Every app wears the generic glyph of its category, on the same tinted square. */
    CATEGORY,
}
