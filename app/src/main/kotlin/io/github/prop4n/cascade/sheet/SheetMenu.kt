package io.github.prop4n.cascade.sheet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import io.github.prop4n.cascade.theme.Palette

/**
 * A sheet that rises from the bottom with a title and a short list of actions.
 *
 * It is a layer inside [host] rather than a dialog: a dialog window stays clear of the
 * navigation bar, which left a strip of another black under the sheet. Inside the activity
 * window the sheet simply runs to the bottom edge, behind the gesture handle.
 */
class SheetMenu(private val host: FrameLayout, private val palette: Palette) {

    class Item(val iconRes: Int, val label: String, val onClick: () -> Unit)

    private val context: Context = host.context
    private val density = context.resources.displayMetrics.density
    private var layer: FrameLayout? = null
    private var sheet: LinearLayout? = null

    val isShowing: Boolean get() = layer != null

    private fun dp(value: Int) = (value * density).toInt()

    fun show(title: String, icon: Bitmap?, items: List<Item>) {
        if (isShowing) return
        val sheet = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // The layer is added after the window sent its insets, so read them now: the sheet runs
            // under the gesture bar, and the last row keeps clear of it with some air to spare.
            val bars = ViewCompat.getRootWindowInsets(host)
                ?.getInsets(WindowInsetsCompat.Type.systemBars())
            setPadding(
                dp(16) + (bars?.left ?: 0),
                dp(20),
                dp(16) + (bars?.right ?: 0),
                dp(BOTTOM_AIR_DP) + (bars?.bottom ?: 0),
            )
            background = GradientDrawable().apply {
                setColor(palette.sheet)
                val r = dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            isClickable = true
        }
        sheet.addView(header(title, icon))
        items.forEach { item ->
            sheet.addView(row(item), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) })
        }

        val layer = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
            background.alpha = 0
            isClickable = true
            setOnClickListener { dismiss() }
            addView(sheet, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ))
        }
        this.layer = layer
        this.sheet = sheet
        host.addView(layer, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))

        sheet.doOnLayout {
            it.translationY = it.height.toFloat()
            SpringAnimation(it, DynamicAnimation.TRANSLATION_Y, 0f).apply {
                spring.dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
                spring.stiffness = RISE_STIFFNESS
                start()
            }
            fadeDim(DIM_ALPHA, RISE_MS)
        }
    }

    fun dismiss() {
        val layer = layer ?: return
        val sheet = sheet ?: return
        this.layer = null
        this.sheet = null
        fadeDim(0, FALL_MS, layer)
        sheet.animate()
            .translationY(sheet.height.toFloat())
            .setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.4f))
            .withEndAction { host.removeView(layer) }
    }

    private fun fadeDim(target: Int, durationMs: Long, on: FrameLayout? = layer) {
        val dim = on?.background ?: return
        android.animation.ValueAnimator.ofInt(dim.alpha, target).apply {
            duration = durationMs
            addUpdateListener { dim.alpha = it.animatedValue as Int }
            start()
        }
    }

    private fun header(title: String, icon: Bitmap?) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), 0, dp(8), dp(8))
        if (icon != null) {
            addView(ImageView(context).apply { setImageBitmap(icon) }, LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                marginEnd = dp(16)
            })
        }
        addView(TextView(context).apply {
            text = title
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.text)
            setSingleLine()
        })
    }

    private fun row(item: Item) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(12), dp(16), dp(12))
        background = GradientDrawable().apply {
            setColor(palette.raised(2))
            cornerRadius = dp(16).toFloat()
        }
        setOnClickListener {
            dismiss()
            item.onClick()
        }

        addView(badge(item.iconRes), LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(16) })
        addView(TextView(context).apply {
            text = item.label
            textSize = 17f
            setTextColor(palette.text)
        })
    }

    private fun badge(iconRes: Int): View = ImageView(context).apply {
        setImageResource(iconRes)
        setColorFilter(palette.onBadge)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(9), dp(9), dp(9), dp(9))
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(palette.badge)
        }
    }

    private companion object {
        const val BOTTOM_AIR_DP = 24
        const val RISE_STIFFNESS = 600f
        const val RISE_MS = 220L
        const val FALL_MS = 180L
        const val DIM_ALPHA = 128
    }
}
