package io.github.prop4n.cascade.widgets

import android.animation.ObjectAnimator
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.pm.LauncherApps
import android.content.res.ColorStateList
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Palette
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.dp
import java.util.concurrent.Executors

/**
 * Every widget the phone offers, grouped by app, each with the picture its app gives of it.
 * Pictures load in the background so the list opens at once.
 */
class WidgetPicker(private val host: FrameLayout) {

    private val context = host.context
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var layer: FrameLayout? = null
    private var panel: LinearLayout? = null

    val isShowing: Boolean get() = layer != null

    fun show(palette: Palette, onPick: (AppWidgetProviderInfo) -> Unit) {
        if (isShowing) return
        val manager = AppWidgetManager.getInstance(context)
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val pm = context.packageManager
        val providers = launcherApps.profiles.flatMap { manager.getInstalledProvidersForProfile(it) }
        val groups = providers.groupBy { it.provider.packageName to it.profile }
            .map { (key, widgets) ->
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(key.first, 0)).toString()
                } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
                    key.first
                }
                label to widgets.sortedBy { it.loadLabel(pm).lowercase() }
            }
            .sortedBy { it.first.lowercase() }

        val bars = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(16), 0, context.dp(16), (bars?.bottom ?: 0) + context.dp(16))
            groups.forEach { (label, widgets) ->
                addView(TextView(context).apply {
                    text = label
                    textSize = 14f
                    typeface = Type.medium
                    setTextColor(Ink.TEXT_MUTED)
                    setPadding(context.dp(6), context.dp(18), 0, context.dp(8))
                })
                widgets.forEach { addView(card(it, palette) { dismiss(); onPick(it) }) }
            }
            if (groups.isEmpty()) {
                addView(TextView(context).apply {
                    setText(R.string.widgets_none)
                    textSize = 15f
                    setTextColor(Ink.TEXT_MUTED)
                    setPadding(context.dp(6), context.dp(24), 0, 0)
                })
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            background = GradientDrawable().apply {
                setColor(palette.panel)
                val r = context.dp(CORNER_DP).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            addView(TextView(context).apply {
                setText(R.string.widgets_title)
                textSize = 24f
                typeface = Type.regular
                setTextColor(Ink.TEXT)
                setPadding(context.dp(22), context.dp(22), context.dp(22), context.dp(4))
            })
            addView(ScrollView(context).apply {
                isVerticalScrollBarEnabled = false
                addView(list)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        val scrim = ColorDrawable(Ink.SCRIM).apply { alpha = 0 }
        val layer = FrameLayout(context).apply {
            background = scrim
            isClickable = true
            setOnClickListener { dismiss() }
            addView(panel, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (host.height * HEIGHT_SHARE).toInt(),
                Gravity.BOTTOM,
            ))
        }
        this.layer = layer
        this.panel = panel
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        panel.doOnLayout {
            it.translationY = it.height.toFloat()
            it.animate().translationY(0f).setDuration(RISE_MS).setInterpolator(DecelerateInterpolator(2.2f)).start()
            ObjectAnimator.ofInt(scrim, "alpha", 0, 255).setDuration(RISE_MS).start()
        }
    }

    fun dismiss() {
        val layer = layer ?: return
        val panel = panel ?: return
        this.layer = null
        this.panel = null
        ObjectAnimator.ofInt(layer.background, "alpha", 255, 0).setDuration(FALL_MS).start()
        panel.animate().translationY(panel.height.toFloat()).setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.5f))
            .withEndAction { host.removeView(layer) }
            .start()
    }

    fun close() = worker.shutdownNow()

    /** A widget: its picture, its name and how much room it takes. */
    private fun card(info: AppWidgetProviderInfo, palette: Palette, pick: () -> Unit) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(14), context.dp(14), context.dp(14), context.dp(12))
        val shape = GradientDrawable().apply {
            cornerRadius = context.dp(20).toFloat()
            setColor(palette.control)
        }
        background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), shape, null)
        setOnClickListener { pick() }
        val preview = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
        }
        addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(PREVIEW_DP)))
        addView(TextView(context).apply {
            text = info.loadLabel(context.packageManager)
            textSize = 15f
            typeface = Type.medium
            setTextColor(Ink.TEXT)
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, context.dp(10), 0, 0)
        })
        addView(TextView(context).apply {
            val (w, h) = cells(info)
            text = context.getString(R.string.widgets_size, w, h)
            textSize = 13f
            typeface = Type.regular
            setTextColor(Ink.TEXT_MUTED)
        })
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = context.dp(10)
        }
        val density = context.resources.displayMetrics.densityDpi
        worker.execute {
            val image: Drawable? = try {
                info.loadPreviewImage(context, density) ?: info.loadIcon(context, density)
            } catch (_: RuntimeException) {
                null
            }
            main.post { preview.setImageDrawable(image) }
        }
    }

    /** The widget's size in home screen cells, as its app declares it or as its minimum size suggests. */
    private fun cells(info: AppWidgetProviderInfo): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return info.targetCellWidth to info.targetCellHeight
        }
        val density = context.resources.displayMetrics.density
        fun cellsFor(px: Int) = (((px / density) + CELL_SLACK_DP) / CELL_DP).toInt().coerceAtLeast(1)
        return cellsFor(info.minWidth) to cellsFor(info.minHeight)
    }

    private companion object {
        const val CORNER_DP = 28
        const val HEIGHT_SHARE = 0.86f
        const val PREVIEW_DP = 120
        const val RISE_MS = 320L
        const val FALL_MS = 180L
        const val CELL_DP = 70f
        const val CELL_SLACK_DP = 30f
    }
}
