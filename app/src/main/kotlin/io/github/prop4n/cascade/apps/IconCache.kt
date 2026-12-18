package io.github.prop4n.cascade.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache

/**
 * App icons rendered once at the size they are shown, in the system's own icon shape, and kept
 * in a bounded cache: the launcher never holds the whole set of drawables in memory.
 */
class IconCache(context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val cache = LruCache<String, Bitmap>(MAX_ICONS)

    fun get(app: App, sizePx: Int): Bitmap? {
        val key = "${app.key}@$sizePx"
        cache.get(key)?.let { return it }
        val info = launcherApps.resolveActivity(Intent().setComponent(app.component), app.user) ?: return null
        val drawable = info.getBadgedIcon(0) ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(Canvas(bitmap))
        cache.put(key, bitmap)
        return bitmap
    }

    private companion object {
        const val MAX_ICONS = 64
    }
}
