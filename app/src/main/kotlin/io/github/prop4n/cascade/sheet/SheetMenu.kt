package io.github.prop4n.cascade.sheet

import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import io.github.prop4n.cascade.home.padForSystemBars
import io.github.prop4n.cascade.theme.Palette

/** A sheet that rises from the bottom with a title and a short list of actions. */
class SheetMenu(private val activity: Activity, private val palette: Palette) {

    class Item(val iconRes: Int, val label: String, val onClick: () -> Unit)

    private val density = activity.resources.displayMetrics.density

    private fun dp(value: Int) = (value * density).toInt()

    fun show(title: String, icon: Bitmap?, items: List<Item>) {
        val dialog = Dialog(activity).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
        }
        val sheet = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(palette.sheet)
                val r = dp(32).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            padForSystemBars(top = false)
        }

        sheet.addView(header(title, icon))
        items.forEach { item ->
            sheet.addView(row(item) {
                dialog.dismiss()
                item.onClick()
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) })
        }

        // The window covers the whole screen so the sheet can run under the navigation bar;
        // its own bottom padding keeps the content clear of it. A tap outside the sheet closes it.
        sheet.isClickable = true
        val root = FrameLayout(activity).apply {
            setOnClickListener { dialog.dismiss() }
            addView(sheet, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ))
        }
        dialog.setContentView(root)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setDimAmount(0.5f)
            WindowCompat.setDecorFitsSystemWindows(this, false)
            // A dialog window keeps a black navigation bar unless told otherwise; paint it like the
            // sheet so the sheet's color runs unbroken behind the gesture handle.
            @Suppress("DEPRECATION")
            navigationBarColor = palette.sheet
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) isNavigationBarContrastEnforced = false
        }
        dialog.show()
    }

    private fun header(title: String, icon: Bitmap?) = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), 0, dp(8), dp(8))
        if (icon != null) {
            addView(ImageView(activity).apply { setImageBitmap(icon) }, LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                marginEnd = dp(16)
            })
        }
        addView(TextView(activity).apply {
            text = title
            textSize = 22f
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            setTextColor(palette.text)
            setSingleLine()
        })
    }

    private fun row(item: Item, onTap: () -> Unit) = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(12), dp(16), dp(12))
        background = GradientDrawable().apply {
            setColor(palette.raised(2))
            cornerRadius = dp(16).toFloat()
        }
        setOnClickListener { onTap() }

        addView(badge(item.iconRes), LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(16) })
        addView(TextView(activity).apply {
            text = item.label
            textSize = 17f
            setTextColor(palette.text)
        })
    }

    private fun badge(iconRes: Int): View = ImageView(activity).apply {
        setImageResource(iconRes)
        setColorFilter(palette.onBadge)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(9), dp(9), dp(9), dp(9))
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(palette.badge)
        }
    }
}
