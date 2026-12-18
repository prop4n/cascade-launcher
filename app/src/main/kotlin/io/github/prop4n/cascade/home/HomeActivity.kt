package io.github.prop4n.cascade.home

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.Insets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.App
import io.github.prop4n.cascade.apps.AppCatalog
import io.github.prop4n.cascade.apps.IconCache
import io.github.prop4n.cascade.apps.Pins
import io.github.prop4n.cascade.core.PreferenceStore
import io.github.prop4n.cascade.index.Sections
import io.github.prop4n.cascade.search.SearchLayer
import io.github.prop4n.cascade.settings.Prefs
import io.github.prop4n.cascade.settings.SettingsActivity
import io.github.prop4n.cascade.settings.TextTone
import io.github.prop4n.cascade.ui.WallpaperInk
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.onSystemBars
import io.github.prop4n.cascade.ui.onWallpaper
import io.github.prop4n.cascade.wave.WaveIndexView
import java.util.Locale
import kotlin.math.abs

/**
 * The whole launcher is this one screen: the clock, the pinned apps near the thumb, and the
 * alphabet wave on the right edge, which swaps the list for the apps of the letter under the
 * finger. Everything returns to the pinned apps on back, on home, and after launching an app.
 */
class HomeActivity : Activity(), WaveIndexView.Listener {

    private sealed interface Mode {
        data object Pinned : Mode
        data class Letter(val letter: Char) : Mode
    }

    private lateinit var catalog: AppCatalog
    private lateinit var pins: Pins
    private lateinit var prefs: Prefs
    private lateinit var icons: IconCache
    private lateinit var adapter: AppListAdapter
    private lateinit var list: RecyclerView
    private lateinit var clock: LinearLayout
    private lateinit var clockTime: TextClock
    private lateinit var clockDate: TextClock
    private lateinit var wave: WaveIndexView
    private lateinit var sheet: ActionSheet
    private lateinit var search: SearchLayer
    private lateinit var root: FrameLayout

    private var sections: Map<Char, List<App>> = emptyMap()
    private var mode: Mode = Mode.Pinned
    private var bars: Insets = Insets.NONE

    // The pull-down that opens search.
    private var downX = 0f
    private var downY = 0f
    private var mayPull = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = AppCatalog(this)
        pins = Pins(PreferenceStore(this, "home"))
        prefs = Prefs(PreferenceStore(this, SettingsActivity.PREFS_FILE))
        icons = IconCache(this)
        adapter = AppListAdapter(icons, ::open, ::hold)

        list = HomeList(this).apply {
            layoutManager = LinearLayoutManager(context).apply { stackFromEnd = true }
            adapter = this@HomeActivity.adapter
            itemAnimator = null
            // A long letter fades out under the top edge instead of running into the status bar.
            clipToPadding = true
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(FADE_EDGE_DP))
            overScrollMode = View.OVER_SCROLL_NEVER
            onEmptyTap(longPress = ::showHomeMenu, tap = ::showPinned)
        }
        clock = clockBlock()
        wave = WaveIndexView(this).also { it.listener = this }

        root = FrameLayout(this).apply {
            addView(list, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(clock, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP))
            addView(wave, FrameLayout.LayoutParams(dp(WAVE_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        }
        root.onSystemBars { insets ->
            bars = insets
            clock.setPadding(dp(SIDE_DP), insets.top + dp(32), dp(SIDE_DP), 0)
            fitList()
            wave.setBottomInset(insets.bottom)
        }
        setContentView(root)
        search = SearchLayer(root, icons, ::open, ::hold, ::stepBack)
        sheet = ActionSheet(root)

        catalog.start { apps ->
            search.apps = apps
            sections = Sections.group(apps) { it.label }
            wave.setLetters(sections.keys.toList())
            render()
        }
    }

    override fun onDestroy() {
        catalog.stop()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        applyPrefs()
    }

    /** Settings are read back every time the home screen comes into view. */
    private fun applyPrefs() {
        val ink = if (prefs.textTone == TextTone.DARK) WallpaperInk.DARK else WallpaperInk.LIGHT
        adapter.restyle(ink, prefs.labelSize.sp, prefs.showIcons)
        wave.ink = ink
        wave.haptics = prefs.waveHaptics
        clockTime.onWallpaper(ink)
        clockDate.onWallpaper(ink, muted = true)
        clock.visibility = if (prefs.showClock) View.VISIBLE else View.GONE
        clockDate.visibility = if (prefs.showDate) View.VISIBLE else View.GONE
        fitList()
    }

    override fun onStop() {
        super.onStop()
        // Coming back to the launcher always starts from the pinned apps.
        sheet.dismiss()
        search.close(animated = false)
        if (mode != Mode.Pinned) {
            mode = Mode.Pinned
            render()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sheet.dismiss()
        search.close()
        showPinned()
    }

    @Deprecated("The launcher has nowhere to go back to; back steps out of a letter or a sheet.")
    override fun onBackPressed() {
        when {
            sheet.isShowing -> sheet.dismiss()
            search.isOpen -> search.close()
            else -> showPinned()
        }
    }

    /**
     * A downward pull anywhere but on the wave opens search. The list keeps the gesture while
     * it still has something to scroll back up to.
     */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (search.isOpen || sheet.isShowing) return super.dispatchTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                mayPull = event.x < root.width - dp(WAVE_RAIL_DP)
            }
            MotionEvent.ACTION_MOVE -> if (mayPull) {
                val dy = event.y - downY
                val dx = event.x - downX
                when {
                    dy > dp(PULL_DP) && dy > 2 * abs(dx) && !list.canScrollVertically(-1) -> {
                        mayPull = false
                        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                        search.open()
                        return true
                    }
                    dy < -dp(PULL_DP) || abs(dx) > dp(PULL_DP) -> mayPull = false
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onScrub(letter: Char) {
        mode = Mode.Letter(letter)
        render()
    }

    override fun onRelease(letter: Char) = Unit

    private fun render() {
        val items = when (val current = mode) {
            Mode.Pinned -> {
                val pinned = pins.keys.mapNotNull(catalog::find)
                if (pinned.isEmpty()) {
                    listOf(AppListAdapter.Item.Hint(getString(R.string.hint_empty)))
                } else {
                    pinned.map { AppListAdapter.Item.Entry(it) }
                }
            }
            is Mode.Letter -> listOf(AppListAdapter.Item.Heading(current.letter)) +
                sections[current.letter].orEmpty().map { AppListAdapter.Item.Entry(it) }
        }
        adapter.submit(items)
        fitList()
        // Pinned apps sit at the bottom by the thumb; a letter opens on its heading.
        list.scrollToPosition(if (mode == Mode.Pinned) items.size - 1 else 0)
        clock.animate().alpha(if (mode == Mode.Pinned) 1f else 0f).setDuration(CLOCK_FADE_MS).start()
    }

    /** Below the clock for the pinned apps; a letter takes the whole height, the clock steps aside. */
    private fun fitList() {
        val clockShown = mode == Mode.Pinned && prefs.showClock
        val top = bars.top + dp(if (clockShown) LIST_TOP_DP else LETTER_TOP_DP)
        list.setPadding(dp(SIDE_DP - 8), top, dp(LIST_END_DP), bars.bottom + dp(20))
    }

    /** While search is open the home screen fades out entirely, so nothing shows through it. */
    private fun stepBack(searching: Boolean) {
        val homeAlpha = if (searching) 0f else 1f
        list.animate().alpha(homeAlpha).setDuration(CLOCK_FADE_MS).start()
        wave.animate().alpha(homeAlpha).setDuration(CLOCK_FADE_MS).start()
        val clockAlpha = if (searching || mode != Mode.Pinned) 0f else 1f
        clock.animate().alpha(clockAlpha).setDuration(CLOCK_FADE_MS).start()
    }

    private fun showPinned() {
        if (mode == Mode.Pinned) return
        mode = Mode.Pinned
        list.animate().alpha(0f).setDuration(FADE_OUT_MS).withEndAction {
            render()
            list.animate().alpha(1f).setDuration(FADE_IN_MS).start()
        }.start()
    }

    private fun open(app: App, row: View) {
        catalog.launch(app, row.boundsOnScreen())
    }

    private fun hold(app: App, row: View) {
        val pinned = app.key in pins
        val actions = buildList {
            if (pinned) {
                add(ActionSheet.Action(R.drawable.ic_pin, getString(R.string.action_unpin)) {
                    pins.unpin(app.key)
                    render()
                })
            } else {
                add(ActionSheet.Action(R.drawable.ic_pin, getString(R.string.action_pin)) {
                    if (pins.pin(app.key)) render() else toast(R.string.home_full)
                })
            }
            add(ActionSheet.Action(R.drawable.ic_info, getString(R.string.action_info)) {
                catalog.showDetails(app, row.boundsOnScreen())
            })
            if (app.user == Process.myUserHandle()) {
                add(ActionSheet.Action(R.drawable.ic_uninstall, getString(R.string.action_uninstall)) {
                    startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.component.packageName, null)))
                })
            }
        }
        sheet.show(app.label, icons.get(app, dp(44)), actions)
    }

    private fun clockBlock(): LinearLayout {
        clockTime = TextClock(this).apply {
            typeface = Type.light
            textSize = 76f
            includeFontPadding = false
        }
        clockDate = TextClock(this).apply {
            val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
            format12Hour = pattern
            format24Hour = pattern
            typeface = Type.medium
            textSize = 17f
            setPadding(dp(2), dp(4), 0, 0)
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(clockTime)
            addView(clockDate)
        }
    }

    /** Long-press on the wallpaper: the launcher's own menu. */
    private fun showHomeMenu() {
        if (mode != Mode.Pinned) return
        sheet.show(getString(R.string.app_name), null, listOf(
            ActionSheet.Action(R.drawable.ic_tune, getString(R.string.action_settings)) {
                startActivity(Intent(this, SettingsActivity::class.java))
            },
            ActionSheet.Action(R.drawable.ic_wallpaper, getString(R.string.action_wallpaper)) {
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.action_wallpaper)))
            },
        ))
    }

    private fun View.boundsOnScreen(): Rect {
        val location = IntArray(2).also(::getLocationOnScreen)
        return Rect(location[0], location[1], location[0] + width, location[1] + height)
    }

    private fun toast(res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

    private companion object {
        const val SIDE_DP = 28
        const val LIST_TOP_DP = 190
        const val LIST_END_DP = 92
        const val WAVE_WIDTH_DP = 150
        const val LETTER_TOP_DP = 20
        const val FADE_EDGE_DP = 56
        const val WAVE_RAIL_DP = 40
        const val PULL_DP = 56
        const val CLOCK_FADE_MS = 180L
        const val FADE_OUT_MS = 90L
        const val FADE_IN_MS = 170L
    }
}
