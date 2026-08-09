package app.plainer.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mirrors whatever media app is currently playing (Spotify, a local player, the
 * Bluetooth AVRCP bridge, …) into a single state object, and forwards transport
 * commands back to it.
 */
class MediaSessionRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private val handler = Handler(Looper.getMainLooper())
    private val listenerComponent = ComponentName(context, PlainerNotificationListener::class.java)
    private val manager: MediaSessionManager? by lazy {
        runCatching {
            context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        }.getOrNull()
    }

    private val _state = MutableStateFlow(MediaState())
    val state: StateFlow<MediaState> = _state.asStateFlow()

    private var controllers: List<MediaController> = emptyList()
    private var attached: MediaController? = null

    /** Package the driver picked from the source dropdown; sticky while it is alive. */
    private var preferredPackage: String? = null

    private var accentCache: Pair<Bitmap, Color>? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list -> bind(list.orEmpty()) }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            refresh()
        }
    }

    fun start() {
        scope.launch {
            PlainerNotificationListener.connected.collect { refresh() }
        }
        refresh()
    }

    /** Re-reads permission state and the active session list. Cheap; call it on resume. */
    fun refresh() {
        val hasAccess = hasNotificationAccess()
        if (!hasAccess) {
            detach()
            controllers = emptyList()
            _state.value = MediaState(hasAccess = false)
            return
        }
        val mgr = manager ?: return
        runCatching {
            mgr.removeOnActiveSessionsChangedListener(sessionsListener)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
            bind(mgr.getActiveSessions(listenerComponent))
        }.onFailure {
            Log.w(TAG, "Cannot read media sessions", it)
            _state.value = MediaState(hasAccess = false)
        }
    }

    fun selectSource(packageName: String) {
        preferredPackage = packageName
        bind(controllers)
    }

    fun playPause() = withController { controller ->
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) controller.transportControls.pause() else controller.transportControls.play()
    }

    fun next() = withController { it.transportControls.skipToNext() }

    fun previous() = withController { it.transportControls.skipToPrevious() }

    fun seekTo(positionMs: Long) = withController { it.transportControls.seekTo(positionMs) }

    fun hasNotificationAccess(): Boolean = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }.getOrDefault(false)

    private fun withController(block: (MediaController) -> Unit) {
        val controller = attached ?: return
        runCatching { block(controller) }.onFailure { Log.w(TAG, "Transport command failed", it) }
    }

    private fun bind(sessions: List<MediaController>) {
        controllers = sessions.filter { it.packageName != context.packageName }
        val next = pick(controllers)
        if (next?.sessionToken != attached?.sessionToken) {
            detach()
            attached = next
            next?.registerCallback(controllerCallback, handler)
        }
        publish()
    }

    /** Preferred app wins, then anything actually playing, then the first session. */
    private fun pick(candidates: List<MediaController>): MediaController? {
        val preferred = preferredPackage
        candidates.firstOrNull { it.packageName == preferred }?.let { return it }
        candidates.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?.let { return it }
        candidates.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
            ?.let { return it }
        return candidates.firstOrNull()
    }

    private fun detach() {
        attached?.let { runCatching { it.unregisterCallback(controllerCallback) } }
        attached = null
    }

    private fun publish() {
        val sources = controllers.map { MediaSource(it.packageName, appLabel(it.packageName)) }
        val controller = attached
        if (controller == null) {
            _state.value = MediaState(hasAccess = true, sources = sources, nowPlaying = null)
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val artBitmap = metadata?.artwork()
        val actions = playback?.actions ?: 0L

        val nowPlaying = NowPlaying(
            packageName = controller.packageName,
            appLabel = appLabel(controller.packageName),
            title = metadata?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString().orEmpty(),
            artist = metadata?.firstText(
                MediaMetadata.METADATA_KEY_ARTIST,
                MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
                MediaMetadata.METADATA_KEY_AUTHOR,
            ).orEmpty(),
            album = metadata?.getText(MediaMetadata.METADATA_KEY_ALBUM)?.toString().orEmpty(),
            art = artBitmap?.asImageBitmap(),
            accent = artBitmap?.let { accentCache?.takeIf { cached -> cached.first == it }?.second },
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            reportedPosition = playback?.position ?: 0L,
            positionUpdatedAt = playback?.lastPositionUpdateTime ?: 0L,
            playbackSpeed = playback?.playbackSpeed ?: 1f,
            canSkipNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canSkipPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            canSeek = actions and PlaybackState.ACTION_SEEK_TO != 0L,
        )

        _state.value = MediaState(hasAccess = true, sources = sources, nowPlaying = nowPlaying)

        if (artBitmap != null && accentCache?.first != artBitmap) {
            computeAccent(artBitmap)
        }
    }

    /** Palette work is slow enough to matter on a head unit CPU, so keep it off the UI thread. */
    private fun computeAccent(bitmap: Bitmap) {
        scope.launch {
            val color = withContext(Dispatchers.Default) {
                runCatching {
                    val palette = Palette.from(bitmap).clearFilters().maximumColorCount(12).generate()
                    val rgb = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    rgb?.let { Color(it) }
                }.getOrNull()
            } ?: return@launch
            accentCache = bitmap to color
            val current = _state.value
            val playing = current.nowPlaying ?: return@launch
            if (playing.art != null) {
                _state.value = current.copy(nowPlaying = playing.copy(accent = color))
            }
        }
    }

    private fun appLabel(packageName: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun MediaMetadata.artwork(): Bitmap? =
        getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    private fun MediaMetadata.firstText(vararg keys: String): String? =
        keys.asSequence()
            .mapNotNull { getText(it)?.toString() }
            .firstOrNull { it.isNotBlank() }

    private companion object {
        const val TAG = "PlainerMedia"
    }
}
