package io.github.prop4n.relauncher.home

import io.github.prop4n.relauncher.settings.FavoritesPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {

    private val clock = Block.Clock
    private val space = Block.Space
    private fun app(key: String) = Block.App(key)
    private fun stack(vararg ids: Int) = Block.Stack(ids.toList())

    @Test
    fun withNothingSavedTheLayoutFollowsTheFavoritesPosition() {
        val pins = listOf("a", "b")
        val stacks = listOf(listOf(7))
        assertEquals(listOf(clock, stack(7), app("a"), app("b")), HomeLayout.arrange(emptyList(), pins, stacks, FavoritesPosition.TOP))
        assertEquals(listOf(clock, space, stack(7), app("a"), app("b")), HomeLayout.arrange(emptyList(), pins, stacks, FavoritesPosition.BOTTOM))
        assertEquals(listOf(clock, space, stack(7), app("a"), app("b"), space), HomeLayout.arrange(emptyList(), pins, stacks, FavoritesPosition.MIDDLE))
    }

    @Test
    fun aSavedLayoutKeepsItsOrder() {
        val saved = listOf(app("b"), clock, stack(7), space, app("a"))
        assertEquals(saved, HomeLayout.arrange(saved, listOf("a", "b"), listOf(listOf(7)), FavoritesPosition.TOP))
    }

    @Test
    fun goneBlocksDropAndNewOnesFindAPlace() {
        val saved = listOf(clock, app("a"), app("gone"), stack(9))
        val arranged = HomeLayout.arrange(saved, listOf("a", "new"), listOf(listOf(4)), FavoritesPosition.TOP)
        assertEquals(listOf(clock, stack(4), app("a"), app("new")), arranged)
    }

    @Test
    fun aStackKeepsItsPlaceWhenItsFirstWidgetLeaves() {
        val saved = listOf(clock, app("a"), stack(3, 5))
        assertEquals(listOf(clock, app("a"), stack(5)), HomeLayout.arrange(saved, listOf("a"), listOf(listOf(5)), FavoritesPosition.TOP))
    }

    @Test
    fun theClockAlwaysComesBackOnceAndSpacesAreLimited() {
        val saved = listOf(app("a"), space, space, space, space, clock, clock)
        val arranged = HomeLayout.arrange(saved, listOf("a"), emptyList(), FavoritesPosition.TOP)
        assertEquals(1, arranged.count { it == clock })
        assertEquals(HomeLayout.MAX_SPACES, arranged.count { it == space })
        assertEquals(listOf(clock, app("a")), HomeLayout.arrange(listOf(app("a")), listOf("a"), emptyList(), FavoritesPosition.TOP))
    }

    @Test
    fun aPresetReplacesTheSpaces() {
        val blocks = listOf(clock, space, app("a"), space)
        assertEquals(listOf(clock, app("a")), HomeLayout.preset(blocks, FavoritesPosition.TOP))
        assertEquals(listOf(clock, space, app("a")), HomeLayout.preset(blocks, FavoritesPosition.BOTTOM))
    }

    @Test
    fun blocksMoveAndSurviveBeingSaved() {
        val blocks = listOf(clock, stack(1, 2), app("0/com.x/com.x.Main"), space)
        assertEquals(listOf(stack(1, 2), app("0/com.x/com.x.Main"), clock, space), HomeLayout.move(blocks, 0, 2))
        assertEquals(blocks, HomeLayout.decode(HomeLayout.encode(blocks)))
        assertEquals(listOf(clock), HomeLayout.decode("clock\nnonsense\nstack:\napp:"))
    }
}
