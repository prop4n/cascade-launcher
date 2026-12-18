package io.github.prop4n.relauncher.settings

import android.animation.ValueAnimator
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.clock.ClockFace
import io.github.prop4n.relauncher.clock.ClockLayout
import io.github.prop4n.relauncher.glance.AgendaRange
import io.github.prop4n.relauncher.glance.BatteryMode
import io.github.prop4n.relauncher.clock.ClockStyle
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.icons.IconFill
import io.github.prop4n.relauncher.icons.IconPack
import io.github.prop4n.relauncher.icons.IconShape
import io.github.prop4n.relauncher.media.PlayerPosition
import io.github.prop4n.relauncher.media.PlayerStyle
import io.github.prop4n.relauncher.notifications.NotificationStore
import io.github.prop4n.relauncher.ui.ColorMath
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Look
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Palettes
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.WallpaperLook
import io.github.prop4n.relauncher.ui.dp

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
    /** Asks for the calendar permission, which the next event under the clock needs. */
    private val requestCalendar: () -> Unit,
    /** Looks for a newer release right away and says what it found. */
    private val checkUpdates: () -> Unit,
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
            page = null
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

    /** A page of the panel; null is the list of categories. */
    private enum class Page(val title: Int, val icon: Int) {
        LOOK(R.string.page_look, R.drawable.ic_look),
        ICONS(R.string.page_icons, R.drawable.ic_cat_app),
        LAYOUT(R.string.page_layout, R.drawable.ic_layout),
        CLOCK(R.string.page_clock, R.drawable.ic_cat_clock),
        HOME(R.string.page_home, R.drawable.ic_home),
        PLAYER(R.string.page_player, R.drawable.ic_play),
        GESTURES(R.string.page_gestures, R.drawable.ic_gesture),
        ABOUT(R.string.page_about, R.drawable.ic_info),
    }

    private var page: Page? = null

    /** Rebuilds the open page, for state that changes outside the app such as notification access. */
    fun refresh() {
        if (isOpen) fillPanel()
    }

    /** Steps back out of a category; returns false when already on the list of categories. */
    fun back(): Boolean {
        if (page == null) return false
        navigate(null)
        return true
    }

    private fun navigate(target: Page?) {
        val forward = target != null
        val content = scroll ?: return
        val shift = context.dp(SLIDE_DP).toFloat() * if (forward) 1 else -1
        content.animate().alpha(0f).translationX(-shift).setDuration(SLIDE_OUT_MS).withEndAction {
            page = target
            fillPanel(keepScroll = false)
            scroll?.let {
                it.alpha = 0f
                it.translationX = shift
                it.animate().alpha(1f).translationX(0f).setDuration(SLIDE_IN_MS).setInterpolator(DecelerateInterpolator(1.8f)).start()
            }
        }.start()
    }

    /** Builds the current page for the current palette; called again when the theme changes. */
    private fun fillPanel(keepScroll: Boolean = true) {
        val panel = panel ?: return
        val palette = look().palette
        val scrollY = if (keepScroll) scroll?.scrollY ?: 0 else 0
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
            when (val current = page) {
                null -> categories(palette)
                else -> {
                    addView(pageTitle(current))
                    when (current) {
                        Page.LOOK -> lookPage(palette)
                        Page.ICONS -> iconsPage(palette)
                        Page.LAYOUT -> layoutPage(palette)
                        Page.HOME -> homePage(palette)
                        Page.CLOCK -> clockPage(palette)
                        Page.PLAYER -> playerPage(palette)
                        Page.GESTURES -> gesturesPage(palette)
                        Page.ABOUT -> aboutPage(palette)
                    }
                }
            }
        }
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            addView(column)
        }
        this.scroll = scroll
        panel.addView(scroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        scroll.post { scroll.scrollTo(0, scrollY) }
    }

    private fun LinearLayout.categories(palette: Palette) {
        addView(TextView(context).apply {
            setText(R.string.settings_title)
            textSize = 28f
            typeface = Type.light
            setTextColor(Ink.TEXT)
            setPadding(context.dp(2), 0, 0, context.dp(16))
        })
        Page.entries.forEach { target ->
            addView(categoryRow(palette, target), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = context.dp(8) })
        }
    }

    private fun categoryRow(palette: Palette, target: Page) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(68)
        setPadding(context.dp(14), context.dp(10), context.dp(12), context.dp(10))
        background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Ink.PRESSED),
            GradientDrawable().apply {
                setColor(palette.control)
                cornerRadius = context.dp(20).toFloat()
            },
            null,
        )
        setOnClickListener { navigate(target) }
        addView(android.widget.ImageView(context).apply {
            setImageResource(target.icon)
            setColorFilter(palette.onAccent)
            scaleType = android.widget.ImageView.ScaleType.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.accent)
            }
        }, LinearLayout.LayoutParams(context.dp(40), context.dp(40)).apply { marginEnd = context.dp(14) })
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                setText(target.title)
                textSize = 17f
                typeface = Type.regular
                setTextColor(Ink.TEXT)
            })
            addView(TextView(context).apply {
                text = summary(target)
                textSize = 13f
                setTextColor(Ink.TEXT_MUTED)
                setSingleLine()
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(android.widget.ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron)
            setColorFilter(Ink.TEXT_MUTED)
        }, LinearLayout.LayoutParams(context.dp(24), context.dp(24)))
    }

    /** What a category holds right now, under its name. */
    private fun summary(target: Page): String {
        fun s(res: Int) = context.getString(res)
        return when (target) {
            Page.LOOK -> listOf(s(themeName(prefs.theme)), s(toneName(prefs.textTone)))
            Page.ICONS -> if (!prefs.showIcons) {
                listOf(s(R.string.summary_off))
            } else {
                listOfNotNull(
                    prefs.iconPack?.let { pack -> IconPack.installed(context).firstOrNull { it.packageName == pack }?.label },
                    s(iconStyleName(prefs.iconStyle)).takeIf { prefs.iconPack == null },
                    s(shapeName(prefs.iconShape)),
                    s(fillName(prefs.iconFill)).takeIf { prefs.iconStyle != IconStyle.ORIGINAL },
                )
            }
            Page.LAYOUT -> listOf(s(positionName(prefs.favoritesPosition)), s(sizeName(prefs.labelSize)), context.getString(R.string.value_dp, prefs.sideMarginDp))
            Page.HOME -> listOfNotNull(
                s(R.string.summary_notifications).takeIf { prefs.showNotifications },
                s(R.string.pref_wave).takeIf { prefs.showWave },
                s(R.string.pref_status_bar).takeIf { prefs.showStatusBar },
            ).ifEmpty { listOf(s(R.string.summary_bare)) }
            Page.CLOCK -> if (!prefs.showClock) {
                listOf(s(R.string.summary_off))
            } else {
                listOf(s(clockStyleName(prefs.clockStyle)), s(if (prefs.clockLayout == ClockLayout.ROW) R.string.clock_row else R.string.clock_column))
            }
            Page.PLAYER -> if (prefs.showMediaPlayer) listOf(s(playerStyleName(prefs.playerStyle)), s(playerPositionName(prefs.playerPosition))) else listOf(s(R.string.summary_off))
            Page.ABOUT -> listOf(context.getString(R.string.about_version, io.github.prop4n.relauncher.BuildConfig.VERSION_NAME))
            Page.GESTURES -> listOf(s(gestureName(prefs.searchGesture)), s(if (prefs.waveHaptics) R.string.summary_haptics_on else R.string.summary_haptics_off))
        }.joinToString(" · ")
    }

    private fun pageTitle(current: Page) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 0, 0, context.dp(6))
        addView(android.widget.ImageView(context).apply {
            setImageResource(R.drawable.ic_back)
            setColorFilter(Ink.TEXT)
            scaleType = android.widget.ImageView.ScaleType.CENTER
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Ink.PRESSED), null,
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Ink.TEXT)
                },
            )
            contentDescription = context.getString(R.string.back)
            setOnClickListener { navigate(null) }
        }, LinearLayout.LayoutParams(context.dp(44), context.dp(44)).apply { marginEnd = context.dp(8) })
        addView(TextView(context).apply {
            setText(current.title)
            textSize = 26f
            typeface = Type.light
            setTextColor(Ink.TEXT)
        })
    }

    private fun LinearLayout.lookPage(palette: Palette) {
        section(R.string.group_theme, themeRow())
        slider(palette, R.string.pref_veil, Prefs.VEIL, 5, prefs.veil, { context.getString(R.string.value_percent, it) }) { prefs.veil = it }
        section(R.string.pref_text_tone, choice(palette, listOf(
            R.string.tone_auto to TextTone.AUTO,
            R.string.tone_light to TextTone.LIGHT,
            R.string.tone_dark to TextTone.DARK,
        ), prefs.textTone) { prefs.textTone = it })
    }

    private fun LinearLayout.iconsPage(palette: Palette) {
        addView(switches(palette, R.string.pref_icons to (prefs.showIcons to { v: Boolean -> prefs.showIcons = v })))
        section(R.string.pref_icon_pack, iconPackList(palette))
        if (prefs.iconPack != null) addView(hint(R.string.icon_pack_fallback))
        section(R.string.pref_icon_style, choice(palette, IconStyle.entries.map { iconStyleName(it) to it }, prefs.iconStyle) {
            val fillMattered = prefs.iconStyle != IconStyle.ORIGINAL
            prefs.iconStyle = it
            // The fill only applies to themed icons and glyphs: show or hide it.
            if (fillMattered != (it != IconStyle.ORIGINAL)) post { fillPanel() }
        })
        section(R.string.pref_icon_shape, choice(palette, IconShape.entries.map { shapeName(it) to it }, prefs.iconShape) {
            prefs.iconShape = it
        })
        if (prefs.iconStyle != IconStyle.ORIGINAL) {
            section(R.string.pref_icon_fill, choice(palette, IconFill.entries.map { fillName(it) to it }, prefs.iconFill) {
                prefs.iconFill = it
            })
        }
    }

    /** The launcher's own icons, then every installed icon pack, with the one in use marked. */
    private fun iconPackList(palette: Palette): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val packs = IconPack.installed(context)
        fun row(label: String, icon: android.graphics.drawable.Drawable?, selected: Boolean, pick: () -> Unit) = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(52)
            setPadding(context.dp(12), 0, context.dp(12), 0)
            background = GradientDrawable().apply {
                cornerRadius = context.dp(16).toFloat()
                setColor(if (selected) palette.control else Color.TRANSPARENT)
            }
            setOnClickListener { pick() }
            addView(ImageView(context).apply {
                setImageDrawable(icon)
                if (icon == null) setImageResource(R.drawable.ic_cat_app)
                if (icon == null) setColorFilter(palette.accent)
            }, LinearLayout.LayoutParams(context.dp(30), context.dp(30)).apply { marginEnd = context.dp(14) })
            addView(TextView(context).apply {
                text = label
                textSize = 16f
                typeface = Type.regular
                setTextColor(Ink.TEXT)
                setSingleLine()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (selected) {
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_check)
                    setColorFilter(palette.accent)
                }, LinearLayout.LayoutParams(context.dp(22), context.dp(22)))
            }
        }
        fun choose(pack: String?) {
            if (prefs.iconPack == pack) return
            prefs.iconPack = pack
            onChanged()
            post { fillPanel() }
        }
        addView(row(context.getString(R.string.icon_pack_none), null, prefs.iconPack == null) { choose(null) })
        packs.forEach { pack ->
            val icon = try {
                context.packageManager.getApplicationIcon(pack.packageName)
            } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
                null
            }
            addView(row(pack.label, icon, prefs.iconPack == pack.packageName) { choose(pack.packageName) })
        }
        if (packs.isEmpty()) {
            addView(row(context.getString(R.string.icon_pack_find), null, false) {
                val store = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("market://search?q=icon%20pack&c=apps"))
                try {
                    context.startActivity(store.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: android.content.ActivityNotFoundException) {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://play.google.com/store/search?q=icon%20pack&c=apps")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            })
        }
    }

    private fun hint(res: Int) = TextView(context).apply {
        setText(res)
        textSize = 13f
        typeface = Type.regular
        setTextColor(Ink.TEXT_MUTED)
        setPadding(context.dp(2), context.dp(10), 0, 0)
    }

    private fun shapeName(shape: IconShape) = when (shape) {
        IconShape.CIRCLE -> R.string.shape_circle
        IconShape.SQUIRCLE -> R.string.shape_squircle
        IconShape.ROUNDED -> R.string.shape_rounded
        IconShape.SQUARE -> R.string.shape_square
    }

    private fun fillName(fill: IconFill) = when (fill) {
        IconFill.FILLED -> R.string.fill_filled
        IconFill.OUTLINE -> R.string.fill_outline
        IconFill.BARE -> R.string.fill_bare
    }

    private fun LinearLayout.layoutPage(palette: Palette) {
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
        slider(palette, R.string.pref_side_margin, Prefs.SIDE_MARGIN, 2, prefs.sideMarginDp) { prefs.sideMarginDp = it }
        slider(palette, R.string.pref_top_space, Prefs.TOP_SPACE, 8, prefs.topSpaceDp) { prefs.topSpaceDp = it }
        slider(palette, R.string.pref_row_height, Prefs.ROW_HEIGHT, 2, prefs.rowHeightDp) { prefs.rowHeightDp = it }
        slider(palette, R.string.pref_icon_gap, Prefs.ICON_GAP, 2, prefs.iconGapDp) { prefs.iconGapDp = it }
    }

    private fun LinearLayout.playerPage(palette: Palette) {
        addView(switches(palette, R.string.pref_media to (prefs.showMediaPlayer to { v: Boolean -> prefs.showMediaPlayer = v })))
        section(R.string.pref_player_style, choice(palette, PlayerStyle.entries.map { playerStyleName(it) to it }, prefs.playerStyle) {
            prefs.playerStyle = it
        })
        section(R.string.pref_player_position, choice(palette, PlayerPosition.entries.map { playerPositionName(it) to it }, prefs.playerPosition) {
            prefs.playerPosition = it
        })
    }

    private fun playerStyleName(style: PlayerStyle) = when (style) {
        PlayerStyle.SIMPLE -> R.string.player_simple
        PlayerStyle.CARD -> R.string.player_card
        PlayerStyle.COVER -> R.string.player_cover
        PlayerStyle.MINIMAL -> R.string.player_minimal
    }

    private fun playerPositionName(position: PlayerPosition) = when (position) {
        PlayerPosition.IN_ROW -> R.string.player_in_row
        PlayerPosition.TOP -> R.string.position_top
        PlayerPosition.BOTTOM -> R.string.position_bottom
    }

    private fun LinearLayout.clockPage(palette: Palette) {
        addView(switches(
            palette,
            R.string.pref_clock to (prefs.showClock to { v: Boolean -> prefs.showClock = v }),
            R.string.pref_date to (prefs.showDate to { v: Boolean -> prefs.showDate = v }),
        ))
        section(R.string.pref_agenda, choice(palette, listOf(
            R.string.summary_off to AgendaRange.OFF,
            R.string.agenda_hour to AgendaRange.HOUR,
            R.string.agenda_three_hours to AgendaRange.THREE_HOURS,
            R.string.agenda_today to AgendaRange.TODAY,
        ), prefs.agendaRange) {
            prefs.agendaRange = it
            if (it != AgendaRange.OFF) requestCalendar()
        })
        section(R.string.pref_battery, choice(palette, listOf(
            R.string.summary_off to BatteryMode.OFF,
            R.string.battery_when_it_matters to BatteryMode.WHEN_IT_MATTERS,
            R.string.battery_always to BatteryMode.ALWAYS,
        ), prefs.batteryMode) { prefs.batteryMode = it })
        section(R.string.pref_clock_style, clockStyleRow(palette))
        section(R.string.pref_clock_layout, choice(palette, listOf(
            R.string.clock_row to ClockLayout.ROW,
            R.string.clock_column to ClockLayout.COLUMN,
        ), prefs.clockLayout) {
            prefs.clockLayout = it
            // The samples show the chosen layout too.
            post { fillPanel() }
        })
        val plain: (Int) -> String = { it.toString() }
        slider(palette, R.string.pref_clock_size, Prefs.CLOCK_SIZE, 4, prefs.clockSize, plain) { prefs.clockSize = it }
        val style = prefs.clockStyle
        style.weights?.let { range ->
            val weights = Prefs.Range(range.first, range.last, style.signature)
            slider(palette, R.string.pref_clock_weight, weights, WEIGHT_STEP, prefs.clockWeight(style), plain) {
                prefs.setClockWeight(style, it)
            }
        }
    }

    /** Every clock face as a live sample in a disc, to pick by eye as on a lock screen. */
    private fun clockStyleRow(palette: Palette): View {
        val discs = mutableMapOf<ClockStyle, FrameLayout>()
        fun paint(disc: FrameLayout, selected: Boolean) {
            disc.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.control)
                if (selected) setStroke(context.dp(3), palette.accent)
            }
        }
        val row = LinearLayout(context)
        val ink = WallpaperInk(Ink.TEXT, Ink.TEXT_MUTED, Color.TRANSPARENT)
        val size = context.dp(DISC_DP)
        ClockStyle.entries.forEach { style ->
            val disc = FrameLayout(context).apply {
                contentDescription = context.getString(clockStyleName(style))
                addView(ClockFace(context).apply {
                    sample = SAMPLE_HOUR to SAMPLE_MINUTE
                    fitPx = (size * DISC_FILL).toInt()
                    configure(style, prefs.clockLayout, prefs.clockSize, prefs.clockWeight(style), ink)
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
                setOnClickListener {
                    val before = prefs.clockStyle
                    prefs.clockStyle = style
                    discs.forEach { (s, d) -> paint(d, s == style) }
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    onChanged()
                    // The weight slider belongs to the face: rebuild it for the new one.
                    if (before != style) post { fillPanel() }
                }
            }
            paint(disc, style == prefs.clockStyle)
            discs[style] = disc
            row.addView(disc, LinearLayout.LayoutParams(size, size).apply { marginEnd = context.dp(10) })
        }
        return android.widget.HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(row)
        }
    }

    private fun clockStyleName(style: ClockStyle) = when (style) {
        ClockStyle.CLASSIC -> R.string.clock_classic
        ClockStyle.BUBBLE -> R.string.clock_bubble
        ClockStyle.SOFT -> R.string.clock_soft
        ClockStyle.GROTESK -> R.string.clock_grotesk
        ClockStyle.EDITORIAL -> R.string.clock_editorial
        ClockStyle.POSTER -> R.string.clock_poster
        ClockStyle.RETRO -> R.string.clock_retro
        ClockStyle.LINE -> R.string.clock_line
        ClockStyle.NUMERALS -> R.string.clock_numerals
    }

    private fun LinearLayout.homePage(palette: Palette) {
        addView(notificationRows(palette))
        addView(switches(
            palette,
            R.string.pref_wave to (prefs.showWave to { v: Boolean -> prefs.showWave = v }),
            R.string.pref_status_bar to (prefs.showStatusBar to { v: Boolean -> prefs.showStatusBar = v }),
        ))
    }

    /**
     * Notifications need an access only the user can grant, in system settings. Turning the
     * switch on without it leads there; the hint under it says what is missing.
     */
    private fun notificationRows(palette: Palette): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, context.dp(8), 0, 0)
        val granted = NotificationStore.hasAccess(context)
        val hint = if (granted) null else context.getString(R.string.notifications_need_access)
        addView(switchRow(palette, R.string.pref_notifications, granted && prefs.showNotifications, hint) { on ->
            prefs.showNotifications = on
            if (on && !NotificationStore.hasAccess(context)) openNotificationAccess()
        })
        addView(switchRow(palette, R.string.pref_notification_content, prefs.notificationContent,
            context.getString(R.string.pref_notification_content_hint)) { prefs.notificationContent = it })
    }

    private fun openNotificationAccess() {
        val component = NotificationStore.listenerComponent(context)
        val detail = android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        val list = android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        val intent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) detail else list
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            context.startActivity(list)
        }
    }

    private fun LinearLayout.aboutPage(palette: Palette) {
        addView(TextView(context).apply {
            text = context.getString(R.string.about_version, io.github.prop4n.relauncher.BuildConfig.VERSION_NAME)
            textSize = 17f
            typeface = Type.regular
            setTextColor(Ink.TEXT)
            setPadding(context.dp(2), context.dp(14), 0, context.dp(4))
        })
        if (Languages.canChoose()) {
            val options = listOf<Pair<String, String?>>(context.getString(R.string.language_system) to null) +
                Languages.SUPPORTED.map { Languages.nameOf(it) to it }
            section(R.string.pref_language, ChoicePills(context, palette, options, Languages.current(context)) {
                Languages.choose(context, it)
            })
        }
        addView(switches(palette, R.string.pref_auto_updates to (prefs.autoUpdates to { v: Boolean -> prefs.autoUpdates = v })))
        addView(TextView(context).apply {
            setText(R.string.update_check_now)
            textSize = 16f
            typeface = Type.medium
            gravity = Gravity.CENTER
            setTextColor(palette.onAccent)
            background = GradientDrawable().apply {
                cornerRadius = context.dp(24).toFloat()
                setColor(palette.accent)
            }
            setOnClickListener { checkUpdates() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(48)).apply { topMargin = context.dp(16) })
        addView(hint(R.string.about_updates_source))
    }

    private fun LinearLayout.gesturesPage(palette: Palette) {
        section(R.string.pref_search_gesture, choice(palette, listOf(
            R.string.gesture_down to SearchGesture.SWIPE_DOWN,
            R.string.gesture_up to SearchGesture.SWIPE_UP,
        ), prefs.searchGesture) { prefs.searchGesture = it })
        addView(switches(palette, R.string.pref_haptics to (prefs.waveHaptics to { v: Boolean -> prefs.waveHaptics = v })))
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

    private fun LinearLayout.section(titleRes: Int, content: View) {
        addView(TextView(context).apply {
            setText(titleRes)
            textSize = 14f
            typeface = Type.medium
            setTextColor(Ink.TEXT_MUTED)
            setPadding(context.dp(2), context.dp(20), 0, context.dp(10))
        })
        addView(content)
    }

    private fun LinearLayout.slider(
        palette: Palette,
        titleRes: Int,
        range: Prefs.Range,
        step: Int,
        value: Int,
        format: (Int) -> String = { context.getString(R.string.value_dp, it) },
        save: (Int) -> Unit,
    ) {
        addView(ValueSlider(context, palette, context.getString(titleRes), range, step, value, format) {
            save(it)
            onChanged()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dp(18)
        })
    }

    private fun themeRow(): View {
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

    private fun switches(palette: Palette, vararg rows: Pair<Int, Pair<Boolean, (Boolean) -> Unit>>) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(14), 0, 0)
            rows.forEach { (title, state) -> addView(switchRow(palette, title, state.first, save = state.second)) }
        }

    private fun switchRow(palette: Palette, titleRes: Int, initial: Boolean, hint: String? = null, save: (Boolean) -> Unit): View {
        val toggle = Toggle(context, palette, initial) {
            save(it)
            onChanged()
        }
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(56)
            setPadding(0, context.dp(6), 0, context.dp(6))
            setOnClickListener { toggle.toggle() }
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply {
                    setText(titleRes)
                    textSize = 17f
                    typeface = Type.regular
                    setTextColor(Ink.TEXT)
                })
                if (hint != null) {
                    addView(TextView(context).apply {
                        text = hint
                        textSize = 13f
                        setTextColor(Ink.TEXT_MUTED)
                        setPadding(0, context.dp(2), context.dp(12), 0)
                    })
                }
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

    private fun toneName(tone: TextTone) = when (tone) {
        TextTone.AUTO -> R.string.tone_auto
        TextTone.LIGHT -> R.string.tone_light
        TextTone.DARK -> R.string.tone_dark
    }

    private fun iconStyleName(style: IconStyle) = when (style) {
        IconStyle.ORIGINAL -> R.string.icons_original
        IconStyle.THEMED -> R.string.icons_themed
        IconStyle.GLYPHS -> R.string.icons_glyphs
    }

    private fun positionName(position: FavoritesPosition) = when (position) {
        FavoritesPosition.TOP -> R.string.position_top
        FavoritesPosition.MIDDLE -> R.string.position_middle
        FavoritesPosition.BOTTOM -> R.string.position_bottom
    }

    private fun sizeName(size: LabelSize) = when (size) {
        LabelSize.SMALL -> R.string.size_small
        LabelSize.MEDIUM -> R.string.size_medium
        LabelSize.LARGE -> R.string.size_large
    }

    private fun gestureName(gesture: SearchGesture) = when (gesture) {
        SearchGesture.SWIPE_DOWN -> R.string.gesture_down
        SearchGesture.SWIPE_UP -> R.string.gesture_up
    }

    // endregion

    private companion object {
        const val SAMPLE_HOUR = 9
        const val SAMPLE_MINUTE = 30
        const val DISC_DP = 84
        const val DISC_FILL = 0.66f
        const val WEIGHT_STEP = 50
        /** Share of the screen height the panel takes; the preview gets the rest. */
        const val PANEL_SHARE = 0.56f
        const val PANEL_RADIUS_DP = 28
        const val PREVIEW_GAP_DP = 14
        const val FRAME_RADIUS_DP = 26
        const val FRAME_ALPHA = 0.35f
        const val HANDLE_ALPHA = 0.25f
        const val OPEN_MS = 340L
        const val CLOSE_MS = 240L
        const val SLIDE_DP = 28
        const val SLIDE_OUT_MS = 110L
        const val SLIDE_IN_MS = 200L
    }
}
