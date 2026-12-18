package io.github.prop4n.relauncher.wave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveMathTest {

    @Test
    fun theSlotFollowsTheFinger() {
        assertEquals(0, WaveMath.slotAt(y = 105f, top = 100f, height = 260f, count = 26))
        assertEquals(25, WaveMath.slotAt(y = 355f, top = 100f, height = 260f, count = 26))
        assertEquals(13, WaveMath.slotAt(y = 235f, top = 100f, height = 260f, count = 26))
    }

    @Test
    fun aFingerOutsideTheColumnSticksToTheNearestEnd() {
        assertEquals(0, WaveMath.slotAt(y = 0f, top = 100f, height = 260f, count = 26))
        assertEquals(25, WaveMath.slotAt(y = 9_999f, top = 100f, height = 260f, count = 26))
    }

    @Test
    fun anEmptyColumnHasNoSlot() {
        assertEquals(-1, WaveMath.slotAt(y = 10f, top = 0f, height = 100f, count = 0))
    }

    @Test
    fun slotCentersSitHalfwayThroughTheirSlot() {
        assertEquals(105f, WaveMath.slotCenter(0, top = 100f, height = 260f, count = 26), 0.001f)
        assertEquals(355f, WaveMath.slotCenter(25, top = 100f, height = 260f, count = 26), 0.001f)
    }

    @Test
    fun theWaveIsFullUnderTheFingerAndFadesWithDistance() {
        assertEquals(1f, WaveMath.influence(0f, spread = 40f), 0.0001f)
        val near = WaveMath.influence(20f, spread = 40f)
        val far = WaveMath.influence(80f, spread = 40f)
        assertTrue(near > far)
        assertTrue(far < 0.05f)
    }

    @Test
    fun theWaveIsSymmetric() {
        assertEquals(WaveMath.influence(-30f, 40f), WaveMath.influence(30f, 40f), 0.0001f)
    }
}
