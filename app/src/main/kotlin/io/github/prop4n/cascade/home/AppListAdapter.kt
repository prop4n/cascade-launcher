package io.github.prop4n.cascade.home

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
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.App
import io.github.prop4n.cascade.apps.IconCache
import io.github.prop4n.cascade.ui.Ink
import io.github.prop4n.cascade.ui.Type
import io.github.prop4n.cascade.ui.WallpaperInk
import io.github.prop4n.cascade.ui.dp
import io.github.prop4n.cascade.ui.onWallpaper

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
    }

    private var items: MutableList<Item> = mutableListOf()

    /** While true, pinned rows show a handle and can be dragged; taps do nothing. */
    var reordering = false
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    /** The line under an app's name, such as its notifications; null shows nothing. */
    var subtitle: ((App) -> String?)? = null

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

    fun submit(newItems: List<Item>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }

    fun move(from: Int, to: Int) {
        items.add(to, items.removeAt(from))
        notifyItemMoved(from, to)
    }

    fun isEntry(position: Int) = items.getOrNull(position) is Item.Entry

    fun appAt(position: Int): App? = (items.getOrNull(position) as? Item.Entry)?.app

    override fun getItemCount() = items.size

    override fun getItemViewType(position: Int) = when (items[position]) {
        is Item.Heading -> HEADING
        is Item.Entry -> ENTRY
        is Item.Hint -> HINT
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
            typeface = Type.medium
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        }
        private val note = TextView(context).apply {
            typeface = Type.regular
            textSize = NOTE_SP
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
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
            handle.visibility = if (reordering) VISIBLE else GONE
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
            setOnClickListener { if (!reordering) onOpen(app, this) }
            setOnLongClickListener {
                if (!reordering) onHold(app, this)
                !reordering
            }
        }
    }

    private companion object {
        const val HEADING = 0
        const val ENTRY = 1
        const val HINT = 2
        const val ICON_DP = 40
        const val ROW_DP = 60
        const val DEFAULT_LABEL_SP = 22f
        const val ICON_FADE_MS = 120L
        const val ROW_INSET_DP = 8
        const val HANDLE_DP = 44
        const val NOTE_SP = 14f
    }
}
