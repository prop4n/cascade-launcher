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

    private var items: List<Item> = emptyList()
    private var ink = WallpaperInk.LIGHT
    private var labelSp = DEFAULT_LABEL_SP
    private var showIcons = true
    private var highlight = 0

    /** Applies the user's look to every row. */
    fun restyle(ink: WallpaperInk, labelSp: Float, showIcons: Boolean, highlight: Int) {
        this.ink = ink
        this.labelSp = labelSp
        this.showIcons = showIcons
        this.highlight = highlight
        notifyDataSetChanged()
    }

    fun submit(newItems: List<Item>) {
        items = newItems
        notifyDataSetChanged()
    }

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
            is Item.Entry -> (holder.itemView as EntryRow).bind(item.app, item.highlighted)
        }
    }

    private inner class EntryRow(context: android.content.Context) : LinearLayout(context) {

        private val iconSize = context.dp(ICON_DP)
        private val icon = ImageView(context)
        private val label = TextView(context).apply {
            typeface = Type.medium
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        }

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = context.dp(ROW_DP)
            // Every row keeps the same inner margin, so a highlighted row lines up with the others.
            setPadding(context.dp(ROW_INSET_DP), 0, context.dp(ROW_INSET_DP), 0)
            addView(icon, LayoutParams(iconSize, iconSize).apply { marginEnd = context.dp(18) })
            addView(label, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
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

        fun bind(app: App, highlighted: Boolean) {
            val radius = context.dp(18).toFloat()
            val mask = GradientDrawable().apply { cornerRadius = radius; setColor(Ink.TEXT) }
            val fill = if (highlighted) GradientDrawable().apply { cornerRadius = radius; setColor(highlight) } else null
            background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), fill, mask)
            label.text = app.label
            label.textSize = labelSp
            label.onWallpaper(ink)
            icon.visibility = if (showIcons) VISIBLE else GONE
            boundKey = app.key
            if (showIcons) showIcon(app) else icon.setImageDrawable(null)
            setOnClickListener { onOpen(app, this) }
            setOnLongClickListener {
                onHold(app, this)
                true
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
    }
}
