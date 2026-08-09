package app.plainer.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.plainer.apps.AppEntry
import app.plainer.settings.BuiltinAction
import app.plainer.settings.DockItem
import app.plainer.ui.common.AppIcon
import app.plainer.ui.theme.PlainerDimens
import app.plainer.ui.theme.PlainerShapes

/** Colour cues borrowed from the physical dashboards these units replace. */
private fun accentFor(action: BuiltinAction): Color? = when (action) {
    BuiltinAction.NAVIGATION -> Color(0xFF2F80ED)
    BuiltinAction.EQUALIZER -> Color(0xFF1F9E96)
    BuiltinAction.PLAY_PAUSE -> Color(0xFFE2453C)
    else -> null
}

private fun iconFor(action: BuiltinAction, isPlaying: Boolean): ImageVector = when (action) {
    BuiltinAction.SETTINGS -> Icons.Rounded.Settings
    BuiltinAction.PHONE -> Icons.Rounded.Call
    BuiltinAction.MEDIA -> Icons.Rounded.Headphones
    BuiltinAction.NAVIGATION -> Icons.Rounded.Navigation
    BuiltinAction.EQUALIZER -> Icons.Rounded.Equalizer
    BuiltinAction.APPS -> Icons.Rounded.Apps
    BuiltinAction.PLAY_PAUSE -> if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
}

private fun labelFor(action: BuiltinAction): String = when (action) {
    BuiltinAction.SETTINGS -> "Settings"
    BuiltinAction.PHONE -> "Phone"
    BuiltinAction.MEDIA -> "Media"
    BuiltinAction.NAVIGATION -> "Navigation"
    BuiltinAction.EQUALIZER -> "Equalizer"
    BuiltinAction.APPS -> "All apps"
    BuiltinAction.PLAY_PAUSE -> "Play or pause"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Dock(
    items: List<DockItem>,
    isPlaying: Boolean,
    clock: String,
    resolveApp: (String) -> AppEntry?,
    onItemClick: (DockItem) -> Unit,
    onItemLongClick: (Int) -> Unit,
    onClockLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = PlainerShapes.pill,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PlainerDimens.dockIcon + 20.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    DockButton(
                        item = item,
                        isPlaying = isPlaying,
                        resolveApp = resolveApp,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(index) },
                    )
                }
            }
        }

        // Long-pressing the clock always reaches Settings, even if every dock slot
        // has been reassigned to an app.
        Text(
            text = clock,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 12.dp)
                .clip(PlainerShapes.tile)
                .combinedClickable(onClick = {}, onLongClick = onClockLongClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockButton(
    item: DockItem,
    isPlaying: Boolean,
    resolveApp: (String) -> AppEntry?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val size = PlainerDimens.dockIcon

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        when (item) {
            is DockItem.Builtin -> {
                val accent = accentFor(item.action)
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(accent ?: MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconFor(item.action, isPlaying),
                        contentDescription = labelFor(item.action),
                        tint = if (accent != null) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(size * 0.5f),
                    )
                }
            }

            is DockItem.Shortcut -> AppIcon(resolveApp(item.packageName), size)
        }
    }
}
