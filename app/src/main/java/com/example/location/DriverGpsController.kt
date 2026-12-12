package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToLong

data class LiveGpsReading(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Long,
    val accuracyMeters: Float,
    val timestampMillis: Long
)

class DriverGpsController(context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    @SuppressLint("MissingPermission")
    fun locationUpdates(intervalMs: Long = 4000L): Flow<LiveGpsReading> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(2000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val kmh = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToLong().coerceIn(0L, 220L) else 0L
                trySend(
                    LiveGpsReading(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        speedKmh = kmh,
                        accuracyMeters = loc.accuracy,
                        timestampMillis = loc.time
                    )
                )
            }
        }

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                val kmh = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToLong().coerceIn(0L, 220L) else 0L
                trySend(
                    LiveGpsReading(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        speedKmh = kmh,
                        accuracyMeters = loc.accuracy,
                        timestampMillis = loc.time
                    )
                )
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    companion object {
        fun isLocationServiceEnabled(context: Context): Boolean {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                @Suppress("DEPRECATION")
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        }
    }
}
