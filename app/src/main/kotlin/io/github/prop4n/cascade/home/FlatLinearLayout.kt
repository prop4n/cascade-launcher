package io.github.prop4n.cascade.home

import android.content.Context
import android.widget.LinearLayout

/**
 * A LinearLayout whose children never overlap, so fading it does not need an offscreen buffer.
 * That is what keeps the drawer animation cheap while many rows change opacity every frame.
 */
open class FlatLinearLayout(context: Context) : LinearLayout(context) {
    override fun hasOverlappingRendering(): Boolean = false
}
