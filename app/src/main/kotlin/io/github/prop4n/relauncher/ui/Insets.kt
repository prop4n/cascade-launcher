package io.github.prop4n.relauncher.ui

import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Calls [block] with the system bar insets now and whenever they change. */
fun View.onSystemBars(block: (Insets) -> Unit) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
        block(insets.getInsets(WindowInsetsCompat.Type.systemBars()))
        insets
    }
    ViewCompat.requestApplyInsets(this)
}
