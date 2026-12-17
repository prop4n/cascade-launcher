package io.github.prop4n.cascade.drawer

import kotlin.math.abs

/**
 * The choreography of the drawer, as pure functions of its progress (0 closed, 1 open).
 * Dragging and the settle animation both just move the progress; everything else follows,
 * so the drawer looks the same whether a finger or an animator is driving it.
 */
internal object DrawerMotion {

    /** The search pill finishes its drop at this fraction of the way, then settles. */
    private const val PILL_SPAN = 0.7f
    private const val PILL_OVERSHOOT = 1.1f

    /** Rows arrive one after another; only the first few are delayed, the rest follow together. */
    private const val ROW_STAGGER = 0.025f
    private const val STAGGERED_ROWS = 12

    /** Position of the search pill along its drop: 0 above the screen, 1 in place, briefly above 1. */
    fun pill(progress: Float): Float = overshoot((progress / PILL_SPAN).coerceIn(0f, 1f))

    fun pillAlpha(progress: Float): Float = (progress * 3f).coerceIn(0f, 1f)

    /** Eased arrival of the row at [index]: 0 not yet there, 1 settled. */
    fun row(progress: Float, index: Int, count: Int): Float {
        val staggered = minOf(count, STAGGERED_ROWS)
        val span = 1f - ROW_STAGGER * staggered
        val delay = ROW_STAGGER * minOf(index, STAGGERED_ROWS)
        val t = ((progress - delay) / span).coerceIn(0f, 1f)
        return 1f - (1f - t) * (1f - t)
    }

    fun indexAlpha(progress: Float): Float = ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)

    /** The home content fades out quickly so it never competes with the drawer. */
    fun homeAlpha(progress: Float): Float = (1f - progress * 1.6f).coerceIn(0f, 1f)

    /** How far the home content has drifted up, as a fraction of its travel. */
    fun homeShift(progress: Float): Float = -progress

    fun dragProgress(start: Float, dy: Float, travel: Float): Float =
        (start - dy / travel).coerceIn(0f, 1f)

    /** Where a released drawer goes: with the flick if there is one, else to the nearer end. */
    fun settleTarget(progress: Float, velocityY: Float, minFling: Float): Float = when {
        abs(velocityY) > minFling -> if (velocityY < 0f) 1f else 0f
        progress >= 0.5f -> 1f
        else -> 0f
    }

    private fun overshoot(t: Float): Float {
        val x = t - 1f
        return x * x * ((PILL_OVERSHOOT + 1f) * x + PILL_OVERSHOOT) + 1f
    }
}
