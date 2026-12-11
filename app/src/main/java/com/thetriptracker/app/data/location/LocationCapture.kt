package com.thetriptracker.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.thetriptracker.app.domain.model.GeoFix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * The expense's location (docs/location.md): taken only when an expense is added, never tracked.
 * Nothing here waits on the person: callers use whatever fix has arrived by the time they save.
 */
class LocationCapture(private val context: Context) {

    private val client = LocationServices.getFusedLocationProviderClient(context)

    fun hasPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    /** The phone's last known position, however old (the caller checks its age). */
    @SuppressLint("MissingPermission")
    suspend fun lastKnown(): GeoFix? {
        if (!hasPermission()) return null
        return runCatching { client.lastLocation.await() }.getOrNull()?.toFix()
    }

    /** A new position from GPS or the network; null if none comes (location off, no signal). */
    @SuppressLint("MissingPermission")
    suspend fun current(): GeoFix? {
        if (!hasPermission()) return null
        val cancel = CancellationTokenSource()
        return try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancel.token).await()?.toFix()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            null
        } finally {
            cancel.cancel()
        }
    }

    /** The town or area name for [fix] ("Calangute"); null when offline or unknown. */
    suspend fun placeName(fix: GeoFix): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address = withTimeoutOrNull(PLACE_TIMEOUT_MS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(fix.lat, fix.lng, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.firstOrNull())
                        override fun onError(errorMessage: String?) = cont.resume(null)
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    runCatching { geocoder.getFromLocation(fix.lat, fix.lng, 1)?.firstOrNull() }.getOrNull()
                }
            }
        } ?: return null
        return listOf(address.locality, address.subLocality, address.subAdminArea, address.adminArea)
            .firstOrNull { !it.isNullOrBlank() }
            ?.take(MAX_PLACE)
    }

    private fun Location.toFix() = GeoFix(lat = latitude, lng = longitude, accuracyM = accuracy, capturedAt = time)

    private companion object {
        const val PLACE_TIMEOUT_MS = 8_000L
        const val MAX_PLACE = 80
    }
}
