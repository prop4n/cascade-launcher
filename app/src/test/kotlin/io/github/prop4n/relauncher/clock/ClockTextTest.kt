package io.github.prop4n.relauncher.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTextTest {

    @Test
    fun aDayClockKeepsTheLeadingZero() {
        assertEquals(listOf("09:05"), ClockText.lines(9, 5, is24Hour = true, layout = ClockLayout.ROW))
    }

    @Test
    fun aTwelveHourClockDropsItAndWrapsAtNoonAndMidnight() {
        assertEquals(listOf("9:05"), ClockText.lines(21, 5, is24Hour = false, layout = ClockLayout.ROW))
        assertEquals(listOf("12:00"), ClockText.lines(0, 0, is24Hour = false, layout = ClockLayout.ROW))
        assertEquals(listOf("12:30"), ClockText.lines(12, 30, is24Hour = false, layout = ClockLayout.ROW))
    }

    @Test
    fun aColumnPutsHoursAboveMinutes() {
        assertEquals(listOf("11", "57"), ClockText.lines(11, 57, is24Hour = true, layout = ClockLayout.COLUMN))
        assertEquals(listOf("7", "08"), ClockText.lines(19, 8, is24Hour = false, layout = ClockLayout.COLUMN))
    }

    @Test
    fun handsPointWhereAClockWould() {
        assertEquals(0f to 0f, ClockText.handAngles(0, 0))
        assertEquals(90f to 0f, ClockText.handAngles(15, 0))
        val (hour, minute) = ClockText.handAngles(9, 30)
        assertEquals(285f, hour, 0.001f)
        assertEquals(180f, minute, 0.001f)
    }

    @Test
    fun aFaceStartsAtItsSignatureWeightAndStaysInsideItsRange() {
        assertEquals(900, ClockStyle.BUBBLE.weightOf(null))
        assertEquals(500, ClockStyle.BUBBLE.weightOf(100))
        assertEquals(650, ClockStyle.BUBBLE.weightOf(650))
        assertEquals(ClockStyle.EDITORIAL.signature, ClockStyle.EDITORIAL.weightOf(700))
    }
}
