package io.github.prop4n.cascade.theme

import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import io.github.prop4n.cascade.settings.TextAlignment

fun TextAlignment.horizontalGravity(): Int = when (this) {
    TextAlignment.LEFT -> Gravity.LEFT
    TextAlignment.CENTER -> Gravity.CENTER_HORIZONTAL
    TextAlignment.RIGHT -> Gravity.RIGHT
}

/** Applies font, size, spacing, color and shadow. Alignment is left to the caller. */
fun TextView.applyType(appearance: Appearance, sizeSp: Int) {
    typeface = appearance.typeface
    letterSpacing = appearance.letterSpacingEm
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
    setTextColor(appearance.palette.text)
    if (appearance.palette.textShadow) {
        setShadowLayer(6f * resources.displayMetrics.density, 0f, 2f, 0x66000000)
    } else {
        setShadowLayer(0f, 0f, 0f, 0)
    }
}
