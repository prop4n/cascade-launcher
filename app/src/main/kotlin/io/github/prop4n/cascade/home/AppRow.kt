package io.github.prop4n.cascade.home

import android.content.Context
import android.graphics.Bitmap
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.applyType
import io.github.prop4n.cascade.theme.horizontalGravity

/** One app in a list: an optional icon, then the label. Shared by the home screen and the drawer. */
class AppRow(context: Context) : LinearLayout(context) {

    private val density = resources.displayMetrics.density
    private val icon = ImageView(context)
    private val label = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(icon)
        addView(label, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        label.setSingleLine()
        label.ellipsize = TextUtils.TruncateAt.END
    }

    fun bind(text: String, appearance: Appearance, sizeSp: Int, heightPx: Int, iconBitmap: Bitmap?) {
        layoutParams = (layoutParams ?: ViewGroup.MarginLayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            heightPx,
        )).also { it.height = heightPx }

        if (iconBitmap != null) {
            icon.setImageBitmap(iconBitmap)
            icon.layoutParams = LayoutParams(iconBitmap.width, iconBitmap.height).apply {
                marginEnd = (16 * density).toInt()
            }
            icon.visibility = VISIBLE
        } else {
            icon.setImageDrawable(null)
            icon.visibility = GONE
        }

        label.text = appearance.textCase.apply(text)
        label.applyType(appearance, sizeSp)
        label.gravity = Gravity.CENTER_VERTICAL or appearance.alignment.horizontalGravity()
    }
}
