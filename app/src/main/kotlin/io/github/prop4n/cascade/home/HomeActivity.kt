package io.github.prop4n.cascade.home

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.text.format.DateFormat
import android.view.GestureDetector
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
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.onSystemBars
import io.github.prop4n.cascade.ui.onWallpaper
import io.github.prop4n.cascade.wave.WaveIndexView
import java.util.Locale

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
    private lateinit var icons: IconCache
    private lateinit var adapter: AppListAdapter
    private lateinit var list: RecyclerView
    private lateinit var clock: LinearLayout
    private lateinit var wave: WaveIndexView
    private lateinit var sheet: ActionSheet

    private var sections: Map<Char, List<App>> = emptyMap()
    private var mode: Mode = Mode.Pinned
    private var bars: Insets = Insets.NONE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = AppCatalog(this)
        pins = Pins(PreferenceStore(this, "home"))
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
            addOnItemTouchListener(EmptyTapListener())
        }
        clock = clockBlock()
        wave = WaveIndexView(this).also { it.listener = this }

        val root = FrameLayout(this).apply {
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
        sheet = ActionSheet(root)

        catalog.start { apps ->
            sections = Sections.group(apps) { it.label }
            wave.setLetters(sections.keys.toList())
            render()
        }
    }

    override fun onDestroy() {
        catalog.stop()
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        // Coming back to the launcher always starts from the pinned apps.
        sheet.dismiss()
        if (mode != Mode.Pinned) {
            mode = Mode.Pinned
            render()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sheet.dismiss()
        showPinned()
    }

    @Deprecated("The launcher has nowhere to go back to; back steps out of a letter or a sheet.")
    override fun onBackPressed() {
        if (sheet.isShowing) sheet.dismiss() else showPinned()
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
        val top = bars.top + dp(if (mode == Mode.Pinned) LIST_TOP_DP else LETTER_TOP_DP)
        list.setPadding(dp(SIDE_DP - 8), top, dp(LIST_END_DP), bars.bottom + dp(20))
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

    private fun clockBlock() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(TextClock(context).apply {
            typeface = Type.light
            textSize = 76f
            includeFontPadding = false
            onWallpaper()
        })
        addView(TextClock(context).apply {
            val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
            format12Hour = pattern
            format24Hour = pattern
            typeface = Type.medium
            textSize = 17f
            setPadding(dp(2), dp(4), 0, 0)
            onWallpaper(Ink.TEXT_MUTED)
        })
    }

    /** A tap on the list's empty space steps out of a letter, like a tap on the wallpaper. */
    private inner class EmptyTapListener : RecyclerView.SimpleOnItemTouchListener() {
        private val taps = GestureDetector(this@HomeActivity, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (list.findChildViewUnder(e.x, e.y) == null) showPinned()
                return false
            }
        })

        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            taps.onTouchEvent(e)
            return false
        }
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
        const val CLOCK_FADE_MS = 180L
        const val FADE_OUT_MS = 90L
        const val FADE_IN_MS = 170L
    }
}
