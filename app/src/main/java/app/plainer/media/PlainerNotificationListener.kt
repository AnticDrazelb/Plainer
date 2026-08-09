package app.plainer.media

import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Plainer does not care about notifications themselves — binding this service is
 * simply the only way the platform hands out [android.media.session.MediaSessionManager]
 * access, which is what drives the now-playing panel.
 */
class PlainerNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected.value = false
    }

    companion object {
        val connected = MutableStateFlow(false)
    }
}
