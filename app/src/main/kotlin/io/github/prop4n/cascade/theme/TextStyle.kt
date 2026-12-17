package io.github.prop4n.cascade.theme

import android.widget.TextView

fun TextView.applyPalette(palette: Palette) {
    setTextColor(palette.text)
    if (palette.textShadow) {
        setShadowLayer(6f * resources.displayMetrics.density, 0f, 2f, 0x66000000)
    } else {
        setShadowLayer(0f, 0f, 0f, 0)
    }
}
