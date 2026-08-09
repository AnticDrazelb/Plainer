package app.plainer.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.plainer.AppContainer
import app.plainer.settings.DockItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlainerViewModel(private val container: AppContainer) : ViewModel() {

    val settings = container.settings.settings
    val media = container.media.state
    val apps = container.apps.apps
    val location = container.location.location
    val locationPermission = container.location.permissionGranted
    val volume = container.volume.level

    /**
     * Drives the seek bar. Media sessions only publish a position sample, so the
     * UI has to re-read the extrapolated position on a timer.
     */
    val ticker: StateFlow<Long> = flow {
        while (true) {
            emit(SystemClock.elapsedRealtime())
            delay(TICK_MS)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(2_000), SystemClock.elapsedRealtime())

    fun onResume() {
        container.media.refresh()
        container.location.start()
        container.volume.sync()
        container.apps.refresh()
    }

    fun onPause() {
        container.location.stop()
    }

    fun playPause() = container.media.playPause()
    fun next() = container.media.next()
    fun previous() = container.media.previous()
    fun seekTo(positionMs: Long) = container.media.seekTo(positionMs)
    fun selectSource(packageName: String) = container.media.selectSource(packageName)
    fun refreshMedia() = container.media.refresh()

    fun setVolume(fraction: Float) = container.volume.set(fraction)

    fun startLocation() = container.location.start()

    fun setDockItem(index: Int, item: DockItem) = edit { it.setDockItem(index, item) }
    fun removeDockItem(index: Int) = edit { it.removeDockItem(index) }
    fun appendDockItem(item: DockItem) = edit { repo ->
        repo.setDock(settings.value.dock + item)
    }

    fun resetDock() = edit { it.resetDock() }
    fun setNavigationApp(packageName: String?) = edit { it.setNavigationApp(packageName) }
    fun setPhoneApp(packageName: String?) = edit { it.setPhoneApp(packageName) }
    fun setMediaApp(packageName: String?) = edit { it.setMediaApp(packageName) }
    fun setKeepScreenOn(value: Boolean) = edit { it.setKeepScreenOn(value) }
    fun setImmersive(value: Boolean) = edit { it.setImmersive(value) }
    fun set24HourClock(value: Boolean) = edit { it.set24HourClock(value) }
    fun setFollowLocation(value: Boolean) = edit { it.setFollowLocation(value) }
    fun setSpeedInMph(value: Boolean) = edit { it.setSpeedInMph(value) }

    private fun edit(block: suspend (app.plainer.settings.SettingsRepository) -> Unit) {
        viewModelScope.launch { block(container.settings) }
    }

    companion object {
        private const val TICK_MS = 500L

        fun factory(container: AppContainer) = viewModelFactory {
            initializer { PlainerViewModel(container) }
        }
    }
}
