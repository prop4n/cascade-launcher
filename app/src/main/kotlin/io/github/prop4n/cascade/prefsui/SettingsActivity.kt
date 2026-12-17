package io.github.prop4n.cascade.prefsui

import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.apps.AppRepository
import io.github.prop4n.cascade.home.FavoritesView
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.settings.FavoritesPosition
import io.github.prop4n.cascade.settings.FontFamily
import io.github.prop4n.cascade.settings.IconStyle
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.SharedPrefsStore
import io.github.prop4n.cascade.settings.TextAlignment
import io.github.prop4n.cascade.settings.TextCase
import io.github.prop4n.cascade.settings.TileShape
import io.github.prop4n.cascade.settings.TileStyle
import io.github.prop4n.cascade.settings.ThemeMode
import io.github.prop4n.cascade.settings.ThemePalette
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.WallpaperSeeds
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.ui.badgeView
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.roundedRect

/**
 * The top of the screen is the real home screen at reduced scale, redrawn on every change.
 * Below it, a black sheet like the menus lists the categories; one tap opens a category.
 */
class SettingsActivity : Activity() {

    private enum class Category { LAYOUT, TYPE, ICONS, THEME }

    private lateinit var settings: Settings
    private lateinit var repository: AppRepository
    private lateinit var icons: IconLoader
    private lateinit var preview: FavoritesView
    private lateinit var pageHost: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var palette: Palette
    private var category: Category? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(SharedPrefsStore(this))
        repository = AppRepository(this)
        icons = IconLoader(this, settings::iconChoice)

        buildScreen()

        settings.addListener { refreshPreview() }
        repository.addListener { refreshPreview() }
        repository.start()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    @Deprecated("A category goes back to the list before the screen closes.")
    override fun onBackPressed() {
        if (category != null) navigate(null, forward = false) else super.onBackPressed()
    }

    private fun appearance(): Appearance {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val seed = if (settings.themePalette == ThemePalette.WALLPAPER) WallpaperSeeds.read(this) else null
        return Appearance.from(settings, night, seed)
    }

    private fun refreshPreview() {
        val pinned = settings.favorites.mapNotNull(repository::find)
        val sample: List<AppEntry> = pinned.ifEmpty { repository.apps.take(SAMPLE_SIZE) }
        preview.submit(sample, appearance())
    }

    // region screen

    private fun buildScreen() {
        palette = appearance().palette
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val previewArea = FrameLayout(this).apply {
            setPadding(dp(24), dp(12), dp(24), dp(16))
            padForSystemBars(bottom = false)
        }
        root.addView(previewArea, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, PREVIEW_WEIGHT))

        pageHost = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(16))
            padForSystemBars(top = false)
        }
        scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            background = GradientDrawable().apply {
                setColor(palette.sheet)
                val r = dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            addView(pageHost)
        }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, PANEL_WEIGHT))

        setContentView(root)
        mountPreview(previewArea)
        showPage(category)
    }

    private fun mountPreview(area: FrameLayout) {
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        preview = FavoritesView(this, icons, { }, { _, _ -> })
        val phone = FrameLayout(this).apply {
            addView(preview, FrameLayout.LayoutParams(screenW, screenH))
            pivotX = 0f
            pivotY = 0f
        }
        val frame = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(0x33000000)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Palette.withAlpha(palette.text, 0.35f))
            }
            clipToOutline = true
            addView(phone, FrameLayout.LayoutParams(screenW, screenH))
        }
        area.addView(frame, FrameLayout.LayoutParams(0, 0, Gravity.CENTER))

        area.post {
            val available = area.height - area.paddingTop - area.paddingBottom
            val scale = available.toFloat() / screenH
            phone.scaleX = scale
            phone.scaleY = scale
            frame.layoutParams = FrameLayout.LayoutParams((screenW * scale).toInt(), available, Gravity.CENTER)
        }
        refreshPreview()
    }

    // endregion

    // region navigation

    private fun showPage(target: Category?) {
        category = target
        pageHost.removeAllViews()
        pageHost.addView(if (target == null) homePage() else categoryPage(target))
        scroll.scrollTo(0, 0)
    }

    /** Slides the old page out and the new one in, in the direction of travel. */
    private fun navigate(target: Category?, forward: Boolean) {
        val shift = dp(SLIDE_DP).toFloat() * if (forward) 1 else -1
        pageHost.animate().cancel()
        pageHost.animate().alpha(0f).translationX(-shift).setDuration(SLIDE_OUT_MS).withEndAction {
            showPage(target)
            pageHost.translationX = shift
            pageHost.animate().alpha(1f).translationX(0f).setDuration(SLIDE_IN_MS)
                .setInterpolator(DecelerateInterpolator(1.6f)).start()
        }.start()
    }

    // endregion

    // region pages

    private fun homePage(): View = column().apply {
        addView(pageHeader(this@SettingsActivity, palette, getString(R.string.menu_settings), null))
        listOf(
            Triple(Category.LAYOUT, R.drawable.ic_layout, R.string.section_layout),
            Triple(Category.TYPE, R.drawable.ic_type, R.string.section_type),
            Triple(Category.ICONS, R.drawable.ic_apps, R.string.section_icons),
            Triple(Category.THEME, R.drawable.ic_palette, R.string.section_theme),
        ).forEach { (target, icon, title) ->
            addView(
                CategoryRow(this@SettingsActivity, palette, icon, getString(title), summary(target)) {
                    navigate(target, forward = true)
                },
                rowParams(),
            )
        }
        addView(
            CategoryRow(
                this@SettingsActivity, palette, R.drawable.ic_restore,
                getString(R.string.reset_appearance), getString(R.string.reset_summary),
            ) {
                settings.resetAppearance()
                buildScreen()
            },
            rowParams().apply { topMargin = dp(24) },
        )
    }

    private fun categoryPage(target: Category): View = column().apply {
        val title = when (target) {
            Category.LAYOUT -> R.string.section_layout
            Category.TYPE -> R.string.section_type
            Category.ICONS -> R.string.section_icons
            Category.THEME -> R.string.section_theme
        }
        addView(pageHeader(this@SettingsActivity, palette, getString(title)) { navigate(null, forward = false) })
        val cards = when (target) {
            Category.LAYOUT -> layoutCards()
            Category.TYPE -> typeCards()
            Category.ICONS -> iconCards()
            Category.THEME -> themeCards()
        }
        cards.forEach { addView(it, rowParams()) }
    }

    private fun layoutCards(): List<View> = listOf(
        segmented(R.string.favorites_position, listOf(
            R.string.position_top to FavoritesPosition.TOP,
            R.string.position_center to FavoritesPosition.CENTER,
            R.string.position_bottom to FavoritesPosition.BOTTOM,
        ), settings.favoritesPosition) { settings.favoritesPosition = it },
        segmented(R.string.alignment, listOf(
            R.string.align_left to TextAlignment.LEFT,
            R.string.align_center to TextAlignment.CENTER,
            R.string.align_right to TextAlignment.RIGHT,
        ), settings.textAlignment) { settings.textAlignment = it },
        slider(R.string.row_height, 32, 96, 2, settings.rowHeightDp, { "$it dp" }) { settings.rowHeightDp = it },
        slider(R.string.side_margin, 0, 64, 4, settings.sideMarginDp, { "$it dp" }) { settings.sideMarginDp = it },
        segmented(R.string.clock, listOf(
            R.string.clock_show to true,
            R.string.clock_hide to false,
        ), settings.showClock) { settings.showClock = it },
    )

    private fun typeCards(): List<View> = listOf(
        segmented(R.string.font, listOf(
            R.string.font_sans to FontFamily.SANS,
            R.string.font_narrow to FontFamily.NARROW,
            R.string.font_serif to FontFamily.SERIF,
            R.string.font_mono to FontFamily.MONO,
            R.string.font_casual to FontFamily.CASUAL,
        ), settings.fontFamily) { settings.fontFamily = it },
        slider(R.string.weight, 100, 900, 100, settings.fontWeight, { "$it" }) { settings.fontWeight = it },
        slider(R.string.favorites_size, 16, 48, 1, settings.favoritesTextSizeSp, { "$it sp" }) {
            settings.favoritesTextSizeSp = it
        },
        slider(R.string.drawer_size, 14, 32, 1, settings.drawerTextSizeSp, { "$it sp" }) {
            settings.drawerTextSizeSp = it
        },
        slider(R.string.letter_spacing, -5, 20, 1, settings.letterSpacingPercent, { "$it %" }) {
            settings.letterSpacingPercent = it
        },
        segmented(R.string.text_case, listOf(
            R.string.case_as_is to TextCase.AS_IS,
            R.string.case_lower to TextCase.LOWER,
            R.string.case_upper to TextCase.UPPER,
        ), settings.textCase) { settings.textCase = it },
    )

    private fun iconCards(): List<View> = listOf(
        segmented(R.string.icon_style, listOf(
            R.string.icons_none to IconStyle.NONE,
            R.string.icons_original to IconStyle.ORIGINAL,
            R.string.icons_themed to IconStyle.THEMED,
            R.string.icons_category to IconStyle.CATEGORY,
        ), settings.iconStyle) { settings.iconStyle = it },
        slider(R.string.icon_size, 32, 64, 2, settings.iconSizeDp, { "$it dp" }) { settings.iconSizeDp = it },
        segmented(R.string.tile_style, listOf(
            R.string.tile_filled to TileStyle.FILLED,
            R.string.tile_soft to TileStyle.SOFT,
            R.string.tile_outline to TileStyle.OUTLINE,
            R.string.tile_bare to TileStyle.NONE,
        ), settings.tileStyle) { settings.tileStyle = it },
        segmented(R.string.tile_shape, listOf(
            R.string.shape_rounded to TileShape.ROUNDED,
            R.string.shape_circle to TileShape.CIRCLE,
            R.string.shape_sharp to TileShape.SHARP,
        ), settings.tileShape) { settings.tileShape = it },
    )

    private fun themeCards(): List<View> = listOf(
        segmented(R.string.theme_mode, listOf(
            R.string.theme_system to ThemeMode.SYSTEM,
            R.string.theme_light to ThemeMode.LIGHT,
            R.string.theme_dark to ThemeMode.DARK,
        ), settings.themeMode) {
            settings.themeMode = it
            buildScreen()
        },
        paletteCard(),
    )

    /** Every palette drawn in the current light or dark mode, so the choice shows what it will look like. */
    private fun paletteCard(): View {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val seed = WallpaperSeeds.read(this)
        val items = ThemePalette.entries.map { id ->
            PaletteSwatches.Item(id, getString(paletteName(id)), Palette.resolve(settings.themeMode, night, id, seed))
        }
        return settingCard(this, palette).apply {
            addView(settingTitle(this@SettingsActivity, palette, getString(R.string.palette)))
            addView(PaletteSwatches(this@SettingsActivity, palette, items, settings.themePalette) {
                settings.themePalette = it
                buildScreen()
            })
        }
    }

    /** What each category currently holds, shown under its name on the list. */
    private fun summary(target: Category): String = when (target) {
        Category.LAYOUT -> listOf(positionName(settings.favoritesPosition), alignmentName(settings.textAlignment))
        Category.TYPE -> listOf(fontName(settings.fontFamily), "${settings.favoritesTextSizeSp} sp")
        Category.ICONS -> listOf(iconStyleName(settings.iconStyle), tileShapeName(settings.tileShape), "${settings.iconSizeDp} dp")
        Category.THEME -> listOf(getString(paletteName(settings.themePalette)), themeName(settings.themeMode))
    }.joinToString(" · ")

    // endregion

    // region helpers

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun rowParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    ).apply { bottomMargin = dp(8) }

    private fun <T> segmented(
        titleRes: Int,
        options: List<Pair<Int, T>>,
        selected: T,
        onSelect: (T) -> Unit,
    ): View = settingCard(this, palette).apply {
        addView(settingTitle(this@SettingsActivity, palette, getString(titleRes)))
        addView(SegmentedControl(
            this@SettingsActivity, palette,
            options.map { (label, value) -> getString(label) to value },
            selected, onSelect,
        ))
    }

    private fun slider(
        titleRes: Int,
        min: Int,
        max: Int,
        step: Int,
        value: Int,
        format: (Int) -> String,
        onChange: (Int) -> Unit,
    ): View = settingCard(this, palette).apply {
        addView(SliderRow(this@SettingsActivity, palette, getString(titleRes), min, max, step, value, format, onChange))
    }

    private fun positionName(v: FavoritesPosition) = getString(when (v) {
        FavoritesPosition.TOP -> R.string.position_top
        FavoritesPosition.CENTER -> R.string.position_center
        FavoritesPosition.BOTTOM -> R.string.position_bottom
    })

    private fun alignmentName(v: TextAlignment) = getString(when (v) {
        TextAlignment.LEFT -> R.string.align_left
        TextAlignment.CENTER -> R.string.align_center
        TextAlignment.RIGHT -> R.string.align_right
    })

    private fun fontName(v: FontFamily) = getString(when (v) {
        FontFamily.SANS -> R.string.font_sans
        FontFamily.NARROW -> R.string.font_narrow
        FontFamily.SERIF -> R.string.font_serif
        FontFamily.MONO -> R.string.font_mono
        FontFamily.CASUAL -> R.string.font_casual
    })

    private fun iconStyleName(v: IconStyle) = getString(when (v) {
        IconStyle.NONE -> R.string.icons_none
        IconStyle.ORIGINAL -> R.string.icons_original
        IconStyle.THEMED -> R.string.icons_themed
        IconStyle.CATEGORY -> R.string.icons_category
    })

    private fun paletteName(v: ThemePalette) = when (v) {
        ThemePalette.MIST -> R.string.palette_mist
        ThemePalette.MOSS -> R.string.palette_moss
        ThemePalette.DUSK -> R.string.palette_dusk
        ThemePalette.SAND -> R.string.palette_sand
        ThemePalette.INK -> R.string.palette_ink
        ThemePalette.WALLPAPER -> R.string.palette_wallpaper
    }

    private fun tileShapeName(v: TileShape) = getString(when (v) {
        TileShape.ROUNDED -> R.string.shape_rounded
        TileShape.CIRCLE -> R.string.shape_circle
        TileShape.SHARP -> R.string.shape_sharp
    })

    private fun themeName(v: ThemeMode) = getString(when (v) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    })

    // endregion

    private companion object {
        const val PREVIEW_WEIGHT = 0.40f
        const val PANEL_WEIGHT = 0.60f
        const val SAMPLE_SIZE = 4
        const val SLIDE_DP = 28
        const val SLIDE_OUT_MS = 110L
        const val SLIDE_IN_MS = 200L
    }
}
