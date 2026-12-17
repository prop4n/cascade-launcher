package io.github.prop4n.cascade.theme

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import io.github.prop4n.cascade.settings.ThemeMode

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
        private val DARK = Palette(
            text = Color.WHITE,
            scrim = 0xB3101010.toInt(),
            accent = 0xFF8FC4B3.toInt(),
            sheet = 0xFF0A0A0A.toInt(),
            badge = 0xE6C9D4CE.toInt(),
            onBadge = 0xFF1A211E.toInt(),
            textShadow = true,
        )
        private val LIGHT = Palette(
            text = 0xFF111111.toInt(),
            scrim = 0xB3F5F5F5.toInt(),
            accent = 0xFF2F6F62.toInt(),
            sheet = 0xFFFFFFFF.toInt(),
            badge = 0xE62B332F.toInt(),
            onBadge = 0xFFE6EEE9.toInt(),
            textShadow = false,
        )

        fun resolve(mode: ThemeMode, systemIsNight: Boolean): Palette = when (mode) {
            ThemeMode.DARK -> DARK
            ThemeMode.LIGHT -> LIGHT
            ThemeMode.SYSTEM -> if (systemIsNight) DARK else LIGHT
        }

        fun withAlpha(color: Int, alpha: Float): Int =
            ColorUtils.setAlphaComponent(color, (alpha * 255).toInt())
    }
}
