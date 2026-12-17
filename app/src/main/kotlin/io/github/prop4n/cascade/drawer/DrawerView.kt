package io.github.prop4n.cascade.drawer

import android.content.Context
import android.graphics.Color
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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.home.AppListAdapter
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.search.AppSearch
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.applyType

/** Full-screen overlay listing every app, with search and an alphabetical index. */
class DrawerView(
    context: Context,
    private val onLaunch: (AppEntry) -> Unit,
    onLongClick: (AppEntry, View) -> Unit,
    private val onOpenChanged: (Boolean) -> Unit,
    private val onMenu: () -> Unit,
    icons: IconLoader,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val adapter = AppListAdapter(icons, onLaunch, onLongClick)
    private val layoutManager = LinearLayoutManager(context)
    private val list = RecyclerView(context)
    private val search = EditText(context)
    private val pill = LinearLayout(context)
    private val menuButton = ImageView(context)
    private val index = AlphabetIndexView(context) { letter ->
        val position = AlphabetIndex.positionOf(letter, shown.map { it.label })
        if (position >= 0) layoutManager.scrollToPositionWithOffset(position, 0)
    }

    private var all: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()

    val isOpen: Boolean get() = visibility == VISIBLE
    val isScrolledToTop: Boolean get() = !list.canScrollVertically(-1)

    init {
        visibility = GONE
        isClickable = true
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
        setBackgroundColor(palette.scrim)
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

    fun open() {
        if (isOpen) return
        list.stopScroll()
        list.scrollToPosition(0)
        alpha = 0f
        translationY = height * 0.04f
        visibility = VISIBLE
        onOpenChanged(true)
        animate().alpha(1f).translationY(0f).setDuration(ANIMATION_MS)
    }

    fun close() {
        if (!isOpen) return
        hideKeyboard()
        animate().alpha(0f).translationY(height * 0.04f).setDuration(ANIMATION_MS).withEndAction {
            visibility = GONE
            onOpenChanged(false)
            search.text.clear()
            list.scrollToPosition(0)
        }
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
        const val ANIMATION_MS = 160L
        const val SEARCH_SIZE_SP = 20
        const val INDEX_WIDTH_DP = 32
    }
}
