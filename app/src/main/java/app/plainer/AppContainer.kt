package app.plainer

import android.content.Context
import app.plainer.apps.AppRepository
import app.plainer.location.LocationRepository
import app.plainer.media.MediaSessionRepository
import app.plainer.settings.SettingsRepository
import app.plainer.system.VolumeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Poor-man's DI. The app is small enough that a hand-wired container beats
 * pulling in a framework — and every kilobyte matters on a head unit.
 */
class AppContainer(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = SettingsRepository(context, scope)
    val apps = AppRepository(context, scope)
    val media = MediaSessionRepository(context, scope)
    val location = LocationRepository(context)
    val volume = VolumeController(context)

    fun start() {
        apps.start()
        media.start()
        volume.start()
    }
}
