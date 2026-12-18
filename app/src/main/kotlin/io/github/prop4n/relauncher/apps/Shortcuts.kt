package io.github.prop4n.relauncher.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import androidx.core.graphics.drawable.toBitmap
import io.github.prop4n.relauncher.icons.FlatGlyph
import java.util.concurrent.Executors

/** An app's shortcuts, such as "New message" or "Camera". Only the default launcher may read them. */
class Shortcuts(private val context: Context) {

    /** [flat] marks a one-color glyph, which the panel draws in its own ink to keep it visible. */
    class Shortcut(val info: ShortcutInfo, val label: String, val icon: Bitmap?, val flat: Boolean)

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Reads the shortcuts and draws their icons off the main thread, then hands them back on it. */
    fun load(app: App, iconPx: Int, onReady: (List<Shortcut>) -> Unit) {
        worker.execute {
            val shortcuts = query(app).map { info ->
                val label = (info.shortLabel ?: info.longLabel)?.toString().orEmpty()
                val icon = icon(info, iconPx)
                Shortcut(info, label, icon, icon != null && icon.isFlatGlyph())
            }.filter { it.label.isNotEmpty() }
            main.post { onReady(shortcuts) }
        }
    }

    fun launch(shortcut: Shortcut, sourceBounds: Rect?) {
        try {
            launcherApps.startShortcut(shortcut.info, sourceBounds, null)
        } catch (_: RuntimeException) {
            // The shortcut was removed or its profile locked since it was listed.
        }
    }

    fun close() = worker.shutdownNow()

    private fun query(app: App): List<ShortcutInfo> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.component.packageName)
            .setActivity(app.component)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC)
        val found = try {
            launcherApps.getShortcuts(query, app.user).orEmpty()
        } catch (_: RuntimeException) {
            // A locked profile or a user that is not running yet.
            emptyList()
        }
        return ShortcutOrder.pick(found.filter { it.isEnabled }, { it.isDeclaredInManifest }, { it.rank })
    }

    private fun Bitmap.isFlatGlyph(): Boolean {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        return FlatGlyph.isFlat(pixels)
    }

    private fun icon(info: ShortcutInfo, sizePx: Int): Bitmap? = try {
        launcherApps.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)?.toBitmap(sizePx, sizePx)
    } catch (_: RuntimeException) {
        null
    }
}
