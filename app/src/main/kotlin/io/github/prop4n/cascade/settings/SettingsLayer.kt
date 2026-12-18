package io.github.prop4n.cascade.settings

import android.animation.ValueAnimator
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.ui.ColorMath
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Look
import io.github.prop4n.cascade.ui.Palette
import io.github.prop4n.cascade.ui.Palettes
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.WallpaperLook
import io.github.prop4n.cascade.ui.dp

/**
 * Settings with a live preview. Opening it shrinks the real home screen into a rounded frame at
 * the top while the panel rises beneath; every change is applied to the home screen at once, so
 * the frame always shows exactly what you will get.
 */
class SettingsLayer(
    private val host: FrameLayout,
    /** The home screen's content, shown at reduced scale while settings are open. */
    private val stage: FrameLayout,
    private val prefs: Prefs,
    private val look: () -> Look,
    private val wallpaper: () -> WallpaperLook,
    /** Applies the preferences to the home screen. */
    private val onChanged: () -> Unit,
) {
    private val context = host.context
    private var layer: FrameLayout? = null
    private var panel: FrameLayout? = null
    private var scroll: ScrollView? = null
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private var previewScale = 1f
    private var previewTop = 0f

    val isOpen: Boolean get() = layer != null

    fun open() {
        if (isOpen) return
        val height = host.height
        val top = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())?.top ?: 0
        val panelHeight = (height * PANEL_SHARE).toInt()
        previewTop = (top + context.dp(PREVIEW_GAP_DP)).toFloat()
        previewScale = (height - panelHeight - previewTop - context.dp(PREVIEW_GAP_DP)) / height

        val panel = FrameLayout(context).apply { isClickable = true }
        val layer = FrameLayout(context).apply {
            isClickable = true
            setOnClickListener { close() }
            addView(panel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, panelHeight, Gravity.BOTTOM))
        }
        this.layer = layer
        this.panel = panel
        fillPanel()
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        frameStage()
        animateTo(1f, OPEN_MS, DecelerateInterpolator(2.2f)) {}
    }

    fun close(animated: Boolean = true) {
        val layer = layer ?: return
        val finish = {
            host.removeView(layer)
            this.layer = null
            this.panel = null
            this.scroll = null
            unframeStage()
        }
        if (!animated) {
            animator?.cancel()
            progress = 0f
            applyProgress()
            finish()
            return
        }
        animateTo(0f, CLOSE_MS, AccelerateInterpolator(1.6f), finish)
    }

    // region preview

    /** Rounds and rims the home screen so it reads as a picture of itself. */
    private fun frameStage() {
        val radius = context.dp(FRAME_RADIUS_DP) / previewScale
        stage.pivotX = host.width / 2f
        stage.pivotY = 0f
        stage.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
        stage.clipToOutline = true
        stage.foreground = GradientDrawable().apply {
            cornerRadius = radius
            setStroke((context.dp(1) * 1.5f / previewScale).toInt(), ColorMath.withAlpha(Ink.TEXT, FRAME_ALPHA))
            alpha = 0
        }
    }

    private fun unframeStage() {
        stage.clipToOutline = false
        stage.foreground = null
    }

    private fun animateTo(target: Float, durationMs: Long, curve: android.animation.TimeInterpolator, end: () -> Unit) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = durationMs
            interpolator = curve
            addUpdateListener {
                progress = it.animatedValue as Float
                applyProgress()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: android.animation.Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (!cancelled) end()
                }
            })
            start()
        }
    }

    private fun applyProgress() {
        val scale = 1f + (previewScale - 1f) * progress
        stage.scaleX = scale
        stage.scaleY = scale
        stage.translationY = previewTop * progress
        stage.foreground?.alpha = (255 * progress).toInt()
        panel?.let { it.translationY = it.height * (1f - progress) }
    }

    // endregion

    // region panel

    /** Builds the panel for the current palette; called again when the theme changes. */
    private fun fillPanel() {
        val panel = panel ?: return
        val palette = look().palette
        val keepScroll = scroll?.scrollY ?: 0
        panel.removeAllViews()
        panel.background = GradientDrawable().apply {
            setColor(palette.panel)
            val r = context.dp(PANEL_RADIUS_DP).toFloat()
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
        val bottom = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(20), context.dp(12), context.dp(20), bottom + context.dp(28))
            addView(handle())
            addView(title())
            section(R.string.group_theme, themeRow(palette))
            section(R.string.pref_text_tone, choice(palette, listOf(
                R.string.tone_auto to TextTone.AUTO,
                R.string.tone_light to TextTone.LIGHT,
                R.string.tone_dark to TextTone.DARK,
            ), prefs.textTone) { prefs.textTone = it })
            section(R.string.pref_position, choice(palette, listOf(
                R.string.position_top to FavoritesPosition.TOP,
                R.string.position_middle to FavoritesPosition.MIDDLE,
                R.string.position_bottom to FavoritesPosition.BOTTOM,
            ), prefs.favoritesPosition) { prefs.favoritesPosition = it })
            section(R.string.pref_label_size, choice(palette, listOf(
                R.string.size_small to LabelSize.SMALL,
                R.string.size_medium to LabelSize.MEDIUM,
                R.string.size_large to LabelSize.LARGE,
            ), prefs.labelSize) { prefs.labelSize = it })
            section(R.string.pref_icon_style, choice(palette, listOf(
                R.string.icons_original to IconStyle.ORIGINAL,
                R.string.icons_themed to IconStyle.THEMED,
                R.string.icons_glyphs to IconStyle.GLYPHS,
            ), prefs.iconStyle) { prefs.iconStyle = it })
            section(R.string.pref_search_gesture, choice(palette, listOf(
                R.string.gesture_down to SearchGesture.SWIPE_DOWN,
                R.string.gesture_up to SearchGesture.SWIPE_UP,
            ), prefs.searchGesture) { prefs.searchGesture = it })
            addView(switches(palette))
        }
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            addView(column)
        }
        this.scroll = scroll
        panel.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        scroll.post { scroll.scrollTo(0, keepScroll) }
    }

    private fun handle() = View(context).apply {
        background = GradientDrawable().apply {
            setColor(ColorMath.withAlpha(Ink.TEXT, HANDLE_ALPHA))
            cornerRadius = context.dp(2).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(context.dp(36), context.dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = context.dp(12)
        }
    }

    private fun title() = TextView(context).apply {
        setText(R.string.settings_title)
        textSize = 28f
        typeface = Type.light
        setTextColor(Ink.TEXT)
        setPadding(context.dp(2), 0, 0, context.dp(4))
    }

    private fun LinearLayout.section(titleRes: Int, content: View) {
        addView(TextView(context).apply {
            setText(titleRes)
            textSize = 14f
            typeface = Type.medium
            setTextColor(Ink.TEXT_MUTED)
            setPadding(context.dp(2), context.dp(22), 0, context.dp(10))
        })
        addView(content)
    }

    private fun themeRow(palette: Palette): View {
        val seed = wallpaper().seed
        val items = ThemeChoice.entries.map { theme ->
            ThemeSwatches.Item(theme, context.getString(themeName(theme)), Palettes.of(theme, seed))
        }
        return ThemeSwatches(context, items, prefs.theme) {
            prefs.theme = it
            onChanged()
            fillPanel()
        }
    }

    private fun <T> choice(palette: Palette, options: List<Pair<Int, T>>, selected: T, save: (T) -> Unit): View =
        ChoicePills(context, palette, options.map { (label, value) -> context.getString(label) to value }, selected) {
            save(it)
            onChanged()
        }

    private fun switches(palette: Palette) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, context.dp(18), 0, 0)
        addView(switchRow(palette, R.string.pref_icons, prefs.showIcons) { prefs.showIcons = it })
        addView(switchRow(palette, R.string.pref_wave, prefs.showWave) { prefs.showWave = it })
        addView(switchRow(palette, R.string.pref_status_bar, prefs.showStatusBar) { prefs.showStatusBar = it })
        addView(switchRow(palette, R.string.pref_clock, prefs.showClock) { prefs.showClock = it })
        addView(switchRow(palette, R.string.pref_date, prefs.showDate) { prefs.showDate = it })
        addView(switchRow(palette, R.string.pref_haptics, prefs.waveHaptics) { prefs.waveHaptics = it })
    }

    private fun switchRow(palette: Palette, titleRes: Int, initial: Boolean, save: (Boolean) -> Unit): View {
        val toggle = Toggle(context, palette, initial) {
            save(it)
            onChanged()
        }
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(56)
            setOnClickListener { toggle.toggle() }
            addView(TextView(context).apply {
                setText(titleRes)
                textSize = 17f
                typeface = Type.regular
                setTextColor(Ink.TEXT)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(toggle)
        }
    }

    private fun themeName(theme: ThemeChoice) = when (theme) {
        ThemeChoice.WALLPAPER -> R.string.theme_wallpaper
        ThemeChoice.GRAPHITE -> R.string.theme_graphite
        ThemeChoice.MIDNIGHT -> R.string.theme_midnight
        ThemeChoice.FOREST -> R.string.theme_forest
        ThemeChoice.SAND -> R.string.theme_sand
        ThemeChoice.ROSE -> R.string.theme_rose
    }

    // endregion

    private companion object {
        /** Share of the screen height the panel takes; the preview gets the rest. */
        const val PANEL_SHARE = 0.56f
        const val PANEL_RADIUS_DP = 28
        const val PREVIEW_GAP_DP = 14
        const val FRAME_RADIUS_DP = 26
        const val FRAME_ALPHA = 0.35f
        const val HANDLE_ALPHA = 0.25f
        const val OPEN_MS = 340L
        const val CLOSE_MS = 240L
    }
}
