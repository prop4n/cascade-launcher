package io.github.prop4n.cascade.home

import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import io.github.prop4n.cascade.drawer.DrawerMotion
import io.github.prop4n.cascade.drawer.DrawerView
import kotlin.math.abs

/**
 * Lets a vertical drag move the drawer under the finger, then hands it over to its own
 * animation on release. The events of a drag never reach the views underneath.
 */
class DrawerDragHandler(
    context: Context,
    private val drawer: DrawerView,
    private val cancelChildren: (MotionEvent) -> Unit,
) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val minFling = ViewConfiguration.get(context).scaledMinimumFlingVelocity * FLING_FACTOR
    private val travel = context.resources.displayMetrics.heightPixels * TRAVEL_FRACTION

    private var tracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var originY = 0f
    private var startProgress = 0f
    private var dragging = false

    /** Returns true while the gesture is a drag of the drawer; the event must then be swallowed. */
    fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { it.addMovement(event) }
                downX = event.x
                downY = event.y
                dragging = false
                drawer.stopSettling()
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(event)
                if (!dragging && !startsDrag(event)) return false
                if (!dragging) begin(event)
                drawer.moveTo(DrawerMotion.dragProgress(startProgress, event.y - originY, travel))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return release(event)
        }
        return dragging
    }

    private fun startsDrag(event: MotionEvent): Boolean {
        val dy = event.y - downY
        if (abs(dy) < slop || abs(dy) < abs(event.x - downX)) return false
        return if (dy < 0f) {
            drawer.progress < 1f
        } else {
            // Downward: only when the list has nothing left to scroll up, so reading stays possible.
            drawer.progress > 0f && drawer.isScrolledToTop
        }
    }

    private fun begin(event: MotionEvent) {
        dragging = true
        startProgress = drawer.progress
        originY = event.y
        cancelChildren(event)
    }

    private fun release(event: MotionEvent): Boolean {
        val wasDragging = dragging
        tracker?.let {
            it.addMovement(event)
            it.computeCurrentVelocity(1000)
            if (wasDragging) {
                val target = DrawerMotion.settleTarget(drawer.progress, it.yVelocity, minFling)
                // Screen pixels per second to progress per second; upward is positive progress.
                drawer.settle(target, -it.yVelocity / travel)
            } else if (drawer.progress > 0f && drawer.progress < 1f) {
                // A tap that froze the drawer mid-flight must not leave it half open.
                drawer.settle(if (drawer.progress >= 0.5f) 1f else 0f)
            }
            it.recycle()
        }
        tracker = null
        dragging = false
        return wasDragging
    }

    private companion object {
        /** The drawer travels this fraction of the screen height between closed and open. */
        const val TRAVEL_FRACTION = 0.55f
        const val FLING_FACTOR = 4f
    }
}
