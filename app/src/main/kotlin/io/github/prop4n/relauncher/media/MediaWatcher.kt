package io.github.prop4n.relauncher.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.prop4n.relauncher.notifications.NotificationStore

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

    private val appContext = context.applicationContext
    private val loader = java.util.concurrent.Executors.newSingleThreadExecutor()

    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val component = NotificationStore.listenerComponent(context)
    private val main = Handler(Looper.getMainLooper())
    private var controllers: List<MediaController> = emptyList()
    private var shown: MediaController? = null
    private var started = false

    /**
     * The art shown and where it came from: the bitmap the app handed over, or the address of an
     * image it pointed to. It is redone whenever that source changes, not only with the track:
     * apps often send a track's details first and its cover a moment later.
     */
    private var artSource: Any? = null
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
        val bitmap = metadata?.let(::bitmapOf)
        val address = if (bitmap == null) metadata?.let(::addressOf) else null
        val source: Any? = bitmap ?: address
        if (source !== artSource && source != artSource) {
            artSource = source
            when {
                bitmap != null -> showArt(Bitmap.createScaledBitmap(bitmap, artPx, artPx, true))
                address != null -> {
                    showArt(null)
                    load(address)
                }
                else -> showArt(null)
            }
        }
        return NowPlaying(controller.packageName, title, artist, art, playing, tone)
    }

    private fun showArt(scaled: Bitmap?) {
        art = scaled
        tone = scaled?.let {
            val pixels = IntArray(it.width * it.height)
            it.getPixels(pixels, 0, it.width, 0, 0, it.width, it.height)
            CoverTone.of(pixels)
        }
    }

    /** A cover the app only points to is read in the background, at the size it is shown. */
    private fun load(address: String) {
        loader.execute {
            val loaded = try {
                val uri = android.net.Uri.parse(address)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    appContext.contentResolver.loadThumbnail(uri, android.util.Size(artPx, artPx), null)
                } else {
                    appContext.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                }?.let { Bitmap.createScaledBitmap(it, artPx, artPx, true) }
            } catch (_: Exception) {
                // Gone, not shared with us, or not an image: the player shows the app's icon.
                null
            }
            main.post {
                if (artSource != address || loaded == null) return@post
                showArt(loaded)
                update()
            }
        }
    }

    fun close() = loader.shutdownNow()

    private fun bitmapOf(metadata: MediaMetadata): Bitmap? =
        metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    private fun addressOf(metadata: MediaMetadata): String? =
        listOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadata.METADATA_KEY_ART_URI,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
        ).firstNotNullOfOrNull { key -> metadata.getString(key)?.takeIf { it.isNotBlank() } }
}
