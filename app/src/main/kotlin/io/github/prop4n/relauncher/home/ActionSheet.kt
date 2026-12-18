package io.github.prop4n.relauncher.home

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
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
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/**
 * A card that floats up from the bottom with a few actions for one app. It lives inside the
 * home window, not in a dialog, so it shares the window's edge-to-edge layout.
 */
class ActionSheet(private val host: FrameLayout) {

    class Action(val iconRes: Int, val label: String, val run: () -> Unit)

    private val context = host.context
    private var layer: FrameLayout? = null
    private var card: LinearLayout? = null

    val isShowing: Boolean get() = layer != null

    fun show(title: String, icon: Bitmap?, actions: List<Action>, palette: Palette) {
        if (isShowing) return
        val bottomInset = ViewCompat.getRootWindowInsets(host)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(8), context.dp(20), context.dp(8), context.dp(8))
            background = GradientDrawable().apply {
                setColor(palette.panel)
                cornerRadius = context.dp(CORNER_DP).toFloat()
            }
            isClickable = true
            addView(header(title, icon))
            actions.forEach { addView(row(it)) }
        }
        val scrim = ColorDrawable(Ink.SCRIM).apply { alpha = 0 }
        val layer = FrameLayout(context).apply {
            background = scrim
            isClickable = true
            setOnClickListener { dismiss() }
            addView(card, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply {
                val side = context.dp(SIDE_DP)
                setMargins(side, 0, side, side + bottomInset)
            })
        }
        this.layer = layer
        this.card = card
        host.addView(layer, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))

        card.doOnLayout {
            it.translationY = (it.height + context.dp(SIDE_DP) + bottomInset).toFloat()
            it.animate().translationY(0f).setDuration(RISE_MS).setInterpolator(DecelerateInterpolator(2.4f)).start()
            android.animation.ObjectAnimator.ofInt(scrim, "alpha", 0, 255).setDuration(RISE_MS).start()
        }
    }

    fun dismiss() {
        val layer = layer ?: return
        val card = card ?: return
        this.layer = null
        this.card = null
        android.animation.ObjectAnimator.ofInt(layer.background, "alpha", 255, 0).setDuration(FALL_MS).start()
        card.animate()
            .translationY((card.height + context.dp(SIDE_DP) * 4).toFloat())
            .setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.6f))
            .withEndAction { host.removeView(layer) }
            .start()
    }

    private fun header(title: String, icon: Bitmap?) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(16), 0, context.dp(16), context.dp(14))
        if (icon != null) {
            addView(ImageView(context).apply { setImageBitmap(icon) }, LinearLayout.LayoutParams(context.dp(44), context.dp(44)).apply {
                marginEnd = context.dp(14)
            })
        }
        addView(TextView(context).apply {
            text = title
            textSize = 20f
            typeface = Type.medium
            setTextColor(Ink.TEXT)
            setSingleLine()
        })
    }

    private fun row(action: Action) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(54)
        setPadding(context.dp(18), 0, context.dp(18), 0)
        val mask = GradientDrawable().apply {
            cornerRadius = context.dp(18).toFloat()
            setColor(Ink.TEXT)
        }
        background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), null, mask)
        setOnClickListener {
            dismiss()
            action.run()
        }
        addView(ImageView(context).apply {
            setImageResource(action.iconRes)
            setColorFilter(Ink.TEXT_MUTED)
        }, LinearLayout.LayoutParams(context.dp(22), context.dp(22)).apply { marginEnd = context.dp(18) })
        addView(TextView(context).apply {
            text = action.label
            textSize = 17f
            typeface = Type.regular
            setTextColor(Ink.TEXT)
        })
    }

    private companion object {
        const val CORNER_DP = 28
        const val SIDE_DP = 12
        const val RISE_MS = 300L
        const val FALL_MS = 170L
    }
}
