package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.TileStyle

/** The colors and proportions to draw one icon tile in a given style. */
data class TilePaint(
    val fill: Int,
    val stroke: Int,
    val strokeDp: Float,
    val glyph: Int,
    /** Share of the tile left empty around the glyph on each side. */
    val glyphInset: Float,
) {
    companion object {
        private const val TRANSPARENT = 0
        private const val SOFT_FILL_ALPHA = 0.20f
        private const val OUTLINE_ALPHA = 0.75f

        fun of(style: TileStyle, palette: Palette): TilePaint {
            val solidBadge = palette.badge or 0xFF000000.toInt()
            return when (style) {
                TileStyle.FILLED -> TilePaint(palette.badge, TRANSPARENT, 0f, palette.onBadge, 0.19f)
                TileStyle.SOFT -> TilePaint(Palette.withAlpha(solidBadge, SOFT_FILL_ALPHA), TRANSPARENT, 0f, solidBadge, 0.19f)
                TileStyle.OUTLINE -> TilePaint(TRANSPARENT, Palette.withAlpha(solidBadge, OUTLINE_ALPHA), 1.5f, solidBadge, 0.21f)
                TileStyle.NONE -> TilePaint(TRANSPARENT, TRANSPARENT, 0f, solidBadge, 0.10f)
            }
        }
    }
}
