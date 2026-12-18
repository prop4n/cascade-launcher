package io.github.prop4n.cascade.apps

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.core.content.ContextCompat
import io.github.prop4n.cascade.icons.Categories
import io.github.prop4n.cascade.icons.IconLook
import io.github.prop4n.cascade.icons.glyph
import io.github.prop4n.cascade.settings.IconStyle
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * App icons rendered once at the size they are shown and kept in a bounded cache, so the
 * launcher never holds the whole set of drawables in memory.
 *
 * Resolving and drawing an icon can take tens of milliseconds, so [load] does it on a worker
 * thread and answers on the main thread; nothing waits for an icon while you type or scroll.
 */
class IconCache(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val cache = LruCache<String, Bitmap>(MAX_ICONS)
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Callbacks waiting for an icon that is already being drawn. Touched on the main thread only. */
    private val pending = HashMap<String, MutableList<(Bitmap?) -> Unit>>()

    /** Changing the look drops every icon drawn in the old one. */
    var look = IconLook(IconStyle.ORIGINAL, 0, 0)
        set(value) {
            if (field == value) return
            field = value
            cache.evictAll()
        }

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
        val look = look
        worker.execute {
            val bitmap = draw(app, sizePx, look)
            main.post {
                if (bitmap != null && look == this.look) cache.put(key, bitmap)
                pending.remove(key)?.forEach { it(bitmap) }
            }
        }
    }

    /** Blocking load, for the rare single icon that must be there at once (the action sheet). */
    fun get(app: App, sizePx: Int): Bitmap? =
        cache.get(keyOf(app, sizePx)) ?: draw(app, sizePx, look)?.also { cache.put(keyOf(app, sizePx), it) }

    fun close() {
        worker.shutdownNow()
    }

    private fun draw(app: App, sizePx: Int, look: IconLook): Bitmap? {
        val info = launcherApps.resolveActivity(Intent().setComponent(app.component), app.user) ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        when (look.style) {
            IconStyle.ORIGINAL -> {
                val drawable = info.getBadgedIcon(0) ?: return null
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
            }
            IconStyle.THEMED -> drawThemed(canvas, info.getIcon(0) ?: return null, sizePx, look)
            IconStyle.GLYPHS -> drawGlyph(canvas, app, sizePx, look)
        }
        return bitmap
    }

    /** A disc in the tile color, clipping whatever is drawn on it. */
    private fun tile(canvas: Canvas, sizePx: Int, color: Int) {
        val radius = sizePx / 2f
        canvas.clipPath(Path().apply { addCircle(radius, radius, radius, Path.Direction.CW) })
        canvas.drawCircle(radius, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    /**
     * The app's monochrome layer in the glyph color. Apps without one are turned to grayscale and
     * mapped between the two theme colors, so they sit with the others instead of shouting.
     */
    private fun drawThemed(canvas: Canvas, icon: Drawable, sizePx: Int, look: IconLook) {
        tile(canvas, sizePx, look.tile)
        val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && icon is AdaptiveIconDrawable) icon.monochrome else null
        if (mono != null) {
            mono.mutate().setTint(look.glyph)
            drawLayer(canvas, mono, sizePx)
            return
        }
        val tone = toneFilter(look)
        if (icon is AdaptiveIconDrawable) {
            icon.background?.let { drawLayer(canvas, it.mutate().also { d -> d.colorFilter = tone }, sizePx) }
            icon.foreground?.let { drawLayer(canvas, it.mutate().also { d -> d.colorFilter = tone }, sizePx) }
        } else {
            icon.mutate().colorFilter = tone
            val inset = (sizePx * LEGACY_INSET).toInt()
            icon.setBounds(inset, inset, sizePx - inset, sizePx - inset)
            icon.draw(canvas)
        }
    }

    private fun drawGlyph(canvas: Canvas, app: App, sizePx: Int, look: IconLook) {
        tile(canvas, sizePx, look.tile)
        val declared = try {
            launcherApps.getApplicationInfo(app.component.packageName, 0, app.user).category
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        val category = Categories.classify(app.label, app.component.packageName, declared)
        val glyph = ContextCompat.getDrawable(appContext, category.glyph())?.mutate() ?: return
        glyph.setTint(look.glyph)
        val inset = (sizePx * GLYPH_INSET).toInt()
        glyph.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        glyph.draw(canvas)
    }

    /** Adaptive layers are 108 dp across but only the central 72 dp is meant to be seen. */
    private fun drawLayer(canvas: Canvas, layer: Drawable, sizePx: Int) {
        val overflow = (sizePx * LAYER_OVERFLOW).toInt()
        layer.setBounds(-overflow, -overflow, sizePx + overflow, sizePx + overflow)
        layer.draw(canvas)
    }

    /** Maps each pixel's brightness from the glyph color (dark) to the tile color (light). */
    private fun toneFilter(look: IconLook): ColorMatrixColorFilter {
        fun channel(color: Int, shift: Int) = ((color shr shift) and 0xFF).toFloat()
        fun row(shift: Int): FloatArray {
            val span = (channel(look.tile, shift) - channel(look.glyph, shift)) / 255f
            return floatArrayOf(span * LUMA_R, span * LUMA_G, span * LUMA_B, 0f, channel(look.glyph, shift))
        }
        return ColorMatrixColorFilter(ColorMatrix(row(16) + row(8) + row(0) + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
    }

    private fun keyOf(app: App, sizePx: Int) = "${app.key}@$sizePx"

    private companion object {
        const val MAX_ICONS = 64
        /** (108 - 72) / 2 / 72 */
        const val LAYER_OVERFLOW = 0.25f
        const val GLYPH_INSET = 0.24f
        const val LEGACY_INSET = 0.12f
        const val LUMA_R = 0.2126f
        const val LUMA_G = 0.7152f
        const val LUMA_B = 0.0722f
    }
}
