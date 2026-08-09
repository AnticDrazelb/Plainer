package app.plainer.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/**
 * Every outbound intent in one place, each one defensive: head units run wildly
 * different ROMs and a missing activity must never take the launcher down.
 */
object Launchers {

    fun launchApp(context: Context, packageName: String, activityName: String? = null): Boolean {
        val explicit = activityName?.let {
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(packageName, it))
        }
        val fallback = runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)
        }.getOrNull()
        return start(context, explicit) || start(context, fallback)
    }

    fun dialer(context: Context, preferredPackage: String?): Boolean {
        if (preferredPackage != null && launchApp(context, preferredPackage)) return true
        return start(context, Intent(Intent.ACTION_DIAL))
    }

    fun navigation(context: Context, preferredPackage: String?): Boolean {
        if (preferredPackage != null && launchApp(context, preferredPackage)) return true
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))
    }

    /** Opens the navigation app on a search, e.g. from the map pane's search button. */
    fun navigationSearch(context: Context, preferredPackage: String?, query: String): Boolean {
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(query))
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (preferredPackage != null) {
            val targeted = Intent(intent).setPackage(preferredPackage)
            if (start(context, targeted)) return true
        }
        return start(context, intent) || navigation(context, preferredPackage)
    }

    fun mediaApp(context: Context, preferredPackage: String?): Boolean {
        if (preferredPackage != null && launchApp(context, preferredPackage)) return true
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse("content://media/external/audio/media")))
    }

    fun equalizer(context: Context): Boolean {
        val effect = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
            .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
            .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        return start(context, effect) || start(context, Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    fun notificationAccessSettings(context: Context): Boolean =
        start(context, Intent(NOTIFICATION_LISTENER_SETTINGS)) ||
            start(context, Intent(Settings.ACTION_SETTINGS))

    fun homeSettings(context: Context): Boolean =
        start(context, Intent(Settings.ACTION_HOME_SETTINGS)) ||
            start(context, Intent(Settings.ACTION_SETTINGS))

    fun locationSettings(context: Context): Boolean =
        start(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

    fun systemSettings(context: Context): Boolean = start(context, Intent(Settings.ACTION_SETTINGS))

    fun appInfo(context: Context, packageName: String): Boolean = start(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
    )

    fun uninstall(context: Context, packageName: String): Boolean =
        start(context, Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))

    private fun start(context: Context, intent: Intent?): Boolean {
        if (intent == null) return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrElse { false }
    }

    fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    /** Public since API 22 only; the literal works on 21 too. */
    private const val NOTIFICATION_LISTENER_SETTINGS =
        "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"
}
