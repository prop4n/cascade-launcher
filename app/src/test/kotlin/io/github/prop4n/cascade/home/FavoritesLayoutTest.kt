package io.github.prop4n.cascade.home

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesLayoutTest {

    @Test
    fun rowsKeepTheirHeightWhenTheyFit() {
        assertEquals(64, FavoritesLayout.rowHeightDp(preferredDp = 64, count = 4, availableDp = 400f))
    }

    @Test
    fun rowsSqueezeWhenTheyWouldTakeTooMuchRoom() {
        // 8 rows of 64 dp need 512 dp; only 360 dp are available.
        assertEquals(45, FavoritesLayout.rowHeightDp(preferredDp = 64, count = 8, availableDp = 360f))
    }

    @Test
    fun rowsNeverShrinkBelowTheMinimum() {
        assertEquals(FavoritesLayout.MIN_ROW_DP, FavoritesLayout.rowHeightDp(64, count = 8, availableDp = 100f))
    }

    @Test
    fun aSmallPreferenceIsNotRaisedToTheMinimum() {
        assertEquals(32, FavoritesLayout.rowHeightDp(preferredDp = 32, count = 8, availableDp = 100f))
    }

    @Test
    fun noFavoritesLeavesThePreferenceUntouched() {
        assertEquals(64, FavoritesLayout.rowHeightDp(64, count = 0, availableDp = 0f))
    }
}
