package io.github.prop4n.relauncher.search

import org.junit.Assert.assertEquals
import org.junit.Test

class RankingTest {

    private fun rank(query: String, vararg names: String) = Ranking.rank(query, names.toList()) { it }

    @Test
    fun anEmptyQueryFindsNothing() {
        assertEquals(emptyList<String>(), rank("  ", "Maps", "Mail"))
    }

    @Test
    fun aNameThatStartsWithTheQueryComesFirst() {
        assertEquals(listOf("Signal", "Design"), rank("sig", "Design", "Signal"))
    }

    @Test
    fun aWordThatStartsWithTheQueryBeatsAPlainSubstring() {
        assertEquals(listOf("Google Maps", "Gamma"), rank("ma", "Gamma", "Google Maps"))
    }

    @Test
    fun initialsFindMultiWordNames() {
        assertEquals(listOf("Google Maps"), rank("gm", "Google Maps", "Clock"))
    }

    @Test
    fun lettersInOrderAreTheLastResort() {
        assertEquals(listOf("Gmail", "Game Lab"), rank("gml", "Clock", "Game Lab", "Gmail"))
    }

    @Test
    fun casesAndAccentsDoNotMatter() {
        assertEquals(listOf("Météo"), rank("METEO", "Météo", "Clock"))
    }

    @Test
    fun amongEqualMatchesTheShorterNameWins() {
        assertEquals(listOf("Maps", "Mail Pro"), rank("ma", "Mail Pro", "Maps"))
    }

    @Test
    fun nonMatchingNamesAreLeftOut() {
        assertEquals(emptyList<String>(), rank("zzz", "Maps", "Mail"))
    }
}
