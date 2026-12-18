package io.github.prop4n.cascade.settings

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.dp

/** A row of exclusive choices drawn as pills; the chosen one is a solid white pill. */
class ChoicePills<T>(
    context: Context,
    private val options: List<Pair<String, T>>,
    private var selected: T,
    private val onSelect: (T) -> Unit,
) : LinearLayout(context) {

    private val pills = options.map { (label, value) ->
        TextView(context).apply {
            text = label
            textSize = 15f
            typeface = Type.medium
            gravity = Gravity.CENTER
            setSingleLine()
            setPadding(context.dp(6), context.dp(10), context.dp(6), context.dp(10))
            setOnClickListener {
                if (selected != value) {
                    selected = value
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    refresh()
                    onSelect(value)
                }
            }
        }
    }

    init {
        val inset = context.dp(4)
        setPadding(inset, inset, inset, inset)
        background = GradientDrawable().apply {
            setColor(Ink.CONTROL)
            cornerRadius = context.dp(22).toFloat()
        }
        pills.forEach { addView(it, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
        refresh()
    }

    private fun refresh() {
        options.forEachIndexed { i, (_, value) ->
            val on = value == selected
            pills[i].setTextColor(if (on) Ink.ON_LIGHT else Ink.TEXT_MUTED)
            pills[i].background = if (on) {
                GradientDrawable().apply {
                    setColor(Ink.TEXT)
                    cornerRadius = context.dp(18).toFloat()
                }
            } else {
                null
            }
        }
    }
}

/** An on/off switch: a pill whose knob slides across and whose track fills with light. */
class Toggle(context: Context, initial: Boolean, private val onChange: (Boolean) -> Unit) : View(context) {

    var checked = initial
        private set

    private var position = if (initial) 1f else 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val track = RectF()

    init {
        setOnClickListener { toggle() }
    }

    fun toggle() {
        checked = !checked
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        ValueAnimator.ofFloat(position, if (checked) 1f else 0f).apply {
            duration = SLIDE_MS
            interpolator = DecelerateInterpolator(1.8f)
            addUpdateListener {
                position = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        onChange(checked)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(context.dp(WIDTH_DP), context.dp(HEIGHT_DP))
    }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        track.set(0f, 0f, width.toFloat(), h)
        paint.color = ColorUtils.blendARGB(Ink.CONTROL, Ink.TEXT, position)
        canvas.drawRoundRect(track, h / 2f, h / 2f, paint)

        val inset = context.dp(4).toFloat()
        val radius = h / 2f - inset
        val cx = inset + radius + (width - 2 * (inset + radius)) * position
        paint.color = ColorUtils.blendARGB(Ink.TEXT_MUTED, Ink.ON_LIGHT, position)
        canvas.drawCircle(cx, h / 2f, radius, paint)
    }

    private companion object {
        const val WIDTH_DP = 52
        const val HEIGHT_DP = 32
        const val SLIDE_MS = 180L
    }
}
