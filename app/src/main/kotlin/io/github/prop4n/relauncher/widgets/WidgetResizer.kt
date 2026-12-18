package io.github.prop4n.relauncher.widgets

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.dp
import kotlin.math.abs

/**
 * Lets one widget be resized by hand: an outline around it and a handle on its bottom edge to
 * drag. The widget follows the thumb as it goes; a tap anywhere else keeps the new height.
 */
class WidgetResizer(private val host: FrameLayout) {

    private var layer: FrameLayout? = null
    private var finish: (() -> Unit)? = null

    val isActive: Boolean get() = layer != null

    /**
     * [onResize] is called with each new height in pixels while dragging, [onDone] with the
     * last one when the user is done.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun start(target: View, palette: Palette, minPx: Int, maxPx: Int, onResize: (Int) -> Unit, onDone: (Int) -> Unit) {
        if (isActive) return
        var height = target.height
        val outline = View(host.context).apply {
            background = GradientDrawable().apply {
                cornerRadius = host.context.dp(OUTLINE_CORNER_DP).toFloat()
                setStroke(host.context.dp(2), palette.accent)
            }
        }
        val handle = View(host.context).apply {
            background = GradientDrawable().apply {
                cornerRadius = host.context.dp(HANDLE_HEIGHT_DP).toFloat()
                setColor(palette.accent)
            }
            elevation = host.context.dp(4).toFloat()
        }
        val layer = FrameLayout(host.context).apply {
            isClickable = true
            addView(outline)
            addView(handle, FrameLayout.LayoutParams(host.context.dp(HANDLE_WIDTH_DP), host.context.dp(HANDLE_HEIGHT_DP)))
        }

        fun place() {
            val origin = IntArray(2).also { host.getLocationInWindow(it) }
            val spot = IntArray(2).also { target.getLocationInWindow(it) }
            val left = spot[0] - origin[0]
            val top = spot[1] - origin[1]
            outline.layoutParams = FrameLayout.LayoutParams(target.width, target.height, Gravity.TOP or Gravity.START).apply {
                leftMargin = left
                topMargin = top
            }
            handle.translationX = left + (target.width - host.context.dp(HANDLE_WIDTH_DP)) / 2f
            handle.translationY = top + target.height - host.context.dp(HANDLE_HEIGHT_DP) / 2f
            outline.requestLayout()
        }
        val follow = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
        target.addOnLayoutChangeListener(follow)

        var startY = 0f
        var startHeight = 0
        var lastTick = 0
        handle.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startY = event.rawY
                    startHeight = height
                    lastTick = height
                    handle.animate().scaleX(1.15f).scaleY(1.3f).setDuration(PRESS_MS).start()
                }
                MotionEvent.ACTION_MOVE -> {
                    height = (startHeight + (event.rawY - startY)).toInt().coerceIn(minPx, maxPx)
                    onResize(height)
                    if (abs(height - lastTick) >= host.context.dp(TICK_DP)) {
                        lastTick = height
                        handle.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    handle.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_MS).start()
            }
            true
        }

        val done = {
            target.removeOnLayoutChangeListener(follow)
            this.layer = null
            this.finish = null
            layer.animate().alpha(0f).setDuration(FADE_MS).withEndAction { host.removeView(layer) }.start()
            onDone(height)
        }
        layer.setOnClickListener { done() }
        this.layer = layer
        this.finish = done
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        place()
        layer.alpha = 0f
        layer.animate().alpha(1f).setDuration(FADE_MS).start()
    }

    /** Ends the resizing, keeping the height reached. */
    fun finish() = finish?.invoke()

    private companion object {
        const val OUTLINE_CORNER_DP = 20
        const val HANDLE_WIDTH_DP = 56
        const val HANDLE_HEIGHT_DP = 14
        const val TICK_DP = 16
        const val PRESS_MS = 120L
        const val FADE_MS = 160L
    }
}
