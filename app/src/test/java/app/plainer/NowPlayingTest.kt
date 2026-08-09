package app.plainer

import app.plainer.media.NowPlaying
import org.junit.Assert.assertEquals
import org.junit.Test

class NowPlayingTest {

    private fun track(
        isPlaying: Boolean = true,
        duration: Long = 200_000L,
        reportedPosition: Long = 30_000L,
        positionUpdatedAt: Long = 1_000L,
        playbackSpeed: Float = 1f,
    ) = NowPlaying(
        packageName = "com.spotify.music",
        appLabel = "Spotify",
        title = "Blinding Lights",
        artist = "The Weeknd",
        album = "After Hours",
        art = null,
        accent = null,
        isPlaying = isPlaying,
        duration = duration,
        reportedPosition = reportedPosition,
        positionUpdatedAt = positionUpdatedAt,
        playbackSpeed = playbackSpeed,
        canSkipNext = true,
        canSkipPrevious = true,
        canSeek = true,
    )

    @Test
    fun `a paused track stays where the session left it`() {
        assertEquals(30_000L, track(isPlaying = false).positionNow(now = 99_000L))
    }

    @Test
    fun `a playing track advances with wall time`() {
        assertEquals(35_000L, track().positionNow(now = 6_000L))
    }

    @Test
    fun `playback speed scales the extrapolation`() {
        assertEquals(40_000L, track(playbackSpeed = 2f).positionNow(now = 6_000L))
    }

    @Test
    fun `position never runs past the end of the track`() {
        assertEquals(200_000L, track().positionNow(now = 10_000_000L))
    }

    @Test
    fun `a session that never reported an update time is trusted as-is`() {
        assertEquals(30_000L, track(positionUpdatedAt = 0L).positionNow(now = 500_000L))
    }

    @Test
    fun `live streams without a duration keep counting up`() {
        assertEquals(35_000L, track(duration = 0L).positionNow(now = 6_000L))
    }
}
