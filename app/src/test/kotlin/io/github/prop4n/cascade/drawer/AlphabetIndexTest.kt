package io.github.prop4n.cascade.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class AlphabetIndexTest {

    @Test
    fun accentedAndLowercaseLabelsGroupUnderTheirBaseLetter() {
        assertEquals('E', AlphabetIndex.letterFor("Été"))
        assertEquals('A', AlphabetIndex.letterFor("airbnb"))
    }

    @Test
    fun digitsAndSymbolsGroupUnderOther() {
        assertEquals(AlphabetIndex.OTHER, AlphabetIndex.letterFor("1Password"))
        assertEquals(AlphabetIndex.OTHER, AlphabetIndex.letterFor("..."))
    }

    @Test
    fun lettersAreDistinctWithOtherFirst() {
        val labels = listOf("1Password", "Airbnb", "Agenda", "Banxo")
        assertEquals(listOf('#', 'A', 'B'), AlphabetIndex.letters(labels))
    }

    @Test
    fun positionIsTheFirstLabelOfThatLetter() {
        val labels = listOf("Agenda", "Airbnb", "Banxo", "Camera")
        assertEquals(2, AlphabetIndex.positionOf('B', labels))
        assertEquals(-1, AlphabetIndex.positionOf('Z', labels))
    }
}
