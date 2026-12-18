package io.github.prop4n.relauncher.home

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.ui.ColorMath
import io.github.prop4n.relauncher.ui.dp

/**
 * Holds a block of the home screen (the clock, a widget stack, a space). While the home screen is
 * being arranged it shows a dashed outline and a handle, and keeps touches from the content, so
 * nothing opens by accident; the handle starts a drag.
 */
class EditFrame(context: Context) : FrameLayout(context) {

    val content = FrameLayout(context)
    private val handle = ImageView(context).apply {
        setImageResource(R.drawable.ic_drag)
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = context.getString(R.string.action_reorder)
    }
    private val handleBounds = Rect()
    private var editing = false
    private var onHandle: (() -> Unit)? = null
    private var onTap: (() -> Unit)? = null
    private var downOnHandle = false

    init {
        addView(content, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(handle, LayoutParams(context.dp(HANDLE_DP), context.dp(HANDLE_DP), Gravity.END or Gravity.CENTER_VERTICAL).apply {
            marginEnd = context.dp(HANDLE_INSET_DP)
        })
        handle.visibility = GONE
        // Widgets draw with an elevation of their own; the handle stays above them.
        handle.elevation = context.dp(HANDLE_ELEVATION_DP).toFloat()
    }

    fun setEditing(editing: Boolean, ink: Int, onTap: (() -> Unit)?, onHandle: () -> Unit) {
        this.editing = editing
        this.onHandle = onHandle
        this.onTap = onTap
        handle.visibility = if (editing) VISIBLE else GONE
        handle.setColorFilter(ink)
        // A disc behind the handle keeps it visible over a widget's own card.
        handle.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ColorMath.withAlpha(if (ColorMath.luminance(ink) > 0.5) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), HANDLE_BACK_ALPHA))
        }
        foreground = if (editing) {
            GradientDrawable().apply {
                cornerRadius = context.dp(CORNER_DP).toFloat()
                setStroke(context.dp(1), ColorMath.withAlpha(ink, OUTLINE_ALPHA), context.dp(DASH_DP).toFloat(), context.dp(DASH_GAP_DP).toFloat())
            }
        } else {
            null
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = editing

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!editing) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                handle.getHitRect(handleBounds)
                downOnHandle = handleBounds.contains(event.x.toInt(), event.y.toInt())
                if (downOnHandle) onHandle?.invoke()
            }
            MotionEvent.ACTION_UP -> if (!downOnHandle) onTap?.invoke()
        }
        return true
    }

    private companion object {
        const val HANDLE_DP = 44
        const val CORNER_DP = 18
        const val DASH_DP = 6
        const val DASH_GAP_DP = 5
        const val OUTLINE_ALPHA = 0.55f
        const val HANDLE_BACK_ALPHA = 0.3f
        const val HANDLE_INSET_DP = 6
        const val HANDLE_ELEVATION_DP = 8
    }
}
