package io.github.prop4n.cascade.icons

import io.github.prop4n.cascade.settings.IconStyle

/** How icons are drawn right now: the style, and the tile and glyph colors of the theme. */
data class IconLook(val style: IconStyle, val tile: Int, val glyph: Int)
