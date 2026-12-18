package io.github.prop4n.relauncher.widgets

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.relauncher.ui.ColorMath
import io.github.prop4n.relauncher.ui.dp

/**
 * A stack of widgets, one at a time, swiped through sideways; dots under it tell where you are.
 * The widgets' views belong to the activity and are moved into whichever page shows them.
 */
class WidgetStackView(context: Context) : LinearLayout(context) {

    /** The view of a widget, by its id. */
    var widgetView: ((Int) -> View?)? = null

    /** Told each widget's size once its page is laid out. */
    var onSized: ((Int, Int, Int) -> Unit)? = null

    /** Told the page shown after a swipe settles. */
    var onPage: ((Int) -> Unit)? = null

    private var ids: List<Int> = emptyList()
    private var pageHeight = 0
    private val pages = PageAdapter()
    private val manager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
    private val snap = PagerSnapHelper()
    private val pager = RecyclerView(context).apply {
        layoutManager = manager
        adapter = pages
        itemAnimator = null
        overScrollMode = View.OVER_SCROLL_NEVER
        isNestedScrollingEnabled = false
    }
    private val dots = LinearLayout(context).apply { gravity = Gravity.CENTER }
    private var dotColor = 0xFFFFFFFF.toInt()

    init {
        orientation = VERTICAL
        snap.attachToRecyclerView(pager)
        addView(pager, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))
        addView(dots, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(DOTS_DP)))
        pager.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                val page = snap.findSnapView(manager)?.let(manager::getPosition) ?: return
                paintDots(page)
                onPage?.invoke(page)
            }
        })
    }

    /** The pages' area, without the dots: what resizing by hand frames. */
    val pagesView: View get() = pager

    val current: Int
        get() = snap.findSnapView(manager)?.let(manager::getPosition) ?: 0

    fun bind(ids: List<Int>, heightPx: Int, page: Int, dotColor: Int) {
        val changed = ids != this.ids
        this.ids = ids
        this.dotColor = dotColor
        setPageHeight(heightPx)
        dots.visibility = if (ids.size > 1) VISIBLE else GONE
        if (changed) {
            pages.notifyDataSetChanged()
            dots.removeAllViews()
            repeat(ids.size) {
                dots.addView(View(context), LayoutParams(context.dp(DOT_DP), context.dp(DOT_DP)).apply {
                    marginStart = context.dp(DOT_GAP_DP)
                    marginEnd = context.dp(DOT_GAP_DP)
                })
            }
        }
        val shown = page.coerceIn(0, (ids.size - 1).coerceAtLeast(0))
        if (changed) manager.scrollToPosition(shown)
        paintDots(if (changed) shown else current)
    }

    /** Gives every page a new height, for resizing by hand; widgets are told their new size. */
    fun setPageHeight(heightPx: Int) {
        if (heightPx == pageHeight) return
        pageHeight = heightPx
        pager.layoutParams = pager.layoutParams.apply { height = heightPx }
        for (i in 0 until pager.childCount) {
            val child = pager.getChildAt(i)
            child.layoutParams = child.layoutParams.apply { height = heightPx }
            val position = pager.getChildAdapterPosition(child)
            ids.getOrNull(position)?.let { id -> onSized?.invoke(id, pager.width, heightPx) }
        }
    }

    private fun paintDots(page: Int) {
        for (i in 0 until dots.childCount) {
            dots.getChildAt(i).background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (i == page) dotColor else ColorMath.withAlpha(dotColor, IDLE_DOT_ALPHA))
            }
        }
    }

    private inner class PageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = ids.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
            object : RecyclerView.ViewHolder(FrameLayout(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, pageHeight)
            }) {}

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val frame = holder.itemView as FrameLayout
            frame.layoutParams = frame.layoutParams.apply { height = pageHeight }
            val id = ids[position]
            val view = widgetView?.invoke(id)
            frame.removeAllViews()
            if (view != null) {
                (view.parent as? ViewGroup)?.removeView(view)
                frame.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            }
            frame.post { if (frame.width > 0) onSized?.invoke(id, frame.width, pageHeight) }
        }
    }

    private companion object {
        const val DOTS_DP = 16
        const val DOT_DP = 6
        const val DOT_GAP_DP = 3
        const val IDLE_DOT_ALPHA = 0.35f
    }
}
