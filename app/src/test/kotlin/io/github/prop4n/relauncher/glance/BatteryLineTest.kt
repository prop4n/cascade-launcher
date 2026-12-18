package io.github.prop4n.relauncher.glance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryLineTest {

    @Test
    fun whenItMattersOnlyChargingOrLowShow() {
        val mode = BatteryMode.WHEN_IT_MATTERS
        assertEquals(BatteryState.Charging(80), BatteryLine.state(80, plugged = true, full = false, mode = mode))
        assertEquals(BatteryState.Low(12), BatteryLine.state(12, plugged = false, full = false, mode = mode))
        assertNull(BatteryLine.state(60, plugged = false, full = false, mode = mode))
    }

    @Test
    fun aFullBatteryOnTheChargerSaysCharged() {
        assertEquals(BatteryState.Charged(100), BatteryLine.state(100, plugged = true, full = true, mode = BatteryMode.WHEN_IT_MATTERS))
    }

    @Test
    fun alwaysShowsTheLevel() {
        assertEquals(BatteryState.Level(60), BatteryLine.state(60, plugged = false, full = false, mode = BatteryMode.ALWAYS))
    }

    @Test
    fun offOrAnUnknownLevelShowsNothing() {
        assertNull(BatteryLine.state(5, plugged = false, full = false, mode = BatteryMode.OFF))
        assertNull(BatteryLine.state(-1, plugged = true, full = false, mode = BatteryMode.ALWAYS))
    }
}
