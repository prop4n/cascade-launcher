package io.github.prop4n.relauncher.notifications

import android.app.Notification
import android.app.PendingIntent
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Reads the notifications so the home screen can say which apps have something new. Nothing is
 * stored or sent anywhere: the list lives in memory and is rebuilt from the system on each change.
 */
class NotificationsService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationStore.attach(this)
        publish()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = publish()

    override fun onNotificationRemoved(sbn: StatusBarNotification) = publish()

    override fun onListenerDisconnected() {
        NotificationStore.attach(null)
        NotificationStore.publish(emptyList())
    }

    fun dismiss(key: String) {
        try {
            cancelNotification(key)
        } catch (_: SecurityException) {
            // The listener was disconnected in between.
        }
    }

    private fun publish() {
        val users = getSystemService(UserManager::class.java)
        val active = try {
            activeNotifications.orEmpty()
        } catch (_: SecurityException) {
            emptyArray()
        }
        val intents = mutableMapOf<String, PendingIntent>()
        val items = active.filter { it.packageName != packageName }.map { sbn ->
            val notification = sbn.notification
            notification.contentIntent?.let { intents[sbn.key] = it }
            val extras = notification.extras
            NotificationInfo(
                appKey = "${users.getSerialNumberForUser(sbn.user)}/${sbn.packageName}",
                postTime = sbn.postTime,
                title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                ongoing = sbn.isOngoing,
                groupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
                key = sbn.key,
                autoCancel = notification.flags and Notification.FLAG_AUTO_CANCEL != 0,
            )
        }
        NotificationStore.publish(items, intents)
    }
}
