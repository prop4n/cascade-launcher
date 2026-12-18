package io.github.prop4n.relauncher.ui

import io.github.prop4n.relauncher.settings.TextTone
import io.github.prop4n.relauncher.settings.ThemeChoice

/** What the system tells us about the wallpaper. [seed] is null when it cannot say. */
data class WallpaperLook(val seed: Int?, val prefersDarkText: Boolean)

/** The resolved look of the launcher: text on the wallpaper, and the panels' palette. */
data class Look(val ink: WallpaperInk, val palette: Palette) {
    companion object {
        fun resolve(tone: TextTone, theme: ThemeChoice, wallpaper: WallpaperLook) = Look(
            ink = when (tone) {
                TextTone.AUTO -> if (wallpaper.prefersDarkText) WallpaperInk.DARK else WallpaperInk.LIGHT
                TextTone.LIGHT -> WallpaperInk.LIGHT
                TextTone.DARK -> WallpaperInk.DARK
            },
            palette = Palettes.of(theme, wallpaper.seed),
        )
    }
}
