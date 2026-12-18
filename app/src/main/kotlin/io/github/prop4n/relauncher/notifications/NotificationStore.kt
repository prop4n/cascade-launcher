package io.github.prop4n.relauncher.notifications

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import java.lang.ref.WeakReference

/**
 * Hands the notifications from the listener service to the home screen, which live in the same
 * process. Listeners are called on the main thread. Nothing here is written to disk.
 */
object NotificationStore {

    fun interface Listener {
        fun onNotificationsChanged()
    }

    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<Listener>()
    private var intents: Map<String, PendingIntent> = emptyMap()
    private var service: WeakReference<NotificationsService>? = null

    var active: List<NotificationInfo> = emptyList()
        private set

    var summaries: Map<String, NotificationSummary> = emptyMap()
        private set

    fun publish(items: List<NotificationInfo>, contentIntents: Map<String, PendingIntent> = emptyMap()) {
        val next = Notifications.summarize(items)
        main.post {
            active = items
            intents = contentIntents
            summaries = next
            listeners.toList().forEach { it.onNotificationsChanged() }
        }
    }

    fun forApp(appKey: String): List<NotificationInfo> = Notifications.forApp(active, appKey)

    /** Opens what the notification points to, and clears it when its app asked for that. */
    fun open(info: NotificationInfo): Boolean {
        val intent = intents[info.key] ?: return false
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else {
            null
        }
        return try {
            intent.send(null, 0, null, null, null, null, options)
            if (info.autoCancel) service?.get()?.dismiss(info.key)
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        }
    }

    internal fun attach(service: NotificationsService?) {
        this.service = service?.let(::WeakReference)
    }

    fun addListener(listener: Listener) {
        listeners += listener
    }

    fun removeListener(listener: Listener) {
        listeners -= listener
    }

    /** Whether the user has let reLauncher read notifications. */
    fun hasAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun listenerComponent(context: Context) = ComponentName(context, NotificationsService::class.java)
}
