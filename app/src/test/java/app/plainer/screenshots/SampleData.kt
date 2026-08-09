package app.plainer.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import app.plainer.apps.AppEntry
import app.plainer.media.MediaSource
import app.plainer.media.MediaState
import app.plainer.media.NowPlaying

/**
 * Stand-in content for the screenshot renders. Nothing here ships in the APK —
 * it exists so the shots show a populated screen instead of empty states.
 */
object SampleData {

    fun albumArt(from: Int = 0xFFB4472F.toInt(), to: Int = 0xFF201014.toInt()): Bitmap {
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = true
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                from, to, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

        val disc = Paint().apply {
            isAntiAlias = true
            color = 0x33FFFFFF
        }
        canvas.drawCircle(size * 0.62f, size * 0.38f, size * 0.26f, disc)
        return bitmap
    }

    fun nowPlaying(isPlaying: Boolean = true) = NowPlaying(
        packageName = "com.spotify.music",
        appLabel = "Spotify",
        title = "Blinding Lights",
        artist = "The Weeknd",
        album = "After Hours",
        art = albumArt().asImageBitmap(),
        accent = Color(0xFFD8563F),
        isPlaying = isPlaying,
        duration = 200_000L,
        reportedPosition = 74_000L,
        positionUpdatedAt = 0L,
        playbackSpeed = 1f,
        canSkipNext = true,
        canSkipPrevious = true,
        canSeek = true,
    )

    fun mediaState(hasAccess: Boolean = true) = MediaState(
        hasAccess = hasAccess,
        sources = if (hasAccess) {
            listOf(
                MediaSource("com.spotify.music", "Spotify"),
                MediaSource("com.google.android.apps.youtube.music", "YT Music"),
            )
        } else {
            emptyList()
        },
        nowPlaying = if (hasAccess) nowPlaying() else null,
    )

    private val APP_COLOURS = listOf(
        0xFF1DB954, 0xFF4285F4, 0xFFE23B2E, 0xFF7C4DFF, 0xFFFF9800,
        0xFF00ACC1, 0xFF8BC34A, 0xFFEC407A, 0xFF5C6BC0, 0xFF26A69A,
        0xFFAB47BC, 0xFFEF5350,
    )

    private val APP_NAMES = listOf(
        "Spotify" to "com.spotify.music",
        "Waze" to "com.waze",
        "YouTube Music" to "com.google.android.apps.youtube.music",
        "OsmAnd" to "net.osmand",
        "Podcasts" to "au.com.shiftyjelly.pocketcasts",
        "Radio" to "com.fm.radio",
        "Phone" to "com.android.dialer",
        "Messages" to "com.android.messaging",
        "Torque" to "org.prowl.torque",
        "Dashcam" to "com.dashcam.recorder",
        "Files" to "com.android.documentsui",
        "Bluetooth" to "com.android.bluetooth",
    )

    fun apps(): List<AppEntry> = APP_NAMES.mapIndexed { index, (label, packageName) ->
        AppEntry(
            label = label,
            packageName = packageName,
            activityName = "$packageName.MainActivity",
            icon = appIcon(label.first(), APP_COLOURS[index % APP_COLOURS.size].toInt()).asImageBitmap(),
        )
    }.sortedBy { it.label.lowercase() }

    private fun appIcon(letter: Char, colour: Int): Bitmap {
        val size = 144
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawCircle(
            size / 2f, size / 2f, size / 2f,
            Paint().apply {
                isAntiAlias = true
                color = colour
            },
        )
        canvas.drawText(
            letter.toString(),
            size / 2f,
            size * 0.66f,
            Paint().apply {
                isAntiAlias = true
                color = 0xFFFFFFFF.toInt()
                textSize = size * 0.5f
                textAlign = Paint.Align.CENTER
            },
        )
        return bitmap
    }
}
