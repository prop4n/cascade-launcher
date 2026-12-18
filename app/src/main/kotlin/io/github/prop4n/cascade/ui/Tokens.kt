package io.github.prop4n.cascade.ui

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView

/**
 * Fixed parts of the visual vocabulary. Panel colors come from the [Palette] of the theme;
 * text on the wallpaper from [WallpaperInk].
 */
object Ink {
    const val TEXT = 0xFFFFFFFF.toInt()
    const val TEXT_MUTED = 0xB8FFFFFF.toInt()
    const val TEXT_FAINT = 0x73FFFFFF
    const val SHADOW = 0x99000000.toInt()
    const val PRESSED = 0x1FFFFFFF
    const val SCRIM = 0x73000000
    const val SEARCH_SCRIM = 0xC2000000.toInt()
}

object Type {
    val light: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    val regular: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.dpf(value: Float): Float = value * resources.displayMetrics.density

/** Colors for text drawn straight on the wallpaper: light for dark wallpapers, dark for pale ones. */
data class WallpaperInk(val text: Int, val muted: Int, val shadow: Int) {
    companion object {
        val LIGHT = WallpaperInk(0xFFFFFFFF.toInt(), 0xB8FFFFFF.toInt(), 0x99000000.toInt())
        val DARK = WallpaperInk(0xFF151515.toInt(), 0xB3151515.toInt(), 0x59FFFFFF)
    }
}

/** Text that stays readable on the wallpaper, thanks to a soft shadow in the opposite tone. */
fun TextView.onWallpaper(ink: WallpaperInk = WallpaperInk.LIGHT, muted: Boolean = false) {
    setTextColor(if (muted) ink.muted else ink.text)
    setShadowLayer(context.dpf(8f), 0f, context.dpf(1f), ink.shadow)
}
