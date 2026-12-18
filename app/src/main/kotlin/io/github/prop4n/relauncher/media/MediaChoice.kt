package io.github.prop4n.relauncher.media

/** One app's media session, as far as choosing which one to show goes. */
data class SessionState(val packageName: String, val playing: Boolean, val changedAt: Long)

object MediaChoice {

    /** How long a paused player stays on the home screen. */
    const val LINGER_MS = 10 * 60_000L

    /**
     * The session to show: the first one playing, in the system's order of importance; else the
     * one paused most recently, while it is recent enough to be resumed.
     */
    fun pick(sessions: List<SessionState>, now: Long, linger: Long = LINGER_MS): SessionState? =
        sessions.firstOrNull { it.playing }
            ?: sessions.filter { now - it.changedAt <= linger }.maxByOrNull { it.changedAt }
}
