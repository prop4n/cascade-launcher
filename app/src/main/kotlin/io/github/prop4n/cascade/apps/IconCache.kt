package io.github.prop4n.cascade.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * App icons rendered once at the size they are shown, in the system's own icon shape, and kept
 * in a bounded cache: the launcher never holds the whole set of drawables in memory.
 *
 * Resolving and drawing an icon can take tens of milliseconds, so [load] does it on a worker
 * thread and answers on the main thread; nothing waits for an icon while you type or scroll.
 */
class IconCache(context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val cache = LruCache<String, Bitmap>(MAX_ICONS)
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Callbacks waiting for an icon that is already being drawn. Touched on the main thread only. */
    private val pending = HashMap<String, MutableList<(Bitmap?) -> Unit>>()

    fun cached(app: App, sizePx: Int): Bitmap? = cache.get(keyOf(app, sizePx))

    /** Calls [onReady] on the main thread, right away if the icon is cached. */
    fun load(app: App, sizePx: Int, onReady: (Bitmap?) -> Unit) {
        val key = keyOf(app, sizePx)
        cache.get(key)?.let {
            onReady(it)
            return
        }
        pending[key]?.let {
            it += onReady
            return
        }
        pending[key] = mutableListOf(onReady)
        worker.execute {
            val bitmap = draw(app, sizePx)
            main.post {
                if (bitmap != null) cache.put(key, bitmap)
                pending.remove(key)?.forEach { it(bitmap) }
            }
        }
    }

    /** Blocking load, for the rare single icon that must be there at once (the action sheet). */
    fun get(app: App, sizePx: Int): Bitmap? =
        cache.get(keyOf(app, sizePx)) ?: draw(app, sizePx)?.also { cache.put(keyOf(app, sizePx), it) }

    fun close() {
        worker.shutdownNow()
    }

    private fun draw(app: App, sizePx: Int): Bitmap? {
        val info = launcherApps.resolveActivity(Intent().setComponent(app.component), app.user) ?: return null
        val drawable = info.getBadgedIcon(0) ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    private fun keyOf(app: App, sizePx: Int) = "${app.key}@$sizePx"

    private companion object {
        const val MAX_ICONS = 64
    }
}
