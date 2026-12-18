package io.github.prop4n.relauncher.glance

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import java.util.concurrent.Executors

/**
 * Reads the coming events from the phone's calendars, off the main thread, and says when they
 * change. Declined invitations and hidden calendars are left out. Needs the calendar permission.
 */
class CalendarReader(private val context: Context, private val onChange: () -> Unit) {

    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var watching = false

    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = onChange()
    }

    fun hasAccess(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun watch() {
        if (watching || !hasAccess()) return
        watching = true
        context.contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, observer)
    }

    fun unwatch() {
        if (!watching) return
        watching = false
        context.contentResolver.unregisterContentObserver(observer)
    }

    /** The events touching the next [horizonMs], handed back on the main thread. */
    fun load(now: Long, horizonMs: Long, onReady: (List<AgendaEvent>) -> Unit) {
        if (!hasAccess() || horizonMs <= 0L) {
            onReady(emptyList())
            return
        }
        worker.execute {
            val events = query(now - DAY_MS, now + horizonMs)
            main.post { onReady(events) }
        }
    }

    fun close() = worker.shutdownNow()

    private fun query(from: Long, to: Long): List<AgendaEvent> {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from)
            ContentUris.appendId(it, to)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val selection = "${CalendarContract.Instances.VISIBLE} = 1 AND " +
            "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}"
        return try {
            context.contentResolver.query(uri, projection, selection, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(AgendaEvent(
                            id = c.getLong(0),
                            title = c.getString(1)?.trim().orEmpty(),
                            begin = c.getLong(2),
                            end = c.getLong(3),
                            allDay = c.getInt(4) != 0,
                        ))
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60_000L
    }
}
