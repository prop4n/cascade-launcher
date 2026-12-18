package io.github.prop4n.relauncher.index

import org.junit.Assert.assertEquals
import org.junit.Test

class SectionsTest {

    @Test
    fun aLabelFilesUnderItsFirstLetterIgnoringCaseAndAccents() {
        assertEquals('E', Sections.letterOf("Été"))
        assertEquals('A', Sections.letterOf("airbnb"))
    }

    @Test
    fun digitsSymbolsAndEmptyLabelsFileUnderOther() {
        assertEquals(Sections.OTHER, Sections.letterOf("1Password"))
        assertEquals(Sections.OTHER, Sections.letterOf("…"))
        assertEquals(Sections.OTHER, Sections.letterOf(""))
    }

    @Test
    fun leadingPunctuationIsSkipped() {
        assertEquals('V', Sections.letterOf("\"Vélo\""))
    }

    @Test
    fun sectionsComeInIndexOrderWithOtherFirst() {
        val sections = Sections.group(listOf("Zoom", "1Password", "Agenda", "Banxo"), { it })
        assertEquals(listOf('#', 'A', 'B', 'Z'), sections.keys.toList())
    }

    @Test
    fun itemsInASectionAreSortedIgnoringAccents() {
        val sections = Sections.group(listOf("Étoile", "Echo", "Ezra"), { it })
        assertEquals(listOf("Echo", "Étoile", "Ezra"), sections['E'])
    }
}
