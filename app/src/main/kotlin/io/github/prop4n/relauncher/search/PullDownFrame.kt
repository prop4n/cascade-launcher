package io.github.prop4n.relauncher.search

import android.content.Context
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * A frame that can be pulled down. It takes over a downward drag only when [canStart] allows it
 * (the results have nothing left to scroll up), reports the distance as the finger moves, and
 * on release reports the distance and the downward speed in pixels per second.
 */
class PullDownFrame(
    context: Context,
    private val canStart: () -> Boolean,
    private val onPull: (Float) -> Unit,
    private val onRelease: (distance: Float, velocity: Float) -> Unit,
) : FrameLayout(context) {

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var pulling = false
    private var tracker: VelocityTracker? = null

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                pulling = false
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { it.addMovement(event) }
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(event)
                val dy = event.y - downY
                if (dy > slop && dy > abs(event.x - downX) && canStart()) {
                    pulling = true
                    downY = event.y
                }
            }
        }
        return pulling
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!pulling) return super.onTouchEvent(event)
        tracker?.addMovement(event)
        val distance = (event.y - downY).coerceAtLeast(0f)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> onPull(distance)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                tracker?.computeCurrentVelocity(1000)
                onRelease(distance, tracker?.yVelocity ?: 0f)
                tracker?.recycle()
                tracker = null
                pulling = false
            }
        }
        return true
    }
}
