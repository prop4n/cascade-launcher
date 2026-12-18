package io.github.prop4n.relauncher.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * A soft shade over the wallpaper where the text sits: strongest along the left edge, where every
 * line starts, and gone before the middle of the screen; a lighter band under the status bar. It
 * keeps text crisp on busy wallpapers without heavy shadows. Dark text gets a pale veil instead.
 */
class WallpaperVeil : Drawable() {

    private val side = Paint()
    private val top = Paint()
    private var tone = 0xFF000000.toInt()
    private var strength = 0f

    /** [strength] is the veil's opacity at the left edge, from 0 to 1. */
    fun set(ink: WallpaperInk, strength: Float) {
        this.tone = if (ink == WallpaperInk.DARK) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        this.strength = strength.coerceIn(0f, 1f)
        shade(bounds)
        invalidateSelf()
    }

    override fun onBoundsChange(bounds: Rect) = shade(bounds)

    private fun shade(bounds: Rect) {
        if (bounds.isEmpty) return
        fun tone(alpha: Float) = (tone and 0x00FFFFFF) or ((alpha * strength * 255).toInt().coerceIn(0, 255) shl 24)
        side.shader = LinearGradient(
            bounds.left.toFloat(), 0f, bounds.right.toFloat(), 0f,
            intArrayOf(tone(1f), tone(0.5f), tone(0f)),
            floatArrayOf(0f, SIDE_MID, SIDE_END),
            Shader.TileMode.CLAMP,
        )
        top.shader = LinearGradient(
            0f, bounds.top.toFloat(), 0f, bounds.top + bounds.height() * TOP_END,
            intArrayOf(tone(TOP_SHARE), tone(0f)),
            null,
            Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) {
        if (strength <= 0f) return
        canvas.drawRect(bounds, side)
        canvas.drawRect(bounds, top)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val SIDE_MID = 0.42f
        const val SIDE_END = 0.82f
        const val TOP_END = 0.18f
        const val TOP_SHARE = 0.6f
    }
}
