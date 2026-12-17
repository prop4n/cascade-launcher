package io.github.prop4n.cascade.home

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.settings.FavoritesPosition
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.applyType
import io.github.prop4n.cascade.theme.horizontalGravity

/**
 * The home screen content: the clock and the pinned apps.
 * The favorites sit at the top, middle or bottom; the clock stays on top, or leads the list
 * when the favorites are at the top.
 */
class FavoritesView(
    context: Context,
    private val icons: IconLoader,
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (AppEntry, View) -> Unit,
) : FrameLayout(context) {

    override fun hasOverlappingRendering(): Boolean = false

    private val density = resources.displayMetrics.density
    private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val headerSlot = FrameLayout(context)
    private val header = ClockHeader(context)

    init {
        addView(headerSlot, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP))
        addView(column, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        padForSystemBars()
    }

    fun submit(entries: List<AppEntry>, appearance: Appearance) {
        val margin = (appearance.sideMarginDp * density).toInt()
        val clockLeadsList = appearance.position == FavoritesPosition.TOP

        (header.parent as? ViewGroup)?.removeView(header)
        header.apply(appearance)
        headerSlot.setPadding(margin, (16 * density).toInt(), margin, 0)
        if (!clockLeadsList) headerSlot.addView(header)

        column.layoutParams = (column.layoutParams as LayoutParams).apply {
            gravity = when (appearance.position) {
                FavoritesPosition.TOP -> Gravity.TOP
                FavoritesPosition.CENTER -> Gravity.CENTER_VERTICAL
                FavoritesPosition.BOTTOM -> Gravity.BOTTOM
            }
        }
        column.setPadding(margin, (24 * density).toInt(), margin, (24 * density).toInt())
        column.removeAllViews()
        if (clockLeadsList) {
            column.addView(header)
            column.setPadding(margin, (16 * density).toInt(), margin, (24 * density).toInt())
        }

        if (entries.isEmpty()) {
            column.addView(hint(appearance))
            return
        }
        val height = (rowHeightDp(appearance, entries.size, clockLeadsList) * density).toInt()
        entries.forEach { entry ->
            column.addView(AppRow(context).apply {
                bind(entry.label, appearance, appearance.favoritesSizeSp, height, icons.load(entry, appearance))
                setOnClickListener { onClick(entry) }
                setOnLongClickListener {
                    onLongClick(entry, it)
                    true
                }
            })
        }
    }

    /** The row height, squeezed if needed so the favorites leave the swipe area free. */
    private fun rowHeightDp(appearance: Appearance, count: Int, clockLeadsList: Boolean): Int {
        val screenDp = resources.displayMetrics.heightPixels / density
        val clockDp = if (clockLeadsList && appearance.showClock) CLOCK_BLOCK_DP else 0
        val available = screenDp * FavoritesLayout.MAX_SCREEN_FRACTION - clockDp - COLUMN_PADDING_DP
        return FavoritesLayout.rowHeightDp(appearance.rowHeightDp, count, available)
    }

    private fun hint(appearance: Appearance) = TextView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = (16 * density).toInt() }
        setText(R.string.empty_hint)
        gravity = appearance.alignment.horizontalGravity()
        applyType(appearance, HINT_SIZE_SP)
        alpha = 0.75f
    }

    private companion object {
        const val HINT_SIZE_SP = 16

        /** Time at 64 sp plus the date, and the padding above and below the list. */
        const val CLOCK_BLOCK_DP = 110
        const val COLUMN_PADDING_DP = 40
    }
}
