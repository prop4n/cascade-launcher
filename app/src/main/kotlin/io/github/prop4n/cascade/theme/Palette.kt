package io.github.prop4n.cascade.theme

import android.graphics.Color
import io.github.prop4n.cascade.settings.ThemeMode

/** Colors used by the home screen and the drawer. */
data class Palette(
    val text: Int,
    val scrim: Int,
    /** Light text needs a soft shadow to stay readable on bright wallpapers. */
    val textShadow: Boolean,
) {
    companion object {
        private val DARK = Palette(Color.WHITE, 0xEB101010.toInt(), textShadow = true)
        private val LIGHT = Palette(0xFF111111.toInt(), 0xEBF5F5F5.toInt(), textShadow = false)

        fun resolve(mode: ThemeMode, systemIsNight: Boolean): Palette = when (mode) {
            ThemeMode.DARK -> DARK
            ThemeMode.LIGHT -> LIGHT
            ThemeMode.SYSTEM -> if (systemIsNight) DARK else LIGHT
        }
    }
}
