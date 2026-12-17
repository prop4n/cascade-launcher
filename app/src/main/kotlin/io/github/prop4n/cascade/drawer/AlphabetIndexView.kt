package io.github.prop4n.cascade.drawer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/** A vertical strip of letters. Touching or dragging over it reports the letter under the finger. */
class AlphabetIndexView(
    context: Context,
    private val onLetter: (Char) -> Unit,
) : View(context) {

    private var letters: List<Char> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val density = resources.displayMetrics.density

    fun setLetters(newLetters: List<Char>) {
        letters = newLetters
        invalidate()
    }

    fun setColor(color: Int) {
        paint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (letters.isEmpty()) return
        val cell = height.toFloat() / letters.size
        paint.textSize = minOf(13f * density, cell * 0.8f)
        letters.forEachIndexed { i, letter ->
            val baseline = cell * i + cell / 2 - (paint.ascent() + paint.descent()) / 2
            canvas.drawText(letter.toString(), width / 2f, baseline, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (letters.isEmpty()) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent.requestDisallowInterceptTouchEvent(true)
                val i = (event.y / height * letters.size).toInt().coerceIn(0, letters.size - 1)
                onLetter(letters[i])
            }
            MotionEvent.ACTION_UP -> performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
