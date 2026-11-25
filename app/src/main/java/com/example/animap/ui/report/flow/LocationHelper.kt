package com.example.animap.ui.report.flow

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class LocationHelper(context: Context) {
    private val app = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(app)

    fun hasPermission(): Boolean = hasLocationPermission(app)

    @SuppressLint("MissingPermission")
    suspend fun currentFix(): Location? {
        if (!hasPermission()) return null

        // 1. Try FusedLocationProvider first (fast indoor Wi-Fi + GPS lock)
        val fused = withTimeoutOrNull(6_000) {
            runCatching {
                val cts = CancellationTokenSource()
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
            }.getOrNull()
        } ?: runCatching { fusedClient.lastLocation.await() }.getOrNull()

        if (fused != null) return fused

        // 2. Fallback to raw LocationManager if Play Services is unavailable
        val lm = app.getSystemService(LocationManager::class.java) ?: return null
        fun enabled(p: String) = runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)

        var best: Location? = null
        if (enabled(LocationManager.GPS_PROVIDER)) best = fix(lm, LocationManager.GPS_PROVIDER, 5_000)
        if (best == null && enabled(LocationManager.NETWORK_PROVIDER)) best = fix(lm, LocationManager.NETWORK_PROVIDER, 4_000)
        return best ?: lastKnown(lm)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fix(lm: LocationManager, provider: String, timeoutMs: Long): Location? = try {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(app)) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            }
        }
    } catch (_: SecurityException) { null }

    @SuppressLint("MissingPermission")
    private fun lastKnown(lm: LocationManager): Location? = try {
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    } catch (_: SecurityException) { null }

    /** Needs internet. Returns null offline or when nothing useful comes back. */
    suspend fun addressFor(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            @Suppress("DEPRECATION")
            val a = Geocoder(app, Locale.getDefault()).getFromLocation(lat, lng, 1)?.firstOrNull()
            listOfNotNull(a?.thoroughfare ?: a?.featureName, a?.subLocality ?: a?.locality)
                .distinct().joinToString(", ").ifBlank { null }
        }.getOrNull()
    }
}

internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED