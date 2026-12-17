package io.github.prop4n.cascade.home

import android.content.Context
import android.text.format.DateFormat
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextClock
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.applyType
import io.github.prop4n.cascade.theme.horizontalGravity
import java.util.Locale

/** Time and date. TextClock only listens to the system while it is on screen. */
class ClockHeader(context: Context) : LinearLayout(context) {

    private val time = TextClock(context)
    private val date = TextClock(context)

    init {
        orientation = VERTICAL
        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM")
        date.format12Hour = datePattern
        date.format24Hour = datePattern
        addView(time, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(date, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    fun apply(appearance: Appearance) {
        val gravity = appearance.alignment.horizontalGravity() or Gravity.CENTER_VERTICAL
        time.applyType(appearance, TIME_SIZE_SP)
        time.gravity = gravity
        date.applyType(appearance, DATE_SIZE_SP)
        date.gravity = gravity
        date.alpha = 0.85f
        visibility = if (appearance.showClock) VISIBLE else GONE
    }

    private companion object {
        const val TIME_SIZE_SP = 64
        const val DATE_SIZE_SP = 18
    }
}
