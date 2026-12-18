package io.github.prop4n.cascade.settings

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.core.PreferenceStore
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.onSystemBars

/**
 * A short page in the same language as the action sheet: dark cards, pills for choices,
 * switches for on and off. Every change is saved at once and shows on the home screen
 * as soon as you go back to it.
 */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(PreferenceStore(this, PREFS_FILE))

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(header())
            addView(groupTitle(R.string.group_look))
            addView(card(
                choiceRow(R.string.pref_text_tone, listOf(
                    R.string.tone_light to TextTone.LIGHT,
                    R.string.tone_dark to TextTone.DARK,
                ), prefs.textTone) { prefs.textTone = it },
                choiceRow(R.string.pref_label_size, listOf(
                    R.string.size_small to LabelSize.SMALL,
                    R.string.size_medium to LabelSize.MEDIUM,
                    R.string.size_large to LabelSize.LARGE,
                ), prefs.labelSize) { prefs.labelSize = it },
                toggleRow(R.string.pref_icons, null, prefs.showIcons) { prefs.showIcons = it },
            ))
            addView(groupTitle(R.string.group_clock))
            addView(card(
                toggleRow(R.string.pref_clock, null, prefs.showClock) { prefs.showClock = it },
                toggleRow(R.string.pref_date, null, prefs.showDate) { prefs.showDate = it },
            ))
            addView(groupTitle(R.string.group_wave))
            addView(card(
                toggleRow(R.string.pref_haptics, R.string.pref_haptics_hint, prefs.waveHaptics) { prefs.waveHaptics = it },
            ))
            addView(footer())
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ink.PAGE)
            isVerticalScrollBarEnabled = false
            addView(column)
        }
        scroll.onSystemBars { bars ->
            column.setPadding(dp(SIDE_DP) + bars.left, bars.top + dp(12), dp(SIDE_DP) + bars.right, bars.bottom + dp(32))
        }
        setContentView(scroll)
    }

    private fun header() = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, dp(20))
        addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_back)
            setColorFilter(Ink.TEXT)
            scaleType = ImageView.ScaleType.CENTER
            background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), null, GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Ink.TEXT)
            })
            contentDescription = getString(R.string.back)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(8) })
        addView(TextView(context).apply {
            setText(R.string.settings_title)
            textSize = 34f
            typeface = Type.light
            setTextColor(Ink.TEXT)
        })
    }

    private fun groupTitle(res: Int) = TextView(this).apply {
        setText(res)
        textSize = 13f
        typeface = Type.medium
        letterSpacing = 0.04f
        setTextColor(Ink.TEXT_MUTED)
        setPadding(dp(8), dp(20), 0, dp(10))
    }

    private fun card(vararg rows: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(6), dp(18), dp(6))
        background = GradientDrawable().apply {
            setColor(Ink.SHEET)
            cornerRadius = dp(CARD_RADIUS_DP).toFloat()
        }
        rows.forEach { addView(it) }
    }

    private fun <T> choiceRow(titleRes: Int, options: List<Pair<Int, T>>, selected: T, onSelect: (T) -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(14))
            addView(rowTitle(titleRes), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            })
            addView(ChoicePills(context, options.map { (label, value) -> getString(label) to value }, selected, onSelect))
        }

    private fun toggleRow(titleRes: Int, hintRes: Int?, initial: Boolean, onChange: (Boolean) -> Unit): View {
        val toggle = Toggle(this, initial, onChange)
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64)
            setPadding(0, dp(8), 0, dp(8))
            setOnClickListener { toggle.toggle() }
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(rowTitle(titleRes))
                if (hintRes != null) {
                    addView(TextView(context).apply {
                        setText(hintRes)
                        textSize = 13f
                        setTextColor(Ink.TEXT_MUTED)
                        setPadding(0, dp(2), dp(12), 0)
                    })
                }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(toggle)
        }
    }

    private fun rowTitle(res: Int) = TextView(this).apply {
        setText(res)
        textSize = 17f
        typeface = Type.regular
        setTextColor(Ink.TEXT)
    }

    private fun footer() = TextView(this).apply {
        text = getString(R.string.about_line, packageManager.getPackageInfo(packageName, 0).versionName)
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(Ink.TEXT_FAINT)
        setPadding(0, dp(32), 0, 0)
    }

    companion object {
        const val PREFS_FILE = "prefs"
        private const val SIDE_DP = 16
        private const val CARD_RADIUS_DP = 24
    }
}
