package io.github.prop4n.cascade.search

import java.text.Normalizer

/**
 * Ranks items against a query. Matching ignores case and accents.
 * Best matches first: label prefix, word prefix, substring, then subsequence.
 */
object AppSearch {

    private val diacritics = Regex("\\p{Mn}+")
    private val wordSeparators = charArrayOf(' ', '-', '.', '_')

    fun <T> rank(query: String, items: List<T>, label: (T) -> String): List<T> {
        val needle = normalize(query).trim()
        if (needle.isEmpty()) return items

        return items
            .mapNotNull { item ->
                val name = normalize(label(item))
                score(needle, name)?.let { Triple(item, it, name) }
            }
            .sortedWith(compareBy({ it.second }, { it.third }))
            .map { it.first }
    }

    private fun score(needle: String, name: String): Int? = when {
        name.startsWith(needle) -> 0
        name.split(*wordSeparators).any { it.startsWith(needle) } -> 1
        name.contains(needle) -> 2
        isSubsequence(needle, name) -> 3
        else -> null
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var next = 0
        for (c in haystack) {
            if (next < needle.length && c == needle[next]) next++
        }
        return next == needle.length
    }

    internal fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(diacritics, "")
            .lowercase()
}
