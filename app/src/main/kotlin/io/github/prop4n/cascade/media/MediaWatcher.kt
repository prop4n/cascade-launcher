package io.github.prop4n.cascade.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.prop4n.cascade.notifications.NotificationStore

/** What is playing, reduced to what a home screen row shows. [art] is already scaled to the icon. */
data class NowPlaying(
    val packageName: String,
    val title: String?,
    val artist: String?,
    val art: Bitmap?,
    val playing: Boolean,
    /** A dark shade of the cover, for the player drawn in the cover's color. */
    val coverTone: Int? = null,
)

/**
 * Follows the media sessions of the phone and keeps the one worth showing. Reading sessions
 * relies on the notification access; without it, nothing is shown. Runs only while started.
 */
class MediaWatcher(context: Context, private val artPx: Int, private val onChange: () -> Unit) {

    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val component = NotificationStore.listenerComponent(context)
    private val main = Handler(Looper.getMainLooper())
    private var controllers: List<MediaController> = emptyList()
    private var shown: MediaController? = null
    private var started = false

    /** The art scaled for the last track, kept so a play or pause does not scale it again. */
    private var artFor: Any? = null
    private var art: Bitmap? = null
    private var tone: Int? = null

    var current: NowPlaying? = null
        private set

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = update()
        override fun onMetadataChanged(metadata: MediaMetadata?) = update()
        override fun onSessionDestroyed() = update()
    }

    fun start() {
        if (started) return
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, main)
            started = true
            follow(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            // No notification access yet.
        }
    }

    fun stop() {
        if (!started) return
        started = false
        manager.removeOnActiveSessionsChangedListener(sessionsListener)
        follow(emptyList())
    }

    fun playPause() {
        val controller = shown ?: return
        if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun next() = shown?.transportControls?.skipToNext()

    fun previous() = shown?.transportControls?.skipToPrevious()

    private fun follow(sessions: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = sessions
        sessions.forEach { it.registerCallback(callback, main) }
        update()
    }

    private fun update() {
        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val states = controllers.mapNotNull { controller ->
            val state = controller.playbackState ?: return@mapNotNull null
            if (controller.metadata == null) return@mapNotNull null
            val playing = state.state == PlaybackState.STATE_PLAYING || state.state == PlaybackState.STATE_BUFFERING
            // The state's own clock says when it last changed; turned into wall time.
            val changedAt = now - (elapsed - state.lastPositionUpdateTime)
            controller to SessionState(controller.packageName, playing, changedAt)
        }
        val chosen = MediaChoice.pick(states.map { it.second }, now)
        val controller = states.firstOrNull { it.second === chosen }?.first
        shown = controller
        val next = if (controller == null || chosen == null) null else describe(controller, chosen.playing)
        if (next != current) {
            current = next
            onChange()
        }
    }

    private fun describe(controller: MediaController, playing: Boolean): NowPlaying {
        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.ifEmpty { null }
        val artist = (metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST))?.trim()?.ifEmpty { null }
        val track = listOf(controller.packageName, title, artist)
        if (track != artFor) {
            artFor = track
            art = metadata?.let(::artOf)?.let { Bitmap.createScaledBitmap(it, artPx, artPx, true) }
            tone = art?.let { scaled ->
                val pixels = IntArray(scaled.width * scaled.height)
                scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
                CoverTone.of(pixels)
            }
        }
        return NowPlaying(controller.packageName, title, artist, art, playing, tone)
    }

    private fun artOf(metadata: MediaMetadata): Bitmap? =
        metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
}
