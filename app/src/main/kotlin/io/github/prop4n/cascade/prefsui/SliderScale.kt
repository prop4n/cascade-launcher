package io.github.prop4n.cascade.prefsui

/** Maps a setting range to the integer progress of a SeekBar. */
internal class SliderScale(private val min: Int, max: Int, private val step: Int) {

    val steps: Int = (max - min) / step

    fun progressOf(value: Int): Int = ((value - min) / step).coerceIn(0, steps)

    fun valueOf(progress: Int): Int = min + progress.coerceIn(0, steps) * step
}
