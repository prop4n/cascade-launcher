package io.github.prop4n.cascade.drawer

import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.home.AppListAdapter
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.search.AppSearch
import io.github.prop4n.cascade.theme.Palette
import io.github.prop4n.cascade.theme.applyPalette

/** Full-screen overlay listing every app, with search and an alphabetical index. */
class DrawerView(
    context: Context,
    private val onLaunch: (AppEntry) -> Unit,
    onLongClick: (AppEntry, View) -> Unit,
    private val onOpenChanged: (Boolean) -> Unit,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val adapter = AppListAdapter(onLaunch, onLongClick)
    private val layoutManager = LinearLayoutManager(context)
    private val list = RecyclerView(context)
    private val search = EditText(context)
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
            textSize = 20f
            background = null
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding((28 * density).toInt(), (16 * density).toInt(), (28 * density).toInt(), (12 * density).toInt())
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

        val body = FrameLayout(context).apply {
            addView(list, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(index, LayoutParams((32 * density).toInt(), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END))
        }

        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    fun submit(apps: List<AppEntry>) {
        all = apps
        refresh()
    }

    fun setPalette(palette: Palette) {
        setBackgroundColor(palette.scrim)
        adapter.setPalette(palette)
        search.applyPalette(palette)
        search.setHintTextColor(palette.text and 0x00FFFFFF or 0x80000000.toInt())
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
    }
}
