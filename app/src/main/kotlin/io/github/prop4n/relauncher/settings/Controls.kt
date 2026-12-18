package io.github.prop4n.relauncher.settings

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.widget.SeekBar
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
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/** A row of exclusive choices drawn as pills; the chosen one is filled with the accent. */
class ChoicePills<T>(
    context: Context,
    private val palette: Palette,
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
            setColor(palette.control)
            cornerRadius = context.dp(22).toFloat()
        }
        pills.forEach { addView(it, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
        refresh()
    }

    private fun refresh() {
        options.forEachIndexed { i, (_, value) ->
            val on = value == selected
            pills[i].setTextColor(if (on) palette.onAccent else Ink.TEXT_MUTED)
            pills[i].background = if (on) {
                GradientDrawable().apply {
                    setColor(palette.accent)
                    cornerRadius = context.dp(18).toFloat()
                }
            } else {
                null
            }
        }
    }
}

/** An on/off switch: the knob slides across and the track fills with the accent. */
class Toggle(
    context: Context,
    private val palette: Palette,
    initial: Boolean,
    private val onChange: (Boolean) -> Unit,
) : View(context) {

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
        paint.color = ColorUtils.blendARGB(palette.control, palette.accent, position)
        canvas.drawRoundRect(track, h / 2f, h / 2f, paint)
        val inset = context.dp(4).toFloat()
        val radius = h / 2f - inset
        val cx = inset + radius + (width - 2 * (inset + radius)) * position
        paint.color = ColorUtils.blendARGB(Ink.TEXT_MUTED, palette.onAccent, position)
        canvas.drawCircle(cx, h / 2f, radius, paint)
    }

    private companion object {
        const val WIDTH_DP = 52
        const val HEIGHT_DP = 32
        const val SLIDE_MS = 180L
    }
}

/** One disc per theme, the panel color cut by its accent, ringed when chosen. */
class ThemeSwatches(
    context: Context,
    private val items: List<Item>,
    private var selected: ThemeChoice,
    private val onSelect: (ThemeChoice) -> Unit,
) : LinearLayout(context) {

    class Item(val theme: ThemeChoice, val name: String, val palette: Palette)

    private val discs = items.map { Disc(context, it.palette) }
    private val labels = items.map { item ->
        TextView(context).apply {
            text = item.name
            textSize = 12f
            gravity = Gravity.CENTER
            setSingleLine()
        }
    }

    init {
        items.forEachIndexed { i, item ->
            addView(LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setOnClickListener {
                    if (selected != item.theme) {
                        selected = item.theme
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        refresh()
                        onSelect(item.theme)
                    }
                }
                addView(discs[i], LayoutParams(context.dp(DISC_DP), context.dp(DISC_DP)))
                addView(labels[i], LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = context.dp(6)
                })
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        refresh()
    }

    private fun refresh() {
        items.forEachIndexed { i, item ->
            val on = item.theme == selected
            discs[i].ringed = on
            labels[i].setTextColor(if (on) Ink.TEXT else Ink.TEXT_MUTED)
        }
    }

    private class Disc(context: Context, private val palette: Palette) : View(context) {

        var ringed = false
            set(value) {
                field = value
                invalidate()
            }

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val ring = context.dp(2).toFloat()
            val gap = context.dp(3).toFloat()
            val disc = RectF(ring + gap, ring + gap, width - ring - gap, height - ring - gap)
            paint.style = Paint.Style.FILL
            paint.color = palette.control
            canvas.drawArc(disc, 135f, 180f, true, paint)
            paint.color = palette.accent
            canvas.drawArc(disc, -45f, 180f, true, paint)
            if (ringed) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = ring
                paint.color = Ink.TEXT
                canvas.drawOval(RectF(ring / 2, ring / 2, width - ring / 2, height - ring / 2), paint)
            }
        }
    }

    private companion object {
        const val DISC_DP = 48
    }
}


/** A titled slider that snaps to [step] and shows its value in dp. */
class ValueSlider(
    context: Context,
    palette: Palette,
    title: String,
    range: Prefs.Range,
    step: Int,
    value: Int,
    private val format: (Int) -> String = { context.getString(io.github.prop4n.relauncher.R.string.value_dp, it) },
    private val onChange: (Int) -> Unit,
) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        val scale = SliderScale(range.min, range.max, step)
        val readout = TextView(context).apply {
            text = format(value)
            textSize = 15f
            typeface = Type.medium
            setTextColor(Ink.TEXT_MUTED)
        }
        addView(LinearLayout(context).apply {
            addView(TextView(context).apply {
                text = title
                textSize = 17f
                typeface = Type.regular
                setTextColor(Ink.TEXT)
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(readout)
        })
        addView(SeekBar(context).apply {
            max = scale.positions
            progress = scale.positionOf(value)
            progressTintList = ColorStateList.valueOf(palette.accent)
            thumbTintList = ColorStateList.valueOf(palette.accent)
            progressBackgroundTintList = ColorStateList.valueOf(palette.control)
            setPadding(context.dp(10), context.dp(12), context.dp(10), context.dp(4))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, position: Int, fromUser: Boolean) {
                    val v = scale.valueAt(position)
                    readout.text = format(v)
                    if (fromUser) {
                        bar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onChange(v)
                    }
                }

                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
}
