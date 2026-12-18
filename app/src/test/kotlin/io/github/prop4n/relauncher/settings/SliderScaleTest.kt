package io.github.prop4n.relauncher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderScaleTest {

    private val scale = SliderScale(min = 8, max = 64, step = 4)

    @Test
    fun theEndsOfTheRangeAreTheEndsOfTheSlider() {
        assertEquals(0, scale.positionOf(8))
        assertEquals(14, scale.positionOf(64))
        assertEquals(8, scale.valueAt(0))
        assertEquals(64, scale.valueAt(14))
    }

    @Test
    fun everyStepRoundTrips() {
        for (value in 8..64 step 4) assertEquals(value, scale.valueAt(scale.positionOf(value)))
    }

    @Test
    fun aValueBetweenStepsSnapsToTheNearest() {
        assertEquals(28, scale.valueAt(scale.positionOf(29)))
        assertEquals(32, scale.valueAt(scale.positionOf(31)))
    }

    @Test
    fun valuesOutsideTheRangeStickToItsEnds() {
        assertEquals(0, scale.positionOf(-10))
        assertEquals(64, scale.valueAt(999))
    }
}
