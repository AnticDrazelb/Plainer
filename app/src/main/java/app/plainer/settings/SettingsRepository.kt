package app.plainer.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plainer")

/**
 * Everything the driver can configure. Kept in one blob so the UI can render from
 * a single state object instead of juggling a flow per switch.
 */
data class PlainerSettings(
    val dock: List<DockItem> = DockItem.DEFAULT_DOCK,
    val navigationApp: String? = null,
    val phoneApp: String? = null,
    val mediaApp: String? = null,
    val keepScreenOn: Boolean = true,
    val immersive: Boolean = true,
    val use24HourClock: Boolean = true,
    val followLocation: Boolean = true,
    val speedInMph: Boolean = false,
)

class SettingsRepository(private val context: Context, scope: CoroutineScope) {

    private object Keys {
        val DOCK = stringPreferencesKey("dock")
        val NAV_APP = stringPreferencesKey("navigation_app")
        val PHONE_APP = stringPreferencesKey("phone_app")
        val MEDIA_APP = stringPreferencesKey("media_app")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val IMMERSIVE = booleanPreferencesKey("immersive")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val FOLLOW_LOCATION = booleanPreferencesKey("follow_location")
        val SPEED_MPH = booleanPreferencesKey("speed_mph")
    }

    private val flow: Flow<PlainerSettings> = context.dataStore.data.map { prefs ->
        PlainerSettings(
            dock = prefs[Keys.DOCK]?.let(DockItem::decodeList) ?: DockItem.DEFAULT_DOCK,
            navigationApp = prefs[Keys.NAV_APP],
            phoneApp = prefs[Keys.PHONE_APP],
            mediaApp = prefs[Keys.MEDIA_APP],
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            immersive = prefs[Keys.IMMERSIVE] ?: true,
            use24HourClock = prefs[Keys.CLOCK_24H] ?: true,
            followLocation = prefs[Keys.FOLLOW_LOCATION] ?: true,
            speedInMph = prefs[Keys.SPEED_MPH] ?: false,
        )
    }

    val settings = flow.stateIn(scope, SharingStarted.Eagerly, PlainerSettings())

    suspend fun setDock(dock: List<DockItem>) = put { it[Keys.DOCK] = DockItem.encodeList(dock) }

    suspend fun setDockItem(index: Int, item: DockItem) {
        val current = settings.value.dock.toMutableList()
        if (index in current.indices) current[index] = item else current.add(item)
        setDock(current)
    }

    suspend fun removeDockItem(index: Int) {
        val current = settings.value.dock.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            setDock(current)
        }
    }

    suspend fun setNavigationApp(packageName: String?) = putNullable(Keys.NAV_APP, packageName)
    suspend fun setPhoneApp(packageName: String?) = putNullable(Keys.PHONE_APP, packageName)
    suspend fun setMediaApp(packageName: String?) = putNullable(Keys.MEDIA_APP, packageName)

    suspend fun setKeepScreenOn(value: Boolean) = put { it[Keys.KEEP_SCREEN_ON] = value }
    suspend fun setImmersive(value: Boolean) = put { it[Keys.IMMERSIVE] = value }
    suspend fun set24HourClock(value: Boolean) = put { it[Keys.CLOCK_24H] = value }
    suspend fun setFollowLocation(value: Boolean) = put { it[Keys.FOLLOW_LOCATION] = value }
    suspend fun setSpeedInMph(value: Boolean) = put { it[Keys.SPEED_MPH] = value }

    suspend fun resetDock() = setDock(DockItem.DEFAULT_DOCK)

    private suspend fun putNullable(key: Preferences.Key<String>, value: String?) = put { prefs ->
        if (value == null) prefs.remove(key) else prefs[key] = value
    }

    private suspend fun put(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
