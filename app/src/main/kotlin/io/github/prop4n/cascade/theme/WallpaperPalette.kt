package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemePalette

/** The dominant colors of the wallpaper, as read from the system. */
data class WallpaperSeed(val primary: Int, val secondary: Int?)

/**
 * Builds a palette from the wallpaper's colors. Only the hue and a little of the saturation are
 * taken from the image; lightness is fixed per role, so contrast holds whatever the wallpaper is.
 */
internal object WallpaperPalette {

    private const val SCRIM_ALPHA = 0xB3
    private const val BADGE_ALPHA = 0xE6

    fun derive(seed: WallpaperSeed, night: Boolean): Palette {
        val hue = hslOf(seed.primary)[0]
        val saturation = hslOf(seed.primary)[1]
        val accentHue = hslOf(seed.secondary ?: seed.primary)[0]
        val accentSaturation = hslOf(seed.secondary ?: seed.primary)[1]

        return if (night) {
            Palette(
                text = 0xFFFFFFFF.toInt(),
                scrim = ColorMath.withAlpha(hsl(hue, saturation.coerceIn(0.10f, 0.35f) * 0.5f, 0.07f), SCRIM_ALPHA),
                accent = hsl(accentHue, accentSaturation.coerceIn(0.30f, 0.60f), 0.72f),
                sheet = hsl(hue, saturation.coerceIn(0.05f, 0.25f), 0.04f),
                badge = ColorMath.withAlpha(hsl(hue, saturation.coerceIn(0.12f, 0.40f), 0.82f), BADGE_ALPHA),
                onBadge = hsl(hue, saturation.coerceIn(0.15f, 0.45f), 0.12f),
                textShadow = true,
            )
        } else {
            Palette(
                text = 0xFF111111.toInt(),
                scrim = ColorMath.withAlpha(hsl(hue, 0.10f, 0.96f), SCRIM_ALPHA),
                accent = hsl(accentHue, accentSaturation.coerceIn(0.30f, 0.55f), 0.32f),
                sheet = 0xFFFFFFFF.toInt(),
                badge = ColorMath.withAlpha(hsl(hue, saturation.coerceIn(0.12f, 0.40f), 0.22f), BADGE_ALPHA),
                onBadge = hsl(hue, 0.25f, 0.92f),
                textShadow = false,
            )
        }
    }

    private fun hslOf(color: Int): FloatArray = ColorMath.toHsl(color)

    private fun hsl(hue: Float, saturation: Float, lightness: Float): Int =
        ColorMath.fromHsl(hue, saturation, lightness)
}
