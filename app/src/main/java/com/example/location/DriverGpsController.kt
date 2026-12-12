package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.example.data.model.GpsTelemetryEngine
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
    val timestampMillis: Long,
    val bearingDegrees: Float = 0f
)

class DriverGpsController(context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    @SuppressLint("MissingPermission")
    fun locationUpdates(intervalMs: Long = 4000L): Flow<LiveGpsReading> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(2000L)
            .build()

        var prevLoc: Location? = null
        var lastBearing = 0f

        fun toReading(loc: Location): LiveGpsReading {
            var kmh = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToLong().coerceIn(0L, 220L) else 0L
            val prev = prevLoc
            if (kmh == 0L && prev != null && loc.time > prev.time) {
                val distKm = GpsTelemetryEngine.haversineDistanceKm(
                    prev.latitude,
                    prev.longitude,
                    loc.latitude,
                    loc.longitude
                )
                val dtHours = (loc.time - prev.time) / 3_600_000.0
                if (distKm >= 0.015 && dtHours > 0.0) {
                    val implied = (distKm / dtHours).roundToLong()
                    if (implied <= 180L) kmh = implied
                }
            }
            val bearing = when {
                loc.hasBearing() && loc.bearing >= 0f -> loc.bearing
                prev != null -> GpsTelemetryEngine.computeBearingDegrees(
                    prev.latitude,
                    prev.longitude,
                    loc.latitude,
                    loc.longitude,
                    lastBearing
                )
                else -> lastBearing
            }
            lastBearing = bearing
            prevLoc = loc
            return LiveGpsReading(
                latitude = loc.latitude,
                longitude = loc.longitude,
                speedKmh = kmh,
                accuracyMeters = loc.accuracy,
                timestampMillis = loc.time,
                bearingDegrees = bearing
            )
        }

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(toReading(loc))
            }
        }

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                trySend(toReading(loc))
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
