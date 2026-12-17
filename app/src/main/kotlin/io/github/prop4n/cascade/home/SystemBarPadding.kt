package io.github.prop4n.cascade.home

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Pads this view by the system bars on top of the padding it already has. */
fun View.padForSystemBars(
    top: Boolean = true,
    bottom: Boolean = true,
    includeKeyboard: Boolean = false,
) {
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
            baseTop + if (top) bars.top else 0,
            baseRight + bars.right,
            baseBottom + if (bottom) bars.bottom else 0,
        )
        insets
    }
    // A view added after the window was laid out has missed the first insets dispatch.
    ViewCompat.requestApplyInsets(this)
}
