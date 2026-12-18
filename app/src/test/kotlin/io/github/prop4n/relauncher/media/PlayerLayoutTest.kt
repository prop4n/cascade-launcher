package io.github.prop4n.relauncher.media

import io.github.prop4n.relauncher.media.Slot.AppSlot
import io.github.prop4n.relauncher.media.Slot.PlayerSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLayoutTest {

    private val pinned = listOf("chrome", "music", "messages")

    @Test
    fun withoutMusicTheFavoritesStayAsTheyAre() {
        assertEquals(pinned.map { AppSlot(it) }, PlayerLayout.compose(pinned, null, PlayerPosition.TOP))
    }

    @Test
    fun inItsRowThePlayerTakesThePlaceOfItsApp() {
        assertEquals(
            listOf(AppSlot("chrome"), PlayerSlot("music"), AppSlot("messages")),
            PlayerLayout.compose(pinned, "music", PlayerPosition.IN_ROW),
        )
    }

    @Test
    fun inItsRowAnAppThatIsNotPinnedPlaysFirst() {
        assertEquals(PlayerSlot("radio"), PlayerLayout.compose(pinned, "radio", PlayerPosition.IN_ROW).first())
        assertEquals(4, PlayerLayout.compose(pinned, "radio", PlayerPosition.IN_ROW).size)
    }

    @Test
    fun atTheTopOrBottomTheAppKeepsItsRow() {
        val top = PlayerLayout.compose(pinned, "music", PlayerPosition.TOP)
        val bottom = PlayerLayout.compose(pinned, "music", PlayerPosition.BOTTOM)
        assertEquals(listOf(PlayerSlot("music")) + pinned.map { AppSlot(it) }, top)
        assertEquals(pinned.map { AppSlot(it) } + PlayerSlot("music"), bottom)
    }
}
