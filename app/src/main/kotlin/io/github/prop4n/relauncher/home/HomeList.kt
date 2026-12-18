package io.github.prop4n.relauncher.home

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView

/** The home list fades out under the top edge only; its bottom sits on the thumb and stays crisp. */
class HomeList(context: Context) : RecyclerView(context) {
    override fun getBottomFadingEdgeStrength(): Float = 0f
}

/**
 * Runs [tap] or [longPress] when the list is touched where it has no row, or on a row that is
 * only room ([isBlank]), as if the wallpaper itself were touched.
 */
fun RecyclerView.onEmptyTap(longPress: (() -> Unit)? = null, isBlank: (android.view.View) -> Boolean = { false }, tap: () -> Unit) {
    fun blank(e: MotionEvent) = findChildViewUnder(e.x, e.y)?.let(isBlank) ?: true

    val taps = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (blank(e)) tap()
            return false
        }

        override fun onLongPress(e: MotionEvent) {
            if (longPress != null && blank(e)) {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                longPress()
            }
        }
    })
    addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            taps.onTouchEvent(e)
            return false
        }
    })
}
