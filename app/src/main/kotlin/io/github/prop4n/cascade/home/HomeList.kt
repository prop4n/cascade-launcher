package io.github.prop4n.cascade.home

import android.content.Context
import androidx.recyclerview.widget.RecyclerView

/** The home list fades out under the top edge only; its bottom sits on the thumb and stays crisp. */
class HomeList(context: Context) : RecyclerView(context) {
    override fun getBottomFadingEdgeStrength(): Float = 0f
}
