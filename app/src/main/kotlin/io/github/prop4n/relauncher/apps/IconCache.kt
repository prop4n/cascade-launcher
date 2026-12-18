package io.github.prop4n.relauncher.apps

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
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.LruCache
import androidx.core.content.ContextCompat
import io.github.prop4n.relauncher.icons.AppGlyphs
import io.github.prop4n.relauncher.icons.Categories
import io.github.prop4n.relauncher.icons.IconFill
import io.github.prop4n.relauncher.icons.IconShape
import io.github.prop4n.relauncher.icons.IconShapes
import io.github.prop4n.relauncher.icons.IconLook
import io.github.prop4n.relauncher.icons.IconPack
import io.github.prop4n.relauncher.icons.glyph
import io.github.prop4n.relauncher.settings.IconStyle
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

    /** The pack in use, read once; null when none is chosen or it cannot be read. */
    private var pack: IconPack? = null
    private var packName: String? = null

    @Synchronized
    private fun packOf(name: String?): IconPack? {
        if (name == null) return null
        if (name != packName) {
            packName = name
            pack = IconPack.load(appContext, name)
        }
        return pack
    }

    private fun draw(app: App, sizePx: Int, look: IconLook): Bitmap? {
        val info = launcherApps.resolveActivity(Intent().setComponent(app.component), app.user) ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pack = packOf(look.pack)
        val density = appContext.resources.displayMetrics.densityDpi
        val packIcon = pack?.iconFor(app.component, density)
        when {
            packIcon != null -> {
                packIcon.setBounds(0, 0, sizePx, sizePx)
                packIcon.draw(canvas)
            }
            pack != null && pack.filter.dressesOthers -> dress(canvas, pack, app, info.getIcon(0) ?: return null, sizePx, density)
            else -> drawStyled(canvas, app, info.getIcon(0), sizePx, look) ?: return null
        }
        return if (app.user == Process.myUserHandle()) bitmap else badged(bitmap, app)
    }

    /**
     * An app the pack does not cover, dressed in its style: the pack's background, the app's icon
     * shrunk onto it, cut by the pack's mask, with the pack's overlay on top.
     */
    private fun dress(canvas: Canvas, pack: IconPack, app: App, icon: Drawable, sizePx: Int, density: Int) {
        val filter = pack.filter
        filter.backFor(app.component.packageName)?.let { pack.drawable(it, density) }?.let {
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(canvas)
        }
        val layer = canvas.saveLayer(null, null)
        val inset = (sizePx * (1f - filter.scale) / 2f).toInt()
        icon.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        icon.draw(canvas)
        filter.mask?.let { pack.drawable(it, density) }?.let { mask ->
            mask.setBounds(0, 0, sizePx, sizePx)
            canvas.saveLayer(null, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) })
            mask.draw(canvas)
            canvas.restore()
        }
        canvas.restoreToCount(layer)
        filter.upon?.let { pack.drawable(it, density) }?.let {
            it.setBounds(0, 0, sizePx, sizePx)
            it.draw(canvas)
        }
    }

    /** The app's icon in one of the launcher's own styles; null when there is nothing to draw. */
    private fun drawStyled(canvas: Canvas, app: App, icon: Drawable?, sizePx: Int, look: IconLook): Unit? {
        when (look.style) {
            IconStyle.ORIGINAL -> drawOriginal(canvas, icon ?: return null, sizePx, look)
            IconStyle.THEMED -> drawThemed(canvas, icon ?: return null, sizePx, look)
            IconStyle.GLYPHS -> drawGlyph(canvas, app, sizePx, look)
        }
        return Unit
    }

    /**
     * Work and private apps get the system's badge in every style, so they can be told apart
     * from their personal twins however the icons are drawn.
     */
    private fun badged(icon: Bitmap, app: App): Bitmap {
        val sizePx = icon.width
        val badge = appContext.packageManager.getUserBadgedIcon(BitmapDrawable(appContext.resources, icon), app.user)
        if (badge is BitmapDrawable && badge.bitmap === icon) return icon
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        badge.setBounds(0, 0, sizePx, sizePx)
        badge.draw(Canvas(out))
        return out
    }

    /** The outline of the chosen shape, [inset] pixels inside the icon's square. */
    private fun shapePath(shape: IconShape, sizePx: Int, inset: Float = 0f): Path {
        val size = sizePx - 2 * inset
        val center = sizePx / 2f
        return Path().apply {
            when (shape) {
                IconShape.CIRCLE -> addCircle(center, center, size / 2f, Path.Direction.CW)
                IconShape.SQUIRCLE -> {
                    val points = IconShapes.superellipse(size / 2f)
                    moveTo(center + points[0].first, center + points[0].second)
                    points.drop(1).forEach { (x, y) -> lineTo(center + x, center + y) }
                    close()
                }
                else -> {
                    val radius = size * IconShapes.cornerShare(shape)
                    addRoundRect(RectF(inset, inset, sizePx - inset, sizePx - inset), radius, radius, Path.Direction.CW)
                }
            }
        }
    }

    /** Draws [content] cut to [mask], with smooth edges (a clip path would leave them jagged). */
    private fun masked(canvas: Canvas, mask: Path, content: (Canvas) -> Unit) {
        val outer = canvas.saveLayer(null, null)
        canvas.drawPath(mask, Paint(Paint.ANTI_ALIAS_FLAG))
        canvas.saveLayer(null, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) })
        content(canvas)
        canvas.restoreToCount(outer)
    }

    /** The app's own icon. Adaptive icons are cut to the chosen shape; older icons keep theirs. */
    private fun drawOriginal(canvas: Canvas, icon: Drawable, sizePx: Int, look: IconLook) {
        if (icon !is AdaptiveIconDrawable) {
            icon.setBounds(0, 0, sizePx, sizePx)
            icon.draw(canvas)
            return
        }
        masked(canvas, shapePath(look.shape, sizePx)) { c ->
            icon.background?.let { drawLayer(c, it, sizePx) }
            icon.foreground?.let { drawLayer(c, it, sizePx) }
        }
    }

    /**
     * Lays the tile for the chosen fill and returns the color the icon itself takes on it: the
     * glyph color on a filled tile, the text color on an outline or on bare wallpaper.
     */
    private fun base(canvas: Canvas, sizePx: Int, look: IconLook): Int = when (look.fill) {
        IconFill.FILLED -> {
            masked(canvas, shapePath(look.shape, sizePx)) { it.drawColor(look.tile) }
            look.glyph
        }
        IconFill.OUTLINE -> {
            val stroke = sizePx * OUTLINE_SHARE
            canvas.drawPath(shapePath(look.shape, sizePx, stroke / 2f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = look.ink
            })
            look.ink
        }
        IconFill.BARE -> look.ink
    }

    /**
     * The app's monochrome layer in the color the fill calls for. Apps without one are turned to
     * grayscale and mapped between the theme colors on a filled tile, or drawn as a silhouette
     * without one, so they sit with the others instead of shouting.
     */
    private fun drawThemed(canvas: Canvas, icon: Drawable, sizePx: Int, look: IconLook) {
        val color = base(canvas, sizePx, look)
        val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && icon is AdaptiveIconDrawable) icon.monochrome else null
        val inner = shapePath(look.shape, sizePx)
        if (mono != null) {
            mono.mutate().setTint(color)
            masked(canvas, inner) { drawLayer(it, mono, sizePx, layerScale(look.fill)) }
            return
        }
        val filter = if (look.fill == IconFill.FILLED) toneFilter(look) else PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        masked(canvas, inner) { c ->
            if (icon is AdaptiveIconDrawable) {
                if (look.fill == IconFill.FILLED) icon.background?.let { drawLayer(c, it.mutate().also { d -> d.colorFilter = filter }, sizePx) }
                icon.foreground?.let { drawLayer(c, it.mutate().also { d -> d.colorFilter = filter }, sizePx, layerScale(look.fill)) }
            } else {
                icon.mutate().colorFilter = filter
                val inset = (sizePx * LEGACY_INSET).toInt()
                icon.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                icon.draw(c)
            }
        }
    }

    private fun drawGlyph(canvas: Canvas, app: App, sizePx: Int, look: IconLook) {
        val color = base(canvas, sizePx, look)
        val declared = try {
            launcherApps.getApplicationInfo(app.component.packageName, 0, app.user).category
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        // A well-known app gets its own glyph; any other, the glyph of its kind.
        val res = AppGlyphs.of(app.component.packageName)
            ?: Categories.classify(app.label, app.component.packageName, declared).glyph()
        val glyph = ContextCompat.getDrawable(appContext, res)?.mutate() ?: return
        glyph.setTint(color)
        val inset = (sizePx * if (look.fill == IconFill.BARE) BARE_GLYPH_INSET else GLYPH_INSET).toInt()
        glyph.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        glyph.draw(canvas)
    }

    /** Without a tile around it, the icon grows a little to keep the same weight. */
    private fun layerScale(fill: IconFill) = if (fill == IconFill.BARE) BARE_SCALE else 1f

    /** Adaptive layers are 108 dp across but only the central 72 dp is meant to be seen. */
    private fun drawLayer(canvas: Canvas, layer: Drawable, sizePx: Int, scale: Float = 1f) {
        val extent = sizePx * (1 + 2 * LAYER_OVERFLOW) * scale
        val start = ((sizePx - extent) / 2f).toInt()
        val end = (start + extent).toInt()
        layer.setBounds(start, start, end, end)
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
        const val BARE_GLYPH_INSET = 0.12f
        const val BARE_SCALE = 1.3f
        /** Outline thickness as a share of the icon's size. */
        const val OUTLINE_SHARE = 0.06f
        const val LEGACY_INSET = 0.12f
        const val LUMA_R = 0.2126f
        const val LUMA_G = 0.7152f
        const val LUMA_B = 0.0722f
    }
}
