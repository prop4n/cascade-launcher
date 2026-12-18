package io.github.prop4n.cascade.ui

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView

/**
 * The visual vocabulary. Text sits directly on the wallpaper, so it is white with a soft
 * shadow rather than on panels; the only panel is the action sheet.
 */
object Ink {
    const val TEXT = 0xFFFFFFFF.toInt()
    const val TEXT_MUTED = 0xB8FFFFFF.toInt()
    const val TEXT_FAINT = 0x73FFFFFF
    const val SHADOW = 0x99000000.toInt()
    const val SHEET = 0xFF1C1C1E.toInt()
    const val PRESSED = 0x1FFFFFFF
    const val SCRIM = 0x73000000
    const val SEARCH_SCRIM = 0xC2000000.toInt()
    const val HIGHLIGHT = 0x1AFFFFFF
}

object Type {
    val light: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    val regular: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
}

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.dpf(value: Float): Float = value * resources.displayMetrics.density

/** White text that stays readable on any wallpaper. */
fun TextView.onWallpaper(color: Int = Ink.TEXT) {
    setTextColor(color)
    setShadowLayer(context.dpf(8f), 0f, context.dpf(1f), Ink.SHADOW)
}
