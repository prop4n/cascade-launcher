package io.github.prop4n.cascade.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import io.github.prop4n.cascade.search.AppSearch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Keeps the list of launchable apps in sync with the system.
 * Listeners are always called on the main thread.
 */
class AppRepository(context: Context) {

    fun interface Listener {
        fun onAppsChanged(apps: List<AppEntry>)
    }

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<Listener>()
    private var executor: ExecutorService? = null

    var apps: List<AppEntry> = emptyList()
        private set

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = reload()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reload()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reload()
        override fun onPackagesAvailable(
            packageNames: Array<out String>, user: UserHandle, replacing: Boolean,
        ) = reload()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>, user: UserHandle, replacing: Boolean,
        ) = reload()
    }

    fun start() {
        executor = Executors.newSingleThreadExecutor()
        launcherApps.registerCallback(callback, mainHandler)
        reload()
    }

    fun stop() {
        launcherApps.unregisterCallback(callback)
        executor?.shutdownNow()
        executor = null
        listeners.clear()
    }

    fun addListener(listener: Listener) {
        listeners += listener
    }

    fun find(key: String): AppEntry? = apps.firstOrNull { it.key == key }

    fun launch(entry: AppEntry, sourceBounds: Rect? = null) {
        launcherApps.startMainActivity(entry.component, entry.user, sourceBounds, null)
    }

    fun showAppInfo(entry: AppEntry) {
        launcherApps.startAppDetailsActivity(entry.component, entry.user, null, null)
    }

    private fun reload() {
        executor?.execute {
            val loaded = userManager.userProfiles
                .flatMap { user ->
                    launcherApps.getActivityList(null, user).map { info ->
                        AppEntry(
                            info.label.toString(),
                            info.componentName,
                            user,
                            userManager.getSerialNumberForUser(user),
                        )
                    }
                }
                .sortedBy { AppSearch.normalize(it.label) }
            mainHandler.post {
                apps = loaded
                listeners.toList().forEach { it.onAppsChanged(loaded) }
            }
        }
    }
}
