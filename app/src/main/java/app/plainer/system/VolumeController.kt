package app.plainer.system

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Music-stream volume, kept in sync with hardware knobs and steering-wheel buttons. */
class VolumeController(private val context: Context) {

    private val audio: AudioManager? =
        ContextCompat.getSystemService(context, AudioManager::class.java)

    private val _level = MutableStateFlow(0f)

    /** Current music volume, 0f..1f. */
    val level: StateFlow<Float> = _level.asStateFlow()

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = sync()
    }

    private val max: Int
        get() = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0).coerceAtLeast(1)

    fun start() {
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                observer,
            )
        }
        sync()
    }

    fun stop() {
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
    }

    fun sync() {
        val current = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        _level.value = current.toFloat() / max
    }

    fun set(fraction: Float) {
        val audio = audio ?: return
        val target = (fraction.coerceIn(0f, 1f) * max).toInt().coerceIn(0, max)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
        _level.value = target.toFloat() / max
    }

    fun nudge(steps: Int) {
        val audio = audio ?: return
        val direction = if (steps >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        repeat(kotlin.math.abs(steps)) {
            runCatching { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0) }
        }
        sync()
    }
}
