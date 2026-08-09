package app.plainer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.plainer.apps.AppEntry
import app.plainer.settings.PlainerSettings
import app.plainer.ui.common.AppPickerDialog
import app.plainer.ui.common.PanelCard
import app.plainer.ui.theme.PlainerShapes

private enum class PickerTarget { NAVIGATION, PHONE, MEDIA }

@Composable
fun SettingsScreen(
    settings: PlainerSettings,
    apps: List<AppEntry>,
    hasMediaAccess: Boolean,
    hasLocationPermission: Boolean,
    versionName: String,
    onGrantMediaAccess: () -> Unit,
    onRequestLocation: () -> Unit,
    onSetNavigationApp: (String?) -> Unit,
    onSetPhoneApp: (String?) -> Unit,
    onSetMediaApp: (String?) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetImmersive: (Boolean) -> Unit,
    onSet24HourClock: (Boolean) -> Unit,
    onSetFollowLocation: (Boolean) -> Unit,
    onSetSpeedInMph: (Boolean) -> Unit,
    onResetDock: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by remember { mutableStateOf<PickerTarget?>(null) }

    fun labelOf(packageName: String?): String =
        packageName?.let { pkg -> apps.firstOrNull { it.packageName == pkg }?.label ?: pkg }
            ?: "System default"

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionHeader("Access") }
            item {
                ActionRow(
                    title = "Media controls",
                    subtitle = if (hasMediaAccess) "Granted — now playing is live" else "Not granted",
                    actionLabel = if (hasMediaAccess) "Manage" else "Grant",
                    onClick = onGrantMediaAccess,
                )
            }
            item {
                ActionRow(
                    title = "Location",
                    subtitle = if (hasLocationPermission) "Granted — map follows the car" else "Not granted",
                    actionLabel = if (hasLocationPermission) "Manage" else "Grant",
                    onClick = onRequestLocation,
                )
            }

            item { SectionHeader("Default apps") }
            item {
                ActionRow(
                    title = "Navigation",
                    subtitle = labelOf(settings.navigationApp),
                    actionLabel = "Change",
                    onClick = { picker = PickerTarget.NAVIGATION },
                )
            }
            item {
                ActionRow(
                    title = "Phone",
                    subtitle = labelOf(settings.phoneApp),
                    actionLabel = "Change",
                    onClick = { picker = PickerTarget.PHONE },
                )
            }
            item {
                ActionRow(
                    title = "Media",
                    subtitle = labelOf(settings.mediaApp),
                    actionLabel = "Change",
                    onClick = { picker = PickerTarget.MEDIA },
                )
            }

            item { SectionHeader("Driving") }
            item {
                SwitchRow(
                    title = "Keep screen on",
                    subtitle = "Never blank the display while Plainer is in front",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn,
                )
            }
            item {
                SwitchRow(
                    title = "Hide system bars",
                    subtitle = "Full-screen layout, more room for the panels",
                    checked = settings.immersive,
                    onCheckedChange = onSetImmersive,
                )
            }
            item {
                SwitchRow(
                    title = "24-hour clock",
                    subtitle = "Show 17:30 instead of 5:30",
                    checked = settings.use24HourClock,
                    onCheckedChange = onSet24HourClock,
                )
            }
            item {
                SwitchRow(
                    title = "Map follows location",
                    subtitle = "Recentre the map on every new GPS fix",
                    checked = settings.followLocation,
                    onCheckedChange = onSetFollowLocation,
                )
            }
            item {
                SwitchRow(
                    title = "Speed in mph",
                    subtitle = "Otherwise km/h",
                    checked = settings.speedInMph,
                    onCheckedChange = onSetSpeedInMph,
                )
            }

            item { SectionHeader("Dock") }
            item {
                ActionRow(
                    title = "Reset dock",
                    subtitle = "Long-press any dock button to swap it for an app",
                    actionLabel = "Reset",
                    onClick = onResetDock,
                )
            }

            item { SectionHeader("System") }
            item {
                ActionRow(
                    title = "Default launcher",
                    subtitle = "Make Plainer the home screen of this unit",
                    actionLabel = "Open",
                    onClick = onOpenHomeSettings,
                )
            }
            item {
                ActionRow(
                    title = "Android settings",
                    subtitle = "Bluetooth, display, sound, storage",
                    actionLabel = "Open",
                    onClick = onOpenSystemSettings,
                )
            }
            item {
                Text(
                    text = "Plainer $versionName · map data © OpenStreetMap contributors",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }

    picker?.let { target ->
        AppPickerDialog(
            title = when (target) {
                PickerTarget.NAVIGATION -> "Navigation app"
                PickerTarget.PHONE -> "Phone app"
                PickerTarget.MEDIA -> "Media app"
            },
            apps = apps,
            allowNone = true,
            onPick = { entry ->
                when (target) {
                    PickerTarget.NAVIGATION -> onSetNavigationApp(entry?.packageName)
                    PickerTarget.PHONE -> onSetPhoneApp(entry?.packageName)
                    PickerTarget.MEDIA -> onSetMediaApp(entry?.packageName)
                }
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, start = 4.dp),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowText(title, subtitle, Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    PanelCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowText(title, subtitle, Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .widthIn(min = 96.dp)
                    .clip(PlainerShapes.pill)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RowText(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
