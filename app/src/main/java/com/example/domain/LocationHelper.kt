package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Retrieves device coordinates using Android LocationManagerCompat without requiring Google Play Services.
 */
object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(context: Context): Pair<Double, Double>? {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { runCatching { locationManager.isProviderEnabled(it) }.getOrDefault(false) }

        // Try fresh single location fix first with a 5-second timeout
        for (provider in providers.take(2)) {
            val fresh = withTimeoutOrNull(5_000L) {
                suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
                    val cancellation = CancellationSignal()
                    cont.invokeOnCancellation { cancellation.cancel() }
                    runCatching {
                        LocationManagerCompat.getCurrentLocation(
                            locationManager,
                            provider,
                            cancellation,
                            ContextCompat.getMainExecutor(context)
                        ) { location ->
                            if (cont.isActive) {
                                cont.resume(location?.let { it.latitude to it.longitude })
                            }
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh
        }

        // Fallback to most recent lastKnownLocation
        for (provider in providers) {
            val last = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (last != null) {
                return last.latitude to last.longitude
            }
        }
        return null
    }
}
