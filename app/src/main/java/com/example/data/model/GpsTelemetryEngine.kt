package com.example.data.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class MotionState {
    MOVING,
    IDLE_PARKED
}

enum class ShiftAuditStatus {
    PENDING,
    VERIFIED,
    DISCREPANCY_FLAGGED
}

enum class TelemetryLogType {
    STOPPAGE,
    MOVEMENT,
    SHIFT_START,
    SHIFT_END
}

data class TelemetryLandmark(
    val nameEn: String,
    val nameTa: String,
    val routeEn: String,
    val latitude: Double,
    val longitude: Double
)

data class TelemetryLogEntry(
    val id: String,
    val type: TelemetryLogType,
    val locationNameEn: String,
    val locationNameTa: String,
    val latitude: Double,
    val longitude: Double,
    val startTimestampMillis: Long,
    val endTimestampMillis: Long,
    val durationSeconds: Long,
    val distanceKm: Double,
    val avgSpeedKmh: Int
)

data class VehicleShiftTelemetry(
    val vehicleId: String,
    val regNumber: String,
    val driverName: String,
    val shiftActive: Boolean = false,
    val shiftStartedAtMillis: Long? = null,
    val shiftEndedAtMillis: Long? = null,
    val morningOdometerKm: Int = 42000,
    val gpsDistanceKm: Double = 0.0,
    val liveCurrentOdometerKm: Double = 42000.0,
    val manualClosingOdometerKm: Int? = null,
    val currentSpeedKmh: Double = 0.0,
    val motionState: MotionState = MotionState.IDLE_PARKED,
    val movingSeconds: Long = 0L,
    val stoppageSeconds: Long = 0L,
    val currentStoppageSeconds: Long = 0L,
    val currentStoppageStartMillis: Long? = null,
    val currentLocationNameEn: String = "Dindigul Bus Stand",
    val currentLocationNameTa: String = "திண்டுக்கல் பஸ் ஸ்டாண்ட்",
    val lastLatitude: Double = 10.3673,
    val lastLongitude: Double = 77.9803,
    val bearingDegrees: Float = 0f,
    val lastFixTimestampMillis: Long? = null,
    val auditStatus: ShiftAuditStatus = ShiftAuditStatus.PENDING,
    val discrepancyKm: Double = 0.0,
    val discrepancyNote: String = "",
    val verifiedAtMillis: Long? = null,
    val logs: List<TelemetryLogEntry> = emptyList()
)

data class GpsFixSample(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val timestampMillis: Long,
    val bearingDegrees: Float? = null,
    val locationNameEn: String? = null,
    val locationNameTa: String? = null
)

data class DemoRideWaypoint(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Long,
    val locationNameEn: String,
    val locationNameTa: String,
    val routeName: String
)

data class DiscrepancyResult(
    val discrepancyKm: Double,
    val exceedsTolerance: Boolean
)

object GpsTelemetryEngine {

    const val MOVING_SPEED_THRESHOLD_KMH = 3.0
    const val DISCREPANCY_TOLERANCE_KM = 5.0

    val dindigulLandmarks: List<TelemetryLandmark> = listOf(
        TelemetryLandmark("Dindigul Bus Stand", "திண்டுக்கல் பஸ் ஸ்டாண்ட்", "NH-44 Town Center", 10.3673, 77.9803),
        TelemetryLandmark("Dindigul Railway Junction", "திண்டுக்கல் ரயில் நிலையம்", "Station Road", 10.3541, 77.9718),
        TelemetryLandmark("Malaikottai Rock Fort", "திண்டுக்கல் மலைக்கோட்டை", "Fort Main Road", 10.3624, 77.9695),
        TelemetryLandmark("Oddanchatram", "ஒட்டன்சத்திரம்", "NH-83 Palani Highway", 10.4833, 77.7500),
        TelemetryLandmark("Palani Temple Town", "பழனி முருகன் கோவில்", "NH-83 Palani Road", 10.4500, 77.5161),
        TelemetryLandmark("Chinnalapatti Bypass", "சின்னாளபட்டி பைபாஸ்", "NH-44 Madurai Highway", 10.2738, 77.9265),
        TelemetryLandmark("Kodai Road Toll Plaza", "கொடைரோடு டோல்கேட்", "NH-44 Madurai Highway", 10.2000, 77.9250),
        TelemetryLandmark("Batlagundu", "வத்தலகுண்டு", "SH-36 Kodaikanal Ghat Road", 10.1636, 77.7590),
        TelemetryLandmark("Kodaikanal Ghat", "கொடைக்கானல் மலைப்பாதை", "Kodaikanal Ghat Road", 10.2381, 77.4892),
        TelemetryLandmark("Vedasandur", "வேடசந்தூர்", "NH-44 Karur Highway", 10.5310, 77.9490),
        TelemetryLandmark("Natham Road", "நத்தம் சாலை", "SH-35 Natham Highway", 10.2280, 78.2330),
        TelemetryLandmark("Sempatti Junction", "செம்பட்டி சந்திப்பு", "NH-83 / SH-36 Junction", 10.2890, 77.8780),
        TelemetryLandmark("Nilakottai", "நிலக்கோட்டை", "SH-36 Madurai Link", 10.1650, 77.8520),
        TelemetryLandmark("Madurai Airport (IXM)", "மதுரை விமான நிலையம்", "NH-44 Airport Corridor", 9.8345, 78.0934),
        TelemetryLandmark("Trichy Bypass NH-38", "திருச்சி பைபாஸ் NH-38", "NH-38 Trichy Highway", 10.7905, 78.7047)
    )

    val dindigulDemoRideWaypoints: List<DemoRideWaypoint> = listOf(
        DemoRideWaypoint(10.3673, 77.9803, 28L, "Dindigul Bus Stand", "திண்டுக்கல் பஸ் ஸ்டாண்ட்", "NH-44 Town Center"),
        DemoRideWaypoint(10.3649, 77.9752, 38L, "Round Road Junction", "ரவுண்ட் ரோடு சந்திப்பு", "Palani Main Road"),
        DemoRideWaypoint(10.3624, 77.9695, 44L, "Malaikottai Rock Fort", "திண்டுக்கல் மலைக்கோட்டை", "Fort Main Road"),
        DemoRideWaypoint(10.3768, 77.9460, 52L, "Collectorate Bypass", "ஆட்சியர் அலுவலகம் பைபாஸ்", "NH-83 Palani Highway"),
        DemoRideWaypoint(10.3985, 77.9120, 58L, "Reddiyarchatram", "ரெட்டியார்சத்திரம்", "NH-83 Palani Highway"),
        DemoRideWaypoint(10.4265, 77.8740, 62L, "Kamatchipuram", "காமாட்சிபுரம்", "NH-83 Palani Highway"),
        DemoRideWaypoint(10.4590, 77.8120, 60L, "Chatrappatti", "சத்திரப்பட்டி", "NH-83 Palani Highway"),
        DemoRideWaypoint(10.4833, 77.7500, 2L, "Oddanchatram Toll Halt", "ஒட்டன்சத்திரம் நிறுத்தம்", "NH-83 Palani Highway"),
        DemoRideWaypoint(10.4782, 77.6940, 54L, "Thoppampatti", "தொப்பம்பட்டி", "NH-83 Palani Road"),
        DemoRideWaypoint(10.4640, 77.6120, 58L, "Neikarapatti", "நெய்க்காரப்பட்டி", "NH-83 Palani Road"),
        DemoRideWaypoint(10.4535, 77.5520, 46L, "Palani Bypass", "பழனி பைபாஸ்", "NH-83 Palani Road"),
        DemoRideWaypoint(10.4500, 77.5161, 30L, "Palani Murugan Temple", "பழனி முருகன் கோவில்", "Palani Giri Veethi")
    )

    fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    fun computeBearingDegrees(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
        fallbackBearing: Float = 0f
    ): Float {
        if (abs(lat2 - lat1) < 1e-6 && abs(lng2 - lng1) < 1e-6) {
            return fallbackBearing
        }
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lng2 - lng1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val deg = Math.toDegrees(atan2(y, x)).toFloat()
        return ((deg % 360f) + 360f) % 360f
    }

    fun haversineDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val a = sinLat * sinLat +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sinLng * sinLng
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return earthRadiusKm * c
    }

    fun resolveLandmark(lat: Double, lng: Double): TelemetryLandmark {
        var best = dindigulLandmarks.first()
        var bestDist = Double.POSITIVE_INFINITY
        for (lm in dindigulLandmarks) {
            val d = haversineDistanceKm(lat, lng, lm.latitude, lm.longitude)
            if (d < bestDist) {
                bestDist = d
                best = lm
            }
        }
        return best
    }

    fun formatDurationCompact(totalSeconds: Long, isTamil: Boolean = false): String {
        val secs = max(0L, totalSeconds)
        val hrs = secs / 3600L
        val mins = (secs % 3600L) / 60L
        val remSecs = secs % 60L
        return when {
            hrs > 0L -> if (isTamil) "${hrs}மணி ${mins}நிமி" else "${hrs}h ${mins}m"
            mins > 0L -> if (isTamil) "$mins நிமி" else "${mins}m"
            else -> if (isTamil) "$remSecs விநாடி" else "${remSecs}s"
        }
    }

    fun formatStoppageMinutes(totalSeconds: Long): Long {
        if (totalSeconds <= 0L) return 0L
        return max(1L, ((totalSeconds + 30L) / 60L))
    }

    fun formatTimeHhMm(timestampMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        return fmt.format(Date(timestampMillis))
    }

    fun formatStoppageDescription(entry: TelemetryLogEntry, isTamil: Boolean): String {
        val mins = formatStoppageMinutes(entry.durationSeconds)
        return if (isTamil) {
            "${entry.locationNameTa} அருகே $mins நிமிடம் நின்றது"
        } else {
            "Parked $mins mins near ${entry.locationNameEn}"
        }
    }

    fun formatRadarBadgeText(telemetry: VehicleShiftTelemetry, isTamil: Boolean): String {
        if (telemetry.motionState == MotionState.MOVING && telemetry.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH) {
            val spd = telemetry.currentSpeedKmh.roundToInt()
            return if (isTamil) "ஓடுகிறது ($spd km/h)" else "MOVING ($spd km/h)"
        }
        val idleSecs = if (telemetry.currentStoppageSeconds > 0L) telemetry.currentStoppageSeconds else telemetry.stoppageSeconds
        val idleMins = max(1L, ((idleSecs + 30L) / 60L))
        val loc = if (isTamil) telemetry.currentLocationNameTa else telemetry.currentLocationNameEn
        return if (isTamil) "நிறுத்தம் (${idleMins}நிமி @ $loc)" else "IDLE / PARKED (${idleMins}m @ $loc)"
    }

    fun computeDiscrepancy(
        morningOdometerKm: Int,
        gpsDistanceKm: Double,
        manualClosingOdometerKm: Int?
    ): DiscrepancyResult {
        if (manualClosingOdometerKm == null) {
            return DiscrepancyResult(0.0, false)
        }
        val manualDrivenKm = max(0, manualClosingOdometerKm - morningOdometerKm).toDouble()
        val diff = round1(manualDrivenKm - gpsDistanceKm)
        return DiscrepancyResult(diff, abs(diff) > DISCREPANCY_TOLERANCE_KM)
    }

    fun buildInitialVehicleTelemetryMap(
        vehicles: List<FleetVehicle>,
        taxiTelemetry: Map<String, TaxiMasterTelemetry> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, VehicleShiftTelemetry> {
        val result = linkedMapOf<String, VehicleShiftTelemetry>()
        vehicles.forEachIndexed { idx, v ->
            val baseOdo = taxiTelemetry[v.id]?.odometerKm ?: (42000 + idx * 1450)
            val isMoving = v.resolvedAvailability() == VehicleAvailability.ON_TRIP &&
                v.speedKmh > MOVING_SPEED_THRESHOLD_KMH
            val lm = resolveLandmark(v.latitude, v.longitude)
            val locEn = v.currentLocationName.trim().ifBlank { lm.nameEn }
            val locTa = lm.nameTa

            val gpsKmToday = when {
                isMoving -> round1(28.4 + (idx % 7) * 9.3)
                v.onDuty -> round1(12.2 + (idx % 5) * 6.5)
                else -> 0.0
            }
            val movingSecs = when {
                isMoving -> 2700L + (idx % 5) * 720L
                v.onDuty -> 1320L + (idx % 4) * 420L
                else -> 0L
            }
            val idleMins = if (isMoving) 8L + (idx % 6) else 12L + (idx % 14)
            val stoppageSecs = idleMins * 60L
            val currentStopSecs = if (isMoving) 0L else idleMins * 60L

            val shiftStart = nowMillis - (movingSecs + stoppageSecs) * 1000L
            val stopStart = nowMillis - currentStopSecs * 1000L
            val logs = mutableListOf<TelemetryLogEntry>()

            if (gpsKmToday > 0.0 || v.onDuty) {
                logs.add(
                    TelemetryLogEntry(
                        id = "log_${v.id}_start",
                        type = TelemetryLogType.SHIFT_START,
                        locationNameEn = "Dindigul Bus Stand",
                        locationNameTa = "திண்டுக்கல் பஸ் ஸ்டாண்ட்",
                        latitude = 10.3673,
                        longitude = 77.9803,
                        startTimestampMillis = shiftStart,
                        endTimestampMillis = shiftStart,
                        durationSeconds = 0L,
                        distanceKm = 0.0,
                        avgSpeedKmh = 0
                    )
                )
            }
            if (movingSecs > 0L) {
                logs.add(
                    TelemetryLogEntry(
                        id = "log_${v.id}_move_1",
                        type = TelemetryLogType.MOVEMENT,
                        locationNameEn = locEn,
                        locationNameTa = locTa,
                        latitude = v.latitude,
                        longitude = v.longitude,
                        startTimestampMillis = shiftStart,
                        endTimestampMillis = if (isMoving) nowMillis else stopStart,
                        durationSeconds = movingSecs,
                        distanceKm = gpsKmToday,
                        avgSpeedKmh = if (isMoving) max(24, v.speedKmh.toInt()) else 38
                    )
                )
            }
            if (!isMoving && v.onDuty) {
                logs.add(
                    TelemetryLogEntry(
                        id = "log_${v.id}_stop_1",
                        type = TelemetryLogType.STOPPAGE,
                        locationNameEn = locEn,
                        locationNameTa = locTa,
                        latitude = v.latitude,
                        longitude = v.longitude,
                        startTimestampMillis = stopStart,
                        endTimestampMillis = nowMillis,
                        durationSeconds = currentStopSecs,
                        distanceKm = 0.0,
                        avgSpeedKmh = 0
                    )
                )
            }

            result[v.id] = VehicleShiftTelemetry(
                vehicleId = v.id,
                regNumber = v.regNumber,
                driverName = v.driverName,
                shiftActive = v.gpsActive || isMoving,
                shiftStartedAtMillis = if (gpsKmToday > 0.0 || v.onDuty) shiftStart else null,
                shiftEndedAtMillis = null,
                morningOdometerKm = baseOdo,
                gpsDistanceKm = gpsKmToday,
                liveCurrentOdometerKm = round1(baseOdo + gpsKmToday),
                manualClosingOdometerKm = null,
                currentSpeedKmh = if (isMoving) v.speedKmh.toDouble() else 0.0,
                motionState = if (isMoving) MotionState.MOVING else MotionState.IDLE_PARKED,
                movingSeconds = movingSecs,
                stoppageSeconds = stoppageSecs,
                currentStoppageSeconds = currentStopSecs,
                currentStoppageStartMillis = if (isMoving) null else stopStart,
                currentLocationNameEn = locEn,
                currentLocationNameTa = locTa,
                lastLatitude = v.latitude,
                lastLongitude = v.longitude,
                bearingDegrees = if (isMoving) ((idx * 37) % 360).toFloat() else 0f,
                lastFixTimestampMillis = if (v.gpsActive || isMoving) nowMillis else null,
                auditStatus = ShiftAuditStatus.PENDING,
                discrepancyKm = 0.0,
                discrepancyNote = "",
                verifiedAtMillis = null,
                logs = logs
            )
        }
        return result
    }

    fun startDriverShift(
        vehicle: FleetVehicle,
        morningOdometerKm: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): VehicleShiftTelemetry {
        val safeOdo = max(0, morningOdometerKm)
        val lm = resolveLandmark(vehicle.latitude, vehicle.longitude)
        val startLog = TelemetryLogEntry(
            id = "shift_start_${vehicle.id}_$nowMillis",
            type = TelemetryLogType.SHIFT_START,
            locationNameEn = lm.nameEn,
            locationNameTa = lm.nameTa,
            latitude = vehicle.latitude,
            longitude = vehicle.longitude,
            startTimestampMillis = nowMillis,
            endTimestampMillis = nowMillis,
            durationSeconds = 0L,
            distanceKm = 0.0,
            avgSpeedKmh = 0
        )
        return VehicleShiftTelemetry(
            vehicleId = vehicle.id,
            regNumber = vehicle.regNumber,
            driverName = vehicle.driverName,
            shiftActive = true,
            shiftStartedAtMillis = nowMillis,
            shiftEndedAtMillis = null,
            morningOdometerKm = safeOdo,
            gpsDistanceKm = 0.0,
            liveCurrentOdometerKm = safeOdo.toDouble(),
            manualClosingOdometerKm = null,
            currentSpeedKmh = 0.0,
            motionState = MotionState.IDLE_PARKED,
            movingSeconds = 0L,
            stoppageSeconds = 0L,
            currentStoppageSeconds = 0L,
            currentStoppageStartMillis = nowMillis,
            currentLocationNameEn = lm.nameEn,
            currentLocationNameTa = lm.nameTa,
            lastLatitude = vehicle.latitude,
            lastLongitude = vehicle.longitude,
            lastFixTimestampMillis = nowMillis,
            auditStatus = ShiftAuditStatus.PENDING,
            discrepancyKm = 0.0,
            discrepancyNote = "",
            verifiedAtMillis = null,
            logs = listOf(startLog)
        )
    }

    fun applyGpsFix(
        record: VehicleShiftTelemetry,
        fix: GpsFixSample
    ): VehicleShiftTelemetry {
        val lm = resolveLandmark(fix.latitude, fix.longitude)
        val locEn = fix.locationNameEn?.trim()?.takeIf { it.isNotEmpty() } ?: lm.nameEn
        val locTa = fix.locationNameTa?.trim()?.takeIf { it.isNotEmpty() } ?: lm.nameTa

        val prevTs = record.lastFixTimestampMillis
        val deltaSeconds = if (prevTs != null && fix.timestampMillis > prevTs) {
            min(3600L, (fix.timestampMillis - prevTs) / 1000L)
        } else {
            0L
        }

        val rawDeltaKm = if (prevTs != null) {
            haversineDistanceKm(record.lastLatitude, record.lastLongitude, fix.latitude, fix.longitude)
        } else {
            0.0
        }

        var effectiveSpeedKmh = max(0.0, fix.speedKmh)
        if (effectiveSpeedKmh <= 0.5 && deltaSeconds > 0L && rawDeltaKm >= 0.025) {
            val implied = rawDeltaKm / (deltaSeconds / 3600.0)
            if (implied <= 180.0) {
                effectiveSpeedKmh = round1(implied)
            }
        }

        val nextMotion = if (effectiveSpeedKmh > MOVING_SPEED_THRESHOLD_KMH) {
            MotionState.MOVING
        } else {
            MotionState.IDLE_PARKED
        }

        val impliedSpeed = if (deltaSeconds > 0L) rawDeltaKm / (deltaSeconds / 3600.0) else 0.0
        val isGlitchJump = deltaSeconds in 1L..29L && impliedSpeed > 220.0
        val addedDistanceKm = if (!isGlitchJump && (if (nextMotion == MotionState.MOVING) rawDeltaKm >= 0.005 else rawDeltaKm >= 0.03)) {
            rawDeltaKm
        } else {
            0.0
        }

        val nextGpsDistanceKm = round1(record.gpsDistanceKm + addedDistanceKm)
        val nextLiveOdo = round1(record.morningOdometerKm + nextGpsDistanceKm)

        val nextMovingSeconds = if (nextMotion == MotionState.MOVING) {
            record.movingSeconds + deltaSeconds
        } else {
            record.movingSeconds
        }
        val nextStoppageSeconds = if (nextMotion == MotionState.IDLE_PARKED) {
            record.stoppageSeconds + deltaSeconds
        } else {
            record.stoppageSeconds
        }

        var nextStopStart = record.currentStoppageStartMillis
        var nextStopSecs = record.currentStoppageSeconds
        val nextLogs = record.logs.toMutableList()

        if (nextMotion == MotionState.IDLE_PARKED) {
            if (record.motionState != MotionState.IDLE_PARKED || nextStopStart == null) {
                nextStopStart = prevTs ?: fix.timestampMillis
                nextStopSecs = deltaSeconds
                nextLogs.add(
                    TelemetryLogEntry(
                        id = "stop_${record.vehicleId}_${fix.timestampMillis}",
                        type = TelemetryLogType.STOPPAGE,
                        locationNameEn = locEn,
                        locationNameTa = locTa,
                        latitude = fix.latitude,
                        longitude = fix.longitude,
                        startTimestampMillis = nextStopStart,
                        endTimestampMillis = fix.timestampMillis,
                        durationSeconds = nextStopSecs,
                        distanceKm = 0.0,
                        avgSpeedKmh = 0
                    )
                )
            } else {
                nextStopSecs = max(
                    record.currentStoppageSeconds + deltaSeconds,
                    (fix.timestampMillis - nextStopStart) / 1000L
                )
                val lastIdx = nextLogs.lastIndex
                if (lastIdx >= 0 && nextLogs[lastIdx].type == TelemetryLogType.STOPPAGE) {
                    nextLogs[lastIdx] = nextLogs[lastIdx].copy(
                        endTimestampMillis = fix.timestampMillis,
                        durationSeconds = nextStopSecs,
                        locationNameEn = locEn,
                        locationNameTa = locTa
                    )
                } else {
                    nextLogs.add(
                        TelemetryLogEntry(
                            id = "stop_${record.vehicleId}_${fix.timestampMillis}",
                            type = TelemetryLogType.STOPPAGE,
                            locationNameEn = locEn,
                            locationNameTa = locTa,
                            latitude = fix.latitude,
                            longitude = fix.longitude,
                            startTimestampMillis = nextStopStart,
                            endTimestampMillis = fix.timestampMillis,
                            durationSeconds = nextStopSecs,
                            distanceKm = 0.0,
                            avgSpeedKmh = 0
                        )
                    )
                }
            }
        } else {
            nextStopStart = null
            nextStopSecs = 0L
            val lastIdx = nextLogs.lastIndex
            if (lastIdx >= 0 && nextLogs[lastIdx].type == TelemetryLogType.MOVEMENT) {
                val prev = nextLogs[lastIdx]
                nextLogs[lastIdx] = prev.copy(
                    endTimestampMillis = fix.timestampMillis,
                    durationSeconds = prev.durationSeconds + deltaSeconds,
                    distanceKm = round1(prev.distanceKm + addedDistanceKm),
                    avgSpeedKmh = ((prev.avgSpeedKmh + effectiveSpeedKmh) / 2.0).roundToInt(),
                    locationNameEn = locEn,
                    locationNameTa = locTa,
                    latitude = fix.latitude,
                    longitude = fix.longitude
                )
            } else {
                nextLogs.add(
                    TelemetryLogEntry(
                        id = "move_${record.vehicleId}_${fix.timestampMillis}",
                        type = TelemetryLogType.MOVEMENT,
                        locationNameEn = locEn,
                        locationNameTa = locTa,
                        latitude = fix.latitude,
                        longitude = fix.longitude,
                        startTimestampMillis = prevTs ?: fix.timestampMillis,
                        endTimestampMillis = fix.timestampMillis,
                        durationSeconds = deltaSeconds,
                        distanceKm = round1(addedDistanceKm),
                        avgSpeedKmh = effectiveSpeedKmh.roundToInt()
                    )
                )
            }
        }

        val disc = computeDiscrepancy(
            record.morningOdometerKm,
            nextGpsDistanceKm,
            record.manualClosingOdometerKm
        )

        val nextBearing = when {
            fix.bearingDegrees != null && fix.bearingDegrees.isFinite() ->
                ((fix.bearingDegrees % 360f) + 360f) % 360f
            prevTs != null && rawDeltaKm >= 0.005 ->
                computeBearingDegrees(
                    record.lastLatitude,
                    record.lastLongitude,
                    fix.latitude,
                    fix.longitude,
                    record.bearingDegrees
                )
            else -> record.bearingDegrees
        }

        return record.copy(
            shiftActive = true,
            gpsDistanceKm = nextGpsDistanceKm,
            liveCurrentOdometerKm = nextLiveOdo,
            currentSpeedKmh = round1(effectiveSpeedKmh),
            motionState = nextMotion,
            movingSeconds = nextMovingSeconds,
            stoppageSeconds = nextStoppageSeconds,
            currentStoppageSeconds = nextStopSecs,
            currentStoppageStartMillis = nextStopStart,
            currentLocationNameEn = locEn,
            currentLocationNameTa = locTa,
            lastLatitude = fix.latitude,
            lastLongitude = fix.longitude,
            bearingDegrees = nextBearing,
            lastFixTimestampMillis = fix.timestampMillis,
            discrepancyKm = disc.discrepancyKm,
            auditStatus = if (disc.exceedsTolerance) ShiftAuditStatus.DISCREPANCY_FLAGGED else record.auditStatus,
            logs = nextLogs.takeLast(30)
        )
    }

    fun endDriverShift(
        record: VehicleShiftTelemetry,
        manualClosingOdometerKm: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): VehicleShiftTelemetry {
        val closing = manualClosingOdometerKm ?: record.manualClosingOdometerKm
        val disc = computeDiscrepancy(record.morningOdometerKm, record.gpsDistanceKm, closing)
        val endLog = TelemetryLogEntry(
            id = "shift_end_${record.vehicleId}_$nowMillis",
            type = TelemetryLogType.SHIFT_END,
            locationNameEn = record.currentLocationNameEn,
            locationNameTa = record.currentLocationNameTa,
            latitude = record.lastLatitude,
            longitude = record.lastLongitude,
            startTimestampMillis = nowMillis,
            endTimestampMillis = nowMillis,
            durationSeconds = 0L,
            distanceKm = record.gpsDistanceKm,
            avgSpeedKmh = 0
        )
        return record.copy(
            shiftActive = false,
            shiftEndedAtMillis = nowMillis,
            currentSpeedKmh = 0.0,
            motionState = MotionState.IDLE_PARKED,
            manualClosingOdometerKm = closing,
            discrepancyKm = disc.discrepancyKm,
            auditStatus = if (disc.exceedsTolerance) ShiftAuditStatus.DISCREPANCY_FLAGGED else record.auditStatus,
            discrepancyNote = if (disc.exceedsTolerance) {
                "Manual vs GPS mismatch: ${if (disc.discrepancyKm > 0) "+" else ""}${disc.discrepancyKm} km"
            } else {
                record.discrepancyNote
            },
            logs = (record.logs + endLog).takeLast(30)
        )
    }

    fun updateManualClosingOdometer(
        record: VehicleShiftTelemetry,
        manualClosingOdometerKm: Int
    ): VehicleShiftTelemetry {
        val safeClosing = max(0, manualClosingOdometerKm)
        val disc = computeDiscrepancy(record.morningOdometerKm, record.gpsDistanceKm, safeClosing)
        return record.copy(
            manualClosingOdometerKm = safeClosing,
            discrepancyKm = disc.discrepancyKm,
            auditStatus = if (disc.exceedsTolerance) ShiftAuditStatus.DISCREPANCY_FLAGGED else ShiftAuditStatus.PENDING,
            discrepancyNote = if (disc.exceedsTolerance) {
                "Discrepancy of ${if (disc.discrepancyKm > 0) "+" else ""}${disc.discrepancyKm} km (Manual vs GPS)"
            } else {
                "Within ±5 km GPS tolerance"
            }
        )
    }

    fun verifyShiftAudit(
        record: VehicleShiftTelemetry,
        nowMillis: Long = System.currentTimeMillis()
    ): VehicleShiftTelemetry = record.copy(
        auditStatus = ShiftAuditStatus.VERIFIED,
        verifiedAtMillis = nowMillis,
        discrepancyNote = record.discrepancyNote.ifBlank { "Verified by Owner/Admin" }
    )

    fun flagShiftDiscrepancy(
        record: VehicleShiftTelemetry,
        note: String? = null
    ): VehicleShiftTelemetry = record.copy(
        auditStatus = ShiftAuditStatus.DISCREPANCY_FLAGGED,
        discrepancyNote = note?.trim()?.takeIf { it.isNotEmpty() }
            ?: if (record.discrepancyKm != 0.0) {
                "Flagged mismatch: ${if (record.discrepancyKm > 0) "+" else ""}${record.discrepancyKm} km"
            } else {
                "Flagged by Owner/Admin for odometer inspection"
            }
    )

    fun resetDailyShift(
        vehicle: FleetVehicle,
        fallbackOdometerKm: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): VehicleShiftTelemetry {
        val lm = resolveLandmark(vehicle.latitude, vehicle.longitude)
        val safeOdo = max(0, fallbackOdometerKm)
        return VehicleShiftTelemetry(
            vehicleId = vehicle.id,
            regNumber = vehicle.regNumber,
            driverName = vehicle.driverName,
            shiftActive = false,
            shiftStartedAtMillis = null,
            shiftEndedAtMillis = null,
            morningOdometerKm = safeOdo,
            gpsDistanceKm = 0.0,
            liveCurrentOdometerKm = safeOdo.toDouble(),
            manualClosingOdometerKm = null,
            currentSpeedKmh = 0.0,
            motionState = MotionState.IDLE_PARKED,
            movingSeconds = 0L,
            stoppageSeconds = 0L,
            currentStoppageSeconds = 0L,
            currentStoppageStartMillis = nowMillis,
            currentLocationNameEn = lm.nameEn,
            currentLocationNameTa = lm.nameTa,
            lastLatitude = vehicle.latitude,
            lastLongitude = vehicle.longitude,
            lastFixTimestampMillis = null,
            auditStatus = ShiftAuditStatus.PENDING,
            discrepancyKm = 0.0,
            discrepancyNote = "",
            verifiedAtMillis = null,
            logs = emptyList()
        )
    }
}

/**
 * Shared reactive store connecting DriverLocationForegroundService (real Android GPS stream)
 * and MaxTrackViewModel / Compose UI (Tab 2 Live Track, Fleet Tile 2 Radar, Fleet Tile 5 Odometer Audit).
 */
object GpsTelemetryStore {
    private val _telemetryMap = MutableStateFlow<Map<String, VehicleShiftTelemetry>>(emptyMap())
    val telemetryMap: StateFlow<Map<String, VehicleShiftTelemetry>> = _telemetryMap.asStateFlow()

    @Synchronized
    fun ensureInitialized(
        vehicles: List<FleetVehicle>,
        taxiTelemetry: Map<String, TaxiMasterTelemetry> = emptyMap()
    ) {
        if (vehicles.isEmpty()) return
        val current = _telemetryMap.value
        val defaults = GpsTelemetryEngine.buildInitialVehicleTelemetryMap(vehicles, taxiTelemetry)
        val merged = linkedMapOf<String, VehicleShiftTelemetry>()
        vehicles.forEach { v ->
            val existing = current[v.id]
            merged[v.id] = existing?.copy(regNumber = v.regNumber, driverName = v.driverName)
                ?: defaults[v.id]!!
        }
        _telemetryMap.value = merged
    }

    @Synchronized
    fun startDriverShift(
        vehicle: FleetVehicle,
        morningOdometerKm: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val next = _telemetryMap.value.toMutableMap()
        next[vehicle.id] = GpsTelemetryEngine.startDriverShift(vehicle, morningOdometerKm, nowMillis)
        _telemetryMap.value = next
    }

    @Synchronized
    fun recordGpsFix(vehicleId: String, fix: GpsFixSample) {
        val current = _telemetryMap.value[vehicleId] ?: return
        val next = _telemetryMap.value.toMutableMap()
        next[vehicleId] = GpsTelemetryEngine.applyGpsFix(current, fix)
        _telemetryMap.value = next
    }

    @Synchronized
    fun endDriverShift(
        vehicleId: String,
        manualClosingOdometerKm: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val current = _telemetryMap.value[vehicleId] ?: return
        val next = _telemetryMap.value.toMutableMap()
        next[vehicleId] = GpsTelemetryEngine.endDriverShift(current, manualClosingOdometerKm, nowMillis)
        _telemetryMap.value = next
    }

    @Synchronized
    fun updateManualClosingOdometer(vehicleId: String, manualClosingOdometerKm: Int) {
        val current = _telemetryMap.value[vehicleId] ?: return
        val next = _telemetryMap.value.toMutableMap()
        next[vehicleId] = GpsTelemetryEngine.updateManualClosingOdometer(current, manualClosingOdometerKm)
        _telemetryMap.value = next
    }

    @Synchronized
    fun verifyShiftAudit(vehicleId: String, nowMillis: Long = System.currentTimeMillis()) {
        val current = _telemetryMap.value[vehicleId] ?: return
        val next = _telemetryMap.value.toMutableMap()
        next[vehicleId] = GpsTelemetryEngine.verifyShiftAudit(current, nowMillis)
        _telemetryMap.value = next
    }

    @Synchronized
    fun flagShiftDiscrepancy(vehicleId: String, note: String? = null) {
        val current = _telemetryMap.value[vehicleId] ?: return
        val next = _telemetryMap.value.toMutableMap()
        next[vehicleId] = GpsTelemetryEngine.flagShiftDiscrepancy(current, note)
        _telemetryMap.value = next
    }

    @Synchronized
    fun resetDailyShift(vehicle: FleetVehicle, fallbackOdometerKm: Int) {
        val next = _telemetryMap.value.toMutableMap()
        next[vehicle.id] = GpsTelemetryEngine.resetDailyShift(vehicle, fallbackOdometerKm)
        _telemetryMap.value = next
    }

    @Synchronized
    fun resetAllForTests() {
        _telemetryMap.value = emptyMap()
    }
}
