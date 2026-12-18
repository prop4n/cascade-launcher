package io.github.prop4n.relauncher.ui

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

/**
 * The interface typeface, Inter, at a few weights. Until [load] runs, the system's sans-serif
 * stands in; names in scripts Inter does not cover fall back to the system's fonts per letter.
 */
object Type {
    var light: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        private set
    var regular: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        private set
    /** App names: a touch heavier than body text, lighter than titles. */
    var label: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        private set
    var medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        fun inter(weight: Int, fallback: Typeface): Typeface =
            Typeface.Builder(context.assets, "fonts/inter.ttf").setFontVariationSettings("'wght' $weight").build() ?: fallback
        light = inter(LIGHT, light)
        regular = inter(REGULAR, regular)
        label = inter(LABEL, label)
        medium = inter(MEDIUM, medium)
    }

    private const val LIGHT = 330
    private const val REGULAR = 420
    private const val LABEL = 480
    private const val MEDIUM = 560
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.dpf(value: Float): Float = value * resources.displayMetrics.density

/** Colors for text drawn straight on the wallpaper: light for dark wallpapers, dark for pale ones. */
data class WallpaperInk(val text: Int, val muted: Int, val shadow: Int) {
    companion object {
        val LIGHT = WallpaperInk(0xFFFFFFFF.toInt(), 0xDEFFFFFF.toInt(), 0x66000000)
        val DARK = WallpaperInk(0xFF151515.toInt(), 0xCC151515.toInt(), 0x40FFFFFF)
    }
}

/**
 * Text on the wallpaper. The [WallpaperVeil] does most of the work for legibility, so the shadow
 * stays small and tight: enough to lift a letter off a bright patch, not a halo.
 */
fun TextView.onWallpaper(ink: WallpaperInk = WallpaperInk.LIGHT, muted: Boolean = false) {
    setTextColor(if (muted) ink.muted else ink.text)
    setShadowLayer(context.dpf(TEXT_SHADOW_DP), 0f, context.dpf(0.5f), ink.shadow)
}

const val TEXT_SHADOW_DP = 3f
