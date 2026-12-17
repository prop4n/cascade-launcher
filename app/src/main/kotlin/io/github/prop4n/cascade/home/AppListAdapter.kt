package io.github.prop4n.cascade.home

import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.apps.AppEntry

class AppListAdapter(
    private val onClick: (AppEntry) -> Unit,
) : RecyclerView.Adapter<AppListAdapter.Holder>() {

    private var items: List<AppEntry> = emptyList()

    fun submit(newItems: List<AppEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val density = parent.resources.displayMetrics.density
        val row = TextView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (56 * density).toInt(),
            )
            gravity = Gravity.CENTER_VERTICAL
            textSize = 22f
            setPadding((24 * density).toInt(), 0, (24 * density).toInt(), 0)
            setSingleLine()
        }
        return Holder(row)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val entry = items[position]
        holder.label.text = entry.label
        holder.label.setOnClickListener { onClick(entry) }
    }

    class Holder(val label: TextView) : RecyclerView.ViewHolder(label)
}
