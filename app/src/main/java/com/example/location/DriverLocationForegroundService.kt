package com.example.location

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.MaxTrackRepository
import com.example.data.model.DindigulLocations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ForegroundGpsState(
    val isRunning: Boolean = false,
    val vehicleId: String = "",
    val vehicleReg: String = "",
    val lastReading: LiveGpsReading? = null,
    val statusMessage: String = ""
)

class DriverLocationForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var trackingJob: Job? = null
    private lateinit var repository: MaxTrackRepository
    private lateinit var gpsController: DriverGpsController
    private var activeVehicleId: String = ""

    override fun onCreate() {
        super.onCreate()
        repository = MaxTrackRepository(applicationContext)
        gpsController = DriverGpsController(applicationContext)
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingAndService()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val vehicleId = intent.getStringExtra(EXTRA_VEHICLE_ID).orEmpty()
                val vehicleReg = intent.getStringExtra(EXTRA_VEHICLE_REG).orEmpty()
                if (vehicleId.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val hasLocationPerm =
                    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!hasLocationPerm) {
                    _state.value = ForegroundGpsState(
                        isRunning = false,
                        statusMessage = "Location permission denied. Live GPS service cannot start."
                    )
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundCompat(vehicleReg)
                startLocationStream(vehicleId, vehicleReg)
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat(vehicleReg: String) {
        val notification = buildNotification(
            title = "MAX TRACK Live GPS Active",
            body = "Streaming genuine Android GPS for $vehicleReg"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startLocationStream(vehicleId: String, vehicleReg: String) {
        activeVehicleId = vehicleId
        trackingJob?.cancel()
        _state.value = ForegroundGpsState(
            isRunning = true,
            vehicleId = vehicleId,
            vehicleReg = vehicleReg,
            statusMessage = "Waiting for genuine Android GPS satellite fix..."
        )
        trackingJob = serviceScope.launch {
            gpsController.locationUpdates(intervalMs = 4000L)
                .catch { err ->
                    _state.value = _state.value.copy(
                        statusMessage = err.localizedMessage ?: "GPS signal interrupted"
                    )
                }
                .collect { reading ->
                    val (landmark, route) = DindigulLocations.nearestLandmarkName(
                        reading.latitude,
                        reading.longitude
                    )
                    com.example.data.model.GpsTelemetryStore.recordGpsFix(
                        vehicleId = vehicleId,
                        fix = com.example.data.model.GpsFixSample(
                            latitude = reading.latitude,
                            longitude = reading.longitude,
                            speedKmh = reading.speedKmh.toDouble(),
                            bearingDegrees = reading.bearingDegrees,
                            timestampMillis = reading.timestampMillis
                        )
                    )
                    repository.updateVehicleGps(
                        vehicleId = vehicleId,
                        latitude = reading.latitude,
                        longitude = reading.longitude,
                        speedKmh = reading.speedKmh,
                        locationName = "Near $landmark (Live GPS)",
                        routeName = route,
                        gpsTimestampMillis = reading.timestampMillis
                    )
                    _state.value = ForegroundGpsState(
                        isRunning = true,
                        vehicleId = vehicleId,
                        vehicleReg = vehicleReg,
                        lastReading = reading,
                        statusMessage = "Live GPS fix: ${reading.speedKmh} km/h • ±${reading.accuracyMeters.toInt()}m"
                    )
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                            title = "MAX TRACK GPS • $vehicleReg",
                            body = "${reading.speedKmh} km/h • Near $landmark (±${reading.accuracyMeters.toInt()}m)"
                        )
                    )
                }
        }
    }

    private fun stopTrackingAndService() {
        trackingJob?.cancel()
        trackingJob = null
        val stoppedVehicle = activeVehicleId
        activeVehicleId = ""
        if (stoppedVehicle.isNotBlank()) {
            serviceScope.launch {
                repository.markVehicleGpsInactive(stoppedVehicle)
            }
        }
        _state.value = ForegroundGpsState(
            isRunning = false,
            statusMessage = "Driver GPS service stopped."
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        trackingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MAX TRACK Live Driver GPS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent notification while broadcasting live vehicle GPS to dispatch."
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, DriverLocationForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Stop GPS", stopPending)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "maxtrack_driver_gps_channel"
        private const val NOTIFICATION_ID = 5701
        const val ACTION_START = "com.example.location.ACTION_START_GPS"
        const val ACTION_STOP = "com.example.location.ACTION_STOP_GPS"
        const val EXTRA_VEHICLE_ID = "extra_vehicle_id"
        const val EXTRA_VEHICLE_REG = "extra_vehicle_reg"

        private val _state = MutableStateFlow(ForegroundGpsState())
        val state: StateFlow<ForegroundGpsState> = _state.asStateFlow()

        fun start(context: Context, vehicleId: String, vehicleReg: String) {
            val intent = Intent(context, DriverLocationForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_VEHICLE_ID, vehicleId)
                putExtra(EXTRA_VEHICLE_REG, vehicleReg)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, DriverLocationForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
