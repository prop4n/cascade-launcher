package io.github.prop4n.cascade.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import io.github.prop4n.cascade.theme.Palette

/**
 * Shared building blocks, so the menu sheets and the settings speak one visual language:
 * flat surfaces, radii of 16 and 20 dp, round icon badges, medium-weight titles.
 */
internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

internal val mediumType: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

internal fun roundedRect(fill: Int, radiusPx: Float): GradientDrawable =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = radiusPx
    }

/** A round badge holding a single-color glyph. Size is set by the caller's layout params. */
internal fun badgeView(context: Context, palette: Palette, iconRes: Int, sizeDp: Int = 40): ImageView {
    val pad = context.dp((sizeDp * 0.225f).toInt())
    return ImageView(context).apply {
        setImageResource(iconRes)
        setColorFilter(palette.onBadge)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(palette.badge)
        }
    }
}
