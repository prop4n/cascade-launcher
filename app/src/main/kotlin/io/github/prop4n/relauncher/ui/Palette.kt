package io.github.prop4n.relauncher.ui

import io.github.prop4n.relauncher.settings.ThemeChoice

/**
 * The colors of everything that is not drawn straight on the wallpaper: the action sheet, the
 * search bar, the settings panel and its controls. Panels are always dark, so their text is white.
 */
data class Palette(
    val panel: Int,
    val control: Int,
    val accent: Int,
    /** Text and knobs drawn on [accent]. */
    val onAccent: Int,
) {
    /** The faint fill behind the search result that Enter would open. */
    val highlight: Int get() = ColorMath.withAlpha(accent, HIGHLIGHT_ALPHA)

    private companion object {
        const val HIGHLIGHT_ALPHA = 0.14f
    }
}

object Palettes {

    val GRAPHITE = Palette(0xFF1C1C1E.toInt(), 0xFF2C2C2F.toInt(), 0xFFFFFFFF.toInt(), 0xFF111111.toInt())
    val MIDNIGHT = Palette(0xFF161A27.toInt(), 0xFF252B3E.toInt(), 0xFFB4C2FF.toInt(), 0xFF111833.toInt())
    val FOREST = Palette(0xFF151B17.toInt(), 0xFF243028.toInt(), 0xFFAED9B5.toInt(), 0xFF10201A.toInt())
    val SAND = Palette(0xFF1F1B16.toInt(), 0xFF322B22.toInt(), 0xFFEBCB97.toInt(), 0xFF2A1D0B.toInt())
    val ROSE = Palette(0xFF1F1719.toInt(), 0xFF33262A.toInt(), 0xFFF4B8C4.toInt(), 0xFF2E1219.toInt())

    /** [seed] is the wallpaper's main color; without one the wallpaper theme falls back to graphite. */
    fun of(theme: ThemeChoice, seed: Int?): Palette = when (theme) {
        ThemeChoice.WALLPAPER -> seed?.let(::fromSeed) ?: GRAPHITE
        ThemeChoice.GRAPHITE -> GRAPHITE
        ThemeChoice.MIDNIGHT -> MIDNIGHT
        ThemeChoice.FOREST -> FOREST
        ThemeChoice.SAND -> SAND
        ThemeChoice.ROSE -> ROSE
    }

    /**
     * A palette in the wallpaper's hue. Only the hue and some of the saturation come from the
     * image; each role has a fixed lightness, so contrast holds whatever the wallpaper is.
     */
    fun fromSeed(seed: Int): Palette {
        val (hue, saturation) = ColorMath.toHsl(seed).let { it[0] to it[1] }
        val tint = saturation.coerceIn(0f, MAX_PANEL_TINT)
        return Palette(
            panel = ColorMath.fromHsl(hue, tint, 0.11f),
            control = ColorMath.fromHsl(hue, tint, 0.19f),
            accent = ColorMath.fromHsl(hue, saturation.coerceIn(0.35f, 0.60f), 0.78f),
            onAccent = ColorMath.fromHsl(hue, saturation.coerceIn(0.30f, 0.60f), 0.12f),
        )
    }

    private const val MAX_PANEL_TINT = 0.25f
}
