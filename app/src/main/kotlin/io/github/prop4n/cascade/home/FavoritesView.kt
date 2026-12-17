package io.github.prop4n.cascade.home

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.theme.applyPalette

/** The pinned apps, stacked at the bottom of the screen within thumb reach. */
class FavoritesView(
    context: Context,
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (AppEntry, View) -> Unit,
) : LinearLayout(context) {

    private val density = resources.displayMetrics.density

    init {
        orientation = VERTICAL
        gravity = Gravity.BOTTOM
        setPadding((28 * density).toInt(), 0, (28 * density).toInt(), (24 * density).toInt())
        padForSystemBars()
    }

    fun submit(entries: List<AppEntry>, palette: Palette) {
        removeAllViews()
        if (entries.isEmpty()) {
            addView(row(palette).apply {
                setText(R.string.empty_hint)
                textSize = 16f
                alpha = 0.7f
            })
            return
        }
        entries.forEach { entry ->
            addView(row(palette).apply {
                text = entry.label
                textSize = 30f
                setOnClickListener { onClick(entry) }
                setOnLongClickListener {
                    onLongClick(entry, it)
                    true
                }
            })
        }
    }

    private fun row(palette: Palette) = TextView(context).apply {
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        minHeight = (52 * density).toInt()
        gravity = Gravity.CENTER_VERTICAL
        setSingleLine()
        applyPalette(palette)
    }
}
