package io.github.prop4n.cascade.prefsui

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderScaleTest {

    private val rowHeight = SliderScale(min = 32, max = 96, step = 2)

    @Test
    fun valueMapsToItsPositionInTheRange() {
        assertEquals(10, rowHeight.progressOf(52))
        assertEquals(32, rowHeight.steps)
    }

    @Test
    fun endsOfTheRangeMapToTheEndsOfTheBar() {
        assertEquals(0, rowHeight.progressOf(32))
        assertEquals(32, rowHeight.progressOf(96))
        assertEquals(32, rowHeight.valueOf(0))
        assertEquals(96, rowHeight.valueOf(32))
    }

    @Test
    fun progressAndValueRoundTrip() {
        for (value in 32..96 step 2) {
            assertEquals(value, rowHeight.valueOf(rowHeight.progressOf(value)))
        }
    }

    @Test
    fun negativeRangesWork() {
        val spacing = SliderScale(min = -5, max = 20, step = 1)
        assertEquals(5, spacing.progressOf(0))
        assertEquals(-5, spacing.valueOf(0))
    }

    @Test
    fun outOfRangeInputsAreClamped() {
        assertEquals(0, rowHeight.progressOf(0))
        assertEquals(96, rowHeight.valueOf(500))
    }
}
