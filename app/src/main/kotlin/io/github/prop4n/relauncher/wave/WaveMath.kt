package io.github.prop4n.relauncher.wave

import kotlin.math.exp

/** The geometry of the alphabet wave, kept apart from drawing so it can be tested. */
object WaveMath {

    /** The slot under [y] in a column of [count] equal slots starting at [top]. */
    fun slotAt(y: Float, top: Float, height: Float, count: Int): Int {
        if (count <= 0) return -1
        val slot = ((y - top) / height * count).toInt()
        return slot.coerceIn(0, count - 1)
    }

    /** Centre of [slot] in the same column. */
    fun slotCenter(slot: Int, top: Float, height: Float, count: Int): Float =
        top + height * (slot + 0.5f) / count

    /**
     * How much a letter at [distance] from the finger is pulled into the wave: 1 under the
     * finger, fading smoothly to 0. [spread] is the distance at which it has fallen to about 37 %.
     */
    fun influence(distance: Float, spread: Float): Float {
        val x = distance / spread
        return exp(-x * x)
    }
}
