package io.github.prop4n.relauncher.core

import java.text.Normalizer

object Text {

    private val marks = Regex("\\p{Mn}+")

    /** Lowercase without accents, so "Été" sorts and matches like "ete". */
    fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "").lowercase()
}
