package app.plainer.media

import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

data class MediaSource(
    val packageName: String,
    val label: String,
)

data class NowPlaying(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val album: String,
    val art: ImageBitmap?,
    val accent: Color?,
    val isPlaying: Boolean,
    val duration: Long,
    val reportedPosition: Long,
    val positionUpdatedAt: Long,
    val playbackSpeed: Float,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
    val canSeek: Boolean,
) {
    /** PlaybackState only reports a position sample, so extrapolate between updates. */
    fun positionNow(now: Long = SystemClock.elapsedRealtime()): Long {
        if (!isPlaying || positionUpdatedAt <= 0L) return reportedPosition.coerceAtLeast(0L)
        val elapsed = now - positionUpdatedAt
        val speed = if (playbackSpeed <= 0f) 1f else playbackSpeed
        val projected = reportedPosition + (elapsed * speed).toLong()
        return if (duration > 0L) projected.coerceIn(0L, duration) else projected.coerceAtLeast(0L)
    }
}

data class MediaState(
    val hasAccess: Boolean = false,
    val sources: List<MediaSource> = emptyList(),
    val nowPlaying: NowPlaying? = null,
)
