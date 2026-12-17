package io.github.prop4n.cascade.prefsui

import android.app.Activity
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.apps.AppRepository
import io.github.prop4n.cascade.home.FavoritesView
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.settings.FavoritesPosition
import io.github.prop4n.cascade.settings.FontFamily
import io.github.prop4n.cascade.settings.IconStyle
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.SharedPrefsStore
import io.github.prop4n.cascade.settings.TextAlignment
import io.github.prop4n.cascade.settings.TextCase
import io.github.prop4n.cascade.settings.ThemeMode
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.Palette

/**
 * The top of the screen is the real home screen at reduced scale, redrawn on every change.
 * The settings sit below it, so the result is always in view while adjusting.
 */
class SettingsActivity : Activity() {

    private lateinit var settings: Settings
    private lateinit var repository: AppRepository
    private lateinit var preview: FavoritesView
    private lateinit var icons: IconLoader

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(SharedPrefsStore(this))
        repository = AppRepository(this)
        icons = IconLoader(this)

        buildScreen()

        settings.addListener { refreshPreview() }
        repository.addListener { refreshPreview() }
        repository.start()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    private fun appearance(): Appearance {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        return Appearance.from(settings, night)
    }

    private fun refreshPreview() {
        val pinned = settings.favorites.mapNotNull(repository::find)
        val sample: List<AppEntry> = pinned.ifEmpty { repository.apps.take(SAMPLE_SIZE) }
        preview.submit(sample, appearance())
    }

    private fun buildScreen() {
        val palette = appearance().palette
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val previewArea = FrameLayout(this).apply {
            setPadding(dp(24), dp(12), dp(24), dp(16))
            padForSystemBars(bottom = false)
        }
        root.addView(previewArea, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, PREVIEW_WEIGHT))

        val panel = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            background = GradientDrawable().apply {
                setColor(palette.scrim)
                val r = dp(28).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
        }
        panel.addView(settingsList(palette))
        root.addView(panel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, PANEL_WEIGHT))

        setContentView(root)
        mountPreview(previewArea, palette)
    }

    private fun mountPreview(area: FrameLayout, palette: Palette) {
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
            frame.layoutParams = FrameLayout.LayoutParams(
                (screenW * scale).toInt(),
                available,
                Gravity.CENTER,
            )
        }
        refreshPreview()
    }

    private fun settingsList(palette: Palette): LinearLayout {
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
            padForSystemBars(top = false)
        }
        fun add(section: Section) {
            section.finish()
            list.addView(section, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(24) })
        }

        add(Section(this, palette, getString(R.string.section_layout), tier = 1).apply {
            row(getString(R.string.favorites_position), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.position_top) to FavoritesPosition.TOP,
                    getString(R.string.position_center) to FavoritesPosition.CENTER,
                    getString(R.string.position_bottom) to FavoritesPosition.BOTTOM,
                ),
                settings.favoritesPosition,
            ) { settings.favoritesPosition = it })
            row(getString(R.string.alignment), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.align_left) to TextAlignment.LEFT,
                    getString(R.string.align_center) to TextAlignment.CENTER,
                    getString(R.string.align_right) to TextAlignment.RIGHT,
                ),
                settings.textAlignment,
            ) { settings.textAlignment = it })
            row(null, slider(palette, R.string.row_height, 32, 96, 2, settings.rowHeightDp, { "$it dp" }) {
                settings.rowHeightDp = it
            })
            row(null, slider(palette, R.string.side_margin, 0, 64, 4, settings.sideMarginDp, { "$it dp" }) {
                settings.sideMarginDp = it
            })
            row(getString(R.string.clock), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.clock_show) to true,
                    getString(R.string.clock_hide) to false,
                ),
                settings.showClock,
            ) { settings.showClock = it })
        })

        add(Section(this, palette, getString(R.string.section_icons), tier = 2).apply {
            row(getString(R.string.icon_style), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.icons_none) to IconStyle.NONE,
                    getString(R.string.icons_original) to IconStyle.ORIGINAL,
                    getString(R.string.icons_themed) to IconStyle.THEMED,
                ),
                settings.iconStyle,
            ) { settings.iconStyle = it })
            row(null, slider(palette, R.string.icon_size, 32, 64, 2, settings.iconSizeDp, { "$it dp" }) {
                settings.iconSizeDp = it
            })
        })

        add(Section(this, palette, getString(R.string.section_type), tier = 3).apply {
            row(getString(R.string.font), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.font_sans) to FontFamily.SANS,
                    getString(R.string.font_narrow) to FontFamily.NARROW,
                    getString(R.string.font_serif) to FontFamily.SERIF,
                    getString(R.string.font_mono) to FontFamily.MONO,
                    getString(R.string.font_casual) to FontFamily.CASUAL,
                ),
                settings.fontFamily,
            ) { settings.fontFamily = it })
            row(null, slider(palette, R.string.weight, 100, 900, 100, settings.fontWeight, { "$it" }) {
                settings.fontWeight = it
            })
            row(null, slider(palette, R.string.favorites_size, 16, 48, 1, settings.favoritesTextSizeSp, { "$it sp" }) {
                settings.favoritesTextSizeSp = it
            })
            row(null, slider(palette, R.string.drawer_size, 14, 32, 1, settings.drawerTextSizeSp, { "$it sp" }) {
                settings.drawerTextSizeSp = it
            })
            row(null, slider(palette, R.string.letter_spacing, -5, 20, 1, settings.letterSpacingPercent, { "$it %" }) {
                settings.letterSpacingPercent = it
            })
            row(getString(R.string.text_case), SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.case_as_is) to TextCase.AS_IS,
                    getString(R.string.case_lower) to TextCase.LOWER,
                    getString(R.string.case_upper) to TextCase.UPPER,
                ),
                settings.textCase,
            ) { settings.textCase = it })
        })

        add(Section(this, palette, getString(R.string.section_theme), tier = 4).apply {
            row(null, SegmentedControl(
                this@SettingsActivity, palette,
                listOf(
                    getString(R.string.theme_system) to ThemeMode.SYSTEM,
                    getString(R.string.theme_light) to ThemeMode.LIGHT,
                    getString(R.string.theme_dark) to ThemeMode.DARK,
                ),
                settings.themeMode,
            ) {
                settings.themeMode = it
                buildScreen()
            })
        })

        list.addView(TextView(this).apply {
            text = getString(R.string.reset_appearance)
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(palette.accent)
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener {
                settings.resetAppearance()
                buildScreen()
            }
        })
        return list
    }

    private fun slider(
        palette: Palette,
        titleRes: Int,
        min: Int,
        max: Int,
        step: Int,
        value: Int,
        format: (Int) -> String,
        onChange: (Int) -> Unit,
    ) = SliderRow(this, palette, getString(titleRes), min, max, step, value, format, onChange)

    private companion object {
        const val PREVIEW_WEIGHT = 0.42f
        const val PANEL_WEIGHT = 0.58f
        const val SAMPLE_SIZE = 4
    }
}
