package io.github.prop4n.cascade.home

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView

/** The home list fades out under the top edge only; its bottom sits on the thumb and stays crisp. */
class HomeList(context: Context) : RecyclerView(context) {
    override fun getBottomFadingEdgeStrength(): Float = 0f
}

/** Runs [action] when the list is tapped where it has no row, as if the wallpaper were tapped. */
fun RecyclerView.onEmptyTap(action: () -> Unit) {
    val taps = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (findChildViewUnder(e.x, e.y) == null) action()
            return false
        }
    })
    addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            taps.onTouchEvent(e)
            return false
        }
    })
}
