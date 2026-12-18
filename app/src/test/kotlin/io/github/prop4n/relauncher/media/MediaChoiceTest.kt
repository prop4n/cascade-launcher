package io.github.prop4n.relauncher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaChoiceTest {

    private val now = 100_000_000L
    private val minute = 60_000L

    @Test
    fun aPlayingSessionWinsOverARecentlyPausedOne() {
        val chosen = MediaChoice.pick(listOf(
            SessionState("podcasts", playing = false, changedAt = now - minute),
            SessionState("music", playing = true, changedAt = now - 30 * minute),
        ), now)
        assertEquals("music", chosen?.packageName)
    }

    @Test
    fun theSystemsOrderBreaksTiesBetweenPlayingSessions() {
        val chosen = MediaChoice.pick(listOf(
            SessionState("first", playing = true, changedAt = now - 9 * minute),
            SessionState("second", playing = true, changedAt = now),
        ), now)
        assertEquals("first", chosen?.packageName)
    }

    @Test
    fun theMostRecentlyPausedSessionStaysForAWhile() {
        val chosen = MediaChoice.pick(listOf(
            SessionState("older", playing = false, changedAt = now - 8 * minute),
            SessionState("newer", playing = false, changedAt = now - 2 * minute),
        ), now)
        assertEquals("newer", chosen?.packageName)
    }

    @Test
    fun aPlayerPausedLongAgoIsGone() {
        assertNull(MediaChoice.pick(listOf(SessionState("music", playing = false, changedAt = now - 11 * minute)), now))
        assertNull(MediaChoice.pick(emptyList(), now))
    }
}
