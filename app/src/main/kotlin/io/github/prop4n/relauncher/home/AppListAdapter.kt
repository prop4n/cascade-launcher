package io.github.prop4n.relauncher.home

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.apps.App
import io.github.prop4n.relauncher.apps.IconCache
import io.github.prop4n.relauncher.media.NowPlaying
import io.github.prop4n.relauncher.media.PlayerStyle
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.dp
import io.github.prop4n.relauncher.ui.onWallpaper

/** The one list of the home screen: the pinned apps, or the apps of the letter under the thumb. */
class AppListAdapter(
    private val icons: IconCache,
    private val onOpen: (App, View) -> Unit,
    private val onHold: (App, View) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed interface Item {
        data class Heading(val letter: Char) : Item
        /** [highlighted] marks the row that Enter would open in search. */
        data class Entry(val app: App, val highlighted: Boolean = false) : Item
        data class Hint(val text: String) : Item
        /** The track playing from [app], with its controls. */
        data class Player(val app: App) : Item
        /** A stack of widgets, by the system's ids for them, at the height they share. */
        data class Stack(val ids: List<Int>, val heightDp: Int) : Item
        data object Clock : Item
        /** Room that grows to fill what the other blocks leave, pushing what follows down. */
        data class Space(val index: Int) : Item
    }

    /** The clock block, made by the activity and moved into whichever row shows it. */
    var clockView: View? = null

    /** The height each space takes outside arranging, worked out by the activity after layout. */
    var spaceHeight = 0
        set(value) {
            if (field == value) return
            field = value
            items.forEachIndexed { i, item -> if (item is Item.Space) notifyItemChanged(i) }
        }

    /** The view of a widget, made once by the activity and moved into whichever row shows it. */
    var widgetView: ((Int) -> View?)? = null

    /** Told a widget's size once its row is laid out, so the widget can fit its content. */
    var onWidgetSized: ((Int, Int, Int) -> Unit)? = null

    /** The page each stack shows, by the stack's first id, kept while the launcher runs. */
    val stackPages = mutableMapOf<Int, Int>()

    private var items: MutableList<Item> = mutableListOf()

    /** While true, the home screen is being arranged: every block shows a handle; taps do nothing. */
    var editing = false
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    /** The line under an app's name, such as its notifications; null shows nothing. */
    var subtitle: ((App) -> String?)? = null

    /** The track playing, drawn by the player item. */
    var nowPlaying: NowPlaying? = null

    /** What the player's buttons do. */
    var playerControls: PlayerRow.Controls? = null

    private var playerStyle = PlayerStyle.SIMPLE
    private var panel = 0

    /** Called when a row's handle is touched, to hand the row to the drag helper. */
    var onStartDrag: ((RecyclerView.ViewHolder) -> Unit)? = null
    private var ink = WallpaperInk.LIGHT
    private var labelSp = DEFAULT_LABEL_SP
    private var showIcons = true
    private var highlight = 0
    private var rowHeightPx = 0
    private var iconGapPx = 0

    /** Applies the user's look to every row. */
    fun restyle(ink: WallpaperInk, labelSp: Float, showIcons: Boolean, highlight: Int, rowHeightPx: Int, iconGapPx: Int) {
        this.ink = ink
        this.labelSp = labelSp
        this.showIcons = showIcons
        this.highlight = highlight
        this.rowHeightPx = rowHeightPx
        this.iconGapPx = iconGapPx
        notifyDataSetChanged()
    }

    fun restylePlayer(style: PlayerStyle, panel: Int) {
        playerStyle = style
        this.panel = panel
        notifyDataSetChanged()
    }

    fun submit(newItems: List<Item>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }

    /**
     * Swaps in [newItems] telling the list what came, went or moved, so an item animator can show
     * it. Used when the player comes or goes, not for whole new lists such as another letter.
     */
    fun submitChanges(newItems: List<Item>) {
        val old = items
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = newItems.size
            override fun areItemsTheSame(oldPosition: Int, newPosition: Int) = identity(old[oldPosition]) == identity(newItems[newPosition])
            override fun areContentsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition] == newItems[newPosition]
        })
        items = newItems.toMutableList()
        diff.dispatchUpdatesTo(this)
    }

    /** One player at most, so it is the same item wherever it goes; apps are themselves. */
    private fun identity(item: Item): String = when (item) {
        is Item.Heading -> "heading:${item.letter}"
        is Item.Entry -> "app:${item.app.key}"
        is Item.Hint -> "hint"
        is Item.Player -> "player"
        is Item.Stack -> "stack:${item.ids.first()}"
        Item.Clock -> "clock"
        is Item.Space -> "space:${item.index}"
    }

    fun move(from: Int, to: Int) {
        items.add(to, items.removeAt(from))
        notifyItemMoved(from, to)
    }

    fun isEntry(position: Int) = items.getOrNull(position) is Item.Entry

    val spaceCount: Int get() = items.count { it is Item.Space }

    fun isSpace(position: Int) = items.getOrNull(position) is Item.Space

    /** Where an app's row is, or -1. */
    fun positionOfApp(key: String) = items.indexOfFirst { it is Item.Entry && it.app.key == key }

    /** Called with a space's position when it is tapped while arranging, to take it away. */
    var onRemoveSpace: ((Int) -> Unit)? = null

    /** Whether the block at [position] can be dragged while arranging. */
    fun isMovable(position: Int) = when (items.getOrNull(position)) {
        is Item.Entry, is Item.Stack, Item.Clock, is Item.Space -> true
        else -> false
    }

    /** The app of a row or of the player: what a swipe or a long press acts on. */
    fun appAt(position: Int): App? = when (val item = items.getOrNull(position)) {
        is Item.Entry -> item.app
        is Item.Player -> item.app
        else -> null
    }

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = when (items[position]) {
        is Item.Heading -> HEADING
        is Item.Entry -> ENTRY
        is Item.Hint -> HINT
        is Item.Player -> PLAYER
        is Item.Stack -> WIDGET
        Item.Clock -> CLOCK
        is Item.Space -> SPACE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val context = parent.context
        val view = when (viewType) {
            HEADING -> TextView(context).apply {
                typeface = Type.light
                textSize = 56f
                includeFontPadding = false
                setPadding(0, 0, 0, context.dp(10))
            }
            HINT -> TextView(context).apply {
                typeface = Type.regular
                textSize = 15f
                setLineSpacing(context.dp(4).toFloat(), 1f)
            }
            PLAYER -> PlayerRow(context)
            WIDGET -> EditFrame(context).apply {
                content.addView(io.github.prop4n.relauncher.widgets.WidgetStackView(context))
            }
            CLOCK, SPACE -> EditFrame(context)
            else -> EntryRow(context)
        }
        view.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        return object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is Item.Heading -> (holder.itemView as TextView).apply {
                text = item.letter.toString()
                onWallpaper(ink)
            }
            is Item.Hint -> (holder.itemView as TextView).apply {
                text = item.text
                onWallpaper(ink, muted = true)
            }
            is Item.Entry -> (holder.itemView as EntryRow).bind(item.app, item.highlighted, holder)
            is Item.Player -> bindPlayer(holder.itemView as PlayerRow, item.app, position)
            is Item.Stack -> bindStack(holder.itemView as EditFrame, item, holder)
            Item.Clock -> bindClock(holder.itemView as EditFrame, holder)
            is Item.Space -> bindSpace(holder.itemView as EditFrame, holder)
        }
    }

    private fun EditFrame.arrange(holder: RecyclerView.ViewHolder, onTap: (() -> Unit)? = null) =
        setEditing(editing, ink.muted, onTap) { onStartDrag?.invoke(holder) }

    private fun bindClock(frame: EditFrame, holder: RecyclerView.ViewHolder) {
        val clock = clockView ?: return
        if (clock.parent !== frame.content) {
            (clock.parent as? ViewGroup)?.removeView(clock)
            frame.content.removeAllViews()
            frame.content.addView(clock)
        }
        frame.layoutParams = (frame.layoutParams as RecyclerView.LayoutParams).apply {
            bottomMargin = frame.context.dp(CLOCK_GAP_DP)
        }
        frame.arrange(holder)
    }

    private fun bindSpace(frame: EditFrame, holder: RecyclerView.ViewHolder) {
        if (frame.content.childCount == 0) {
            frame.content.addView(TextView(frame.context).apply {
                setText(R.string.edit_space)
                textSize = 14f
                typeface = Type.medium
                gravity = Gravity.CENTER
            }, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val label = frame.content.getChildAt(0) as TextView
        label.visibility = if (editing) View.VISIBLE else View.INVISIBLE
        label.setTextColor(ink.muted)
        frame.content.layoutParams = frame.content.layoutParams.apply {
            height = if (editing) frame.context.dp(SPACE_EDIT_DP) else spaceHeight
        }
        frame.layoutParams = (frame.layoutParams as RecyclerView.LayoutParams).apply {
            height = ViewGroup.LayoutParams.WRAP_CONTENT
            bottomMargin = if (editing) frame.context.dp(SPACE_GAP_DP) else 0
        }
        frame.arrange(holder) {
            val at = holder.bindingAdapterPosition
            if (at != RecyclerView.NO_POSITION) onRemoveSpace?.invoke(at)
        }
    }

    private fun bindStack(frame: EditFrame, item: Item.Stack, holder: RecyclerView.ViewHolder) {
        val stack = frame.content.getChildAt(0) as io.github.prop4n.relauncher.widgets.WidgetStackView
        frame.layoutParams = (frame.layoutParams as RecyclerView.LayoutParams).apply {
            height = ViewGroup.LayoutParams.WRAP_CONTENT
            bottomMargin = frame.context.dp(WIDGET_GAP_DP)
        }
        frame.arrange(holder)
        val key = item.ids.first()
        stack.widgetView = widgetView
        stack.onSized = onWidgetSized
        stack.onPage = { stackPages[key] = it }
        stack.bind(item.ids, stack.context.dp(item.heightDp), stackPages[key] ?: 0, ink.text)
    }

    private fun bindPlayer(row: PlayerRow, app: App, position: Int) {
        val track = nowPlaying ?: return
        val iconPx = row.context.dp(PLAYER_ICON_DP)
        val fallback = if (track.art == null) icons.cached(app, iconPx) else null
        if (track.art == null && fallback == null) {
            icons.load(app, iconPx) { if (items.getOrNull(position) == Item.Player(app)) notifyItemChanged(position) }
        }
        row.controls = playerControls
        row.bind(track, app.label, fallback, PlayerRow.Look(playerStyle, ink, panel, labelSp, rowHeightPx, iconGapPx, showIcons))
        row.setOnClickListener { onOpen(app, row) }
        row.setOnLongClickListener {
            onHold(app, row)
            true
        }
    }

    private inner class EntryRow(context: android.content.Context) : LinearLayout(context) {

        private val iconSize = context.dp(ICON_DP)
        private val icon = ImageView(context)
        private val handle = ImageView(context).apply {
            setImageResource(R.drawable.ic_drag)
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = context.getString(R.string.action_reorder)
        }
        private val label = TextView(context).apply {
            typeface = Type.label
            letterSpacing = LABEL_TRACKING
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        }
        private val note = TextView(context).apply {
            typeface = Type.regular
            textSize = NOTE_SP
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, context.dp(NOTE_GAP_DP), 0, 0)
            visibility = GONE
        }

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(ROW_DP)
            // Every row keeps the same inner margin, so a highlighted row lines up with the others.
            setPadding(context.dp(ROW_INSET_DP), 0, context.dp(ROW_INSET_DP), 0)
            addView(icon, LayoutParams(iconSize, iconSize).apply { marginEnd = context.dp(18) })
            addView(LinearLayout(context).apply {
                orientation = VERTICAL
                addView(label)
                addView(note)
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(handle, LayoutParams(context.dp(HANDLE_DP), context.dp(HANDLE_DP)))
        }

        /** The app this row shows now; an icon that arrives late for another app is dropped. */
        private var boundKey: String? = null

        private fun showIcon(app: App) {
            val cached = icons.cached(app, iconSize)
            icon.setImageBitmap(cached)
            if (cached != null) {
                icon.alpha = 1f
                return
            }
            icon.alpha = 0f
            icons.load(app, iconSize) { bitmap ->
                if (boundKey != app.key) return@load
                icon.setImageBitmap(bitmap)
                icon.animate().alpha(1f).setDuration(ICON_FADE_MS).start()
            }
        }

        @android.annotation.SuppressLint("ClickableViewAccessibility")
        fun bind(app: App, highlighted: Boolean, holder: RecyclerView.ViewHolder) {
            if (rowHeightPx > 0) minimumHeight = rowHeightPx
            (icon.layoutParams as LayoutParams).let {
                if (iconGapPx > 0 && it.marginEnd != iconGapPx) {
                    it.marginEnd = iconGapPx
                    icon.layoutParams = it
                }
            }
            handle.visibility = if (editing) VISIBLE else GONE
            handle.setColorFilter(ink.muted)
            handle.setOnTouchListener { _, event ->
                if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) onStartDrag?.invoke(holder)
                false
            }
            val radius = context.dp(18).toFloat()
            val mask = GradientDrawable().apply { cornerRadius = radius; setColor(Ink.TEXT) }
            val fill = if (highlighted) GradientDrawable().apply { cornerRadius = radius; setColor(highlight) } else null
            background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), fill, mask)
            label.text = app.label
            label.textSize = labelSp
            label.onWallpaper(ink)
            val line = subtitle?.invoke(app)
            note.visibility = if (line == null) GONE else VISIBLE
            note.text = line
            note.onWallpaper(ink, muted = true)
            icon.visibility = if (showIcons) VISIBLE else GONE
            boundKey = app.key
            if (showIcons) showIcon(app) else icon.setImageDrawable(null)
            setOnClickListener { if (!editing) onOpen(app, this) }
            setOnLongClickListener {
                if (!editing) onHold(app, this)
                !editing
            }
        }
    }

    private companion object {
        const val HEADING = 0
        const val ENTRY = 1
        const val HINT = 2
        const val PLAYER = 3
        const val WIDGET = 4
        const val CLOCK = 5
        const val SPACE = 6
        const val CLOCK_GAP_DP = 20
        const val SPACE_EDIT_DP = 52
        const val SPACE_GAP_DP = 8
        const val WIDGET_GAP_DP = 12
        const val PLAYER_ICON_DP = 56
        const val ICON_DP = 40
        const val ROW_DP = 60
        const val DEFAULT_LABEL_SP = 22f
        const val ICON_FADE_MS = 120L
        const val ROW_INSET_DP = 8
        const val HANDLE_DP = 44
        const val NOTE_SP = 13.5f
        const val NOTE_GAP_DP = 2
        const val LABEL_TRACKING = -0.01f
    }
}
