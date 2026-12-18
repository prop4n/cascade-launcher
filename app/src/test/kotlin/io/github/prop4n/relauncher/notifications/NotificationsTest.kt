package io.github.prop4n.relauncher.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationsTest {

    private val english = object : NotificationWords {
        override fun count(count: Int) = if (count == 1) "New" else "$count new"
        override val now = "now"
        override fun minutes(count: Long) = "$count min"
        override fun hours(count: Long) = "$count h"
        override fun days(count: Long) = "$count d"
    }

    private val now = 1_000_000_000L

    private fun note(app: String, minutesAgo: Long, title: String? = "Alex", text: String? = "On my way",
                     ongoing: Boolean = false, summary: Boolean = false) =
        NotificationInfo(app, now - minutesAgo * 60_000, title, text, ongoing, summary)

    @Test
    fun notificationsAreCountedPerApp() {
        val summaries = Notifications.summarize(listOf(note("0/a", 5), note("0/a", 2), note("0/b", 9)))
        assertEquals(2, summaries.getValue("0/a").count)
        assertEquals(1, summaries.getValue("0/b").count)
    }

    @Test
    fun theLatestNotificationIsKept() {
        val summaries = Notifications.summarize(listOf(note("0/a", 30, title = "Old"), note("0/a", 2, title = "Recent")))
        assertEquals("Recent", summaries.getValue("0/a").latest.title)
    }

    @Test
    fun ongoingNotificationsAndGroupSummariesAreLeftOut() {
        val summaries = Notifications.summarize(listOf(
            note("0/music", 1, ongoing = true),
            note("0/chat", 1, summary = true),
            note("0/chat", 1),
        ))
        assertTrue("0/music" !in summaries)
        assertEquals(1, summaries.getValue("0/chat").count)
    }

    @Test
    fun withoutContentOnlyTheCountAndAgeShow() {
        val one = Notifications.summarize(listOf(note("0/a", 7))).getValue("0/a")
        val two = Notifications.summarize(listOf(note("0/a", 7), note("0/a", 9))).getValue("0/a")
        assertEquals("New · 7 min", Notifications.describe(one, now, showContent = false, english))
        assertEquals("2 new · 7 min", Notifications.describe(two, now, showContent = false, english))
    }

    @Test
    fun withContentTheAgeComesFirstThenTheMessage() {
        val one = Notifications.summarize(listOf(note("0/a", 7))).getValue("0/a")
        assertEquals("7 min · Alex: On my way", Notifications.describe(one, now, showContent = true, english))
    }

    @Test
    fun aMissingTitleOrTextStillReadsWell() {
        val noText = Notifications.summarize(listOf(note("0/a", 3, text = null))).getValue("0/a")
        val nothing = Notifications.summarize(listOf(note("0/a", 3, title = null, text = null))).getValue("0/a")
        assertEquals("3 min · Alex", Notifications.describe(noText, now, showContent = true, english))
        assertEquals("New · 3 min", Notifications.describe(nothing, now, showContent = true, english))
    }

    @Test
    fun agesReadNaturally() {
        assertEquals("now", Notifications.age(20_000, english))
        assertEquals("59 min", Notifications.age(59 * 60_000L, english))
        assertEquals("2 h", Notifications.age(2 * 3_600_000L + 5, english))
        assertEquals("3 d", Notifications.age(3 * 86_400_000L, english))
    }

    @Test
    fun anAppsPanelListsItsOwnNotificationsNewestFirst() {
        val items = listOf(
            note("0/a", 30, title = "Old"),
            note("0/b", 1, title = "Other app"),
            note("0/a", 2, title = "Recent"),
            note("0/a", 1, title = "Summary", summary = true),
            note("0/a", 5, title = "Playing", ongoing = true),
        )
        val titles = Notifications.forApp(items, "0/a").map { it.title }
        assertEquals(listOf("Recent", "Playing", "Old"), titles)
    }

    @Test
    fun anAppsPanelShowsOnlyAFew() {
        val items = (1..9L).map { note("0/a", it) }
        assertEquals(2, Notifications.forApp(items, "0/a", limit = 2).size)
    }
}
