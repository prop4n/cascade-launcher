package io.github.prop4n.relauncher.settings

/** Maps a value range with a step onto the integer positions of a slider. */
class SliderScale(private val min: Int, max: Int, private val step: Int) {

    val positions: Int = (max - min) / step

    fun positionOf(value: Int): Int = ((value - min + step / 2) / step).coerceIn(0, positions)

    fun valueAt(position: Int): Int = min + position.coerceIn(0, positions) * step
}
