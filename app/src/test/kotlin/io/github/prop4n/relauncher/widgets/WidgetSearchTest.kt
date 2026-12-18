package io.github.prop4n.relauncher.widgets

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSearchTest {

    private val calendar = "Agenda" to listOf("Mois", "Planning")

    private fun matches(query: String) = WidgetSearch.matches(calendar.first, calendar.second, query)

    @Test
    fun anEmptyQueryShowsEverything() {
        assertTrue(matches(""))
        assertTrue(matches("   "))
    }

    @Test
    fun theAppOrAWidgetNameMatchesIgnoringCaseAndAccents() {
        assertTrue(matches("AGEN"))
        assertTrue(matches("plann"))
        assertTrue(WidgetSearch.matches("Météo", emptyList(), "meteo"))
    }

    @Test
    fun everyWordHasToAppear() {
        assertTrue(matches("agenda mois"))
        assertFalse(matches("agenda meteo"))
    }
}
