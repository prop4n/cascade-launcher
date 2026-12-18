package io.github.prop4n.relauncher.search

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.apps.App
import io.github.prop4n.relauncher.apps.IconCache
import io.github.prop4n.relauncher.home.AppListAdapter
import io.github.prop4n.relauncher.home.HomeList
import io.github.prop4n.relauncher.home.onEmptyTap
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/**
 * Search, built for the thumb: the field sits at the bottom and rides on top of the keyboard as
 * it slides in, and results stack upwards from it, so the best match is the closest to the thumb.
 * Enter opens that match.
 */
class SearchLayer(
    private val host: FrameLayout,
    icons: IconCache,
    private val onOpen: (App, View) -> Unit,
    onHold: (App, View) -> Unit,
    /** Told when search opens (true) and closes (false), so the home screen can step back. */
    private val onShown: (Boolean) -> Unit,
) {
    var apps: List<App> = emptyList()
        set(value) {
            field = value
            index = SearchIndex(value) { it.label }
            if (isOpen) refresh()
        }

    private var index = SearchIndex(emptyList<App>()) { it.label }

    private val context = host.context
    private val window = (context as Activity).window
    private val adapter = AppListAdapter(icons, onOpen, onHold)
    private var best: App? = null

    private val results = HomeList(context).apply {
        layoutManager = LinearLayoutManager(context).apply { stackFromEnd = true }
        adapter = this@SearchLayer.adapter
        itemAnimator = null
        clipToPadding = true
        isVerticalFadingEdgeEnabled = true
        setFadingEdgeLength(context.dp(56))
        overScrollMode = View.OVER_SCROLL_NEVER
        setPadding(context.dp(12), 0, context.dp(12), context.dp(8))
    }

    private val field = EditText(context).apply {
        setHint(R.string.search_hint)
        background = null
        textSize = 18f
        typeface = Type.regular
        setTextColor(Ink.TEXT)
        setHintTextColor(Ink.TEXT_FAINT)
        setSingleLine()
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_FILTER or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        imeOptions = EditorInfo.IME_ACTION_GO or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            textCursorDrawable = GradientDrawable().apply {
                setColor(Ink.TEXT)
                setSize(context.dp(2), 0)
            }
        }
        setPadding(0, 0, context.dp(16), 0)
        doAfterTextChanged { refresh() }
        setOnEditorActionListener { view, _, _ ->
            best?.let { onOpen(it, view) }
            true
        }
    }

    private val barFill = GradientDrawable().apply { cornerRadius = context.dp(28).toFloat() }

    private val bar = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(56)
        setPadding(context.dp(18), 0, context.dp(4), 0)
        background = barFill
        addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_search)
            setColorFilter(Ink.TEXT_MUTED)
        }, LinearLayout.LayoutParams(context.dp(22), context.dp(22)).apply { marginEnd = context.dp(14) })
        addView(field, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(results, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            val side = context.dp(12)
            setMargins(side, 0, side, side)
        })
    }

    private val scrim = ColorDrawable(Ink.SEARCH_SCRIM).apply { alpha = 0 }

    private val layer = PullDownFrame(context, canStart = { !results.canScrollVertically(-1) }, onPull = ::pull, onRelease = ::release).apply {
        background = scrim
        visibility = View.GONE
        isClickable = true
        setOnClickListener { close() }
        addView(content, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** True while the keyboard is sliding: its final height must not be applied all at once. */
    private var keyboardMoving = false

    val isOpen: Boolean get() = layer.visibility == View.VISIBLE

    init {
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        results.onEmptyTap { close() }
        ViewCompat.setOnApplyWindowInsetsListener(layer) { _, insets ->
            if (!keyboardMoving) fit(insets)
            insets
        }
        ViewCompat.setWindowInsetsAnimationCallback(layer, object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_STOP) {
            override fun onPrepare(animation: WindowInsetsAnimationCompat) {
                keyboardMoving = true
            }

            override fun onProgress(insets: WindowInsetsCompat, running: List<WindowInsetsAnimationCompat>): WindowInsetsCompat {
                fit(insets)
                return insets
            }

            override fun onEnd(animation: WindowInsetsAnimationCompat) {
                keyboardMoving = false
                ViewCompat.getRootWindowInsets(layer)?.let(::fit)
            }
        })
    }

    /** Results sit on a dark scrim, so they always use light text; the bar takes the panel color. */
    fun setLook(palette: Palette, labelSp: Float, showIcons: Boolean, rowHeightPx: Int, iconGapPx: Int) {
        barFill.setColor(palette.panel)
        adapter.restyle(WallpaperInk.LIGHT, labelSp, showIcons, palette.highlight, rowHeightPx, iconGapPx)
    }

    fun open() {
        if (isOpen) return
        layer.visibility = View.VISIBLE
        onShown(true)
        refresh()
        android.animation.ObjectAnimator.ofInt(scrim, "alpha", scrim.alpha, 255).setDuration(OPEN_MS).start()
        content.alpha = 0f
        content.translationY = context.dp(RISE_DP).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(OPEN_MS).setInterpolator(DecelerateInterpolator(2f)).start()
        field.requestFocus()
        WindowCompat.getInsetsController(window, field).show(WindowInsetsCompat.Type.ime())
    }

    /** Puts the keyboard away but keeps search open, so a sheet over it is fully visible. */
    fun hideKeyboard() {
        WindowCompat.getInsetsController(window, field).hide(WindowInsetsCompat.Type.ime())
        field.clearFocus()
    }

    fun close(animated: Boolean = true) {
        if (!isOpen) return
        WindowCompat.getInsetsController(window, field).hide(WindowInsetsCompat.Type.ime())
        field.clearFocus()
        onShown(false)
        val finish = {
            layer.visibility = View.GONE
            field.text.clear()
        }
        if (!animated) {
            scrim.alpha = 0
            finish()
            return
        }
        android.animation.ObjectAnimator.ofInt(scrim, "alpha", scrim.alpha, 0).setDuration(CLOSE_MS).start()
        val endY = maxOf(content.translationY + context.dp(RISE_DP), context.dp(RISE_DP).toFloat())
        content.animate().alpha(0f).translationY(endY).setDuration(CLOSE_MS)
            .withEndAction(finish).start()
    }

    /** The search follows a downward pull and fades as it goes. */
    private fun pull(distance: Float) {
        content.translationY = distance
        scrim.alpha = (255 * (1f - distance / (layer.height * FADE_DISTANCE))).toInt().coerceIn(0, 255)
    }

    /** Far or fast enough closes it; otherwise it settles back into place. */
    private fun release(distance: Float, velocity: Float) {
        val far = distance > context.dp(CLOSE_DISTANCE_DP)
        val fast = velocity > ViewConfiguration.get(context).scaledMinimumFlingVelocity * FLING_FACTOR
        if (far || fast) {
            close()
        } else {
            content.animate().translationY(0f).setDuration(SETTLE_MS).setInterpolator(DecelerateInterpolator(2f)).start()
            android.animation.ObjectAnimator.ofInt(scrim, "alpha", scrim.alpha, 255).setDuration(SETTLE_MS).start()
        }
    }

    private fun fit(insets: WindowInsetsCompat) {
        val bars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        layer.setPadding(bars.left, bars.top + context.dp(12), bars.right, maxOf(keyboard, bars.bottom))
    }

    private fun refresh() {
        val query = field.text.toString()
        val ranked = index.rank(query).take(MAX_RESULTS)
        best = ranked.firstOrNull()
        val items = when {
            query.isBlank() -> listOf(AppListAdapter.Item.Hint(context.getString(R.string.search_empty)))
            ranked.isEmpty() -> listOf(AppListAdapter.Item.Hint(context.getString(R.string.search_none, query.trim())))
            // Best match last, so it lands right above the field, under the thumb.
            else -> ranked.reversed().map { AppListAdapter.Item.Entry(it, highlighted = it == best) }
        }
        adapter.submit(items)
        results.scrollToPosition(items.size - 1)
    }

    private companion object {
        const val MAX_RESULTS = 12
        const val OPEN_MS = 220L
        const val CLOSE_MS = 150L
        const val RISE_DP = 24
        const val SETTLE_MS = 200L
        const val CLOSE_DISTANCE_DP = 120
        const val FLING_FACTOR = 6
        /** The scrim is gone once the pull covers this share of the screen. */
        const val FADE_DISTANCE = 0.6f
    }
}
