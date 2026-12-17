package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemeMode
import io.github.prop4n.cascade.settings.ThemePalette

/** Colors used by the home screen, the drawer and the settings. */
data class Palette(
    val text: Int,
    val scrim: Int,
    val accent: Int,
    /** Solid surface for sheets and the search pill. */
    val sheet: Int,
    /** Fill of icon tiles and round icon badges, with [onBadge] drawn over it. */
    val badge: Int,
    val onBadge: Int,
    /** Light text needs a soft shadow to stay readable on bright wallpapers. */
    val textShadow: Boolean,
) {
    /** Secondary text. */
    val muted: Int get() = withAlpha(text, 0.62f)

    /** A surface one step above [scrim]. Steps are a few percent of the text color. */
    fun raised(step: Int = 1): Int = withAlpha(text, 0.04f + 0.02f * step)

    /** Low-contrast outline that defines an edge without announcing it. */
    val hairline: Int get() = withAlpha(text, 0.12f)

    companion object {
        fun resolve(
            mode: ThemeMode,
            systemIsNight: Boolean,
            palette: ThemePalette = ThemePalette.MIST,
            seed: WallpaperSeed? = null,
        ): Palette {
            val night = when (mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemIsNight
            }
            return Palettes.of(palette, night, seed)
        }

        fun withAlpha(color: Int, alpha: Float): Int =
            ColorMath.withAlpha(color, (alpha * 255).toInt())
    }
}
