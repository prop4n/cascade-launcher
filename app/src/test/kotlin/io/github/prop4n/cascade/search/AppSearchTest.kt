package io.github.prop4n.cascade.search

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {

    private fun rank(query: String, vararg names: String): List<String> =
        AppSearch.rank(query, names.toList()) { it }

    @Test
    fun blankQueryKeepsOriginalOrder() {
        assertEquals(listOf("Maps", "Clock"), rank("  ", "Maps", "Clock"))
    }

    @Test
    fun prefixMatchesComeBeforeSubstringMatches() {
        assertEquals(listOf("Signal", "Design"), rank("sig", "Design", "Signal"))
    }

    @Test
    fun wordPrefixBeatsPlainSubstring() {
        assertEquals(listOf("Google Maps", "Gamma"), rank("ma", "Gamma", "Google Maps"))
    }

    @Test
    fun matchingIgnoresCaseAndAccents() {
        assertEquals(listOf("Été"), rank("ETE", "Été", "Clock"))
    }

    @Test
    fun subsequenceMatchesAsLastResort() {
        assertEquals(listOf("Gmail"), rank("gml", "Gmail", "Clock"))
    }

    @Test
    fun nonMatchingItemsAreDropped() {
        assertEquals(emptyList<String>(), rank("zzz", "Gmail", "Clock"))
    }

    @Test
    fun equalScoresAreOrderedAlphabetically() {
        assertEquals(listOf("Camera", "Clock"), rank("c", "Clock", "Camera"))
    }
}
