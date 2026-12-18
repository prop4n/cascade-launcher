package io.github.prop4n.relauncher.notifications

/** One notification, reduced to what the home screen needs. [appKey] is "profile/package". */
data class NotificationInfo(
    val appKey: String,
    val postTime: Long,
    val title: String?,
    val text: String?,
    val ongoing: Boolean,
    val groupSummary: Boolean,
    /** The system's key for this notification, to open or dismiss it. */
    val key: String = "",
    /** Whether opening it should also clear it. */
    val autoCancel: Boolean = false,
)

/** What an app has waiting: how many, and the most recent one. */
data class NotificationSummary(val count: Int, val latest: NotificationInfo)

object Notifications {

    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR
    const val PANEL_LIMIT = 4

    /**
     * Groups notifications by app. Ongoing ones (music playing, downloads) and group summaries
     * are left out: they are not something new to read, and summaries would count twice.
     */
    fun summarize(items: List<NotificationInfo>): Map<String, NotificationSummary> =
        items.filter { !it.ongoing && !it.groupSummary }
            .groupBy { it.appKey }
            .mapValues { (_, list) -> NotificationSummary(list.size, list.maxBy { it.postTime }) }

    /** What one app has waiting, newest first, for its quick panel. Ongoing ones are kept: music can be resumed from there. */
    fun forApp(items: List<NotificationInfo>, appKey: String, limit: Int = PANEL_LIMIT): List<NotificationInfo> =
        items.filter { it.appKey == appKey && !it.groupSummary }
            .sortedByDescending { it.postTime }
            .take(limit)

    /**
     * The line under the app name: when, then either how many or what the latest says.
     * The time comes first so a long message never pushes it off the end.
     */
    fun describe(summary: NotificationSummary, now: Long, showContent: Boolean): String {
        val age = age(now - summary.latest.postTime)
        if (!showContent) {
            val count = if (summary.count == 1) "New" else "${summary.count} new"
            return "$count · $age"
        }
        val title = summary.latest.title?.trim().orEmpty()
        val text = summary.latest.text?.trim().orEmpty()
        val content = when {
            title.isNotEmpty() && text.isNotEmpty() -> "$title: $text"
            else -> title.ifEmpty { text }
        }
        return if (content.isEmpty()) "${if (summary.count == 1) "New" else "${summary.count} new"} · $age" else "$age · $content"
    }

    fun age(elapsedMs: Long): String = when {
        elapsedMs < MINUTE -> "now"
        elapsedMs < HOUR -> "${elapsedMs / MINUTE} min"
        elapsedMs < DAY -> "${elapsedMs / HOUR} h"
        else -> "${elapsedMs / DAY} d"
    }
}
