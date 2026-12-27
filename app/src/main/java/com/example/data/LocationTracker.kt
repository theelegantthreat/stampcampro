package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.LocationState
import com.example.model.TimestampFormatter
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): LocationState {
        if (!hasLocationPermission()) {
            return LocationState.PermissionRequired
        }

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val location = try {
            withTimeoutOrNull(8_000L) {
                awaitCurrentLocation(priority)
            } ?: awaitLastLocation()
        } catch (_: SecurityException) {
            return LocationState.PermissionRequired
        } catch (_: Exception) {
            try {
                awaitLastLocation()
            } catch (_: Exception) {
                null
            }
        }

        if (location == null) {
            return LocationState.Unavailable("Location unavailable")
        }

        val coords = TimestampFormatter.formatCoordinates(location.latitude, location.longitude)
        val online = isNetworkAvailable()
        val address = if (online && Geocoder.isPresent()) {
            reverseGeocode(location.latitude, location.longitude)
        } else {
            null
        }

        return LocationState.Resolved(
            address = address,
            coordinatesFormatted = coords,
            latitude = location.latitude,
            longitude = location.longitude,
            isOfflineFallback = address.isNullOrBlank(),
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitCurrentLocation(priority: Int): Location? {
        val tokenSource = CancellationTokenSource()
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { tokenSource.cancel() }
            fusedClient.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
                .addOnCanceledListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitLastLocation(): Location? {
        return fusedClient.lastLocation.awaitTaskOrNull()
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): String? {
        return try {
            withTimeoutOrNull(5_000L) {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<Address?> { continuation ->
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            if (continuation.isActive) {
                                continuation.resume(addresses.firstOrNull())
                            }
                        }
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                    }
                }
                formatAddress(address)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatAddress(address: Address?): String? {
        if (address == null) return null

        val streetParts = listOfNotNull(
            address.subThoroughfare?.takeIf { it.isNotBlank() },
            address.thoroughfare?.takeIf { it.isNotBlank() },
        ).joinToString(" ")

        val city = address.locality
            ?: address.subAdminArea
            ?: address.adminArea

        val parts = linkedSetOf<String>()
        if (streetParts.isNotBlank()) parts.add(streetParts)
        if (!city.isNullOrBlank()) parts.add(city)
        if (!address.countryName.isNullOrBlank()) parts.add(address.countryName)

        return if (parts.isNotEmpty()) {
            parts.joinToString(", ")
        } else {
            address.getAddressLine(0)?.takeIf { it.isNotBlank() }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun <T> Task<T>.awaitTaskOrNull(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener {
            if (cont.isActive) cont.resume(null)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.resume(null)
        }
    }
}
