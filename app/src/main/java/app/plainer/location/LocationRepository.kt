package app.plainer.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Deliberately built on the platform [LocationManager] rather than Play Services'
 * fused provider: a large share of aftermarket head units ship without Google
 * Play Services at all.
 */
class LocationRepository(private val context: Context) {

    private val manager: LocationManager? =
        ContextCompat.getSystemService(context, LocationManager::class.java)

    private val _location = MutableStateFlow<Location?>(null)
    val location: StateFlow<Location?> = _location.asStateFlow()

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private var listening = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val current = _location.value
            if (current == null || isBetterThan(location, current)) _location.value = location
        }

        // Present only on older platforms, but must be implemented for API < 29.
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    fun hasPermission(): Boolean = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun start() {
        val granted = hasPermission()
        _permissionGranted.value = granted
        val manager = manager ?: return
        if (!granted || listening) return

        listening = true
        runCatching {
            manager.getProviders(true).forEach { provider ->
                manager.requestLocationUpdates(provider, MIN_INTERVAL_MS, MIN_DISTANCE_M, listener, Looper.getMainLooper())
                manager.getLastKnownLocation(provider)?.let { last ->
                    val current = _location.value
                    if (current == null || isBetterThan(last, current)) _location.value = last
                }
            }
        }.onFailure {
            listening = false
            Log.w(TAG, "Location updates unavailable", it)
        }
    }

    fun stop() {
        if (!listening) return
        listening = false
        runCatching { manager?.removeUpdates(listener) }
    }

    /** Prefer fresher fixes, and more accurate ones when they are of similar age. */
    private fun isBetterThan(candidate: Location, current: Location): Boolean {
        val ageDelta = candidate.time - current.time
        if (ageDelta > STALE_AFTER_MS) return true
        if (ageDelta < -STALE_AFTER_MS) return false
        return candidate.accuracy <= current.accuracy || ageDelta > 0
    }

    private companion object {
        const val TAG = "PlainerLocation"
        const val MIN_INTERVAL_MS = 1_000L
        const val MIN_DISTANCE_M = 2f
        const val STALE_AFTER_MS = 30_000L
    }
}
