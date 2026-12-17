package io.github.prop4n.cascade.icons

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
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.core.content.ContextCompat
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.category.AppCategory
import io.github.prop4n.cascade.category.CategoryClassifier
import io.github.prop4n.cascade.category.IconChoice
import io.github.prop4n.cascade.settings.IconStyle
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.TilePaint

/**
 * Draws app icons into small bitmaps and keeps a bounded number of them.
 * Every style cuts icons to the same rounded square so a list reads as one set.
 */
class IconLoader(
    context: Context,
    /** The icon the user picked for an app key, if any. */
    private val choiceFor: (String) -> IconChoice?,
) {

    private val context = context.applicationContext
    private val launcherApps = this.context.getSystemService(LauncherApps::class.java)
    private val density = this.context.resources.displayMetrics.density
    private val cache = LruCache<String, Bitmap>(CACHE_ENTRIES)
    private val categories = HashMap<String, AppCategory>()

    /** Returns null when icons are turned off or the app can no longer be resolved. */
    fun load(entry: AppEntry, appearance: Appearance, sizeDp: Int = appearance.iconSizeDp): Bitmap? {
        if (appearance.iconStyle == IconStyle.NONE) return null
        val px = (sizeDp * density).toInt()
        val palette = appearance.palette
        val choice = choiceFor(entry.key)
            ?: if (appearance.iconStyle == IconStyle.CATEGORY) IconChoice.Glyph(categoryOf(entry)) else null
        val key = "${entry.key}|${appearance.iconStyle}|${appearance.tileStyle}|${appearance.tileShape}|$px|${palette.badge}|${choice?.encode()}"
        cache.get(key)?.let { return it }

        val bitmap = when (choice) {
            is IconChoice.Glyph -> glyph(choice.category, appearance, px)
            else -> {
                val info = launcherApps.resolveActivity(Intent().setComponent(entry.component), entry.user)
                    ?: return null
                val drawable = info.getIcon(0) ?: return null
                val style = if (choice == IconChoice.Own) appearance.copy(iconStyle = IconStyle.ORIGINAL) else appearance
                render(drawable, style, px)
            }
        }
        cache.put(key, bitmap)
        return bitmap
    }

    /** A category glyph on a tile in the chosen style, also used to preview the picker's choices. */
    fun glyph(category: AppCategory, appearance: Appearance, px: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val spec = TilePaint.of(appearance.tileStyle, appearance.palette)
        drawTile(canvas, px, appearance, spec)
        val glyph = ContextCompat.getDrawable(context, category.drawableRes())?.mutate() ?: return bitmap
        glyph.setTint(spec.glyph)
        val inset = (px * spec.glyphInset).toInt()
        glyph.setBounds(inset, inset, px - inset, px - inset)
        glyph.draw(canvas)
        return bitmap
    }

    /** The tile behind a glyph: a fill and/or an outline, in the chosen shape. */
    private fun drawTile(canvas: Canvas, px: Int, appearance: Appearance, spec: TilePaint) {
        val side = px.toFloat()
        val radius = side * appearance.tileShape.radiusRatio
        if (spec.fill != 0) {
            canvas.drawRoundRect(0f, 0f, side, side, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.fill })
        }
        if (spec.stroke != 0) {
            val width = spec.strokeDp * density
            val half = width / 2f
            canvas.drawRoundRect(
                half, half, side - half, side - half, radius - half, radius - half,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = width
                    color = spec.stroke
                },
            )
        }
    }

    fun categoryOf(entry: AppEntry): AppCategory = categories.getOrPut(entry.key) {
        val declared = try {
            launcherApps.getApplicationInfo(entry.component.packageName, 0, entry.user).category
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        CategoryClassifier.classify(entry.label, entry.component.packageName, declared)
    }

    private fun render(drawable: Drawable, appearance: Appearance, px: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = px * appearance.tileShape.radiusRatio
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), radius, radius, Path.Direction.CW) }
        val palette = appearance.palette

        canvas.save()
        canvas.clipPath(clip)
        val mono = if (appearance.iconStyle == IconStyle.THEMED) monochromeOf(drawable) else null
        when {
            mono != null -> {
                val spec = TilePaint.of(appearance.tileStyle, palette)
                drawTile(canvas, px, appearance, spec)
                mono.mutate().setTint(spec.glyph)
                drawLayer(canvas, mono, px)
            }
            drawable is AdaptiveIconDrawable -> {
                val tone = toneFilter(appearance)
                drawable.background?.let { drawLayer(canvas, it, px, tone) }
                drawable.foreground?.let { drawLayer(canvas, it, px, tone) }
            }
            else -> {
                drawable.colorFilter = toneFilter(appearance)
                drawable.setBounds(0, 0, px, px)
                drawable.draw(canvas)
            }
        }
        canvas.restore()
        return bitmap
    }

    /**
     * In the themed style, an icon without a monochrome layer is turned to grayscale and mapped
     * between the two badge colors, so it sits with the others instead of shouting in color.
     */
    private fun toneFilter(appearance: Appearance): ColorMatrixColorFilter? {
        if (appearance.iconStyle != IconStyle.THEMED) return null
        val light = appearance.palette.badge
        val dark = appearance.palette.onBadge
        fun channel(color: Int, shift: Int) = ((color shr shift) and 0xFF).toFloat()
        fun row(shift: Int): FloatArray {
            val span = (channel(light, shift) - channel(dark, shift)) / MAX_CHANNEL
            return floatArrayOf(span * LUMA_R, span * LUMA_G, span * LUMA_B, 0f, channel(dark, shift))
        }
        val m = row(16) + row(8) + row(0) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
        return ColorMatrixColorFilter(ColorMatrix(m))
    }

    private fun monochromeOf(drawable: Drawable): Drawable? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            drawable.monochrome
        } else {
            null
        }

    /** Adaptive layers are 108 dp wide but only the central 72 dp is ever visible. */
    private fun drawLayer(canvas: Canvas, layer: Drawable, px: Int, tone: ColorMatrixColorFilter? = null) {
        if (tone != null) layer.mutate().colorFilter = tone
        val overflow = (px * LAYER_OVERFLOW).toInt()
        layer.setBounds(-overflow, -overflow, px + overflow, px + overflow)
        layer.draw(canvas)
    }

    private companion object {
        const val CACHE_ENTRIES = 48

        const val MAX_CHANNEL = 255f
        const val LUMA_R = 0.213f
        const val LUMA_G = 0.715f
        const val LUMA_B = 0.072f

        /** (108 - 72) / 2 / 72 */
        const val LAYER_OVERFLOW = 0.25f
    }
}
