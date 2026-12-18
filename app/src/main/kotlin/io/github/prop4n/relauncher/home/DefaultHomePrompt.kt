package io.github.prop4n.relauncher.home

import android.animation.ObjectAnimator
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/**
 * Asks to become the home screen when reLauncher is opened like any app. The first sheet invites;
 * if the system prompt is dismissed, the second says what that means and offers to try again.
 */
class DefaultHomePrompt(private val host: FrameLayout) {

    private val context = host.context
    private var layer: FrameLayout? = null
    private var card: LinearLayout? = null

    val isShowing: Boolean get() = layer != null

    /** [declined] shows the second sheet, after the system prompt was dismissed. */
    fun show(palette: Palette, declined: Boolean, onChoose: () -> Unit, onLater: () -> Unit) {
        dismiss(animated = false)
        val bottom = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(context.dp(24), context.dp(28), context.dp(24), context.dp(16) + bottom)
            background = GradientDrawable().apply {
                setColor(palette.panel)
                val r = context.dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            if (!declined) {
                addView(ImageView(context).apply { setImageResource(R.mipmap.ic_launcher) },
                    LinearLayout.LayoutParams(context.dp(56), context.dp(56)).apply { bottomMargin = context.dp(18) })
            }
            addView(TextView(context).apply {
                setText(if (declined) R.string.default_declined_title else R.string.default_title)
                textSize = 24f
                typeface = Type.medium
                setTextColor(Ink.TEXT)
                setLineSpacing(context.dp(2).toFloat(), 1f)
            })
            if (declined) {
                addView(note(palette, R.drawable.ic_info, R.string.default_declined_meaning))
                addView(note(palette, R.drawable.ic_home, R.string.default_declined_safe))
            } else {
                addView(TextView(context).apply {
                    setText(R.string.default_body)
                    textSize = 16f
                    typeface = Type.regular
                    setTextColor(Ink.TEXT_MUTED)
                    setLineSpacing(context.dp(3).toFloat(), 1f)
                    setPadding(0, context.dp(10), 0, context.dp(8))
                })
            }
            addView(TextView(context).apply {
                setText(if (declined) R.string.default_retry else R.string.default_choose)
                textSize = 16f
                typeface = Type.medium
                gravity = Gravity.CENTER
                setTextColor(palette.onAccent)
                background = GradientDrawable().apply {
                    cornerRadius = context.dp(28).toFloat()
                    setColor(palette.accent)
                }
                setOnClickListener {
                    dismiss()
                    onChoose()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(56)).apply { topMargin = context.dp(20) })
            addView(TextView(context).apply {
                setText(R.string.default_later)
                textSize = 15f
                typeface = Type.medium
                gravity = Gravity.CENTER
                setTextColor(Ink.TEXT_MUTED)
                setOnClickListener {
                    dismiss()
                    onLater()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(52)).apply { topMargin = context.dp(4) })
        }
        val scrim = ColorDrawable(Ink.SCRIM).apply { alpha = 0 }
        val layer = FrameLayout(context).apply {
            background = scrim
            isClickable = true
            addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        }
        this.layer = layer
        this.card = card
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        card.doOnLayout {
            it.translationY = it.height.toFloat()
            it.animate().translationY(0f).setDuration(RISE_MS).setInterpolator(DecelerateInterpolator(2.2f)).start()
            ObjectAnimator.ofInt(scrim, "alpha", 0, 255).setDuration(RISE_MS).start()
        }
    }

    fun dismiss(animated: Boolean = true) {
        val layer = layer ?: return
        val card = card ?: return
        this.layer = null
        this.card = null
        if (!animated) {
            host.removeView(layer)
            return
        }
        ObjectAnimator.ofInt(layer.background, "alpha", 255, 0).setDuration(FALL_MS).start()
        card.animate().translationY(card.height.toFloat()).setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.5f))
            .withEndAction { host.removeView(layer) }
            .start()
    }

    /** One line of the second sheet: an icon in a soft disc, and what it means. */
    private fun note(palette: Palette, iconRes: Int, textRes: Int) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(14))
        background = GradientDrawable().apply {
            cornerRadius = context.dp(20).toFloat()
            setColor(palette.control)
        }
        addView(ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(palette.accent)
        }, LinearLayout.LayoutParams(context.dp(24), context.dp(24)).apply { marginEnd = context.dp(16) })
        addView(TextView(context).apply {
            setText(textRes)
            textSize = 15f
            typeface = Type.regular
            setTextColor(Ink.TEXT)
            setLineSpacing(context.dp(2).toFloat(), 1f)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dp(12)
        }
    }

    private companion object {
        const val RISE_MS = 320L
        const val FALL_MS = 180L
    }
}
