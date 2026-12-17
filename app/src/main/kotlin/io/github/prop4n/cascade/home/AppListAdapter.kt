package io.github.prop4n.cascade.home

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.theme.Appearance

class AppListAdapter(
    private val icons: IconLoader,
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (AppEntry, View) -> Unit,
) : RecyclerView.Adapter<AppListAdapter.Holder>() {

    private var items: List<AppEntry> = emptyList()
    private var appearance: Appearance? = null

    fun submit(newItems: List<AppEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun setAppearance(newAppearance: Appearance) {
        appearance = newAppearance
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(AppRow(parent.context))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val entry = items[position]
        val row = holder.row
        val a = appearance
        if (a != null) {
            val density = row.resources.displayMetrics.density
            val iconDp = a.iconSizeDp
            val textDp = a.drawerSizeSp * ROW_HEIGHT_PER_SP
            val height = (maxOf(textDp, (iconDp + ICON_VERTICAL_PADDING_DP).toFloat()) * density).toInt()
            row.bind(entry.label, a, a.drawerSizeSp, height, icons.load(entry, a))
        }
        row.setOnClickListener { onClick(entry) }
        row.setOnLongClickListener {
            onLongClick(entry, it)
            true
        }
    }

    class Holder(val row: AppRow) : RecyclerView.ViewHolder(row)

    private companion object {
        /** Row height as a multiple of the text size, so large text keeps its breathing room. */
        const val ROW_HEIGHT_PER_SP = 2.4f
        const val ICON_VERTICAL_PADDING_DP = 20
    }
}
