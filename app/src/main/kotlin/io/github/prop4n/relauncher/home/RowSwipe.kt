package io.github.prop4n.relauncher.home

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.OvershootInterpolator
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.relauncher.ui.dp
import kotlin.math.abs

/**
 * Lets an app row be pulled to the right. It follows the thumb with growing resistance, ticks
 * once when letting go would count, then springs back and hands the row to [onSwipe].
 */
class RowSwipe(
    private val list: RecyclerView,
    private val canSwipe: (position: Int) -> Boolean,
    private val onSwipe: (row: View, position: Int) -> Unit,
) : RecyclerView.OnItemTouchListener {

    private val slop = ViewConfiguration.get(list.context).scaledTouchSlop
    private val reach = list.context.dp(REACH_DP).toFloat()
    private var row: View? = null
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var armed = false

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x
                downY = e.y
                dragging = false
                armed = false
                row = rv.findChildViewUnder(e.x, e.y)?.takeIf { canSwipe(rv.getChildAdapterPosition(it)) }
            }
            MotionEvent.ACTION_MOVE -> if (row != null && !dragging) {
                val dx = e.x - downX
                val dy = e.y - downY
                when {
                    dx > slop && dx > 2 * abs(dy) -> {
                        dragging = true
                        rv.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    abs(dy) > slop || dx < -slop -> row = null
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> row = null
        }
        return dragging
    }

    override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
        val row = row ?: return
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val offset = SwipeMath.follow(e.x - downX, reach)
                row.translationX = offset
                val nowArmed = SwipeMath.isArmed(offset, reach)
                if (nowArmed && !armed) row.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                armed = nowArmed
            }
            MotionEvent.ACTION_UP -> {
                settle(row)
                val position = rv.getChildAdapterPosition(row)
                if (armed && position != RecyclerView.NO_POSITION) onSwipe(row, position)
                finish()
            }
            MotionEvent.ACTION_CANCEL -> {
                settle(row)
                finish()
            }
        }
    }

    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept && !dragging) row = null
    }

    private fun settle(row: View) {
        row.animate().translationX(0f).setDuration(SETTLE_MS).setInterpolator(OvershootInterpolator(1.4f)).start()
    }

    private fun finish() {
        row = null
        dragging = false
        armed = false
    }

    private companion object {
        const val REACH_DP = 96
        const val SETTLE_MS = 260L
    }
}
