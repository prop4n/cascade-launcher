package io.github.prop4n.relauncher.wave

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.ColorUtils
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.dpf

/**
 * The alphabet along the right edge. At rest it is a quiet column of small letters. Under the
 * thumb it becomes a wave: the letters near the finger grow and lean out towards the screen,
 * the one under the finger leads, and each new letter ticks in the hand.
 *
 * Only the narrow rail at the edge starts a scrub; touches elsewhere pass through to the views
 * below, so the wide view can draw the wave without stealing the screen.
 */
class WaveIndexView(context: Context) : View(context) {

    interface Listener {
        /** The finger has moved onto [letter]. */
        fun onScrub(letter: Char)

        /** The finger has lifted while on [letter]. */
        fun onRelease(letter: Char)
    }

    var listener: Listener? = null

    var ink: WallpaperInk = WallpaperInk.LIGHT
        set(value) {
            field = value
            invalidate()
        }

    /** Whether each new letter ticks in the hand. */
    var haptics = true

    private var letters: List<Char> = emptyList()
    private var bottomInset = 0

    private val railWidth = context.dpf(RAIL_DP)
    private val restSize = context.dpf(REST_TEXT_DP)
    private val slotMax = context.dpf(SLOT_MAX_DP)
    private val spread = context.dpf(SPREAD_DP)
    private val reach = context.dpf(REACH_DP)
    private val shadow = context.dpf(6f)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private var bandTop = 0f
    private var bandHeight = 0f
    private var fingerY = 0f
    private var current = -1

    /** How awake the wave is: 0 at rest, 1 while scrubbing. Animated, never jumps. */
    private var strength = 0f
    private var strengthAnimator: ValueAnimator? = null

    init {
        contentDescription = context.getString(io.github.prop4n.relauncher.R.string.wave_description)
    }

    fun setLetters(newLetters: List<Char>) {
        letters = newLetters
        layoutBand()
        invalidate()
    }

    fun setBottomInset(px: Int) {
        bottomInset = px
        layoutBand()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        layoutBand()
    }

    /** The letters gather low on the screen, where the thumb rests, never taller than needed. */
    private fun layoutBand() {
        val bottom = height - bottomInset - context.dpf(BOTTOM_GAP_DP)
        val available = bottom - height * TOP_LIMIT
        bandHeight = minOf(available, letters.size * slotMax).coerceAtLeast(0f)
        bandTop = bottom - bandHeight
    }

    override fun onDraw(canvas: Canvas) {
        if (letters.isEmpty()) return
        val restX = width - railWidth / 2f
        letters.forEachIndexed { i, letter ->
            val cy = WaveMath.slotCenter(i, bandTop, bandHeight, letters.size)
            val pull = if (strength > 0f) WaveMath.influence(cy - fingerY, spread) * strength else 0f
            val isCurrent = i == current && strength > 0f

            paint.textSize = restSize * (1f + (MAX_SCALE - 1f) * pull)
            paint.typeface = if (isCurrent) Type.medium else Type.regular
            paint.color = ColorUtils.blendARGB(ink.muted, ink.text, pull)
            paint.setShadowLayer(shadow * pull, 0f, 0f, ink.shadow)
            val x = restX - reach * pull
            val baseline = cy - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(letter.toString(), x, baseline, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (letters.isEmpty() || event.x < width - railWidth) return false
                parent.requestDisallowInterceptTouchEvent(true)
                current = -1
                animateStrength(1f, WAKE_MS)
                follow(event.y)
            }
            MotionEvent.ACTION_MOVE -> follow(event.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                animateStrength(0f, SETTLE_MS)
                if (current >= 0) listener?.onRelease(letters[current])
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun follow(y: Float) {
        fingerY = y
        val slot = WaveMath.slotAt(y, bandTop, bandHeight, letters.size)
        if (slot != current && slot >= 0) {
            current = slot
            if (haptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            listener?.onScrub(letters[slot])
        }
        invalidate()
    }

    private fun animateStrength(target: Float, durationMs: Long) {
        strengthAnimator?.cancel()
        strengthAnimator = ValueAnimator.ofFloat(strength, target).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                strength = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private companion object {
        /** Width of the touchable edge, in dp. The view itself is wider to leave room for the wave. */
        const val RAIL_DP = 36f
        const val REST_TEXT_DP = 11f
        /** Letters never spread further apart than this, so a short alphabet stays compact. */
        const val SLOT_MAX_DP = 22f
        const val SPREAD_DP = 46f
        /** How far the letter under the finger leans out from the edge. */
        const val REACH_DP = 58f
        const val MAX_SCALE = 2.6f
        const val BOTTOM_GAP_DP = 28f
        /** The column never reaches above this fraction of the screen. */
        const val TOP_LIMIT = 0.28f
        const val WAKE_MS = 140L
        const val SETTLE_MS = 320L
    }
}
