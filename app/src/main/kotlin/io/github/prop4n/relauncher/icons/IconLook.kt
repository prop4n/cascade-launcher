package io.github.prop4n.relauncher.icons

import io.github.prop4n.relauncher.settings.IconStyle

/**
 * How icons are drawn right now: the style, the shape and fill, the tile and glyph colors of the
 * theme, and [ink], the color of the text, for icons drawn without a tile.
 */
data class IconLook(
    val style: IconStyle,
    val tile: Int,
    val glyph: Int,
    val shape: IconShape = IconShape.CIRCLE,
    val fill: IconFill = IconFill.FILLED,
    val ink: Int = 0xFFFFFFFF.toInt(),
    /** An installed icon pack's package, used first when set. */
    val pack: String? = null,
)
