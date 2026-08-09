package app.plainer

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.plainer.apps.AppEntry
import app.plainer.settings.BuiltinAction
import app.plainer.settings.DockItem
import app.plainer.system.Launchers
import app.plainer.ui.PlainerViewModel
import app.plainer.ui.apps.AppDrawerScreen
import app.plainer.ui.common.AppPickerDialog
import app.plainer.ui.home.HomeScreen
import app.plainer.ui.home.MapPane
import app.plainer.ui.settings.SettingsScreen
import app.plainer.ui.theme.PlainerTheme
import kotlinx.coroutines.flow.MutableStateFlow

private enum class Screen { HOME, APPS, SETTINGS, MAP }

class MainActivity : ComponentActivity() {

    private val viewModel: PlainerViewModel by viewModels {
        PlainerViewModel.factory(PlainerApp.container(this))
    }

    /** Bumped whenever HOME is pressed while Plainer is already in front. */
    private val homeRequests = MutableStateFlow(0)

    private val versionName: String by lazy {
        runCatching { packageManager.getPackageInfo(packageName, 0).versionName }
            .getOrNull() ?: "1.0"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            PlainerTheme {
                PlainerRoot(
                    viewModel = viewModel,
                    versionName = versionName,
                    homeRequests = homeRequests,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeRequests.value += 1
    }
}

@Composable
private fun PlainerRoot(
    viewModel: PlainerViewModel,
    versionName: String,
    homeRequests: MutableStateFlow<Int>,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val media by viewModel.media.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val locationPermission by viewModel.locationPermission.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val tick by viewModel.ticker.collectAsStateWithLifecycle()
    val homeRequest by homeRequests.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var dockSlotUnderEdit by remember { mutableStateOf<Int?>(null) }
    var showSearch by remember { mutableStateOf(false) }

    val positionMs = remember(tick, media.nowPlaying) { media.nowPlaying?.positionNow() ?: 0L }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.startLocation() }

    fun requestLocation() {
        if (locationPermission) {
            Launchers.locationSettings(context)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    LaunchedEffect(homeRequest) {
        if (homeRequest > 0) screen = Screen.HOME
    }

    // Window flags follow the settings so the driver can turn them off on a unit
    // where the system bars carry hardware controls.
    LaunchedEffect(settings.keepScreenOn, settings.immersive, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        if (settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (settings.immersive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    fun resolveApp(packageName: String): AppEntry? = apps.firstOrNull { it.packageName == packageName }

    fun openMediaApp() {
        val target = settings.mediaApp ?: media.nowPlaying?.packageName
        if (!Launchers.mediaApp(context, target)) {
            Launchers.toast(context, "No media app found")
        }
    }

    fun handleDockClick(item: DockItem) {
        when (item) {
            is DockItem.Builtin -> when (item.action) {
                BuiltinAction.SETTINGS -> screen = Screen.SETTINGS
                BuiltinAction.APPS -> screen = Screen.APPS
                BuiltinAction.PHONE ->
                    if (!Launchers.dialer(context, settings.phoneApp)) {
                        Launchers.toast(context, "No dialer installed")
                    }

                BuiltinAction.MEDIA -> openMediaApp()
                BuiltinAction.NAVIGATION ->
                    if (!Launchers.navigation(context, settings.navigationApp)) {
                        Launchers.toast(context, "No navigation app installed")
                    }

                BuiltinAction.EQUALIZER ->
                    if (!Launchers.equalizer(context)) {
                        Launchers.toast(context, "No equalizer on this unit")
                    }

                BuiltinAction.PLAY_PAUSE -> viewModel.playPause()
            }

            is DockItem.Shortcut ->
                if (!Launchers.launchApp(context, item.packageName, item.activityName)) {
                    Launchers.toast(context, "Could not open that app")
                }
        }
    }

    // A Surface, not a coloured Box: it also sets LocalContentColor, without which
    // every Text and Icon outside a panel falls back to black on a black screen.
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Crossfade(targetState = screen, label = "screen") { current ->
            when (current) {
                Screen.HOME -> HomeScreen(
                    settings = settings,
                    media = media,
                    positionMs = positionMs,
                    volume = volume,
                    location = location,
                    hasLocationPermission = locationPermission,
                    resolveApp = ::resolveApp,
                    onPlayPause = viewModel::playPause,
                    onNext = viewModel::next,
                    onPrevious = viewModel::previous,
                    onSeek = viewModel::seekTo,
                    onSelectSource = viewModel::selectSource,
                    onVolumeChange = viewModel::setVolume,
                    onGrantMediaAccess = { Launchers.notificationAccessSettings(context) },
                    onOpenMediaApp = ::openMediaApp,
                    onSearch = { showSearch = true },
                    onExpandMap = { screen = Screen.MAP },
                    onRequestLocation = ::requestLocation,
                    onDockClick = ::handleDockClick,
                    onDockLongClick = { index -> dockSlotUnderEdit = index },
                    onOpenSettings = { screen = Screen.SETTINGS },
                )

                Screen.APPS -> AppDrawerScreen(
                    apps = apps,
                    onLaunch = { entry ->
                        Launchers.launchApp(context, entry.packageName, entry.activityName)
                    },
                    onPinToDock = { entry ->
                        viewModel.appendDockItem(DockItem.Shortcut(entry.packageName, entry.activityName))
                        Launchers.toast(context, "${entry.label} added to the dock")
                    },
                    onAppInfo = { entry -> Launchers.appInfo(context, entry.packageName) },
                    onUninstall = { entry -> Launchers.uninstall(context, entry.packageName) },
                    onClose = { screen = Screen.HOME },
                )

                Screen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    apps = apps,
                    hasMediaAccess = media.hasAccess,
                    hasLocationPermission = locationPermission,
                    versionName = versionName,
                    onGrantMediaAccess = { Launchers.notificationAccessSettings(context) },
                    onRequestLocation = ::requestLocation,
                    onSetNavigationApp = viewModel::setNavigationApp,
                    onSetPhoneApp = viewModel::setPhoneApp,
                    onSetMediaApp = viewModel::setMediaApp,
                    onSetKeepScreenOn = viewModel::setKeepScreenOn,
                    onSetImmersive = viewModel::setImmersive,
                    onSet24HourClock = viewModel::set24HourClock,
                    onSetFollowLocation = viewModel::setFollowLocation,
                    onSetSpeedInMph = viewModel::setSpeedInMph,
                    onResetDock = {
                        viewModel.resetDock()
                        Launchers.toast(context, "Dock reset")
                    },
                    onOpenHomeSettings = { Launchers.homeSettings(context) },
                    onOpenSystemSettings = { Launchers.systemSettings(context) },
                    onClose = { screen = Screen.HOME },
                )

                Screen.MAP -> MapPane(
                    location = location,
                    hasLocationPermission = locationPermission,
                    follow = settings.followLocation,
                    speedInMph = settings.speedInMph,
                    expanded = true,
                    onSearch = { showSearch = true },
                    onToggleExpand = { screen = Screen.HOME },
                    onRequestPermission = ::requestLocation,
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                )
            }
        }
    }

    dockSlotUnderEdit?.let { index ->
        AppPickerDialog(
            title = "Assign dock slot ${index + 1}",
            apps = apps,
            allowNone = false,
            onPick = { entry ->
                if (entry != null) {
                    viewModel.setDockItem(index, DockItem.Shortcut(entry.packageName, entry.activityName))
                }
                dockSlotUnderEdit = null
            },
            onDismiss = { dockSlotUnderEdit = null },
        )
    }

    if (showSearch) {
        SearchDialog(
            onDismiss = { showSearch = false },
            onSearch = { query ->
                showSearch = false
                if (query.isNotBlank()) {
                    Launchers.navigationSearch(context, settings.navigationApp, query)
                } else {
                    Launchers.navigation(context, settings.navigationApp)
                }
            },
        )
    }
}

/** Hands a destination to whichever navigation app the unit has installed. */
@Composable
private fun SearchDialog(onDismiss: () -> Unit, onSearch: (String) -> Unit) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search for a place") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Address, café, petrol station…") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Opens in your navigation app.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSearch(query) }) { Text("Search") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
