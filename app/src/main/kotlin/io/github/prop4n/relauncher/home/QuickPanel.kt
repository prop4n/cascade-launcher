package io.github.prop4n.relauncher.home

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.apps.Shortcuts
import io.github.prop4n.relauncher.notifications.NotificationInfo
import io.github.prop4n.relauncher.notifications.Notifications
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/**
 * The card that opens next to an app swiped to the right: what it has waiting, then its
 * shortcuts. It grows out of the row it belongs to, below it when there is room, else above.
 */
class QuickPanel(private val host: FrameLayout) {

    class Content(
        val notifications: List<NotificationInfo>,
        val shortcuts: List<Shortcuts.Shortcut>,
        val onNotification: (NotificationInfo) -> Unit,
        val onShortcut: (Shortcuts.Shortcut, View) -> Unit,
    )

    private val context = host.context
    private var layer: FrameLayout? = null
    private var card: LinearLayout? = null

    val isShowing: Boolean get() = layer != null

    fun show(anchor: View, startPx: Int, content: Content, palette: Palette) {
        if (isShowing) return
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(6), context.dp(6), context.dp(6), context.dp(6))
            background = GradientDrawable().apply {
                setColor(palette.panel)
                cornerRadius = context.dp(CORNER_DP).toFloat()
            }
            elevation = context.dp(8).toFloat()
            isClickable = true
            content.notifications.forEach { addView(notificationRow(it, content)) }
            if (content.notifications.isNotEmpty() && content.shortcuts.isNotEmpty()) addView(divider())
            content.shortcuts.forEach { addView(shortcutRow(it, content)) }
            if (content.notifications.isEmpty() && content.shortcuts.isEmpty()) addView(empty())
        }

        val bars = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val edge = context.dp(EDGE_DP)
        val width = minOf(host.width - 2 * edge, context.dp(MAX_WIDTH_DP))
        card.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(host.height, View.MeasureSpec.AT_MOST),
        )
        val height = card.measuredHeight
        val rowTop = IntArray(2).also { anchor.getLocationInWindow(it) }[1]
        val rowBottom = rowTop + anchor.height
        val gap = context.dp(GAP_DP)
        val floor = host.height - (bars?.bottom ?: 0) - edge
        val ceiling = (bars?.top ?: 0) + edge
        val below = rowBottom + gap + height <= floor
        val top = if (below) rowBottom + gap else maxOf(ceiling, rowTop - gap - height)
        val left = startPx.coerceIn(edge, host.width - width - edge)

        val scrim = ColorDrawable(Ink.SCRIM).apply { alpha = 0 }
        val layer = FrameLayout(context).apply {
            background = scrim
            isClickable = true
            setOnClickListener { dismiss() }
            addView(card, FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START).apply {
                leftMargin = left
                topMargin = top
            })
        }
        this.layer = layer
        this.card = card
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        card.pivotX = context.dp(28).toFloat()
        card.pivotY = if (below) 0f else height.toFloat()
        card.alpha = 0f
        card.scaleX = START_SCALE
        card.scaleY = START_SCALE
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(OPEN_MS).setInterpolator(DecelerateInterpolator(2f)).start()
        ObjectAnimator.ofInt(scrim, "alpha", 0, SCRIM_ALPHA).setDuration(OPEN_MS).start()
    }

    fun dismiss() {
        val layer = layer ?: return
        val card = card ?: return
        this.layer = null
        this.card = null
        ObjectAnimator.ofInt(layer.background, "alpha", SCRIM_ALPHA, 0).setDuration(CLOSE_MS).start()
        card.animate().alpha(0f).scaleX(START_SCALE).scaleY(START_SCALE).setDuration(CLOSE_MS)
            .setInterpolator(AccelerateInterpolator(1.5f))
            .withEndAction { host.removeView(layer) }
            .start()
    }

    private fun notificationRow(info: NotificationInfo, content: Content) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(14), context.dp(10), context.dp(14), context.dp(10))
        background = ripple()
        setOnClickListener {
            dismiss()
            content.onNotification(info)
        }
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = info.title?.trim().orEmpty().ifEmpty { context.getString(R.string.quick_notification) }
                textSize = 16f
                typeface = Type.medium
                setTextColor(Ink.TEXT)
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = Notifications.age(System.currentTimeMillis() - info.postTime, io.github.prop4n.relauncher.notifications.ResourceWords(context))
                textSize = 13f
                typeface = Type.regular
                setTextColor(Ink.TEXT_FAINT)
                setPadding(context.dp(12), 0, 0, 0)
            })
        })
        val body = info.text?.trim().orEmpty()
        if (body.isNotEmpty()) {
            addView(TextView(context).apply {
                text = body
                textSize = 14f
                typeface = Type.regular
                setTextColor(Ink.TEXT_MUTED)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, context.dp(2), 0, 0)
            })
        }
    }

    private fun shortcutRow(shortcut: Shortcuts.Shortcut, content: Content) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(50)
        setPadding(context.dp(14), 0, context.dp(14), 0)
        background = ripple()
        setOnClickListener {
            dismiss()
            content.onShortcut(shortcut, this)
        }
        addView(ImageView(context).apply {
            setImageBitmap(shortcut.icon)
            if (shortcut.flat) setColorFilter(Ink.TEXT_MUTED, android.graphics.PorterDuff.Mode.SRC_IN)
        }, LinearLayout.LayoutParams(context.dp(ICON_DP), context.dp(ICON_DP)).apply { marginEnd = context.dp(14) })
        addView(TextView(context).apply {
            text = shortcut.label
            textSize = 16f
            typeface = Type.regular
            setTextColor(Ink.TEXT)
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        })
    }

    private fun divider() = View(context).apply {
        setBackgroundColor(Ink.PRESSED)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(1)).apply {
            setMargins(context.dp(14), context.dp(4), context.dp(14), context.dp(4))
        }
    }

    private fun empty() = TextView(context).apply {
        setText(R.string.quick_empty)
        textSize = 15f
        typeface = Type.regular
        setTextColor(Ink.TEXT_MUTED)
        setPadding(context.dp(14), context.dp(14), context.dp(14), context.dp(14))
    }

    private fun ripple(): RippleDrawable {
        val mask = GradientDrawable().apply {
            cornerRadius = context.dp(ROW_CORNER_DP).toFloat()
            setColor(Ink.TEXT)
        }
        return RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), null, mask)
    }

    private companion object {
        const val CORNER_DP = 24
        const val ROW_CORNER_DP = 18
        const val EDGE_DP = 12
        const val GAP_DP = 6
        const val MAX_WIDTH_DP = 340
        const val ICON_DP = 28
        const val START_SCALE = 0.92f
        const val SCRIM_ALPHA = 150
        const val OPEN_MS = 220L
        const val CLOSE_MS = 150L
    }
}
