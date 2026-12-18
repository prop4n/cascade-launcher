package io.github.prop4n.relauncher.glance

/** How far ahead the clock looks for the next event. */
enum class AgendaRange { OFF, HOUR, THREE_HOURS, TODAY }

/** One calendar event, as far as the home screen needs it. Times are epoch milliseconds. */
data class AgendaEvent(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean)

/** What the line under the clock says about an event. */
sealed interface AgendaLine {
    val event: AgendaEvent

    /** Started a moment ago. */
    data class Now(override val event: AgendaEvent) : AgendaLine

    /** Starts within the hour: "in 25 min". */
    data class Soon(override val event: AgendaEvent, val minutes: Int) : AgendaLine

    /** Starts later: at its time. */
    data class Later(override val event: AgendaEvent) : AgendaLine

    /** Running for a while already, with nothing else coming: until it ends. */
    data class Until(override val event: AgendaEvent) : AgendaLine
}

object Agenda {

    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE

    /** An event that began less than this long ago still reads as "now". */
    const val JUST_STARTED_MS = 15 * MINUTE

    /** How far ahead to look, given the range and when the day ends. */
    fun horizon(range: AgendaRange, now: Long, endOfDay: Long): Long = when (range) {
        AgendaRange.OFF -> 0L
        AgendaRange.HOUR -> HOUR
        AgendaRange.THREE_HOURS -> 3 * HOUR
        AgendaRange.TODAY -> (endOfDay - now).coerceAtLeast(0L)
    }

    /**
     * The event worth a line: one that has just started, else the next one to start within the
     * horizon, else one still running. A long block that began hours ago never hides a meeting
     * about to start. All-day events are left out: they are not a time to keep.
     */
    fun next(events: List<AgendaEvent>, now: Long, horizon: Long): AgendaLine? {
        if (horizon <= 0L) return null
        val timed = events.filter { !it.allDay && it.end > now && it.begin <= now + horizon }
        val running = timed.filter { it.begin <= now }.sortedByDescending { it.begin }
        val coming = timed.filter { it.begin > now }.sortedBy { it.begin }
        running.firstOrNull { now - it.begin < JUST_STARTED_MS }?.let { return AgendaLine.Now(it) }
        coming.firstOrNull()?.let { event ->
            val minutes = ((event.begin - now + MINUTE - 1) / MINUTE).toInt()
            return if (event.begin - now < HOUR) AgendaLine.Soon(event, minutes) else AgendaLine.Later(event)
        }
        return running.firstOrNull()?.let { AgendaLine.Until(it) }
    }
}
