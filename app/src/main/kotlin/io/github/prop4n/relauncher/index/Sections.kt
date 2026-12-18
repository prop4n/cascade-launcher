package io.github.prop4n.relauncher.index

import io.github.prop4n.relauncher.core.Text

/** Groups items under the first letter of their label: A to Z, and [OTHER] for the rest. */
object Sections {

    const val OTHER = '#'

    fun letterOf(label: String): Char {
        val first = Text.fold(label).firstOrNull { it.isLetterOrDigit() } ?: return OTHER
        return if (first in 'a'..'z') first.uppercaseChar() else OTHER
    }

    /** Sections in index order ([OTHER] first, then A to Z), each sorted by folded label. */
    fun <T> group(items: List<T>, label: (T) -> String): LinkedHashMap<Char, List<T>> {
        val byLetter = items
            .sortedBy { Text.fold(label(it)) }
            .groupBy { letterOf(label(it)) }
        val ordered = LinkedHashMap<Char, List<T>>()
        byLetter[OTHER]?.let { ordered[OTHER] = it }
        ('A'..'Z').forEach { letter -> byLetter[letter]?.let { ordered[letter] = it } }
        return ordered
    }
}
