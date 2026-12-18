package io.github.prop4n.relauncher.media

/** Where the player goes among the favorites. */
enum class PlayerPosition { IN_ROW, TOP, BOTTOM }

/** How the player looks. */
enum class PlayerStyle { SIMPLE, CARD, COVER, MINIMAL }

/** One place in the favorites: an app, or the player of an app. */
sealed interface Slot<out A> {
    val app: A

    data class AppSlot<A>(override val app: A) : Slot<A>
    data class PlayerSlot<A>(override val app: A) : Slot<A>
}

object PlayerLayout {

    /**
     * The favorites with the player placed in them. In its row, the player takes the place of its
     * app, or goes first when that app is not pinned. At the top or bottom it stands on its own and
     * the app keeps its row.
     */
    fun <A> compose(pinned: List<A>, playing: A?, position: PlayerPosition): List<Slot<A>> {
        val apps = pinned.map { Slot.AppSlot(it) }
        if (playing == null) return apps
        val player = Slot.PlayerSlot(playing)
        return when (position) {
            PlayerPosition.IN_ROW ->
                if (playing in pinned) pinned.map { if (it == playing) player else Slot.AppSlot(it) } else listOf(player) + apps
            PlayerPosition.TOP -> listOf(player) + apps
            PlayerPosition.BOTTOM -> apps + player
        }
    }
}
