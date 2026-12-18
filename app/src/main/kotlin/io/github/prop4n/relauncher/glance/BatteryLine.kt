package io.github.prop4n.relauncher.glance

/** When the battery shows under the clock. */
enum class BatteryMode { OFF, WHEN_IT_MATTERS, ALWAYS }

/** What the battery line says. */
sealed interface BatteryState {
    val level: Int

    data class Charging(override val level: Int) : BatteryState
    data class Charged(override val level: Int) : BatteryState
    data class Low(override val level: Int) : BatteryState
    data class Level(override val level: Int) : BatteryState
}

object BatteryLine {

    const val LOW = 15

    /**
     * Whether and how to mention the battery. When it matters means while plugged in or running
     * low: the rest of the time, the home screen stays quiet.
     */
    fun state(level: Int, plugged: Boolean, full: Boolean, mode: BatteryMode): BatteryState? {
        if (mode == BatteryMode.OFF || level !in 0..100) return null
        return when {
            plugged && (full || level >= 100) -> BatteryState.Charged(level)
            plugged -> BatteryState.Charging(level)
            level <= LOW -> BatteryState.Low(level)
            mode == BatteryMode.ALWAYS -> BatteryState.Level(level)
            else -> null
        }
    }
}
