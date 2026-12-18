package io.github.prop4n.relauncher.icons

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoriesTest {

    private fun kind(label: String, pkg: String = "com.example", declared: Int? = null) =
        Categories.classify(label, pkg, declared)

    @Test
    fun banksAreRecognisedByName() {
        assertEquals(Category.BANK, kind("Ma Banque"))
        assertEquals(Category.BANK, kind("Boursorama"))
    }

    @Test
    fun thePackageNameCountsToo() {
        assertEquals(Category.MAPS, kind("Plans", "com.google.android.apps.maps"))
    }

    @Test
    fun accentsAndCaseDoNotMatter() {
        assertEquals(Category.WEATHER, kind("MÉTÉO France"))
    }

    @Test
    fun shortKeywordsOnlyMatchWholeWords() {
        assertEquals(Category.WORK, kind("Business Suite"))
        assertEquals(Category.TRANSPORT, kind("Bus Horaires"))
    }

    @Test
    fun gamesWinOverTheWordStore() {
        assertEquals(Category.GAME, kind("Play Games", "com.google.android.play.games"))
        assertEquals(Category.SHOPPING, kind("Play Store", "com.android.vending"))
    }

    @Test
    fun theDeclaredKindIsTheFallback() {
        assertEquals(Category.MUSIC, kind("Zorblax", declared = 1))
        assertEquals(Category.APP, kind("Zorblax", declared = -1))
        assertEquals(Category.APP, kind("Zorblax"))
    }

    @Test
    fun aKeywordBeatsTheDeclaredKind() {
        assertEquals(Category.BANK, kind("Ma Banque", declared = 7))
    }
}
