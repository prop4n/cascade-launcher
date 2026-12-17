package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemePalette

/** The named color families, each in a dark and a light version. */
internal object Palettes {

    private fun dark(scrim: Long, accent: Long, sheet: Long, badge: Long, onBadge: Long) = Palette(
        text = 0xFFFFFFFF.toInt(),
        scrim = scrim.toInt(),
        accent = accent.toInt(),
        sheet = sheet.toInt(),
        badge = badge.toInt(),
        onBadge = onBadge.toInt(),
        textShadow = true,
    )

    private fun light(scrim: Long, accent: Long, badge: Long, onBadge: Long) = Palette(
        text = 0xFF111111.toInt(),
        scrim = scrim.toInt(),
        accent = accent.toInt(),
        sheet = 0xFFFFFFFF.toInt(),
        badge = badge.toInt(),
        onBadge = onBadge.toInt(),
        textShadow = false,
    )

    private val mist = dark(0xB3101010, 0xFF8FC4B3, 0xFF0A0A0A, 0xE6C9D4CE, 0xFF1A211E) to
        light(0xB3F5F5F5, 0xFF2F6F62, 0xE62B332F, 0xFFE6EEE9)
    private val moss = dark(0xB3101409, 0xFFA9CF86, 0xFF090C07, 0xE6C7D9B0, 0xFF1B2812) to
        light(0xB3F4F6EE, 0xFF4B7A2A, 0xE6354427, 0xFFEAF1DF)
    private val dusk = dark(0xB310111C, 0xFFAEB9F2, 0xFF090A12, 0xE6C9CEEB, 0xFF1B2038) to
        light(0xB3F1F2FA, 0xFF3F4A9A, 0xE62F3558, 0xFFE7E9F8)
    private val sand = dark(0xB3171209, 0xFFE6BC7C, 0xFF0D0A07, 0xE6E6D8C0, 0xFF2B2214) to
        light(0xB3F8F4EA, 0xFF9A6A2A, 0xE6473A26, 0xFFF3EAD8)
    private val ink = dark(0xB3000000, 0xFFE6E6E6, 0xFF000000, 0xE6EDEDED, 0xFF101010) to
        light(0xB3FFFFFF, 0xFF111111, 0xE6161616, 0xFFF5F5F5)

    /** [seed] is only used by [ThemePalette.WALLPAPER]; without it that palette falls back to mist. */
    fun of(palette: ThemePalette, night: Boolean, seed: WallpaperSeed? = null): Palette {
        val pair = when (palette) {
            ThemePalette.MIST -> mist
            ThemePalette.MOSS -> moss
            ThemePalette.DUSK -> dusk
            ThemePalette.SAND -> sand
            ThemePalette.INK -> ink
            ThemePalette.WALLPAPER -> return if (seed != null) WallpaperPalette.derive(seed, night) else of(ThemePalette.MIST, night)
        }
        return if (night) pair.first else pair.second
    }
}
