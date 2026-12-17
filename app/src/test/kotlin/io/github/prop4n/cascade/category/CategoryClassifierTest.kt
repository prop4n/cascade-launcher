package io.github.prop4n.cascade.category

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryClassifierTest {

    private fun classify(label: String, pkg: String = "com.example.app", declared: Int? = null) =
        CategoryClassifier.classify(label, pkg, declared)

    @Test
    fun aBankIsRecognisedByItsName() {
        assertEquals(AppCategory.BANK, classify("Ma Banque"))
        assertEquals(AppCategory.BANK, classify("Boursorama"))
    }

    @Test
    fun theLabelAndThePackageBothCount() {
        assertEquals(AppCategory.MAPS, classify("Plans", "com.google.android.apps.maps"))
        assertEquals(AppCategory.BANK, classify("Mon compte", "fr.example.bank.mobile"))
    }

    @Test
    fun matchingIgnoresCaseAndAccents() {
        assertEquals(AppCategory.WEATHER, classify("MÉTÉO France"))
    }

    @Test
    fun aShortKeywordOnlyMatchesAWholeWord() {
        // "bus" must not turn "Business Suite" into a bus; it is work software.
        assertEquals(AppCategory.WORK, classify("Business Suite"))
        assertEquals(AppCategory.TRANSPORT, classify("Bus Horaires"))
    }

    @Test
    fun gamesWinOverTheStoreWordInTheirName() {
        assertEquals(AppCategory.GAME, classify("Play Games", "com.google.android.play.games"))
        assertEquals(AppCategory.SHOPPING, classify("Play Store", "com.android.vending"))
    }

    @Test
    fun theDeclaredCategoryIsUsedWhenNoKeywordMatches() {
        assertEquals(AppCategory.MUSIC, classify("Zorblax", declared = 1))
        assertEquals(AppCategory.PEOPLE, classify("Zorblax", declared = 4))
    }

    @Test
    fun aKeywordBeatsTheDeclaredCategory() {
        assertEquals(AppCategory.BANK, classify("Ma Banque", declared = 7))
    }

    @Test
    fun anUnknownAppFallsBackToTheGenericGlyph() {
        assertEquals(AppCategory.APP, classify("Zorblax"))
        assertEquals(AppCategory.APP, classify("Zorblax", declared = -1))
    }

    @Test
    fun everyCategoryNamesADistinctGlyph() {
        val glyphs = AppCategory.entries.map { it.glyph }
        assertEquals(glyphs.size, glyphs.toSet().size)
    }
}
