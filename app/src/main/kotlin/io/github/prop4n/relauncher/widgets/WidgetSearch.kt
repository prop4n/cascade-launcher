package io.github.prop4n.relauncher.widgets

import io.github.prop4n.relauncher.core.Text

object WidgetSearch {

    /**
     * Whether an app's widgets answer [query]: by the app's name or a widget's, ignoring case
     * and accents, word by word ("cal mois" finds Calendar's "Month" widget only if both words
     * appear somewhere). An empty query matches everything.
     */
    fun matches(appLabel: String, widgetLabels: List<String>, query: String): Boolean {
        val words = Text.fold(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val haystack = Text.fold((listOf(appLabel) + widgetLabels).joinToString(" "))
        return words.all { it in haystack }
    }
}
