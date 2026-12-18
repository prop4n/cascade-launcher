package io.github.prop4n.relauncher.widgets

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Palette
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.dp

/**
 * The widgets of one stack, in order: drag one by its handle to move it, or take it out.
 * The stack itself changes as you go; closing the panel shows the result.
 */
class StackEditor(private val host: FrameLayout) {

    class Entry(val id: Int, val info: AppWidgetProviderInfo?)

    private val context = host.context
    private var layer: FrameLayout? = null
    private var card: LinearLayout? = null
    private var onClose: (() -> Unit)? = null

    val isShowing: Boolean get() = layer != null

    fun show(
        entries: List<Entry>,
        palette: Palette,
        onMove: (Int, Int) -> Unit,
        onRemove: (Int) -> Unit,
        onAdd: () -> Unit,
        onClose: () -> Unit,
    ) {
        if (isShowing) return
        this.onClose = onClose
        val items = entries.toMutableList()
        val list = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            overScrollMode = RecyclerView.OVER_SCROLL_NEVER
        }
        lateinit var drag: ItemTouchHelper
        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = items.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
                object : RecyclerView.ViewHolder(LinearLayout(parent.context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = context.dp(60)
                    setPadding(context.dp(16), 0, context.dp(8), 0)
                    layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                }) {}

            @SuppressLint("ClickableViewAccessibility")
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val row = holder.itemView as LinearLayout
                val entry = items[position]
                row.removeAllViews()
                row.addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_drag)
                    setColorFilter(Ink.TEXT_MUTED)
                    scaleType = ImageView.ScaleType.CENTER
                    setOnTouchListener { _, event ->
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) drag.startDrag(holder)
                        false
                    }
                }, LinearLayout.LayoutParams(context.dp(40), context.dp(48)).apply { marginEnd = context.dp(8) })
                row.addView(ImageView(context).apply {
                    setImageDrawable(entry.info?.loadIcon(context, context.resources.displayMetrics.densityDpi))
                }, LinearLayout.LayoutParams(context.dp(32), context.dp(32)).apply { marginEnd = context.dp(14) })
                row.addView(TextView(context).apply {
                    text = entry.info?.loadLabel(context.packageManager) ?: context.getString(R.string.widgets_title)
                    textSize = 16f
                    typeface = Type.label
                    setTextColor(Ink.TEXT)
                    setSingleLine()
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_close)
                    setColorFilter(Ink.TEXT_MUTED)
                    scaleType = ImageView.ScaleType.CENTER
                    contentDescription = context.getString(R.string.widget_remove)
                    setOnClickListener {
                        val at = holder.bindingAdapterPosition
                        if (at == RecyclerView.NO_POSITION) return@setOnClickListener
                        val gone = items.removeAt(at)
                        notifyItemRemoved(at)
                        onRemove(gone.id)
                        if (items.isEmpty()) dismiss()
                    }
                }, LinearLayout.LayoutParams(context.dp(48), context.dp(48)))
            }
        }
        list.adapter = adapter
        drag = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
            override fun onMove(rv: RecyclerView, from: RecyclerView.ViewHolder, to: RecyclerView.ViewHolder): Boolean {
                val a = from.bindingAdapterPosition
                val b = to.bindingAdapterPosition
                items.add(b, items.removeAt(a))
                adapter.notifyItemMoved(a, b)
                onMove(a, b)
                rv.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                return true
            }

            override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) = Unit
            override fun isLongPressDragEnabled() = false
        })
        drag.attachToRecyclerView(list)

        val bottom = ViewCompat.getRootWindowInsets(host)?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding(0, context.dp(20), 0, context.dp(10))
            background = GradientDrawable().apply {
                setColor(palette.panel)
                cornerRadius = context.dp(28).toFloat()
            }
            addView(TextView(context).apply {
                setText(R.string.stack_title)
                textSize = 20f
                typeface = Type.medium
                setTextColor(Ink.TEXT)
                setPadding(context.dp(22), 0, context.dp(22), context.dp(10))
            })
            addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(TextView(context).apply {
                setText(R.string.stack_add)
                textSize = 16f
                typeface = Type.medium
                setTextColor(palette.onAccent)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = context.dp(24).toFloat()
                    setColor(palette.accent)
                }
                setOnClickListener {
                    dismiss()
                    onAdd()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(48)).apply {
                setMargins(context.dp(16), context.dp(12), context.dp(16), context.dp(6))
            })
        }
        val scrim = ColorDrawable(Ink.SCRIM).apply { alpha = 0 }
        val layer = FrameLayout(context).apply {
            background = scrim
            isClickable = true
            setOnClickListener { dismiss() }
            addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
                setMargins(context.dp(12), 0, context.dp(12), context.dp(12) + bottom)
            })
        }
        this.layer = layer
        this.card = card
        host.addView(layer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        card.doOnLayout {
            it.translationY = it.height.toFloat()
            it.animate().translationY(0f).setDuration(RISE_MS).setInterpolator(DecelerateInterpolator(2.2f)).start()
            ObjectAnimator.ofInt(scrim, "alpha", 0, 255).setDuration(RISE_MS).start()
        }
    }

    fun dismiss() {
        val layer = layer ?: return
        val card = card ?: return
        this.layer = null
        this.card = null
        ObjectAnimator.ofInt(layer.background, "alpha", 255, 0).setDuration(FALL_MS).start()
        card.animate().translationY(card.height.toFloat() * 1.2f).setDuration(FALL_MS)
            .setInterpolator(AccelerateInterpolator(1.5f))
            .withEndAction { host.removeView(layer) }
            .start()
        onClose?.invoke()
        onClose = null
    }

    private companion object {
        const val RISE_MS = 300L
        const val FALL_MS = 170L
    }
}
