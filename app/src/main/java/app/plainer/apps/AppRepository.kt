package app.plainer.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
)

/**
 * Enumerates launchable apps and keeps their icons as bitmaps Compose can draw.
 * Head units are slow, so the list is loaded once and refreshed only when the
 * installed set actually changes.
 */
class AppRepository(private val context: Context, private val scope: CoroutineScope) {

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh(force = true)
        }
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        refresh(force = true)
    }

    /**
     * Reloading every icon on each resume is visible jank on a slow unit, so bail
     * out early when the installed set has not actually changed.
     */
    fun refresh(force: Boolean = false) {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val components = launchableComponents()
                val unchanged = components.map { it.first }.toSet() ==
                    _apps.value.map { it.packageName }.toSet()
                if (unchanged && !force && _apps.value.isNotEmpty()) null else load()
            } ?: return@launch
            _apps.value = loaded
        }
    }

    fun find(packageName: String?): AppEntry? =
        packageName?.let { pkg -> _apps.value.firstOrNull { it.packageName == pkg } }

    fun iconFor(packageName: String): ImageBitmap? = find(packageName)?.icon

    fun labelFor(packageName: String): String? = find(packageName)?.label

    /** Package name to launch activity, cheap enough to run on every resume. */
    private fun launchableComponents(): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            @Suppress("QueryPermissionsNeeded")
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        return resolved
            .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
            .map { it.activityInfo.packageName to it.activityInfo.name }
            .distinctBy { it.first }
    }

    private fun load(): List<AppEntry> {
        val pm = context.packageManager
        return launchableComponents()
            .map { (packageName, activityName) ->
                AppEntry(
                    label = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
                    }.getOrDefault(packageName),
                    packageName = packageName,
                    activityName = activityName,
                    icon = loadIcon(pm, packageName),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun loadIcon(pm: PackageManager, packageName: String): ImageBitmap? = runCatching {
        val drawable = pm.getApplicationIcon(packageName)
        drawable.toBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()

    private companion object {
        const val ICON_PX = 144
    }
}
