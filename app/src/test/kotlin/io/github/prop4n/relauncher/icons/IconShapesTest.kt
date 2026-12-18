package io.github.prop4n.relauncher.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

class IconShapesTest {

    @Test
    fun theSquircleSitsBetweenTheCircleAndTheSquare() {
        val half = 50f
        IconShapes.superellipse(half).forEach { (x, y) ->
            assertTrue("($x, $y) outside the square", max(abs(x), abs(y)) <= half + 0.01f)
            assertTrue("($x, $y) inside the circle", hypot(x, y) >= half - 0.01f)
        }
    }

    @Test
    fun theSquircleTouchesTheMiddleOfEachSide() {
        val points = IconShapes.superellipse(50f, count = 4)
        assertEquals(50f, points[0].first, 0.01f)
        assertEquals(50f, points[1].second, 0.01f)
    }

    @Test
    fun cornersGetSharperFromCircleToSquare() {
        val shares = listOf(IconShape.CIRCLE, IconShape.ROUNDED, IconShape.SQUARE).map(IconShapes::cornerShare)
        assertEquals(shares.sortedDescending(), shares)
    }
}
