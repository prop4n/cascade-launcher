package io.github.prop4n.cascade.home

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Pads this view by the system bars on top of the padding it already has. */
fun View.padForSystemBars(includeKeyboard: Boolean = false) {
    val baseLeft = paddingLeft
    val baseTop = paddingTop
    val baseRight = paddingRight
    val baseBottom = paddingBottom
    val types = WindowInsetsCompat.Type.systemBars() or
        if (includeKeyboard) WindowInsetsCompat.Type.ime() else 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(types)
        view.setPadding(
            baseLeft + bars.left,
            baseTop + bars.top,
            baseRight + bars.right,
            baseBottom + bars.bottom,
        )
        insets
    }
}
