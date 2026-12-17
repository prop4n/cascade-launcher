package io.github.prop4n.cascade.drawer

import io.github.prop4n.cascade.search.AppSearch

/** Groups sorted labels under A-Z, with everything else under [OTHER]. */
object AlphabetIndex {

    const val OTHER = '#'

    fun letterFor(label: String): Char {
        val first = AppSearch.normalize(label).firstOrNull { it.isLetterOrDigit() } ?: return OTHER
        return if (first in 'a'..'z') first.uppercaseChar() else OTHER
    }

    /** Letters that actually have an entry, [OTHER] first when present. */
    fun letters(labels: List<String>): List<Char> =
        labels.map(::letterFor).distinct().sortedWith(compareBy { if (it == OTHER) ' ' else it })

    fun positionOf(letter: Char, labels: List<String>): Int =
        labels.indexOfFirst { letterFor(it) == letter }
}
