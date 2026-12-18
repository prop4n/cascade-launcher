package io.github.prop4n.relauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeMathTest {

    private val reach = 100f

    @Test
    fun movingLeftLeavesTheRowInPlace() {
        assertEquals(0f, SwipeMath.follow(-40f, reach), 0f)
    }

    @Test
    fun theRowFollowsCloselyAtFirst() {
        assertEquals(9.5f, SwipeMath.follow(10f, reach), 0.1f)
    }

    @Test
    fun theRowNeverGoesPastItsReach() {
        assertTrue(SwipeMath.follow(10_000f, reach) <= reach)
        assertTrue(SwipeMath.follow(200f, reach) < SwipeMath.follow(300f, reach))
    }

    @Test
    fun theSwipeArmsPastMoreThanHalfTheReach() {
        assertFalse(SwipeMath.isArmed(SwipeMath.follow(40f, reach), reach))
        assertTrue(SwipeMath.isArmed(SwipeMath.follow(120f, reach), reach))
    }
}
