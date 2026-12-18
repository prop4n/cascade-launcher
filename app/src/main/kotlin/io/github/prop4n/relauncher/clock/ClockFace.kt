package io.github.prop4n.relauncher.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.dpf
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The time in one of the clock faces: digits in a row or a column, or numerals around a dial with
 * hands. It follows the minute on its own while attached.
 */
class ClockFace(context: Context) : View(context) {

    private var style = ClockStyle.CLASSIC
    private var layout = ClockLayout.ROW
    private var sizePx = 0f
    private var lines: List<String> = emptyList()
    private var hour = 0
    private var minute = 0

    /** A fixed time shown instead of the clock's, in 24-hour time, for previews. */
    var sample: Pair<Int, Int>? = null

    /** For previews: the size is chosen so the face fits a square of this many pixels, centered. */
    var fitPx = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val bounds = Rect()
    private var pad = 0f

    private val ticker = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = update()
    }

    fun configure(style: ClockStyle, layout: ClockLayout, sizeSp: Int, weight: Int, ink: WallpaperInk) {
        this.style = style
        this.layout = layout
        paint.typeface = ClockFonts.typeface(context, style, weight)
        paint.letterSpacing = style.tracking
        paint.fontFeatureSettings = "tnum"
        paint.color = ink.text
        handPaint.color = ink.text
        val shadow = if (Color.alpha(ink.shadow) == 0) 0f else context.dpf(SHADOW_DP)
        if (shadow > 0f) {
            paint.setShadowLayer(shadow, 0f, context.dpf(1f), ink.shadow)
            handPaint.setShadowLayer(shadow, 0f, context.dpf(1f), ink.shadow)
        }
        pad = if (shadow > 0f) shadow + context.dpf(2f) else 0f
        sizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp * style.scale, resources.displayMetrics)
        update(force = true)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (sample == null) {
            context.registerReceiver(ticker, IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            })
        }
        update()
    }

    override fun onDetachedFromWindow() {
        if (sample == null) context.unregisterReceiver(ticker)
        super.onDetachedFromWindow()
    }

    private fun update(force: Boolean = false) {
        val now = Calendar.getInstance()
        val (h, m) = sample ?: (now.get(Calendar.HOUR_OF_DAY) to now.get(Calendar.MINUTE))
        val next = ClockText.lines(h, m, sample != null || DateFormat.is24HourFormat(context), layout)
        if (next == lines && h == hour && m == minute && !force) return
        lines = next
        hour = h
        minute = m
        contentDescription = next.joinToString(":")
        if (fitPx > 0) fit()
        requestLayout()
        invalidate()
    }

    /** Sets the size so the content fills a [fitPx] square. */
    private fun fit() {
        sizePx = FIT_PROBE
        paint.textSize = sizePx
        val (w, h) = contentSize()
        sizePx = FIT_PROBE * min(fitPx / w, fitPx / h)
    }

    /** Height of a digit at the current size. */
    private fun capHeight(): Float {
        paint.textSize = sizePx
        paint.getTextBounds("0", 0, 1, bounds)
        return bounds.height().toFloat()
    }

    private fun contentSize(): Pair<Float, Float> {
        if (style.analog) return sizePx * DIAL_SHARE to sizePx * DIAL_SHARE
        paint.textSize = sizePx
        val widest = lines.maxOf { paint.measureText(it) }
        val height = capHeight() + (lines.size - 1) * sizePx * style.leading
        return widest to height
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (fitPx > 0) {
            setMeasuredDimension(fitPx, fitPx)
            return
        }
        val (w, h) = contentSize()
        setMeasuredDimension((w + pad).toInt(), (h + 2 * pad).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val (w, h) = contentSize()
        val left = if (fitPx > 0) (width - w) / 2f else 0f
        val top = if (fitPx > 0) (height - h) / 2f else pad
        if (style.analog) {
            drawDial(canvas, left + w / 2f, top + h / 2f, w / 2f)
            return
        }
        val cap = capHeight()
        lines.forEachIndexed { i, line ->
            // Previews center each line; on the home screen they hang from the left margin.
            val x = if (fitPx > 0) left + (w - paint.measureText(line)) / 2f else left
            canvas.drawText(line, x, top + cap + i * sizePx * style.leading, paint)
        }
    }

    /**
     * Twelve, three, six and nine in sizes of their own, crowding the dial, and two hands that cut
     * a thin gap through whatever numeral they cross.
     */
    private fun drawDial(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val layer = canvas.saveLayer(null, null)
        NUMERALS.forEach { numeral ->
            paint.textSize = radius * numeral.size
            paint.getTextBounds(numeral.text, 0, numeral.text.length, bounds)
            val radians = Math.toRadians(numeral.angle.toDouble())
            val x = cx + radius * numeral.distance * sin(radians).toFloat()
            val y = cy - radius * numeral.distance * cos(radians).toFloat()
            canvas.drawText(numeral.text, x - bounds.exactCenterX(), y - bounds.exactCenterY(), paint)
        }
        val (hourAngle, minuteAngle) = ClockText.handAngles(hour, minute)
        val hands = listOf(
            Triple(hourAngle, HOUR_HAND_LENGTH, radius * HOUR_HAND_WIDTH),
            Triple(minuteAngle, MINUTE_HAND_LENGTH, radius * MINUTE_HAND_WIDTH),
        )
        hands.forEach { (angle, length, width) ->
            cutPaint.strokeWidth = width + radius * HAND_GAP
            line(canvas, cx, cy, angle, radius * length, cutPaint)
        }
        hands.forEach { (angle, length, width) ->
            handPaint.strokeWidth = width
            line(canvas, cx, cy, angle, radius * length, handPaint)
        }
        handPaint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, radius * HUB, handPaint)
        handPaint.style = Paint.Style.STROKE
        canvas.restoreToCount(layer)
    }

    private fun line(canvas: Canvas, cx: Float, cy: Float, angle: Float, length: Float, paint: Paint) {
        val radians = Math.toRadians(angle.toDouble())
        canvas.drawLine(cx, cy, cx + length * sin(radians).toFloat(), cy - length * cos(radians).toFloat(), paint)
    }

    /** A numeral of the dial: its size and distance from the center as shares of the radius. */
    private class Numeral(val text: String, val size: Float, val angle: Float, val distance: Float)

    private companion object {
        const val SHADOW_DP = 4f
        const val FIT_PROBE = 100f
        /** The dial's diameter as a multiple of the size. */
        const val DIAL_SHARE = 2f
        val NUMERALS = listOf(
            Numeral("12", 1.0f, 0f, 0.5f),
            Numeral("3", 0.82f, 90f, 0.62f),
            Numeral("6", 0.92f, 180f, 0.54f),
            Numeral("9", 0.92f, 270f, 0.58f),
        )
        const val HOUR_HAND_LENGTH = 0.46f
        const val MINUTE_HAND_LENGTH = 0.78f
        const val HOUR_HAND_WIDTH = 0.075f
        const val MINUTE_HAND_WIDTH = 0.04f
        const val HAND_GAP = 0.05f
        const val HUB = 0.07f
    }
}

/** The clock typefaces, loaded from the app's assets once per face and weight. */
object ClockFonts {

    private val cache = mutableMapOf<String, Typeface>()
    private val classic: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)

    fun typeface(context: Context, style: ClockStyle, weight: Int): Typeface {
        val font = style.font ?: return classic
        val variable = style.weights != null
        return cache.getOrPut(if (variable) "$font@$weight" else font) {
            val builder = Typeface.Builder(context.assets, "fonts/$font.ttf")
            if (variable) builder.setFontVariationSettings("'wght' $weight")
            builder.build() ?: classic
        }
    }
}
