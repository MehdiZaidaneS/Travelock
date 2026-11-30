package com.example.travelock.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

sealed interface DeviceLocationResult {
    data class Available(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float,
    ) : DeviceLocationResult

    data object PermissionRequired : DeviceLocationResult
    data object ServicesDisabled : DeviceLocationResult
    data object Unavailable : DeviceLocationResult
}

class DeviceLocationProvider(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)
    private var lastBrowseFix: Pair<Boolean, Location>? = null

    // The screen must request runtime permission before calling this method.
    // Each call gets one fix; cancelling the caller also cancels the location request.
    suspend fun getCurrentLocation(): DeviceLocationResult = getLocation(forBrowsing = false)

    suspend fun getBrowsingLocation(forceRefresh: Boolean = false): DeviceLocationResult =
        getLocation(forBrowsing = true, forceRefresh = forceRefresh)

    fun watchBrowsingLocation(): Flow<DeviceLocationResult> = callbackFlow {
        val hasFinePermission = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val manager = locationManager
        val unavailable = when {
            !hasFinePermission && !hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ->
                DeviceLocationResult.PermissionRequired
            manager == null -> DeviceLocationResult.Unavailable
            !LocationManagerCompat.isLocationEnabled(manager) -> DeviceLocationResult.ServicesDisabled
            else -> null
        }
        if (unavailable != null || manager == null) {
            trySend(unavailable ?: DeviceLocationResult.Unavailable)
            close()
            return@callbackFlow
        }

        val providers = enabledProviders(manager, hasFinePermission)
        if (providers.isEmpty()) {
            close()
            return@callbackFlow
        }

        val listener = object : LocationListenerCompat {
            override fun onLocationChanged(location: Location) {
                if (!isRecent(location)) return
                val previous = lastBrowseFix?.takeIf { it.first == hasFinePermission }?.second
                if (previous != null) {
                    val gap = location.elapsedRealtimeNanos - previous.elapsedRealtimeNanos
                    if (gap <= 0L) return
                    if (gap < PREFER_ACCURATE_FIX_NANOS && location.provider != previous.provider &&
                        location.accuracy > previous.accuracy * 2f
                    ) return
                }
                lastBrowseFix = hasFinePermission to location
                trySend(location.toResult())
            }

            override fun onProviderDisabled(provider: String) {
                if (!LocationManagerCompat.isLocationEnabled(manager)) {
                    lastBrowseFix = null
                    trySend(DeviceLocationResult.ServicesDisabled)
                }
            }
        }
        try {
            for (provider in providers) {
                val request = LocationRequestCompat.Builder(3_000L)
                    .setMinUpdateDistanceMeters(5f)
                    .setQuality(
                        if (provider == LocationManager.GPS_PROVIDER) LocationRequestCompat.QUALITY_HIGH_ACCURACY
                        else LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY,
                    )
                    .build()
                LocationManagerCompat.requestLocationUpdates(
                    manager, provider, request, ContextCompat.getMainExecutor(appContext), listener,
                )
            }
            awaitClose()
        } catch (_: SecurityException) {
            trySend(DeviceLocationResult.PermissionRequired)
            close()
        } finally {
            LocationManagerCompat.removeUpdates(manager, listener)
        }
    }

    private suspend fun getLocation(forBrowsing: Boolean, forceRefresh: Boolean = false): DeviceLocationResult {
        val hasFinePermission = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val hasCoarsePermission = hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!hasFinePermission && !hasCoarsePermission) {
            return DeviceLocationResult.PermissionRequired
        }

        val manager = locationManager ?: return DeviceLocationResult.Unavailable
        if (!LocationManagerCompat.isLocationEnabled(manager)) {
            return DeviceLocationResult.ServicesDisabled
        }

        try {
            val providers = enabledProviders(manager, hasFinePermission)

            if (forBrowsing) {
                val previous = lastBrowseFix?.takeIf { (finePermission, fix) ->
                    finePermission == hasFinePermission && fix.provider in providers
                }?.second
                val recent = (providers.mapNotNull(manager::getLastKnownLocation) + listOfNotNull(previous))
                    .filter { isRecent(it) }
                    .maxByOrNull { it.elapsedRealtimeNanos }
                if (!forceRefresh && recent != null) return recent.toResult()

                val fresh = withTimeoutOrNull(BROWSE_REQUEST_TIMEOUT_MILLIS) {
                    requestFirstLocation(manager, providers)
                }
                if (fresh != null) {
                    lastBrowseFix = hasFinePermission to fresh
                    return fresh.toResult()
                }
                return recent?.takeIf(::isRecent)?.toResult() ?: DeviceLocationResult.Unavailable
            }

            for (provider in providers) {
                val location = withTimeoutOrNull(15_000L) {
                    requestLocation(manager, provider)
                } ?: continue

                return location.toResult()
            }
        } catch (_: SecurityException) {
            // Permission can be revoked after the initial check.
            return DeviceLocationResult.PermissionRequired
        }

        return DeviceLocationResult.Unavailable
    }

    private fun enabledProviders(manager: LocationManager, hasFinePermission: Boolean): List<String> =
        buildList {
            if (hasFinePermission) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { manager.isProviderEnabled(it) }

    private fun isRecent(location: Location): Boolean =
        location.elapsedRealtimeNanos > 0 &&
            SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos in 0..MAX_BROWSE_FIX_AGE_NANOS

    private fun Location.toResult() = DeviceLocationResult.Available(latitude, longitude, accuracy)

    private suspend fun requestFirstLocation(manager: LocationManager, providers: List<String>): Location? =
        coroutineScope {
            val results = Channel<Location?>(providers.size)
            val requests = providers.map { provider ->
                launch { results.send(requestLocation(manager, provider)) }
            }
            try {
                repeat(providers.size) {
                    results.receive()?.let { return@coroutineScope it }
                }
                null
            } finally {
                requests.forEach { it.cancel() }
            }
        }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private suspend fun requestLocation(
        manager: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { continuation ->
        val cancellationSignal = CancellationSignal()
        continuation.invokeOnCancellation { cancellationSignal.cancel() }

        try {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancellationSignal,
                ContextCompat.getMainExecutor(appContext),
            ) { location ->
                if (continuation.isActive) continuation.resume(location)
            }
        } catch (error: SecurityException) {
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }

    private companion object {
        const val MAX_BROWSE_FIX_AGE_NANOS = 120_000_000_000L
        const val PREFER_ACCURATE_FIX_NANOS = 15_000_000_000L
        const val BROWSE_REQUEST_TIMEOUT_MILLIS = 8_000L
    }
}
