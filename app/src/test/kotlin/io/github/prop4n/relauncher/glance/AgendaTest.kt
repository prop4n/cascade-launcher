package io.github.prop4n.relauncher.glance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgendaTest {

    private val minute = 60_000L
    private val hour = 60 * minute
    private val now = 1_000_000_000_000L

    private fun event(id: Long, startsIn: Long, lasts: Long = hour, allDay: Boolean = false) =
        AgendaEvent(id, "Event $id", now + startsIn, now + startsIn + lasts, allDay)

    @Test
    fun theNextEventWithinTheHourSaysHowSoon() {
        val line = Agenda.next(listOf(event(1, 25 * minute)), now, hour)
        assertEquals(AgendaLine.Soon(event(1, 25 * minute), 25), line)
    }

    @Test
    fun aLaterEventShowsAtItsTime() {
        val line = Agenda.next(listOf(event(1, 2 * hour)), now, 3 * hour)
        assertEquals(AgendaLine.Later(event(1, 2 * hour)), line)
    }

    @Test
    fun eventsBeyondTheHorizonAreLeftOut() {
        assertNull(Agenda.next(listOf(event(1, 2 * hour)), now, hour))
        assertNull(Agenda.next(listOf(event(1, minute)), now, 0L))
    }

    @Test
    fun anEventThatJustStartedComesFirst() {
        val started = event(1, -5 * minute)
        val coming = event(2, 10 * minute)
        assertEquals(AgendaLine.Now(started), Agenda.next(listOf(coming, started), now, hour))
    }

    @Test
    fun aLongBlockDoesNotHideAMeetingAboutToStart() {
        val workday = event(1, -3 * hour, lasts = 8 * hour)
        val meeting = event(2, 20 * minute)
        assertEquals(AgendaLine.Soon(meeting, 20), Agenda.next(listOf(workday, meeting), now, hour))
        assertEquals(AgendaLine.Until(workday), Agenda.next(listOf(workday), now, hour))
    }

    @Test
    fun allDayAndFinishedEventsAreIgnored() {
        assertNull(Agenda.next(listOf(event(1, 0, lasts = 24 * hour, allDay = true), event(2, -2 * hour)), now, hour))
    }

    @Test
    fun todayLooksUntilTheEndOfTheDay() {
        assertEquals(5 * hour, Agenda.horizon(AgendaRange.TODAY, now, now + 5 * hour))
        assertEquals(0L, Agenda.horizon(AgendaRange.OFF, now, now + 5 * hour))
        assertEquals(3 * hour, Agenda.horizon(AgendaRange.THREE_HOURS, now, now + 5 * hour))
    }
}
