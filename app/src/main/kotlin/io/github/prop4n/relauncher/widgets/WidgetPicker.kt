package io.github.prop4n.relauncher.widgets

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
import android.os.UserHandle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp
import java.util.concurrent.Executors

/**
 * Every widget the phone offers, one row per app. A row opens to show that app's widgets with the
 * picture their app gives; the field on top narrows the apps down as you type.
 */
class WidgetPicker(private val host: FrameLayout) {

    private class AppGroup(
        val packageName: String,
        val user: UserHandle,
        val label: String,
        val widgets: List<AppWidgetProviderInfo>,
        val widgetLabels: List<String>,
    )

    private val context = host.context
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var layer: FrameLayout? = null
    private var panel: LinearLayout? = null
    private var field: EditText? = null

    val isShowing: Boolean get() = layer != null

    fun show(palette: Palette, onPick: (AppWidgetProviderInfo) -> Unit) {
        if (isShowing) return
        val groups = groups()
        val expanded = mutableSetOf<AppGroup>()
        val bars = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())

        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(12), context.dp(4), context.dp(12), (bars?.bottom ?: 0) + context.dp(16))
        }
        fun pick(info: AppWidgetProviderInfo) {
            dismiss()
            onPick(info)
        }
        fun fill(query: String) {
            list.removeAllViews()
            val shown = groups.filter { WidgetSearch.matches(it.label, it.widgetLabels, query) }
            shown.forEach { group ->
                val open = query.isNotBlank() || group in expanded
                list.addView(appRow(group, open) {
                    if (!expanded.remove(group)) expanded += group
                    fill(field?.text?.toString().orEmpty())
                })
                if (open) group.widgets.forEach { info -> list.addView(card(info, palette) { pick(info) }) }
            }
            if (shown.isEmpty()) list.addView(empty(if (groups.isEmpty()) R.string.widgets_none else R.string.widgets_no_match))
        }

        val field = EditText(context).apply {
            hint = context.getString(R.string.widgets_search)
            textSize = 16f
            typeface = Type.regular
            setTextColor(Ink.TEXT)
            setHintTextColor(Ink.TEXT_FAINT)
            setSingleLine()
            background = GradientDrawable().apply {
                cornerRadius = context.dp(22).toFloat()
                setColor(palette.control)
            }
            setPadding(context.dp(18), 0, context.dp(18), 0)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) = fill(s?.toString().orEmpty())
            })
        }
        this.field = field
        fill("")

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
                setPadding(context.dp(22), context.dp(22), context.dp(22), context.dp(14))
            })
            addView(field, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(48)).apply {
                setMargins(context.dp(16), 0, context.dp(16), context.dp(8))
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
        // The keyboard pushes the panel's content up, so results stay above it.
        ViewCompat.setOnApplyWindowInsetsListener(layer) { _, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            panel.setPadding(0, 0, 0, ime)
            insets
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
        field?.let { context.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken, 0) }
        this.layer = null
        this.panel = null
        this.field = null
        ObjectAnimator.ofInt(layer.background, "alpha", 255, 0).setDuration(FALL_MS).start()
        panel.animate().translationY(panel.height.toFloat()).setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.5f))
            .withEndAction { host.removeView(layer) }
            .start()
    }

    fun close() = worker.shutdownNow()

    private fun groups(): List<AppGroup> {
        val manager = AppWidgetManager.getInstance(context)
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val pm = context.packageManager
        return launcherApps.profiles
            .flatMap { manager.getInstalledProvidersForProfile(it) }
            .groupBy { it.provider.packageName to it.profile }
            .map { (key, widgets) ->
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(key.first, 0)).toString()
                } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
                    key.first
                }
                val sorted = widgets.sortedBy { it.loadLabel(pm).lowercase() }
                AppGroup(key.first, key.second, label, sorted, sorted.map { it.loadLabel(pm) })
            }
            .sortedBy { it.label.lowercase() }
    }

    /** An app: its icon, its name and how many widgets it has; tapping it opens or closes them. */
    private fun appRow(group: AppGroup, open: Boolean, toggle: () -> Unit) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(56)
        setPadding(context.dp(12), 0, context.dp(12), 0)
        val mask = GradientDrawable().apply { cornerRadius = context.dp(18).toFloat(); setColor(Ink.TEXT) }
        background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), null, mask)
        setOnClickListener { toggle() }
        val icon = ImageView(context)
        addView(icon, LinearLayout.LayoutParams(context.dp(36), context.dp(36)).apply { marginEnd = context.dp(14) })
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = group.label
                textSize = 16f
                typeface = Type.label
                setTextColor(Ink.TEXT)
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
            })
            addView(TextView(context).apply {
                text = context.resources.getQuantityString(R.plurals.widgets_count, group.widgets.size, group.widgets.size)
                textSize = 13f
                typeface = Type.regular
                setTextColor(Ink.TEXT_MUTED)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(Ink.TEXT_MUTED)
            rotation = if (open) 90f else 0f
        }, LinearLayout.LayoutParams(context.dp(20), context.dp(20)))
        worker.execute {
            val drawable = try {
                context.getSystemService(LauncherApps::class.java)
                    .getActivityList(group.packageName, group.user).firstOrNull()?.getBadgedIcon(0)
            } catch (_: RuntimeException) {
                null
            }
            main.post { icon.setImageDrawable(drawable) }
        }
    }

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
            setMargins(context.dp(8), 0, context.dp(8), context.dp(10))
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

    private fun empty(res: Int): View = TextView(context).apply {
        setText(res)
        textSize = 15f
        typeface = Type.regular
        setTextColor(Ink.TEXT_MUTED)
        setPadding(context.dp(12), context.dp(24), context.dp(12), 0)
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
