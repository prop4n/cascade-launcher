package io.github.prop4n.cascade.prefsui

import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.ui.badgeView
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.mediumType
import io.github.prop4n.cascade.ui.roundedRect

/** A rounded surface holding one setting, so every control sits on the same ground. */
internal fun settingCard(context: Context, palette: Palette): LinearLayout =
    LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(14))
        background = roundedRect(palette.raised(2), context.dp(20).toFloat())
    }

/** The title above a control inside a card. */
internal fun settingTitle(context: Context, palette: Palette, text: String) = TextView(context).apply {
    this.text = text
    textSize = 16f
    setTextColor(palette.text)
    setPadding(0, 0, 0, context.dp(12))
}

/** One row of mutually exclusive choices, drawn as a pill like the search bar. */
internal class SegmentedControl<T>(
    context: Context,
    private val palette: Palette,
    private val options: List<Pair<String, T>>,
    private var selected: T,
    private val onSelect: (T) -> Unit,
) : LinearLayout(context) {

    private val segments = mutableListOf<TextView>()

    init {
        val inset = context.dp(4)
        setPadding(inset, inset, inset, inset)
        background = roundedRect(palette.sheet, context.dp(26).toFloat())
        options.forEach { (label, value) ->
            val segment = TextView(context).apply {
                text = label
                textSize = 14f
                typeface = mediumType
                gravity = Gravity.CENTER
                setSingleLine()
                setPadding(context.dp(4), context.dp(11), context.dp(4), context.dp(11))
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
            segments[i].setTextColor(if (on) palette.onBadge else palette.muted)
            segments[i].background = if (on) roundedRect(palette.badge, context.dp(22).toFloat()) else null
        }
    }
}

/** A labelled slider that snaps to [step], with a thin track and a round thumb. */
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
            textSize = 15f
            typeface = mediumType
            setTextColor(palette.muted)
        }
        val header = LinearLayout(context).apply {
            addView(TextView(context).apply {
                text = title
                textSize = 16f
                setTextColor(palette.text)
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(valueLabel)
        }
        val bar = SeekBar(context).apply {
            this.max = scale.steps
            progress = scale.progressOf(value)
            progressTintList = ColorStateList.valueOf(palette.badge)
            thumbTintList = ColorStateList.valueOf(palette.badge)
            progressBackgroundTintList = ColorStateList.valueOf(Palette.withAlpha(palette.text, 0.18f))
            setPadding(context.dp(8), context.dp(10), context.dp(8), 0)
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

/** A tappable row that opens a category: badge, title, a summary of its state, and a chevron. */
internal class CategoryRow(
    context: Context,
    palette: Palette,
    iconRes: Int,
    title: String,
    summary: String,
    onClick: () -> Unit,
) : LinearLayout(context) {

    init {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(12), context.dp(12), context.dp(16), context.dp(12))
        background = roundedRect(palette.raised(2), context.dp(16).toFloat())
        setOnClickListener { onClick() }

        addView(badgeView(context, palette, iconRes), LayoutParams(context.dp(40), context.dp(40)).apply {
            marginEnd = context.dp(16)
        })
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            addView(TextView(context).apply {
                text = title
                textSize = 17f
                setTextColor(palette.text)
            })
            addView(TextView(context).apply {
                text = summary
                textSize = 14f
                setTextColor(palette.muted)
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
            })
        }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(palette.muted)
        }, LayoutParams(context.dp(24), context.dp(24)))
    }
}

/** The page title, with a round back button when the page is a category. */
internal fun pageHeader(context: Context, palette: Palette, title: String, onBack: (() -> Unit)?): View =
    LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(4), 0, context.dp(4), context.dp(16))
        if (onBack != null) {
            addView(badgeView(context, palette, R.drawable.ic_back).apply {
                setOnClickListener { onBack() }
            }, LinearLayout.LayoutParams(context.dp(40), context.dp(40)).apply { marginEnd = context.dp(16) })
        }
        addView(TextView(context).apply {
            text = title
            textSize = 28f
            typeface = mediumType
            setTextColor(palette.text)
            setSingleLine()
        })
    }
