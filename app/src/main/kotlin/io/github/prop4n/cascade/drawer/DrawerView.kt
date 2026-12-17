package io.github.prop4n.cascade.drawer

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.home.AppListAdapter
import io.github.prop4n.cascade.home.FlatLinearLayout
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.search.AppSearch
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.theme.applyType

/** Full-screen overlay listing every app, with search and an alphabetical index. */
class DrawerView(
    context: Context,
    private val onLaunch: (AppEntry) -> Unit,
    onLongClick: (AppEntry, View) -> Unit,
    private val onMenu: () -> Unit,
    icons: IconLoader,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val adapter = AppListAdapter(icons, onLaunch, onLongClick)
    private val layoutManager = LinearLayoutManager(context)
    private val list = RecyclerView(context)
    private val search = EditText(context)
    private val pill = FlatLinearLayout(context)
    private val menuButton = ImageView(context)
    private val index = AlphabetIndexView(context) { letter ->
        val position = AlphabetIndex.positionOf(letter, shown.map { it.label })
        if (position >= 0) layoutManager.scrollToPositionWithOffset(position, 0)
    }

    private var all: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()

    private var scrim = Color.TRANSPARENT
    private val scrimDrawable = ColorDrawable(Color.TRANSPARENT)
    private var settling: SpringAnimation? = null

    /** 0 closed, 1 open. Set through [moveTo] or [settle]. */
    var progress = 0f
        private set

    /** Called whenever [progress] changes, so the home content can step aside. */
    var onProgress: ((Float) -> Unit)? = null

    val isOpen: Boolean get() = progress > 0f
    val isScrolledToTop: Boolean get() = !list.canScrollVertically(-1)

    init {
        visibility = GONE
        isClickable = true
        background = scrimDrawable
        padForSystemBars(includeKeyboard = true)

        search.apply {
            setHint(R.string.search_hint)
            background = null
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding((20 * density).toInt(), (14 * density).toInt(), (8 * density).toInt(), (14 * density).toInt())
            doAfterTextChanged { refresh() }
            setOnEditorActionListener { _, _, _ ->
                shown.firstOrNull()?.let(onLaunch)
                true
            }
        }

        list.apply {
            this.layoutManager = this@DrawerView.layoutManager
            adapter = this@DrawerView.adapter
            // A row that appears while the drawer is still opening joins the choreography.
            addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) = placeRow(view, null)
                override fun onChildViewDetachedFromWindow(view: View) = Unit
            })
            clipToPadding = false
            setPadding((28 * density).toInt(), 0, (40 * density).toInt(), 0)
        }

        menuButton.apply {
            setImageResource(R.drawable.ic_more)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding((14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt())
            setOnClickListener { onMenu() }
        }
        pill.apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(search, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(menuButton, LinearLayout.LayoutParams((52 * density).toInt(), (52 * density).toInt()))
        }

        val body = FrameLayout(context).apply {
            addView(list, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(index, LayoutParams((INDEX_WIDTH_DP * density).toInt(), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        }

        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(pill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    fun submit(apps: List<AppEntry>) {
        all = apps
        refresh()
    }

    fun setAppearance(appearance: Appearance) {
        val palette = appearance.palette
        val margin = (appearance.sideMarginDp * density).toInt()
        scrim = palette.scrim
        applyProgress()
        adapter.setAppearance(appearance)
        search.applyType(appearance, SEARCH_SIZE_SP)
        search.setHintTextColor(palette.muted)
        menuButton.setColorFilter(palette.muted)
        pill.background = GradientDrawable().apply {
            setColor(palette.sheet)
            cornerRadius = (28 * density)
        }
        (pill.layoutParams as LinearLayout.LayoutParams).apply {
            setMargins(margin, (8 * density).toInt(), margin, (12 * density).toInt())
        }
        pill.requestLayout()
        list.setPadding(margin, 0, maxOf(margin, (INDEX_WIDTH_DP * density).toInt()), 0)
        index.setColor(palette.text)
    }

    fun open() = settle(1f)

    fun close() {
        hideKeyboard()
        settle(0f)
    }

    /** Follows a finger: the drawer is wherever [value] says, with no animation of its own. */
    fun moveTo(value: Float) {
        stopSettling()
        if (progress == 0f && value > 0f) {
            list.stopScroll()
            list.scrollToPosition(0)
        }
        progress = value.coerceIn(0f, 1f)
        applyProgress()
    }

    fun stopSettling() {
        settling?.cancel()
        settling = null
    }

    /**
     * Lets go of the drawer: a spring carries it to [target] (0 or 1), starting at the speed the
     * finger had so the hand-over is seamless. [velocity] is in progress units per second.
     */
    fun settle(target: Float, velocity: Float = 0f) {
        stopSettling()
        if (progress == target) {
            applyProgress()
            if (target == 0f) reset()
            return
        }
        val spring = SpringForce(target).apply {
            dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
            stiffness = if (target > progress) OPEN_STIFFNESS else CLOSE_STIFFNESS
        }
        settling = SpringAnimation(FloatValueHolder(progress)).apply {
            this.spring = spring
            setMinimumVisibleChange(DynamicAnimation.MIN_VISIBLE_CHANGE_ALPHA)
            setStartVelocity(velocity)
            addUpdateListener { _, value, _ ->
                progress = value.coerceIn(0f, 1f)
                applyProgress()
            }
            addEndListener { _, canceled, _, _ ->
                if (canceled) return@addEndListener
                progress = target
                applyProgress()
                if (target == 0f) reset()
            }
            start()
        }
    }

    /** Back to a clean slate once closed. Skips work that is already done. */
    private fun reset() {
        if (search.text.isNotEmpty()) search.text.clear()
        if (!isScrolledToTop) list.scrollToPosition(0)
    }

    private fun applyProgress() {
        val p = progress
        visibility = if (p > 0f) VISIBLE else GONE
        scrimDrawable.color = Palette.withAlpha(scrim, Color.alpha(scrim) / 255f * p)

        val pillPosition = DrawerMotion.pill(p)
        pill.translationY = -(1f - pillPosition) * PILL_DROP_DP * density
        pill.alpha = DrawerMotion.pillAlpha(p)
        val pillScale = PILL_MIN_SCALE + (1f - PILL_MIN_SCALE) * pillPosition.coerceIn(0f, 1f)
        pill.scaleX = pillScale
        pill.scaleY = pillScale
        index.alpha = DrawerMotion.indexAlpha(p)

        for (i in 0 until list.childCount) placeRow(list.getChildAt(i), i)
        onProgress?.invoke(p)
    }

    /**
     * Puts one row at its place in the arrival sequence. [slot] is its rank among the visible
     * rows; a row that has just been attached does not know it yet and works it out.
     */
    private fun placeRow(row: View, slot: Int?) {
        if (progress >= 1f) {
            row.alpha = 1f
            row.translationY = 0f
            return
        }
        val rank = slot ?: (list.getChildAdapterPosition(row) - layoutManager.findFirstVisibleItemPosition())
        val arrival = DrawerMotion.row(progress, rank.coerceAtLeast(0), shown.size)
        row.alpha = arrival
        row.translationY = (1f - arrival) * ROW_RISE_DP * density
    }

    private fun refresh() {
        val query = search.text.toString()
        shown = AppSearch.rank(query, all) { it.label }
        adapter.submit(shown)
        val searching = query.isNotBlank()
        index.visibility = if (searching) GONE else VISIBLE
        index.setLetters(if (searching) emptyList() else AlphabetIndex.letters(shown.map { it.label }))
    }

    private fun hideKeyboard() {
        val imm = context.getSystemService(InputMethodManager::class.java)
        imm.hideSoftInputFromWindow(windowToken, 0)
    }

    private companion object {
        const val OPEN_STIFFNESS = 550f
        const val CLOSE_STIFFNESS = 750f
        const val PILL_DROP_DP = 140
        const val PILL_MIN_SCALE = 0.94f
        const val ROW_RISE_DP = 36
        const val SEARCH_SIZE_SP = 20
        const val INDEX_WIDTH_DP = 32
    }
}
