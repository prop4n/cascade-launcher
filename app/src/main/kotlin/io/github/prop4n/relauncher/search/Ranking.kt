package io.github.prop4n.relauncher.search

import io.github.prop4n.relauncher.core.Text

/**
 * Orders items for a typed query, best match first. Matching ignores case and accents.
 * From strongest to weakest: the name starts with the query, a word of the name does, the
 * initials of the words do ("gm" for Google Maps), the name contains it, its letters appear
 * in order. Equally good matches put the shorter name first.
 *
 * Names are folded and split once, when the index is built, so ranking on each keystroke only
 * compares strings.
 */
class SearchIndex<T>(items: List<T>, label: (T) -> String) {

    private class Entry<T>(val item: T, val name: String, val words: List<String>, val initials: String)

    private val entries = items.map { item ->
        val name = Text.fold(label(item))
        val words = name.split(wordBreaks).filter { it.isNotEmpty() }
        Entry(item, name, words, words.joinToString("") { it.take(1) })
    }

    fun rank(query: String): List<T> {
        val needle = Text.fold(query).trim()
        if (needle.isEmpty()) return emptyList()
        return entries
            .mapNotNull { entry -> score(needle, entry)?.let { entry to it } }
            .sortedWith(compareBy({ it.second }, { it.first.name.length }, { it.first.name }))
            .map { it.first.item }
    }

    private fun score(needle: String, entry: Entry<T>): Int? = when {
        entry.name.startsWith(needle) -> 0
        entry.words.any { it.startsWith(needle) } -> 1
        needle.length > 1 && entry.initials.startsWith(needle) -> 2
        entry.name.contains(needle) -> 3
        isSubsequence(needle, entry.name) -> 4
        else -> null
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var next = 0
        for (c in haystack) if (next < needle.length && c == needle[next]) next++
        return next == needle.length
    }

    private companion object {
        val wordBreaks = Regex("[^a-z0-9]+")
    }
}

object Ranking {
    /** One-off ranking; for repeated queries over the same items, keep a [SearchIndex]. */
    fun <T> rank(query: String, items: List<T>, label: (T) -> String): List<T> = SearchIndex(items, label).rank(query)
}
