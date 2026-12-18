package io.github.prop4n.cascade.search

import io.github.prop4n.cascade.core.Text

/**
 * Orders apps for a typed query, best match first. Matching ignores case and accents.
 * From strongest to weakest: the name starts with the query, a word of the name does, the
 * initials of the words do ("gm" for Google Maps), the name contains it, its letters appear
 * in order. Equally good matches put the shorter name first.
 */
object Ranking {

    private val wordBreaks = Regex("[^a-z0-9]+")

    fun <T> rank(query: String, items: List<T>, label: (T) -> String): List<T> {
        val needle = Text.fold(query).trim()
        if (needle.isEmpty()) return emptyList()
        return items
            .mapNotNull { item ->
                val name = Text.fold(label(item))
                score(needle, name)?.let { Scored(item, it, name) }
            }
            .sortedWith(compareBy<Scored<T>>({ it.score }, { it.name.length }, { it.name }))
            .map { it.item }
    }

    private class Scored<T>(val item: T, val score: Int, val name: String)

    private fun score(needle: String, name: String): Int? {
        val words = name.split(wordBreaks).filter { it.isNotEmpty() }
        return when {
            name.startsWith(needle) -> 0
            words.any { it.startsWith(needle) } -> 1
            words.joinToString("") { it.take(1) }.startsWith(needle) && needle.length > 1 -> 2
            name.contains(needle) -> 3
            isSubsequence(needle, name) -> 4
            else -> null
        }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var next = 0
        for (c in haystack) if (next < needle.length && c == needle[next]) next++
        return next == needle.length
    }
}
