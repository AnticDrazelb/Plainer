package app.plainer.ui.home

import android.location.Location
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.plainer.apps.AppEntry
import app.plainer.media.MediaState
import app.plainer.settings.DockItem
import app.plainer.settings.PlainerSettings
import app.plainer.ui.theme.PlainerDimens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: PlainerSettings,
    media: MediaState,
    positionMs: Long,
    volume: Float,
    location: Location?,
    hasLocationPermission: Boolean,
    resolveApp: (String) -> AppEntry?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectSource: (String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onGrantMediaAccess: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onSearch: () -> Unit,
    onExpandMap: () -> Unit,
    onRequestLocation: () -> Unit,
    onDockClick: (DockItem) -> Unit,
    onDockLongClick: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock = rememberClock(settings.use24HourClock)

    Column(modifier = modifier.fillMaxSize().padding(PlainerDimens.screenPadding)) {
        Row(Modifier.fillMaxHeight().weight(1f)) {
            MapPane(
                location = location,
                hasLocationPermission = hasLocationPermission,
                follow = settings.followLocation,
                speedInMph = settings.speedInMph,
                expanded = false,
                onSearch = onSearch,
                onToggleExpand = onExpandMap,
                onRequestPermission = onRequestLocation,
                modifier = Modifier.weight(0.52f).fillMaxHeight(),
            )

            Spacer(Modifier.width(PlainerDimens.panelGap))

            MediaPane(
                state = media,
                positionMs = positionMs,
                volume = volume,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeek = onSeek,
                onSelectSource = onSelectSource,
                onOpenMediaApp = onOpenMediaApp,
                onGrantAccess = onGrantMediaAccess,
                onVolumeChange = onVolumeChange,
                modifier = Modifier.weight(0.48f).fillMaxHeight(),
            )
        }

        Spacer(Modifier.height(PlainerDimens.panelGap))

        Dock(
            items = settings.dock,
            isPlaying = media.nowPlaying?.isPlaying == true,
            clock = clock,
            resolveApp = resolveApp,
            onItemClick = onDockClick,
            onItemLongClick = onDockLongClick,
            onClockLongClick = onOpenSettings,
        )
    }
}

/** Wall clock that ticks often enough to stay honest without waking the CPU much. */
@Composable
fun rememberClock(use24Hour: Boolean): String {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000L)
            now = System.currentTimeMillis()
        }
    }

    val formatter = remember(use24Hour) {
        SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
    }
    return remember(now, formatter) { formatter.format(Date(now)) }
}
