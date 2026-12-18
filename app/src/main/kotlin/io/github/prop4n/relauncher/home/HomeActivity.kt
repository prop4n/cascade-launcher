package io.github.prop4n.relauncher.home

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.text.format.DateFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.Toast
import androidx.core.graphics.Insets
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.apps.App
import io.github.prop4n.relauncher.clock.ClockFace
import io.github.prop4n.relauncher.apps.AppCatalog
import io.github.prop4n.relauncher.apps.IconCache
import io.github.prop4n.relauncher.apps.Pins
import io.github.prop4n.relauncher.apps.Shortcuts
import io.github.prop4n.relauncher.core.PreferenceStore
import io.github.prop4n.relauncher.icons.IconLook
import io.github.prop4n.relauncher.index.Sections
import io.github.prop4n.relauncher.media.MediaWatcher
import io.github.prop4n.relauncher.media.PlayerLayout
import io.github.prop4n.relauncher.media.PlayerPosition
import io.github.prop4n.relauncher.media.Slot
import io.github.prop4n.relauncher.notifications.NotificationStore
import io.github.prop4n.relauncher.notifications.Notifications
import io.github.prop4n.relauncher.search.SearchLayer
import io.github.prop4n.relauncher.settings.FavoritesPosition
import io.github.prop4n.relauncher.settings.Prefs
import io.github.prop4n.relauncher.settings.SearchGesture
import io.github.prop4n.relauncher.settings.SettingsLayer
import io.github.prop4n.relauncher.ui.Look
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.WallpaperLook
import io.github.prop4n.relauncher.ui.WallpaperReader
import io.github.prop4n.relauncher.ui.dp
import io.github.prop4n.relauncher.ui.onSystemBars
import io.github.prop4n.relauncher.ui.onWallpaper
import io.github.prop4n.relauncher.wave.WaveIndexView
import java.util.Locale
import kotlin.math.abs

/**
 * The whole launcher is this one screen: the clock, the pinned apps, and the alphabet wave on
 * the right edge, which swaps the list for the apps of the letter under the finger. Everything
 * returns to the pinned apps on back, on home, and after launching an app.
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
    private lateinit var clockTime: ClockFace
    private lateinit var clockDate: TextClock
    private lateinit var eventLine: android.widget.TextView
    private lateinit var batteryLine: android.widget.TextView
    private lateinit var calendar: io.github.prop4n.relauncher.glance.CalendarReader
    private var events: List<io.github.prop4n.relauncher.glance.AgendaEvent> = emptyList()
    private var shownRange: io.github.prop4n.relauncher.glance.AgendaRange? = null
    private var battery: Intent? = null
    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            battery = intent
            refreshGlance()
        }
    }
    private lateinit var wave: WaveIndexView
    private lateinit var stage: FrameLayout
    private val veil = io.github.prop4n.relauncher.ui.WallpaperVeil()
    private lateinit var root: FrameLayout
    private lateinit var sheet: ActionSheet
    private lateinit var quick: QuickPanel
    private lateinit var widgetHost: io.github.prop4n.relauncher.widgets.HomeWidgetHost
    private lateinit var widgetSlots: io.github.prop4n.relauncher.widgets.WidgetSlots
    private lateinit var widgetPicker: io.github.prop4n.relauncher.widgets.WidgetPicker
    private lateinit var widgetResizer: io.github.prop4n.relauncher.widgets.WidgetResizer
    private lateinit var stackEditor: io.github.prop4n.relauncher.widgets.StackEditor
    private lateinit var defaultPrompt: DefaultHomePrompt
    private lateinit var updater: io.github.prop4n.relauncher.update.Updater

    /** A release waiting for the user to let reLauncher install apps. */
    private var pendingRelease: io.github.prop4n.relauncher.update.Release? = null

    /** Not now, for as long as the launcher runs. */
    private var defaultDeferred = false
    private val widgetManager by lazy { android.appwidget.AppWidgetManager.getInstance(this) }
    private val widgetViews = mutableMapOf<Int, io.github.prop4n.relauncher.widgets.HeldWidgetView>()

    /** A widget being added, waiting for the user to allow or configure it. */
    private var pendingWidget: Pair<Int, android.appwidget.AppWidgetProviderInfo>? = null

    /** The stack the widget being added joins, by one of its widgets; null for a stack of its own. */
    private var pendingStack: Int? = null
    private lateinit var shortcuts: Shortcuts
    private lateinit var media: MediaWatcher

    /** The app whose row is the player, to know when the list itself must change. */
    private var playingPackage: String? = null

    /** Media is followed only while the home screen is in front. */
    private var resumed = false
    private lateinit var search: SearchLayer
    private lateinit var settings: SettingsLayer

    private var sections: Map<Char, List<App>> = emptyMap()
    private var mode: Mode = Mode.Pinned
    private var bars: Insets = Insets.NONE
    private var editing = false
    private var editBar: LinearLayout? = null

    /** The blocks shown right now, in order, which arranging moves around. */
    private var shownBlocks: MutableList<Block> = mutableListOf()
    private lateinit var layoutStore: PreferenceStore
    private var presetApplied: FavoritesPosition? = null
    private lateinit var dragHelper: ItemTouchHelper
    private var wallpaper = WallpaperLook(null, false)
    private val wallpaperListener = WallpaperManager.OnColorsChangedListener { _, _ ->
        wallpaper = WallpaperReader.read(this)
        applyPrefs()
    }

    private val words by lazy { io.github.prop4n.relauncher.notifications.ResourceWords(this) }

    /** Notifications and the passing minutes both change the lines under the apps. */
    private val notificationsListener = NotificationStore.Listener { adapter.notifyDataSetChanged() }
    private val minuteTick = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            adapter.notifyDataSetChanged()
            refreshGlance()
        }
    }

    // The swipe that opens search.
    private var downX = 0f
    private var downY = 0f
    private var mayPull = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Type.load(this)
        catalog = AppCatalog(this)
        pins = Pins(PreferenceStore(this, "home"))
        layoutStore = PreferenceStore(this, "home")
        widgetSlots = io.github.prop4n.relauncher.widgets.WidgetSlots(PreferenceStore(this, "home"))
        widgetHost = io.github.prop4n.relauncher.widgets.HomeWidgetHost(applicationContext)
        prefs = Prefs(PreferenceStore(this, "prefs"))
        icons = IconCache(this)
        shortcuts = Shortcuts(this)
        calendar = io.github.prop4n.relauncher.glance.CalendarReader(this) { loadAgenda() }
        media = MediaWatcher(this, dp(MEDIA_ART_DP), ::onMediaChanged)
        adapter = AppListAdapter(icons, ::open, ::hold)
        adapter.subtitle = ::notificationLine
        adapter.widgetView = ::widgetView
        adapter.onWidgetSized = ::sizeWidget
        adapter.playerControls = object : PlayerRow.Controls {
            override fun previous() { media.previous() }
            override fun playPause() { media.playPause() }
            override fun next() { media.next() }
        }
        wallpaper = WallpaperReader.read(this)

        list = HomeList(this).apply {
            layoutManager = LinearLayoutManager(context).apply { stackFromEnd = true }
            adapter = this@HomeActivity.adapter
            itemAnimator = null
            // A long letter fades out under the top edge instead of running into the status bar.
            clipToPadding = true
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(FADE_EDGE_DP))
            overScrollMode = View.OVER_SCROLL_NEVER
            onEmptyTap(
                longPress = ::startEditing,
                // Outside arranging, a space is just room on the wallpaper.
                isBlank = { !editing && this@HomeActivity.adapter.isSpace(getChildAdapterPosition(it)) },
                tap = ::showPinned,
            )
            addOnItemTouchListener(RowSwipe(this, { !editing && this@HomeActivity.adapter.appAt(it) != null }) { row, position ->
                this@HomeActivity.adapter.appAt(position)?.let { showQuick(it, row) }
            })
        }
        dragHelper = ItemTouchHelper(ReorderCallback()).also { it.attachToRecyclerView(list) }
        adapter.onStartDrag = { dragHelper.startDrag(it) }
        clock = clockBlock()
        adapter.clockView = clock
        adapter.onRemoveSpace = ::removeSpace
        // Spaces take whatever height the other blocks leave, worked out after each layout.
        list.viewTreeObserver.addOnGlobalLayoutListener { fitSpaces() }
        wave = WaveIndexView(this).also { it.listener = this }

        stage = FrameLayout(this).apply {
            background = veil
            addView(list, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(wave, FrameLayout.LayoutParams(dp(WAVE_WIDTH_DP), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        }
        root = FrameLayout(this).apply {
            addView(stage, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            // Taps and long-presses that reach the root landed on bare wallpaper.
            setOnClickListener { showPinned() }
            setOnLongClickListener {
                startEditing()
                true
            }
        }
        root.onSystemBars { insets ->
            bars = insets
            fitList()
            wave.setBottomInset(insets.bottom)
        }
        setContentView(root)
        search = SearchLayer(root, icons, ::open, ::hold, ::stepBack)
        sheet = ActionSheet(root)
        quick = QuickPanel(root)
        widgetPicker = io.github.prop4n.relauncher.widgets.WidgetPicker(root)
        widgetResizer = io.github.prop4n.relauncher.widgets.WidgetResizer(root)
        stackEditor = io.github.prop4n.relauncher.widgets.StackEditor(root)
        defaultPrompt = DefaultHomePrompt(root)
        updater = io.github.prop4n.relauncher.update.Updater(this)
        if (intent?.action == io.github.prop4n.relauncher.update.Updater.ACTION_SHOW_UPDATE) root.post { checkUpdatesNow() }
        settings = SettingsLayer(root, stage, prefs, ::look, { wallpaper }, ::applyPrefs, ::requestCalendar, ::checkUpdatesNow)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            WallpaperManager.getInstance(this).addOnColorsChangedListener(wallpaperListener, Handler(Looper.getMainLooper()))
        }
        catalog.start { apps ->
            search.apps = apps
            sections = Sections.group(apps) { it.label }
            wave.setLetters(sections.keys.toList())
            render()
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            WallpaperManager.getInstance(this).removeOnColorsChangedListener(wallpaperListener)
        }
        catalog.stop()
        icons.close()
        shortcuts.close()
        updater.close()
        media.close()
        widgetPicker.close()
        calendar.close()
        super.onDestroy()
    }

    /** Coming back from an app, the home screen settles in rather than popping up. */
    override fun onRestart() {
        super.onRestart()
        if (search.isOpen || settings.isOpen) return
        stage.alpha = 0f
        stage.translationY = dp(ARRIVE_DP).toFloat()
        stage.animate().alpha(1f).translationY(0f).setDuration(ARRIVE_MS)
            .setInterpolator(android.view.animation.DecelerateInterpolator(2f)).start()
    }

    override fun onResume() {
        super.onResume()
        NotificationStore.addListener(notificationsListener)
        registerReceiver(minuteTick, android.content.IntentFilter(Intent.ACTION_TIME_TICK))
        resumed = true
        offerDefaultHome()
        pendingRelease?.takeIf { updater.mayInstall() }?.let {
            pendingRelease = null
            installUpdate(it)
        }
        lookForUpdates()
        registerReceiver(batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        calendar.watch()
        loadAgenda()
        applyPrefs()
        settings.refresh()
    }

    override fun onPause() {
        NotificationStore.removeListener(notificationsListener)
        unregisterReceiver(minuteTick)
        resumed = false
        unregisterReceiver(batteryReceiver)
        calendar.unwatch()
        media.stop()
        super.onPause()
    }

    /** "2 new · 7 min" under an app, or nothing when it has no notifications or they are turned off. */
    private fun notificationLine(app: App): String? {
        if (!prefs.showNotifications) return null
        val summary = NotificationStore.summaries["${app.profile}/${app.component.packageName}"] ?: return null
        return Notifications.describe(summary, System.currentTimeMillis(), prefs.notificationContent, words)
    }

    override fun onStop() {
        super.onStop()
        widgetHost.stopListening()
        widgetPicker.dismiss()
        widgetResizer.finish()
        stackEditor.dismiss()
        // Coming back to the launcher always starts from the pinned apps.
        sheet.dismiss()
        search.close(animated = false)
        settings.close(animated = false)
        stopEditing()
        if (mode != Mode.Pinned) {
            mode = Mode.Pinned
            render()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == io.github.prop4n.relauncher.update.Updater.ACTION_SHOW_UPDATE) {
            checkUpdatesNow()
            return
        }
        sheet.dismiss()
        search.close()
        settings.close()
        showPinned()
    }

    @Deprecated("The launcher has nowhere to go back to; back steps out of whatever is open.")
    override fun onBackPressed() {
        when {
            sheet.isShowing -> sheet.dismiss()
            quick.isShowing -> quick.dismiss()
            widgetPicker.isShowing -> widgetPicker.dismiss()
            defaultPrompt.isShowing -> {
                defaultPrompt.dismiss()
                defaultDeferred = true
            }
            widgetResizer.isActive -> widgetResizer.finish()
            stackEditor.isShowing -> stackEditor.dismiss()
            editing -> stopEditing()
            settings.isOpen -> if (!settings.back()) settings.close()
            search.isOpen -> search.close()
            else -> showPinned()
        }
    }

    /**
     * The search swipe, down or up as chosen, anywhere but on the wave. The list keeps the
     * gesture while it still has something to scroll in that direction.
     */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (search.isOpen || sheet.isShowing || quick.isShowing || widgetPicker.isShowing || widgetResizer.isActive || stackEditor.isShowing || settings.isOpen || editing) return super.dispatchTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                mayPull = event.x < root.width - dp(WAVE_RAIL_DP)
            }
            MotionEvent.ACTION_MOVE -> if (mayPull) {
                val down = prefs.searchGesture == SearchGesture.SWIPE_DOWN
                val travel = if (down) event.y - downY else downY - event.y
                val sideways = abs(event.x - downX)
                val listCanScroll = list.canScrollVertically(if (down) -1 else 1)
                when {
                    travel > dp(PULL_DP) && travel > 2 * sideways && !listCanScroll -> {
                        mayPull = false
                        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
                        super.dispatchTouchEvent(cancel)
                        cancel.recycle()
                        search.open()
                        return true
                    }
                    travel < -dp(PULL_DP) || sideways > dp(PULL_DP) -> mayPull = false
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

    private fun look(): Look = Look.resolve(prefs.textTone, prefs.theme, wallpaper)

    /** Reads every preference back and restyles the screen; called live from the settings. */
    private fun applyPrefs() {
        if (resumed) syncMedia()
        val look = look()
        icons.look = IconLook(prefs.iconStyle, look.palette.accent, look.palette.onAccent, prefs.iconShape, prefs.iconFill, look.ink.text, prefs.iconPack)
        val rowHeight = dp(prefs.rowHeightDp)
        val iconGap = dp(prefs.iconGapDp)
        adapter.restyle(look.ink, prefs.labelSize.sp, prefs.showIcons, look.palette.highlight, rowHeight, iconGap)
        adapter.restylePlayer(prefs.playerStyle, look.palette.panel)
        search.setLook(look.palette, prefs.labelSize.sp, prefs.showIcons, rowHeight, iconGap)
        // The clock sits in the list, whose rows carry an inner margin: it takes the same one.
        clock.setPadding(dp(ROW_INSET_DP), 0, dp(ROW_INSET_DP), 0)
        applyPreset()
        wave.ink = look.ink
        wave.haptics = prefs.waveHaptics
        veil.set(look.ink, prefs.veil / 100f)
        clockTime.configure(prefs.clockStyle, prefs.clockLayout, prefs.clockSize, prefs.clockWeight(prefs.clockStyle), look.ink)
        clockDate.onWallpaper(look.ink, muted = true)
        clockDate.visibility = if (prefs.showDate) View.VISIBLE else View.GONE
        eventLine.onWallpaper(look.ink, muted = true)
        batteryLine.onWallpaper(look.ink, muted = true)
        if (prefs.agendaRange != shownRange) loadAgenda() else refreshGlance()
        wave.visibility = if (prefs.showWave && !editing) View.VISIBLE else View.GONE
        applyStatusBar(look.ink)
        render()
    }

    /** The rows to show now: the arranged home screen, or the apps of a letter. */
    private fun currentItems(): List<AppListAdapter.Item> = when (val current = mode) {
        Mode.Pinned -> homeItems()
        is Mode.Letter -> listOf(AppListAdapter.Item.Heading(current.letter)) +
            sections[current.letter].orEmpty().map { AppListAdapter.Item.Entry(it) }
    }

    /** The blocks of the home screen as last arranged, kept in step with what exists now. */
    private fun arrangedBlocks(): List<Block> {
        val stacks = liveStacks().map { it.ids }
        val pinned = pins.keys.filter { catalog.find(it) != null }
        val saved = HomeLayout.decode(layoutStore.get(LAYOUT_KEY))
        return HomeLayout.arrange(saved, pinned, stacks, prefs.favoritesPosition)
    }

    /** Widget stacks whose widgets still exist. */
    private fun liveStacks() = widgetSlots.slots
        .map { slot -> slot.copy(ids = slot.ids.filter { widgetManager.getAppWidgetInfo(it) != null }) }
        .filter { it.ids.isNotEmpty() }

    /**
     * The home screen in the user's order. While arranging, every block is shown as it is and can
     * be moved; otherwise the player joins the apps where the settings put it: in its app's row,
     * before the first app, or after the last.
     */
    private fun homeItems(): List<AppListAdapter.Item> {
        val heights = liveStacks().associate { it.ids to it.heightDp }
        shownBlocks = arrangedBlocks().filter { it != Block.Clock || prefs.showClock }.toMutableList()
        val apps = shownBlocks.filterIsInstance<Block.App>().mapNotNull { catalog.find(it.key) }
        val player = if (editing) null else playingApp()
        val composed = PlayerLayout.compose(apps, player, prefs.playerPosition)
        var before: Slot<App>? = null
        var after: Slot<App>? = null
        val aligned = when {
            composed.size == apps.size -> composed
            prefs.playerPosition == PlayerPosition.BOTTOM -> composed.dropLast(1).also { after = composed.last() }
            else -> composed.drop(1).also { before = composed.first() }
        }
        fun item(slot: Slot<App>) = when (slot) {
            is Slot.AppSlot -> AppListAdapter.Item.Entry(slot.app)
            is Slot.PlayerSlot -> AppListAdapter.Item.Player(slot.app)
        }
        val firstApp = shownBlocks.indexOfFirst { it is Block.App }
        val lastApp = shownBlocks.indexOfLast { it is Block.App }
        var next = 0
        var spaces = 0
        val items = mutableListOf<AppListAdapter.Item>()
        shownBlocks.forEachIndexed { index, block ->
            when (block) {
                Block.Clock -> items += AppListAdapter.Item.Clock
                Block.Space -> items += AppListAdapter.Item.Space(spaces++)
                is Block.Stack -> items += AppListAdapter.Item.Stack(
                    block.ids,
                    heights[block.ids] ?: io.github.prop4n.relauncher.widgets.WidgetSlots.MIN_HEIGHT_DP,
                )
                is Block.App -> {
                    if (index == firstApp) before?.let { items += item(it) }
                    aligned.getOrNull(next++)?.let { items += item(it) }
                    if (index == lastApp) after?.let { items += item(it) }
                }
            }
        }
        if (firstApp < 0) {
            listOfNotNull(before, after).forEach { items += item(it) }
            if (!editing && player == null) items += AppListAdapter.Item.Hint(getString(R.string.hint_empty))
        }
        return items
    }

    private fun render() {
        val items = currentItems()
        fitList()
        adapter.submit(items)
        list.scrollToPosition(0)
    }

    /**
     * Spaces share the height the other blocks leave, so whatever follows a space is pushed down.
     * When the blocks fill the screen, spaces take nothing and the list scrolls.
     */
    private fun fitSpaces() {
        if (mode != Mode.Pinned || editing) return
        val count = adapter.spaceCount
        if (count == 0) return
        if (list.childCount < adapter.itemCount) {
            adapter.spaceHeight = 0
            return
        }
        var used = 0
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            if (adapter.isSpace(list.getChildAdapterPosition(child))) continue
            val params = child.layoutParams as ViewGroup.MarginLayoutParams
            used += child.height + params.topMargin + params.bottomMargin
        }
        val free = list.height - list.paddingTop - list.paddingBottom - used
        adapter.spaceHeight = (free / count).coerceAtLeast(0)
    }

    /** A new favorites position sets the spaces for it, keeping the order of everything else. */
    private fun applyPreset() {
        val position = prefs.favoritesPosition
        val before = presetApplied
        presetApplied = position
        if (before == null || before == position) return
        saveLayout(HomeLayout.preset(arrangedBlocks(), position))
    }

    private fun saveLayout(blocks: List<Block>) = layoutStore.put(LAYOUT_KEY, HomeLayout.encode(blocks))

    /**
     * The pinned apps take only the height they need, at the top, middle or bottom of the space
     * under the clock. A letter takes the whole height while the clock steps aside.
     */
    private fun fitList() {
        val params = list.layoutParams as FrameLayout.LayoutParams
        val manager = list.layoutManager as LinearLayoutManager
        // Rows carry an inner margin, so the list starts that much earlier and icons line up with the clock.
        val start = dp((prefs.sideMarginDp - ROW_INSET_DP).coerceAtLeast(0))
        val end = if (prefs.showWave) dp(LIST_END_DP) else dp(prefs.sideMarginDp)
        if (mode == Mode.Pinned) {
            // The home screen takes the full height; spaces decide where its blocks sit.
            params.height = ViewGroup.LayoutParams.MATCH_PARENT
            params.gravity = Gravity.TOP
            params.topMargin = bars.top + dp(prefs.topSpaceDp + HOME_TOP_DP)
            params.bottomMargin = bars.bottom + dp(if (editing) EDIT_BAR_ROOM_DP else HOME_BOTTOM_DP)
            list.setPadding(start, 0, end, 0)
            manager.stackFromEnd = false
        } else {
            params.height = ViewGroup.LayoutParams.MATCH_PARENT
            params.gravity = Gravity.TOP
            params.topMargin = 0
            params.bottomMargin = 0
            list.setPadding(start, bars.top + dp(LETTER_TOP_DP), end, bars.bottom + dp(20))
            manager.stackFromEnd = true
        }
        list.layoutParams = params
    }

    /**
     * The status bar can be hidden on the home screen; a swipe from the top edge brings it back
     * for a few seconds. Its icons follow the tone of the text on the wallpaper.
     */
    private fun applyStatusBar(ink: WallpaperInk) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = ink == WallpaperInk.DARK
        if (prefs.showStatusBar) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    /** While search is open the home screen fades out entirely, so nothing shows through it. */
    private fun stepBack(searching: Boolean) {
        val homeAlpha = if (searching) 0f else 1f
        list.animate().alpha(homeAlpha).setDuration(CLOCK_FADE_MS).start()
        wave.animate().alpha(homeAlpha).setDuration(CLOCK_FADE_MS).start()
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

    private fun glanceLine() = android.widget.TextView(this).apply {
        typeface = Type.regular
        textSize = GLANCE_SP
        letterSpacing = DATE_TRACKING
        setSingleLine()
        ellipsize = android.text.TextUtils.TruncateAt.END
        setPadding(dp(2), dp(GLANCE_GAP_DP), 0, 0)
        visibility = View.GONE
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    private fun widgetView(id: Int): View? {
        widgetViews[id]?.let { return it }
        val info = widgetManager.getAppWidgetInfo(id) ?: return null
        val view = widgetHost.createView(applicationContext, id, info) as io.github.prop4n.relauncher.widgets.HeldWidgetView
        view.onHold = { holdWidget(id) }
        widgetViews[id] = view
        return view
    }

    /** Tells a widget the room it has, in dp, so it can lay itself out for it. */
    private fun sizeWidget(id: Int, widthPx: Int, heightPx: Int) {
        val view = widgetViews[id] ?: return
        val density = resources.displayMetrics.density
        val width = widthPx / density
        val height = heightPx / density
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.updateAppWidgetSize(Bundle(), listOf(android.util.SizeF(width, height)))
        } else {
            @Suppress("DEPRECATION")
            view.updateAppWidgetSize(null, width.toInt(), height.toInt(), width.toInt(), height.toInt())
        }
    }

    /**
     * Adds a widget picked from the list. Android may first ask the user to allow it, then the
     * widget may open its own setup; it lands on the home screen only once both are done.
     */
    private fun addWidget(info: android.appwidget.AppWidgetProviderInfo, into: Int? = null) {
        val id = widgetHost.allocateAppWidgetId()
        pendingWidget = id to info
        pendingStack = into
        if (widgetManager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            configureWidget(id, info)
        } else {
            val bind = Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            startActivityForResult(bind, WIDGET_BIND_REQUEST)
        }
    }

    private fun configureWidget(id: Int, info: android.appwidget.AppWidgetProviderInfo) {
        if (info.configure == null) {
            placeWidget(id, info)
            return
        }
        try {
            widgetHost.startAppWidgetConfigureActivityForResult(this, id, 0, WIDGET_CONFIGURE_REQUEST, null)
        } catch (_: RuntimeException) {
            // The setup screen could not open; the widget still works with its defaults.
            placeWidget(id, info)
        }
    }

    private fun placeWidget(id: Int, info: android.appwidget.AppWidgetProviderInfo) {
        pendingWidget = null
        val stack = pendingStack?.let(widgetSlots::stackOf)
        pendingStack = null
        if (stack != null) {
            // Joining a stack: it opens on the newcomer, at the right end.
            widgetSlots.addTo(stack.key, id)
            adapter.stackPages[stack.key] = stack.ids.size
        } else {
            widgetSlots.add(id, (info.minHeight / resources.displayMetrics.density).toInt() + WIDGET_PADDING_DP)
        }
        if (mode != Mode.Pinned) mode = Mode.Pinned
        render()
    }

    /** Every so often, coming back home, a newer release is looked for and offered. */
    private fun lookForUpdates() {
        if (!updater.canUpdate || !prefs.autoUpdates) return
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheck < io.github.prop4n.relauncher.update.Updater.CHECK_EVERY_MS) return
        prefs.lastUpdateCheck = now
        updater.check { release -> release?.let(::offerUpdate) }
    }

    /** From the settings or a notification: look now, and say so when there is nothing new. */
    private fun checkUpdatesNow() {
        if (!updater.canUpdate) {
            toast(R.string.update_dev_build)
            return
        }
        prefs.lastUpdateCheck = System.currentTimeMillis()
        updater.check { release -> if (release == null) toast(R.string.update_latest) else offerUpdate(release) }
    }

    private fun offerUpdate(release: io.github.prop4n.relauncher.update.Release) {
        updater.notify(release)
        // Once, the first time there is something worth a notification, ask to be allowed to post them.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !prefs.askedNotifications) {
            prefs.askedNotifications = true
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), NOTIFICATIONS_REQUEST)
        }
        if (settings.isOpen) settings.close()
        val version = io.github.prop4n.relauncher.update.Versions.parse(release.version)?.joinToString(".") ?: release.version
        sheet.show(getString(R.string.update_available, version), icons.get(selfApp() ?: return, dp(44)), listOf(
            ActionSheet.Action(R.drawable.ic_download, getString(R.string.update_install)) { installUpdate(release) },
            ActionSheet.Action(R.drawable.ic_close, getString(R.string.update_later)) {},
        ), look().palette)
    }

    /** reLauncher itself, as an app of the list, for its icon. */
    private fun selfApp(): App? = sections.values.asSequence().flatten().firstOrNull { it.component.packageName == packageName }

    private fun installUpdate(release: io.github.prop4n.relauncher.update.Release) {
        if (!updater.mayInstall()) {
            pendingRelease = release
            toast(R.string.update_allow_install)
            updater.askInstallPermission()
            return
        }
        toast(R.string.update_downloading)
        updater.install(release) { toast(R.string.update_failed) }
    }

    /** Opened like any app while another launcher is the home screen: offer to take its place. */
    private fun offerDefaultHome(declined: Boolean = false) {
        if (defaultDeferred || defaultPrompt.isShowing || DefaultHome.isDefault(this)) return
        root.post {
            defaultPrompt.show(look().palette, declined,
                onChoose = { DefaultHome.ask(this, DEFAULT_HOME_REQUEST) },
                onLater = { defaultDeferred = true })
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DEFAULT_HOME_REQUEST) {
            if (!DefaultHome.isDefault(this)) offerDefaultHome(declined = true)
            return
        }
        val (id, info) = pendingWidget ?: return
        when (requestCode) {
            WIDGET_BIND_REQUEST ->
                if (resultCode == RESULT_OK) configureWidget(id, info) else dropWidget(id)
            WIDGET_CONFIGURE_REQUEST ->
                if (resultCode == RESULT_OK) placeWidget(id, info) else dropWidget(id)
        }
    }

    private fun dropWidget(id: Int) {
        pendingWidget = null
        pendingStack = null
        widgetHost.deleteAppWidgetId(id)
    }

    private fun holdWidget(id: Int) {
        if (editing || settings.isOpen) return
        val info = widgetManager.getAppWidgetInfo(id)
        val label = info?.loadLabel(packageManager) ?: getString(R.string.widgets_title)
        val stack = widgetSlots.stackOf(id) ?: return
        val palette = look().palette
        sheet.show(label, null, buildList {
            add(ActionSheet.Action(R.drawable.ic_widgets, getString(R.string.stack_add)) {
                widgetPicker.show(palette) { addWidget(it, into = id) }
            })
            if (stack.ids.size > 1) {
                add(ActionSheet.Action(R.drawable.ic_drag, getString(R.string.stack_edit)) { editStack(id) })
            }
            add(ActionSheet.Action(R.drawable.ic_taller, getString(R.string.widget_resize)) { resizeWidget(id) })
            add(ActionSheet.Action(R.drawable.ic_uninstall, getString(R.string.widget_remove)) {
                removeWidget(id)
                render()
            })
        }, palette)
    }

    /** Reorder the widgets of a stack, take some out, or add one. */
    private fun editStack(anyId: Int) {
        val stack = widgetSlots.stackOf(anyId) ?: return
        var anchor = stack.ids.first()
        val entries = stack.ids.map { io.github.prop4n.relauncher.widgets.StackEditor.Entry(it, widgetManager.getAppWidgetInfo(it)) }
        stackEditor.show(
            entries,
            look().palette,
            onMove = { from, to -> widgetSlots.move(anchor, from, to) },
            onRemove = { gone ->
                removeWidget(gone)
                widgetSlots.slots.firstOrNull { slot -> stack.ids.any { it in slot.ids } }?.let { anchor = it.key }
            },
            onAdd = { widgetPicker.show(look().palette) { addWidget(it, into = anchor) } },
            onClose = {
                adapter.stackPages.remove(stack.key)
                render()
            },
        )
    }

    private fun removeWidget(id: Int) {
        widgetSlots.remove(id)
        widgetViews.remove(id)
        widgetHost.deleteAppWidgetId(id)
    }

    /** Drag the handle under the widget to give it the height you want. */
    private fun resizeWidget(id: Int) {
        var parent = widgetViews[id]?.parent
        while (parent != null && parent !is io.github.prop4n.relauncher.widgets.WidgetStackView) parent = parent.parent
        val stackView = parent as? io.github.prop4n.relauncher.widgets.WidgetStackView ?: return
        val density = resources.displayMetrics.density
        widgetResizer.start(
            stackView.pagesView,
            look().palette,
            minPx = (io.github.prop4n.relauncher.widgets.WidgetSlots.MIN_HEIGHT_DP * density).toInt(),
            maxPx = (io.github.prop4n.relauncher.widgets.WidgetSlots.MAX_HEIGHT_DP * density).toInt(),
            onResize = { height -> stackView.setPageHeight(height) },
            onDone = { height ->
                widgetSlots.setHeight(id, (height / density).toInt())
                render()
            },
        )
    }

    /** Opens a system screen from the clock, if this phone has one for it. */
    private fun launch(intent: Intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: android.content.ActivityNotFoundException) {
            toast(R.string.nothing_to_open)
        }
    }

    private fun requestCalendar() {
        if (calendar.hasAccess()) {
            calendar.watch()
            loadAgenda()
        } else {
            requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR), CALENDAR_REQUEST)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != CALENDAR_REQUEST) return
        if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            calendar.watch()
            loadAgenda()
        } else {
            // Without the calendar there is nothing to show: turn the line back off.
            prefs.agendaRange = io.github.prop4n.relauncher.glance.AgendaRange.OFF
            settings.refresh()
            toast(R.string.agenda_needs_calendar)
        }
    }

    private fun loadAgenda() {
        val range = prefs.agendaRange
        shownRange = range
        // A whole day is read, and the range applied as the minutes pass, so an event entering
        // the range later shows without reading the calendar again.
        val ahead = if (range == io.github.prop4n.relauncher.glance.AgendaRange.OFF) 0L else DAY_MS
        calendar.load(System.currentTimeMillis(), ahead) {
            events = it
            refreshGlance()
        }
    }

    /** The next event and the battery under the date, when there is something worth saying. */
    private fun refreshGlance() {
        val now = System.currentTimeMillis()
        val endOfDay = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
        }.timeInMillis
        val horizon = io.github.prop4n.relauncher.glance.Agenda.horizon(prefs.agendaRange, now, endOfDay)
        val line = io.github.prop4n.relauncher.glance.Agenda.next(events, now, horizon)
        eventLine.text = line?.let(::describe)
        eventLine.visibility = if (line != null && prefs.showClock) View.VISIBLE else View.GONE
        eventLine.setOnClickListener {
            val event = line?.event ?: return@setOnClickListener
            val uri = android.content.ContentUris.withAppendedId(android.provider.CalendarContract.Events.CONTENT_URI, event.id)
            launch(Intent(Intent.ACTION_VIEW, uri)
                .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
                .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, event.end))
        }

        val info = battery
        val state = info?.let {
            val level = it.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val status = it.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
            io.github.prop4n.relauncher.glance.BatteryLine.state(
                level = if (level < 0) -1 else level * 100 / scale,
                plugged = it.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) != 0,
                full = status == android.os.BatteryManager.BATTERY_STATUS_FULL,
                mode = prefs.batteryMode,
            )
        }
        batteryLine.text = state?.let(::describe)
        batteryLine.visibility = if (state != null && prefs.showClock) View.VISIBLE else View.GONE
    }

    private fun describe(line: io.github.prop4n.relauncher.glance.AgendaLine): String {
        val title = line.event.title.ifEmpty { getString(R.string.agenda_untitled) }
        val time = android.text.format.DateFormat.getTimeFormat(this)
        return when (line) {
            is io.github.prop4n.relauncher.glance.AgendaLine.Now -> getString(R.string.agenda_now, title)
            is io.github.prop4n.relauncher.glance.AgendaLine.Soon -> getString(R.string.agenda_soon, line.minutes, title)
            is io.github.prop4n.relauncher.glance.AgendaLine.Later -> getString(R.string.agenda_at, time.format(java.util.Date(line.event.begin)), title)
            is io.github.prop4n.relauncher.glance.AgendaLine.Until -> getString(R.string.agenda_until, time.format(java.util.Date(line.event.end)), title)
        }
    }

    private fun describe(state: io.github.prop4n.relauncher.glance.BatteryState): String = when (state) {
        is io.github.prop4n.relauncher.glance.BatteryState.Charging -> getString(R.string.battery_charging, state.level)
        is io.github.prop4n.relauncher.glance.BatteryState.Charged -> getString(R.string.battery_charged)
        is io.github.prop4n.relauncher.glance.BatteryState.Low -> getString(R.string.battery_low, state.level)
        is io.github.prop4n.relauncher.glance.BatteryState.Level -> getString(R.string.battery_level, state.level)
    }

    /** Follows the music only while the home screen is in front and the player is wanted. */
    private fun syncMedia() {
        if (prefs.showMediaPlayer) media.start() else media.stop()
        onMediaChanged()
    }

    private fun onMediaChanged() {
        val track = media.current?.takeIf { prefs.showMediaPlayer }
        adapter.nowPlaying = track
        val moved = track?.packageName != playingPackage
        playingPackage = track?.packageName
        if (moved && mode == Mode.Pinned && !editing) renderChanges() else adapter.notifyDataSetChanged()
    }

    /**
     * Shows the player coming or going: it fades while the favorites slide to make room or close
     * the gap. The list runs without an item animator the rest of the time, so letters switch at once.
     */
    private fun renderChanges() {
        list.itemAnimator = DefaultItemAnimator().apply {
            addDuration = PLAYER_FADE_MS
            removeDuration = PLAYER_FADE_MS
            moveDuration = PLAYER_SLIDE_MS
            changeDuration = PLAYER_FADE_MS
        }
        adapter.submitChanges(currentItems())
        // The animations start on the next frame; once they are done, the list goes back to instant changes.
        list.postDelayed({
            list.itemAnimator?.isRunning {
                if (!editing) list.itemAnimator = null
            }
        }, PLAYER_FADE_MS + PLAYER_SLIDE_MS)
    }

    private fun playingApp(): App? {
        val pkg = playingPackage ?: return null
        val me = Process.myUserHandle()
        return sections.values.asSequence().flatten().firstOrNull { it.component.packageName == pkg && it.user == me }
    }

    /** Swiping an app to the right shows what it has waiting and its shortcuts. */
    private fun showQuick(app: App, row: View) {
        val waiting = NotificationStore.forApp("${app.profile}/${app.component.packageName}")
        shortcuts.load(app, dp(QUICK_ICON_DP)) { found ->
            if (quick.isShowing || sheet.isShowing || settings.isOpen || !row.isAttachedToWindow) return@load
            val content = QuickPanel.Content(
                notifications = waiting,
                shortcuts = found,
                onNotification = { if (!NotificationStore.open(it)) catalog.launch(app, row.boundsOnScreen()) },
                onShortcut = { shortcut, view -> shortcuts.launch(shortcut, view.boundsOnScreen()) },
            )
            quick.show(row, list.paddingStart, content, look().palette)
        }
    }

    private fun hold(app: App, row: View) {
        // From search, the keyboard would cover the sheet.
        if (search.isOpen) search.hideKeyboard()
        val pinned = app.key in pins
        val actions = buildList {
            if (pinned) {
                add(ActionSheet.Action(R.drawable.ic_pin, getString(R.string.action_unpin)) {
                    pins.unpin(app.key)
                    render()
                })
            } else {
                add(ActionSheet.Action(R.drawable.ic_pin, getString(R.string.action_pin)) {
                    if (pins.pin(app.key)) welcomePinned(app.key) else toast(R.string.home_full)
                })
            }
            if (pinned && pins.keys.size > 1) {
                add(ActionSheet.Action(R.drawable.ic_drag, getString(R.string.action_edit_home)) { startEditing() })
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
        sheet.show(app.label, icons.get(app, dp(44)), actions, look().palette)
    }

    /**
     * After pinning from a letter or from search, go home and greet the new row: it springs into
     * place with a flash of light and a confirming tick, so you see where it landed.
     */
    private fun welcomePinned(key: String) {
        if (search.isOpen) search.close()
        mode = Mode.Pinned
        render()
        list.alpha = 1f
        list.post {
            val position = adapter.positionOfApp(key)
            val row = list.findViewHolderForAdapterPosition(position)?.itemView ?: return@post
            row.scaleX = WELCOME_START_SCALE
            row.scaleY = WELCOME_START_SCALE
            row.alpha = 0f
            row.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(WELCOME_MS)
                .setInterpolator(android.view.animation.OvershootInterpolator(WELCOME_OVERSHOOT)).start()
            row.isPressed = true
            row.postDelayed({ row.isPressed = false }, WELCOME_FLASH_MS)
            val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.view.HapticFeedbackConstants.CONFIRM
            } else {
                android.view.HapticFeedbackConstants.LONG_PRESS
            }
            row.performHapticFeedback(confirm)
        }
    }

    /**
     * Long-press on the wallpaper: the home screen is arranged in place. Every block (the clock,
     * widget stacks, apps, spaces) gets a handle; a bar offers widgets, spaces, the wallpaper and
     * the settings, and Done ends it.
     */
    private fun startEditing() {
        if (editing || settings.isOpen) return
        if (search.isOpen) search.close(animated = false)
        sheet.dismiss()
        quick.dismiss()
        mode = Mode.Pinned
        editing = true
        adapter.editing = true
        list.itemAnimator = DefaultItemAnimator()
        wave.visibility = View.GONE
        render()
        list.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        val bar = editBar ?: buildEditBar().also {
            editBar = it
            root.addView(it, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply {
                marginStart = dp(EDIT_BAR_SIDE_DP)
                marginEnd = dp(EDIT_BAR_SIDE_DP)
            })
        }
        paintEditBar(bar)
        bar.layoutParams = (bar.layoutParams as FrameLayout.LayoutParams).apply { bottomMargin = bars.bottom + dp(12) }
        bar.visibility = View.VISIBLE
        bar.alpha = 0f
        bar.translationY = dp(24).toFloat()
        bar.animate().alpha(1f).translationY(0f).setDuration(CLOCK_FADE_MS).start()
    }

    private fun stopEditing() {
        if (!editing) return
        editing = false
        adapter.editing = false
        list.itemAnimator = null
        wave.visibility = if (prefs.showWave) View.VISIBLE else View.GONE
        editBar?.let { bar ->
            bar.animate().alpha(0f).translationY(dp(24).toFloat()).setDuration(CLOCK_FADE_MS)
                .withEndAction { bar.visibility = View.GONE }.start()
        }
        render()
    }

    /** Saves the order shown while arranging; a hidden clock keeps its place. */
    private fun saveShownBlocks() {
        val full = shownBlocks.toMutableList()
        if (!prefs.showClock) {
            val at = arrangedBlocks().indexOf(Block.Clock).coerceIn(0, full.size)
            full.add(at, Block.Clock)
        }
        saveLayout(full)
    }

    private fun addSpace() {
        if (shownBlocks.count { it == Block.Space } >= HomeLayout.MAX_SPACES) {
            toast(R.string.edit_spaces_full)
            return
        }
        shownBlocks.add(Block.Space)
        saveShownBlocks()
        render()
    }

    private fun removeSpace(position: Int) {
        if (shownBlocks.getOrNull(position) != Block.Space) return
        shownBlocks.removeAt(position)
        saveShownBlocks()
        render()
    }

    /** Widgets, a space, the wallpaper and the settings, then Done. */
    private fun buildEditBar(): LinearLayout = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(8), dp(8), dp(8))
        isClickable = true
        val actions = listOf<Triple<Int, Int, () -> Unit>>(
            Triple(R.drawable.ic_widgets, R.string.edit_widgets) { widgetPicker.show(look().palette, ::addWidget) },
            Triple(R.drawable.ic_layout, R.string.edit_space) { addSpace() },
            Triple(R.drawable.ic_wallpaper, R.string.action_wallpaper) {
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.action_wallpaper)))
            },
            Triple(R.drawable.ic_tune, R.string.action_settings) {
                stopEditing()
                settings.open()
            },
        )
        actions.forEach { (icon, label, run) ->
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(4))
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(io.github.prop4n.relauncher.ui.Ink.PRESSED),
                    null,
                    android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = dp(18).toFloat()
                        setColor(io.github.prop4n.relauncher.ui.Ink.TEXT)
                    },
                )
                setOnClickListener { run() }
                addView(android.widget.ImageView(context).apply {
                    setImageResource(icon)
                    setColorFilter(io.github.prop4n.relauncher.ui.Ink.TEXT)
                }, LinearLayout.LayoutParams(dp(22), dp(22)))
                addView(android.widget.TextView(context).apply {
                    setText(label)
                    textSize = 11f
                    typeface = Type.medium
                    setTextColor(io.github.prop4n.relauncher.ui.Ink.TEXT_MUTED)
                    setPadding(0, dp(4), 0, 0)
                })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        addView(android.widget.TextView(context).apply {
            setText(R.string.done)
            textSize = 15f
            typeface = Type.medium
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(12), dp(22), dp(12))
            tag = EDIT_BAR_DONE
            setOnClickListener { stopEditing() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(6)
        })
    }

    /** The bar takes the theme's panel and accent, which change with the wallpaper. */
    private fun paintEditBar(bar: LinearLayout) {
        val palette = look().palette
        bar.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = dp(28).toFloat()
            setColor(palette.panel)
        }
        bar.findViewWithTag<android.widget.TextView>(EDIT_BAR_DONE)?.apply {
            setTextColor(palette.onAccent)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(palette.accent)
            }
        }
    }

    /** Drags any block up and down while arranging; every drop is saved at once. */
    private inner class ReorderCallback : ItemTouchHelper.Callback() {

        override fun getMovementFlags(recyclerView: RecyclerView, holder: RecyclerView.ViewHolder): Int =
            if (editing && adapter.isMovable(holder.bindingAdapterPosition)) {
                makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0)
            } else {
                0
            }

        override fun onMove(recyclerView: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder): Boolean {
            val a = from.bindingAdapterPosition
            val b = to.bindingAdapterPosition
            adapter.move(a, b)
            shownBlocks = HomeLayout.move(shownBlocks, a, b).toMutableList()
            from.itemView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            return true
        }

        override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun isLongPressDragEnabled() = editing

        override fun onSelectedChanged(holder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(holder, actionState)
            if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
                holder.itemView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                holder.itemView.animate().scaleX(LIFT_SCALE).scaleY(LIFT_SCALE).setDuration(LIFT_MS).start()
            }
        }

        override fun clearView(recyclerView: RecyclerView, holder: RecyclerView.ViewHolder) {
            super.clearView(recyclerView, holder)
            holder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(LIFT_MS).start()
            if (editing) saveShownBlocks()
        }
    }

    private fun clockBlock(): LinearLayout {
        clockTime = ClockFace(this)
        clockDate = TextClock(this).apply {
            val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
            format12Hour = pattern
            format24Hour = pattern
            typeface = Type.medium
            textSize = DATE_SP
            letterSpacing = DATE_TRACKING
            setPadding(dp(2), 0, 0, 0)
        }
        eventLine = glanceLine()
        batteryLine = glanceLine()
        clockTime.setOnClickListener { launch(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)) }
        clockDate.setOnClickListener {
            val today = android.provider.CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                .appendPath(System.currentTimeMillis().toString()).build()
            launch(Intent(Intent.ACTION_VIEW, today))
        }
        batteryLine.setOnClickListener { launch(Intent(Intent.ACTION_POWER_USAGE_SUMMARY)) }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(clockTime)
            addView(clockDate)
            addView(eventLine)
            addView(batteryLine)
        }
    }

    private fun View.boundsOnScreen(): Rect {
        val location = IntArray(2).also(::getLocationOnScreen)
        return Rect(location[0], location[1], location[0] + width, location[1] + height)
    }

    private fun toast(res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

    private companion object {
        const val QUICK_ICON_DP = 28
        const val ARRIVE_DP = 14
        const val DATE_SP = 16f
        const val GLANCE_SP = 15f
        const val GLANCE_GAP_DP = 3
        const val CALENDAR_REQUEST = 7
        const val DEFAULT_HOME_REQUEST = 10
        const val NOTIFICATIONS_REQUEST = 11
        const val WIDGET_BIND_REQUEST = 8
        const val WIDGET_CONFIGURE_REQUEST = 9
        const val WIDGET_PADDING_DP = 16
        const val DAY_MS = 24 * 60 * 60_000L
        const val DATE_TRACKING = 0.01f
        const val ARRIVE_MS = 320L
        const val MEDIA_ART_DP = 56
        const val PLAYER_FADE_MS = 240L
        const val PLAYER_SLIDE_MS = 320L
        const val ROW_INSET_DP = 8
        const val LETTER_TOP_DP = 20
        const val LIST_END_DP = 92
        const val WAVE_WIDTH_DP = 150
        const val WAVE_RAIL_DP = 40
        const val PULL_DP = 56
        const val FADE_EDGE_DP = 56
        const val CLOCK_FADE_MS = 180L
        const val HOME_TOP_DP = 24
        const val HOME_BOTTOM_DP = 20
        const val EDIT_BAR_ROOM_DP = 110
        const val EDIT_BAR_SIDE_DP = 12
        const val LAYOUT_KEY = "layout"
        const val EDIT_BAR_DONE = "done"
        const val LIFT_SCALE = 1.04f
        const val LIFT_MS = 120L
        const val WELCOME_START_SCALE = 0.7f
        const val WELCOME_MS = 460L
        const val WELCOME_OVERSHOOT = 2.2f
        const val WELCOME_FLASH_MS = 380L
        const val FADE_OUT_MS = 90L
        const val FADE_IN_MS = 170L
    }
}
