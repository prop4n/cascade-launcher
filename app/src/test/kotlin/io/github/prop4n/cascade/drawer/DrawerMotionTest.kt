package io.github.prop4n.cascade.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerMotionTest {

    @Test
    fun pillStartsAboveTheScreenAndLandsInPlace() {
        assertEquals(0f, DrawerMotion.pill(0f), 0.0001f)
        assertEquals(1f, DrawerMotion.pill(1f), 0.0001f)
    }

    @Test
    fun pillOvershootsBeforeSettling() {
        val peak = (0..70).maxOf { DrawerMotion.pill(it / 100f) }
        assertTrue("the pill should pass its resting place", peak > 1f)
        assertTrue("but only slightly", peak < 1.15f)
    }

    @Test
    fun rowsArriveInOrder() {
        val progress = 0.4f
        val first = DrawerMotion.row(progress, index = 0, count = 20)
        val fifth = DrawerMotion.row(progress, index = 4, count = 20)
        assertTrue(first > fifth)
    }

    @Test
    fun everyRowIsSettledWhenTheDrawerIsOpen() {
        for (index in listOf(0, 5, 11, 40)) {
            assertEquals(1f, DrawerMotion.row(1f, index, count = 60), 0.0001f)
        }
    }

    @Test
    fun noRowIsVisibleWhenClosed() {
        assertEquals(0f, DrawerMotion.row(0f, index = 0, count = 20), 0.0001f)
    }

    @Test
    fun rowsBeyondTheStaggerWindowMoveTogether() {
        val a = DrawerMotion.row(0.5f, index = 12, count = 60)
        val b = DrawerMotion.row(0.5f, index = 50, count = 60)
        assertEquals(a, b, 0.0001f)
    }

    @Test
    fun homeContentIsGoneBeforeTheDrawerIsFullyOpen() {
        assertEquals(1f, DrawerMotion.homeAlpha(0f), 0.0001f)
        assertEquals(0f, DrawerMotion.homeAlpha(0.7f), 0.0001f)
    }

    @Test
    fun draggingUpOpensAndDraggingDownClosesTheDrawer() {
        assertEquals(0.5f, DrawerMotion.dragProgress(start = 0f, dy = -300f, travel = 600f), 0.0001f)
        assertEquals(0.5f, DrawerMotion.dragProgress(start = 1f, dy = 300f, travel = 600f), 0.0001f)
    }

    @Test
    fun dragProgressStaysWithinBounds() {
        assertEquals(1f, DrawerMotion.dragProgress(0.8f, -900f, 600f), 0.0001f)
        assertEquals(0f, DrawerMotion.dragProgress(0.2f, 900f, 600f), 0.0001f)
    }

    @Test
    fun aFlickDecidesEvenFromASmallProgress() {
        assertEquals(1f, DrawerMotion.settleTarget(0.1f, velocityY = -3000f, minFling = 400f), 0f)
        assertEquals(0f, DrawerMotion.settleTarget(0.9f, velocityY = 3000f, minFling = 400f), 0f)
    }

    @Test
    fun aSlowReleaseGoesToTheNearerEnd() {
        assertEquals(1f, DrawerMotion.settleTarget(0.6f, velocityY = -50f, minFling = 400f), 0f)
        assertEquals(0f, DrawerMotion.settleTarget(0.4f, velocityY = 50f, minFling = 400f), 0f)
    }
}
