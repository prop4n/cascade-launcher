package io.github.prop4n.cascade.home

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.theme.applyPalette

class AppListAdapter(
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (AppEntry, View) -> Unit,
) : RecyclerView.Adapter<AppListAdapter.Holder>() {

    private var items: List<AppEntry> = emptyList()
    private var palette: Palette? = null

    fun submit(newItems: List<AppEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun setPalette(newPalette: Palette) {
        palette = newPalette
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val density = parent.resources.displayMetrics.density
        val row = TextView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (52 * density).toInt(),
            )
            gravity = Gravity.CENTER_VERTICAL
            textSize = 22f
            setSingleLine()
        }
        return Holder(row)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val entry = items[position]
        holder.label.text = entry.label
        palette?.let { holder.label.applyPalette(it) }
        holder.label.setOnClickListener { onClick(entry) }
        holder.label.setOnLongClickListener {
            onLongClick(entry, it)
            true
        }
    }

    class Holder(val label: TextView) : RecyclerView.ViewHolder(label)
}
