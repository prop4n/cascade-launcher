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
     * The line under the app name: when, then either how many or what the latest says. The time
     * comes first so a long message never pushes it off the end. [words] are in the user's language.
     */
    fun describe(summary: NotificationSummary, now: Long, showContent: Boolean, words: NotificationWords): String {
        val age = age(now - summary.latest.postTime, words)
        val count = words.count(summary.count)
        if (!showContent) return "$count · $age"
        val title = summary.latest.title?.trim().orEmpty()
        val text = summary.latest.text?.trim().orEmpty()
        val content = when {
            title.isNotEmpty() && text.isNotEmpty() -> "$title: $text"
            else -> title.ifEmpty { text }
        }
        return if (content.isEmpty()) "$count · $age" else "$age · $content"
    }

    fun age(elapsedMs: Long, words: NotificationWords): String = when {
        elapsedMs < MINUTE -> words.now
        elapsedMs < HOUR -> words.minutes(elapsedMs / MINUTE)
        elapsedMs < DAY -> words.hours(elapsedMs / HOUR)
        else -> words.days(elapsedMs / DAY)
    }
}

/** The few words the notification lines are made of, in the user's language. */
interface NotificationWords {
    /** "New" for one notification, "3 new" for more. */
    fun count(count: Int): String
    val now: String
    fun minutes(count: Long): String
    fun hours(count: Long): String
    fun days(count: Long): String
}

/** The words from the app's resources, so they follow the language the app is shown in. */
class ResourceWords(private val context: android.content.Context) : NotificationWords {
    private val res get() = context.resources
    override fun count(count: Int) =
        if (count == 1) {
            context.getString(io.github.prop4n.relauncher.R.string.notification_new_single)
        } else {
            res.getQuantityString(io.github.prop4n.relauncher.R.plurals.notifications_new, count, count)
        }
    override val now: String get() = context.getString(io.github.prop4n.relauncher.R.string.age_now)
    override fun minutes(count: Long) = context.getString(io.github.prop4n.relauncher.R.string.age_minutes, count)
    override fun hours(count: Long) = context.getString(io.github.prop4n.relauncher.R.string.age_hours, count)
    override fun days(count: Long) = context.getString(io.github.prop4n.relauncher.R.string.age_days, count)
}
