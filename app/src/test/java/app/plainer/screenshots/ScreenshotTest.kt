package app.plainer.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.plainer.settings.PlainerSettings
import app.plainer.ui.apps.AppDrawerScreen
import app.plainer.ui.home.HomeScreen
import app.plainer.ui.settings.SettingsScreen
import app.plainer.ui.theme.PlainerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the shipping composables off-device and writes PNGs to
 * `app/build/screenshots`. 1024x600 is the resolution of the most common
 * aftermarket double-DIN panel.
 *
 * Map tiles are absent by design: osmdroid fetches them over the network on a
 * background thread, which does not happen inside this renderer.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1024dp-h600dp-land-mdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun home() = capture("home") {
        HomeScreen(
            settings = PlainerSettings(),
            media = SampleData.mediaState(),
            positionMs = 74_000L,
            volume = 0.62f,
            location = null,
            hasLocationPermission = true,
            resolveApp = { null },
            onPlayPause = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onSelectSource = {},
            onVolumeChange = {},
            onGrantMediaAccess = {},
            onOpenMediaApp = {},
            onSearch = {},
            onExpandMap = {},
            onRequestLocation = {},
            onDockClick = {},
            onDockLongClick = {},
            onOpenSettings = {},
        )
    }

    @Test
    fun homeWithoutMediaAccess() = capture("home-no-media-access") {
        HomeScreen(
            settings = PlainerSettings(),
            media = SampleData.mediaState(hasAccess = false),
            positionMs = 0L,
            volume = 0.3f,
            location = null,
            hasLocationPermission = false,
            resolveApp = { null },
            onPlayPause = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onSelectSource = {},
            onVolumeChange = {},
            onGrantMediaAccess = {},
            onOpenMediaApp = {},
            onSearch = {},
            onExpandMap = {},
            onRequestLocation = {},
            onDockClick = {},
            onDockLongClick = {},
            onOpenSettings = {},
        )
    }

    @Test
    fun appDrawer() = capture("app-drawer") {
        AppDrawerScreen(
            apps = SampleData.apps(),
            onLaunch = {},
            onPinToDock = {},
            onAppInfo = {},
            onUninstall = {},
            onClose = {},
        )
    }

    @Test
    fun settings() = capture("settings") {
        SettingsScreen(
            settings = PlainerSettings(),
            apps = SampleData.apps(),
            hasMediaAccess = true,
            hasLocationPermission = false,
            versionName = "1.0",
            onGrantMediaAccess = {},
            onRequestLocation = {},
            onSetNavigationApp = {},
            onSetPhoneApp = {},
            onSetMediaApp = {},
            onSetKeepScreenOn = {},
            onSetImmersive = {},
            onSet24HourClock = {},
            onSetFollowLocation = {},
            onSetSpeedInMph = {},
            onResetDock = {},
            onOpenHomeSettings = {},
            onOpenSystemSettings = {},
            onClose = {},
        )
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            PlainerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    content()
                }
            }
        }

        compose.waitForIdle()

        val bitmap = drawToBitmap(compose.activity.window.decorView)
        val directory = File(OUTPUT_DIR).apply { mkdirs() }
        FileOutputStream(File(directory, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    /**
     * Compose's own `captureToImage()` waits on a hardware redraw callback that
     * never arrives in this renderer, so draw the view tree onto a software
     * canvas instead — Robolectric's native graphics mode produces real pixels.
     */
    private fun drawToBitmap(view: View): Bitmap {
        if (view.width == 0 || view.height == 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(WIDTH_PX, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(HEIGHT_PX, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, WIDTH_PX, HEIGHT_PX)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private companion object {
        const val OUTPUT_DIR = "build/screenshots"
        const val WIDTH_PX = 1024
        const val HEIGHT_PX = 600
    }
}
