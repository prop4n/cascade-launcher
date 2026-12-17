package io.github.prop4n.cascade.settings

/** How an icon tile is drawn. The shape of the tile is chosen separately by [TileShape]. */
enum class TileStyle {
    /** A solid tile with a contrasting glyph. */
    FILLED,

    /** A faint tile with a glyph in the tile color. */
    SOFT,

    /** No fill, a fine outline, a glyph in the outline color. */
    OUTLINE,

    /** The glyph alone. */
    NONE,
}

/** [radiusRatio] is the corner radius as a share of the tile's side; 0.5 is a circle. */
enum class TileShape(val radiusRatio: Float) {
    ROUNDED(0.30f),
    CIRCLE(0.50f),
    SHARP(0.14f),
}
