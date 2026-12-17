package io.github.prop4n.cascade.home

/**
 * Keeps room on the home screen for the swipe that opens the drawer: however many favorites
 * are pinned, and however tall the user made the rows, they never fill the whole screen.
 */
internal object FavoritesLayout {

    /** Favorites and clock may use at most this share of the screen height. */
    const val MAX_SCREEN_FRACTION = 0.55f

    /** Rows squeeze down to this height, but never below what the user asked for if that is smaller. */
    const val MIN_ROW_DP = 40

    fun rowHeightDp(preferredDp: Int, count: Int, availableDp: Float): Int {
        if (count == 0) return preferredDp
        val fitting = (availableDp / count).toInt()
        if (fitting >= preferredDp) return preferredDp
        return maxOf(fitting, minOf(MIN_ROW_DP, preferredDp))
    }
}
