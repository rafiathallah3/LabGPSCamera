package com.annonymous.gambartulis.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationRepository(private val context: Context) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    fun observeLocation(): Flow<LocationData> = callbackFlow {
        val emitLocation: (Location) -> Unit = { loc ->
            trySend(
                LocationData(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitude = if (loc.hasAltitude()) loc.altitude else null,
                    accuracy = if (loc.hasAccuracy()) loc.accuracy else null,
                    timestamp = if (loc.time > 0L) loc.time else System.currentTimeMillis()
                )
            )
        }

        var fusedCallback: LocationCallback? = null
        var fallbackListener: LocationListener? = null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        val startFallbackManager = {
            if (locationManager != null) {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        emitLocation(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                fallbackListener = listener
                runCatching {
                    val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    val lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    (lastGps ?: lastNet)?.let(emitLocation)

                    if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            1000L,
                            1f,
                            listener,
                            Looper.getMainLooper()
                        )
                    }
                    if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER,
                            1000L,
                            1f,
                            listener,
                            Looper.getMainLooper()
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "LocationManager fallback failed", err)
                }
            }
        }

        try {
            fusedClient.lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) emitLocation(loc)
                }

            val request = LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                1000L
            )
                .setMinUpdateDistanceMeters(1f)
                .build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let(emitLocation)
                }
            }
            fusedCallback = callback

            fusedClient.requestLocationUpdates(
                request,
                callback,
                Looper.getMainLooper()
            ).addOnFailureListener { err ->
                Log.w(TAG, "Fused location failed, falling back to LocationManager", err)
                startFallbackManager()
            }
        } catch (err: Exception) {
            Log.w(TAG, "Fused location unavailable, falling back to LocationManager", err)
            startFallbackManager()
        }

        awaitClose {
            fusedCallback?.let { runCatching { fusedClient.removeLocationUpdates(it) } }
            fallbackListener?.let { listener ->
                runCatching { locationManager?.removeUpdates(listener) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun requestFreshLocation(): LocationData? {
        val freshFromFused = runCatching {
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }.getOrNull()

        val resolved = freshFromFused ?: runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()

        return resolved?.let { loc ->
            LocationData(
                latitude = loc.latitude,
                longitude = loc.longitude,
                altitude = if (loc.hasAltitude()) loc.altitude else null,
                accuracy = if (loc.hasAccuracy()) loc.accuracy else null,
                timestamp = if (loc.time > 0L) loc.time else System.currentTimeMillis()
            )
        }
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): GeocodedAddress? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<Address?> { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }

            address?.let { r ->
                GeocodedAddress(
                    city = r.locality?.takeIf { it.isNotBlank() },
                    district = r.subLocality?.takeIf { it.isNotBlank() }
                        ?: r.subAdminArea?.takeIf { it.isNotBlank() },
                    region = r.adminArea?.takeIf { it.isNotBlank() },
                    street = r.thoroughfare?.takeIf { it.isNotBlank() },
                    country = r.countryName?.takeIf { it.isNotBlank() },
                    postalCode = r.postalCode?.takeIf { it.isNotBlank() },
                    name = r.featureName?.takeIf { it.isNotBlank() }
                )
            }
        } catch (err: Exception) {
            Log.w(TAG, "Reverse geocoding failed", err)
            null
        }
    }

    companion object {
        private const val TAG = "LocationRepository"
    }
}
