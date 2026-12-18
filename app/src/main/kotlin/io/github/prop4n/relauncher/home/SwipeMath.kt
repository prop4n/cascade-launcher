package io.github.prop4n.relauncher.home

import kotlin.math.exp

/** How a row follows the thumb when swiped sideways to reveal its quick actions. */
object SwipeMath {

    /** Share of the reach past which letting go opens the panel. */
    const val ARM_SHARE = 0.55f

    /**
     * The row's offset for a finger that moved [dx] to the right. It follows closely at first,
     * then resists and never goes past [reach]. Moving left does nothing.
     */
    fun follow(dx: Float, reach: Float): Float =
        if (dx <= 0f || reach <= 0f) 0f else reach * (1f - exp(-dx / reach))

    fun isArmed(offset: Float, reach: Float): Boolean = reach > 0f && offset >= reach * ARM_SHARE
}
