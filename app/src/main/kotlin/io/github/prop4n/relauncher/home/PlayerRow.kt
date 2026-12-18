package io.github.prop4n.relauncher.home

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import io.github.prop4n.relauncher.R
import io.github.prop4n.relauncher.media.NowPlaying
import io.github.prop4n.relauncher.media.PlayerStyle
import io.github.prop4n.relauncher.ui.Ink
import io.github.prop4n.relauncher.ui.Type
import io.github.prop4n.relauncher.ui.WallpaperInk
import io.github.prop4n.relauncher.ui.dp
import io.github.prop4n.relauncher.ui.onWallpaper

/**
 * The track playing, with its controls, in one of four looks: a plain row on the wallpaper, a
 * card, a card in the cover's color, or a single line with only play and pause.
 */
class PlayerRow(context: Context) : LinearLayout(context) {

    interface Controls {
        fun previous()
        fun playPause()
        fun next()
    }

    /** How the row is drawn, given by the adapter from the user's choices. */
    class Look(
        val style: PlayerStyle,
        val ink: WallpaperInk,
        val panel: Int,
        val labelSp: Float,
        val rowHeightPx: Int,
        val iconGapPx: Int,
        val showArt: Boolean,
    )

    private val art = ImageView(context).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    private val title = TextView(context).apply {
        typeface = Type.label
        setSingleLine()
        ellipsize = TextUtils.TruncateAt.END
    }
    private val artist = TextView(context).apply {
        typeface = Type.regular
        textSize = ARTIST_SP
        setSingleLine()
        ellipsize = TextUtils.TruncateAt.END
    }
    private val previous = control(R.drawable.ic_skip_previous, R.string.media_previous) { controls?.previous() }
    private val playPause = control(R.drawable.ic_pause, R.string.media_pause) { controls?.playPause() }
    private val next = control(R.drawable.ic_skip_next, R.string.media_next) { controls?.next() }

    var controls: Controls? = null

    /** The track shown last, to fade the cover and names in when the next one starts. */
    private var shownTrack: List<String?>? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(art)
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            addView(title)
            addView(artist)
        }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val size = context.dp(CONTROL_DP)
        listOf(previous, playPause, next).forEach { addView(it, LayoutParams(size, size)) }
    }

    /** [fallbackArt] stands in for a track that has no cover: the app's own icon. */
    fun bind(track: NowPlaying, appLabel: String, fallbackArt: Bitmap?, look: Look) {
        val trackId = listOf(track.packageName, track.title, track.artist)
        if (shownTrack != null && shownTrack != trackId) {
            listOf(art, title, artist).forEach {
                it.alpha = TRACK_FADE_FROM
                it.animate().alpha(1f).setDuration(TRACK_FADE_MS).start()
            }
        }
        shownTrack = trackId
        val style = look.style
        val onCard = style == PlayerStyle.CARD || style == PlayerStyle.COVER
        val minimal = style == PlayerStyle.MINIMAL

        val cardColor = if (style == PlayerStyle.COVER) track.coverTone ?: look.panel else look.panel
        val radius = context.dp(if (onCard) CARD_CORNER_DP else ROW_CORNER_DP).toFloat()
        val mask = GradientDrawable().apply { cornerRadius = radius; setColor(Ink.TEXT) }
        val fill = if (onCard) GradientDrawable().apply { cornerRadius = radius; setColor(cardColor) } else null
        background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), fill, mask)

        val inset = context.dp(ROW_INSET_DP)
        val vertical = if (onCard) context.dp(CARD_PAD_DP) else 0
        setPadding(if (onCard) context.dp(CARD_PAD_DP) else inset, vertical, inset, vertical)
        minimumHeight = if (onCard) 0 else look.rowHeightPx
        (layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            val gap = if (onCard) context.dp(CARD_GAP_DP) else 0
            if (it.topMargin != gap) {
                it.topMargin = gap
                it.bottomMargin = gap
                layoutParams = it
            }
        }

        val artSize = context.dp(if (onCard) CARD_ART_DP else ART_DP)
        val cover = track.art ?: fallbackArt
        art.visibility = if (look.showArt && cover != null) VISIBLE else GONE
        art.layoutParams = LayoutParams(artSize, artSize).apply { marginEnd = if (onCard) context.dp(CARD_ART_GAP_DP) else look.iconGapPx }
        if (cover != null) {
            art.setImageDrawable(RoundedBitmapDrawableFactory.create(resources, cover).apply {
                cornerRadius = context.dp(if (onCard) CARD_ART_CORNER_DP else ART_CORNER_DP).toFloat()
            })
        }

        title.text = track.title ?: appLabel
        artist.text = track.artist ?: appLabel
        title.textSize = if (onCard) CARD_TITLE_SP else look.labelSp
        if (minimal) {
            title.text = listOfNotNull(track.title ?: appLabel, track.artist).joinToString(" · ")
            artist.visibility = GONE
        } else {
            artist.visibility = VISIBLE
        }
        if (onCard) {
            title.setShadowLayer(0f, 0f, 0f, 0)
            artist.setShadowLayer(0f, 0f, 0f, 0)
            title.setTextColor(Ink.TEXT)
            artist.setTextColor(Ink.TEXT_MUTED)
        } else {
            title.onWallpaper(look.ink)
            artist.onWallpaper(look.ink, muted = true)
        }

        val tint = if (onCard) Ink.TEXT else look.ink.text
        listOf(previous, playPause, next).forEach { it.setColorFilter(tint) }
        previous.visibility = if (minimal) GONE else VISIBLE
        next.visibility = if (minimal) GONE else VISIBLE
        playPause.setImageResource(if (track.playing) R.drawable.ic_pause else R.drawable.ic_play)
        playPause.contentDescription = context.getString(if (track.playing) R.string.media_pause else R.string.media_play)
    }

    private fun control(iconRes: Int, labelRes: Int, run: () -> Unit) = ImageView(context).apply {
        setImageResource(iconRes)
        scaleType = ImageView.ScaleType.CENTER
        contentDescription = context.getString(labelRes)
        val mask = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Ink.TEXT) }
        background = RippleDrawable(ColorStateList.valueOf(Ink.PRESSED), null, mask)
        setOnClickListener {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            run()
        }
    }

    private companion object {
        const val CONTROL_DP = 42
        const val ART_DP = 40
        const val ART_CORNER_DP = 10
        const val CARD_ART_DP = 56
        const val CARD_ART_CORNER_DP = 12
        const val CARD_ART_GAP_DP = 14
        const val CARD_PAD_DP = 12
        const val CARD_GAP_DP = 6
        const val CARD_CORNER_DP = 22
        const val ROW_CORNER_DP = 18
        const val ROW_INSET_DP = 8
        const val CARD_TITLE_SP = 17f
        const val ARTIST_SP = 14f
        const val TRACK_FADE_FROM = 0.15f
        const val TRACK_FADE_MS = 260L
    }
}
