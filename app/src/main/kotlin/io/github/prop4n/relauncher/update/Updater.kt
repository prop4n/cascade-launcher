package io.github.prop4n.relauncher.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import io.github.prop4n.relauncher.BuildConfig
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.home.HomeActivity
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** A published release: its version and the APK to install it. */
data class Release(val version: String, val apkUrl: String, val pageUrl: String)

/**
 * Looks for a newer release of reLauncher on its GitHub page, and installs it through the system
 * installer, which asks the user to confirm. Nothing else is sent or fetched: one request to the
 * releases of this repository, and the APK when the user says yes.
 */
class Updater(context: Context) {

    private val context = context.applicationContext
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    /** Development builds are signed with another key: updates are only for released ones. */
    val canUpdate: Boolean get() = !BuildConfig.DEBUG

    /** Calls [onResult] on the main thread with a newer release, or null when there is none or no answer. */
    fun check(onResult: (Release?) -> Unit) {
        worker.execute {
            val release = try {
                latest()
            } catch (_: Exception) {
                null
            }
            main.post { onResult(release?.takeIf { Versions.isNewer(it.version, currentVersion) }) }
        }
    }

    private fun latest(): Release? {
        val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "reLauncher")
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val assets = json.optJSONArray("assets") ?: return null
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
            Release(json.getString("tag_name"), apk.getString("browser_download_url"), json.optString("html_url"))
        } finally {
            connection.disconnect()
        }
    }

    /** Whether Android lets reLauncher install apps; if not, [askInstallPermission] opens the switch for it. */
    fun mayInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun askInstallPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Downloads the release and hands it to the system installer; [onFailed] runs on the main thread. */
    fun install(release: Release, onFailed: () -> Unit) {
        worker.execute {
            val ok = try {
                val apk = download(release)
                commit(apk)
                true
            } catch (_: Exception) {
                false
            }
            if (!ok) main.post(onFailed)
        }
    }

    private fun download(release: Release): File {
        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val file = File(folder, "reLauncher-${release.version}.apk")
        val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
        connection.setRequestProperty("User-Agent", "reLauncher")
        connection.instanceFollowRedirects = true
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = DOWNLOAD_TIMEOUT_MS
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK)
            connection.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
        } finally {
            connection.disconnect()
        }
        return file
    }

    private fun commit(apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("reLauncher.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val status = PendingIntent.getBroadcast(context, id, Intent(context, InstallReceiver::class.java), flags)
            session.commit(status.intentSender)
        }
    }

    /** A notification for the release, if the user lets reLauncher post them. Tapping it offers the update. */
    fun notify(release: Release) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, HomeActivity::class.java).setAction(ACTION_SHOW_UPDATE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_available, Versions.parse(release.version)?.joinToString(".") ?: release.version))
            .setContentText(context.getString(R.string.update_tap_to_install))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun close() = worker.shutdownNow()

    companion object {
        const val ACTION_SHOW_UPDATE = "io.github.prop4n.relauncher.SHOW_UPDATE"
        private const val LATEST_URL = "https://api.github.com/repos/prop4n/relauncher/releases/latest"
        private const val CHANNEL = "updates"
        private const val NOTIFICATION_ID = 1
        private const val TIMEOUT_MS = 10_000
        private const val DOWNLOAD_TIMEOUT_MS = 60_000

        /** How long to wait between two checks made on their own. */
        const val CHECK_EVERY_MS = 12 * 60 * 60_000L
    }
}

/** Hears back from the system installer: asks the user to confirm, or says the update failed. */
class InstallReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> android.widget.Toast.makeText(context, R.string.update_failed, android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
