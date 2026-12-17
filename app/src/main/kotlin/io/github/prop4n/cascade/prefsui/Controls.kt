package io.github.prop4n.cascade.prefsui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import io.github.prop4n.cascade.theme.Palette

/**
 * Settings controls. They share one set of measures: radii of 10 and 16 dp,
 * spacing in multiples of 4 dp, and flat surfaces separated by hairlines instead of shadows.
 */
internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

private fun roundedRect(fill: Int, radiusPx: Float, stroke: Int = 0, strokePx: Int = 0) =
    GradientDrawable().apply {
        setColor(fill)
        cornerRadius = radiusPx
        if (strokePx > 0) setStroke(strokePx, stroke)
    }

private val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

/** One row of mutually exclusive choices. */
internal class SegmentedControl<T>(
    context: Context,
    private val palette: Palette,
    private val options: List<Pair<String, T>>,
    private var selected: T,
    private val onSelect: (T) -> Unit,
) : LinearLayout(context) {

    private val segments = mutableListOf<TextView>()

    init {
        val pad = context.dp(3)
        setPadding(pad, pad, pad, pad)
        background = roundedRect(palette.raised(1), context.dp(12).toFloat(), palette.hairline, 1)
        options.forEachIndexed { i, (label, value) ->
            val segment = TextView(context).apply {
                text = label
                textSize = 14f
                typeface = medium
                gravity = Gravity.CENTER
                setSingleLine()
                setPadding(context.dp(4), context.dp(10), context.dp(4), context.dp(10))
                setOnClickListener {
                    selected = value
                    refresh()
                    onSelect(value)
                }
            }
            segments += segment
            addView(segment, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        refresh()
    }

    private fun refresh() {
        options.forEachIndexed { i, (_, value) ->
            val on = value == selected
            segments[i].setTextColor(if (on) palette.accent else palette.muted)
            segments[i].background = if (on) {
                roundedRect(Palette.withAlpha(palette.accent, 0.18f), context.dp(9).toFloat())
            } else {
                null
            }
        }
    }
}

/** A labelled slider that snaps to [step]. */
internal class SliderRow(
    context: Context,
    palette: Palette,
    title: String,
    min: Int,
    max: Int,
    step: Int,
    value: Int,
    private val format: (Int) -> String,
    private val onChange: (Int) -> Unit,
) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        val scale = SliderScale(min, max, step)
        val valueLabel = TextView(context).apply {
            text = format(value)
            textSize = 14f
            typeface = medium
            setTextColor(palette.muted)
        }
        val header = LinearLayout(context).apply {
            addView(TextView(context).apply {
                text = title
                textSize = 15f
                setTextColor(palette.text)
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(valueLabel)
        }
        val bar = SeekBar(context).apply {
            this.max = scale.steps
            progress = scale.progressOf(value)
            progressTintList = ColorStateList.valueOf(palette.accent)
            thumbTintList = ColorStateList.valueOf(palette.accent)
            progressBackgroundTintList = ColorStateList.valueOf(Palette.withAlpha(palette.text, 0.2f))
            setPadding(context.dp(8), context.dp(8), context.dp(8), context.dp(8))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    val v = scale.valueOf(progress)
                    valueLabel.text = format(v)
                    if (fromUser) onChange(v)
                }

                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        addView(header, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(bar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
}

/** A titled group. [tier] raises the surface a little more for each step down the page. */
internal class Section(
    context: Context,
    private val palette: Palette,
    title: String,
    tier: Int,
) : LinearLayout(context) {

    private val body = LinearLayout(context).apply {
        orientation = VERTICAL
        val pad = context.dp(16)
        setPadding(pad, pad, pad, pad)
        background = roundedRect(palette.raised(tier), context.dp(16).toFloat(), palette.hairline, 1)
    }

    init {
        orientation = VERTICAL
        addView(TextView(context).apply {
            text = title
            textSize = 13f
            typeface = medium
            letterSpacing = 0.02f
            setTextColor(palette.muted)
            setPadding(context.dp(4), 0, 0, context.dp(8))
        })
        addView(body, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    fun row(label: String?, view: android.view.View) {
        if (label != null) {
            body.addView(TextView(context).apply {
                text = label
                textSize = 15f
                setTextColor(palette.text)
                setPadding(context.dp(2), 0, 0, context.dp(8))
            })
        }
        body.addView(view, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = context.dp(16)
        })
    }

    /** The last row of a group has no gap below it. */
    fun finish() {
        val last = body.getChildAt(body.childCount - 1) ?: return
        (last.layoutParams as MarginLayoutParams).bottomMargin = 0
    }
}
