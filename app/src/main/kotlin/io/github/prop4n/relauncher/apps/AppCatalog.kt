package io.github.prop4n.relauncher.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import io.github.prop4n.relauncher.core.Text
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Every launchable app of every profile, kept current by the system's package callbacks. */
class AppCatalog(context: Context) {

    fun interface Listener {
        fun onChanged(apps: List<App>)
    }

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var worker: ExecutorService? = null
    private var listener: Listener? = null

    var apps: List<App> = emptyList()
        private set

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
        override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) = reload()
    }

    fun start(listener: Listener) {
        this.listener = listener
        worker = Executors.newSingleThreadExecutor()
        launcherApps.registerCallback(callback, main)
        reload()
    }

    fun stop() {
        launcherApps.unregisterCallback(callback)
        worker?.shutdownNow()
        worker = null
        listener = null
    }

    fun find(key: String): App? = apps.firstOrNull { it.key == key }

    fun launch(app: App, sourceBounds: Rect?) {
        launcherApps.startMainActivity(app.component, app.user, sourceBounds, null)
    }

    fun showDetails(app: App, sourceBounds: Rect?) {
        launcherApps.startAppDetailsActivity(app.component, app.user, sourceBounds, null)
    }

    private fun reload() {
        worker?.execute {
            val loaded = users.userProfiles.flatMap { user -> appsOf(user) }.sortedBy { Text.fold(it.label) }
            main.post {
                apps = loaded
                listener?.onChanged(loaded)
            }
        }
    }

    private fun appsOf(user: UserHandle): List<App> = try {
        val profile = users.getSerialNumberForUser(user)
        launcherApps.getActivityList(null, user).map { App(it.label.toString(), it.componentName, user, profile) }
    } catch (_: SecurityException) {
        // A locked private space refuses to list its apps; it simply shows nothing until unlocked.
        emptyList()
    }
}
