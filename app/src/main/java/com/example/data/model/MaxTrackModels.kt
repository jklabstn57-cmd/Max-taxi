package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToLong

enum class TripType(val displayName: String, val shortLabel: String) {
    LOCAL("Local Trip", "Local"),
    OUTSTATION("Outstation Trip", "Outstation"),
    AIRPORT("Airport Transfer", "Airport");

    companion object {
        fun fromRaw(raw: String?): TripType =
            entries.firstOrNull { it.name == raw } ?: LOCAL
    }
}

enum class VehicleSeatCategory(
    val displayName: String,
    val fleetLabel: String,
    val maxSeats: Int,
    val fleetCategory: FleetCategory
) {
    SEATER_4("4 Seater", "Sedan (Dzire / Etios)", 4, FleetCategory.SEDAN),
    SEATER_7("7 Seater", "SUV / Innova Crysta", 7, FleetCategory.SUV_INNOVA),
    SEATER_12_PLUS("12+ Seater", "Tempo Traveller", 16, FleetCategory.TEMPO_TRAVELLER);

    companion object {
        fun fromRaw(raw: String?): VehicleSeatCategory =
            entries.firstOrNull { it.name == raw } ?: SEATER_4
    }
}

enum class BookingStatus(val displayName: String) {
    PENDING("Pending Dispatch"),
    ASSIGNED("Cab Assigned"),
    ACTIVE("On Trip"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FleetCategory(val displayName: String) {
    SEDAN("Sedan"),
    SUV_INNOVA("SUV / Innova"),
    TEMPO_TRAVELLER("Tempo Traveller");

    companion object {
        fun fromRaw(raw: String?): FleetCategory =
            entries.firstOrNull { it.name == raw } ?: SEDAN
    }
}

enum class FleetTier(val displayName: String) {
    OWN("Own Fleet"),
    PARTNER("Partner Fleet"),
    INDEPENDENT("Independent Fleet");

    companion object {
        fun fromRaw(raw: String?): FleetTier =
            entries.firstOrNull { it.name == raw } ?: OWN
    }
}

enum class VehicleAvailability(val displayName: String) {
    AVAILABLE("Available"),
    ON_TRIP("On Trip"),
    MAINTENANCE("Service"),
    OFFLINE("Off Duty");

    companion object {
        fun fromRaw(raw: String?): VehicleAvailability =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class UserRole(val displayName: String, val docId: String) {
    CUSTOMER("Customer", "profile_customer"),
    DRIVER("Driver", "profile_driver"),
    MANAGER("Manager", "profile_manager"),
    OWNER("Owner", "profile_owner");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val bookingRef: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val pickupLocation: String = "",
    val dropLocation: String = "",
    val tripType: String = TripType.LOCAL.name,
    val journeyDate: String = "",
    val journeyDateEpochDay: Long = currentEpochDay(),
    val pickupTime: String = "",
    val passengerCount: Long = 1L,
    val vehicleCategory: String = VehicleSeatCategory.SEATER_4.name,
    val status: String = BookingStatus.PENDING.name,
    val assignedVehicleId: String = "",
    val assignedVehicleReg: String = "",
    val assignedDriverName: String = "",
    val assignedDriverMobile: String = "",
    val estimatedDistanceKm: Double = 10.0,
    val estimatedFareInr: Long = 350L,
    val finalFareInr: Long = 0L,
    val etaMinutes: Long = 10L,
    val progressPercent: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTripType(): TripType = TripType.fromRaw(tripType)
    fun resolvedVehicleCategory(): VehicleSeatCategory = VehicleSeatCategory.fromRaw(vehicleCategory)
    fun resolvedStatus(): BookingStatus = BookingStatus.fromRaw(status)
    fun effectiveFareInr(): Long = if (finalFareInr > 0L) finalFareInr else estimatedFareInr
}

@Keep
@IgnoreExtraProperties
data class FleetVehicle(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val regNumber: String = "",
    val modelName: String = "",
    val category: String = FleetCategory.SEDAN.name,
    val fleetTier: String = FleetTier.OWN.name,
    val seatCapacity: Long = 4L,
    val driverName: String = "",
    val driverMobile: String = "",
    val driverLicense: String = "",
    val availabilityStatus: String = VehicleAvailability.AVAILABLE.name,
    val onDuty: Boolean = true,
    val currentTripRef: String = "",
    val currentLocationName: String = "Dindigul Bus Stand",
    val latitude: Double = 10.3673,
    val longitude: Double = 77.9803,
    val speedKmh: Long = 0L,
    val routeName: String = "Palani Road Corridor",
    val gpsActive: Boolean = false,
    val gpsLastUpdatedMillis: Long = 0L,
    val insuranceExpiry: String = "15 Aug 2027",
    val permitExpiry: String = "30 Nov 2027",
    val fitnessExpiry: String = "20 Sep 2027",
    val nextServiceDue: String = "10 Jan 2027",
    val serviceAlert: Boolean = false,
    val totalTripsCount: Long = 0L,
    val totalRevenueInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): FleetCategory = FleetCategory.fromRaw(category)
    fun resolvedTier(): FleetTier = FleetTier.fromRaw(fleetTier)
    fun resolvedAvailability(): VehicleAvailability = VehicleAvailability.fromRaw(availabilityStatus)
}

@Keep
@IgnoreExtraProperties
data class TariffPlan(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val category: String = VehicleSeatCategory.SEATER_4.name,
    val title: String = "",
    val subtitle: String = "",
    val baseFareInr: Long = 250L,
    val baseKmIncluded: Long = 5L,
    val perKmRateInr: Long = 16L,
    val outstationPerKmInr: Long = 14L,
    val driverBattaInr: Long = 400L,
    val waitingChargePerHourInr: Long = 120L,
    val airportFlatFareInr: Long = 1650L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): VehicleSeatCategory = VehicleSeatCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class UserProfileRecord(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val addressOrBranch: String = "",
    val badgeOrLicense: String = "",
    val assignedVehicleReg: String = "",
    val photoUri: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class FleetExpansionConfig(
    @DocumentId val id: String = "fleet_expansion",
    val workspaceId: String = "",
    val ownFleetEnabled: Boolean = true,
    val partnerFleetEnabled: Boolean = false,
    val independentFleetEnabled: Boolean = false,
    val unlimitedBookingsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun currentEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = nowMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }
    return utcCal.timeInMillis / 86_400_000L
}

fun utcMillisToEpochDay(utcMillis: Long): Long = utcMillis / 86_400_000L

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val code: String, val message: String) : ValidationResult()
}

object BookingValidator {
    private val indianPhoneRegex = Regex("^(\\+91|91|0)?[6-9][0-9]{9}$")

    fun normalizePhoneDigits(raw: String): String =
        raw.replace("[\\s\\-()]".toRegex(), "")

    fun isValidMobile(raw: String): Boolean {
        val cleaned = normalizePhoneDigits(raw)
        return indianPhoneRegex.matches(cleaned)
    }

    fun validateBookingInput(
        customerName: String,
        customerMobile: String,
        pickupLocation: String,
        dropLocation: String,
        journeyDateEpochDay: Long,
        todayEpochDay: Long,
        pickupTime: String,
        passengerCount: Long,
        existingBookings: List<Booking>
    ): ValidationResult {
        val name = customerName.trim()
        val pickup = pickupLocation.trim()
        val drop = dropLocation.trim()
        val normalizedMobile = normalizePhoneDigits(customerMobile)

        if (name.length < 2) {
            return ValidationResult.Invalid("NAME_REQUIRED", "Please enter customer name (at least 2 characters).")
        }
        if (!isValidMobile(normalizedMobile)) {
            return ValidationResult.Invalid("INVALID_MOBILE", "Please enter a valid 10-digit Indian mobile number.")
        }
        if (pickup.length < 2) {
            return ValidationResult.Invalid("PICKUP_REQUIRED", "Please enter a valid pickup location.")
        }
        if (drop.length < 2) {
            return ValidationResult.Invalid("DROP_REQUIRED", "Please enter a valid drop location.")
        }
        if (pickup.equals(drop, ignoreCase = true)) {
            return ValidationResult.Invalid("SAME_PICKUP_DROP", "Pickup and drop locations cannot be identical.")
        }
        if (journeyDateEpochDay < todayEpochDay) {
            return ValidationResult.Invalid("PAST_DATE", "Journey date cannot be in the past.")
        }
        if (passengerCount !in 1L..24L) {
            return ValidationResult.Invalid("INVALID_PAX", "Passenger count must be between 1 and 24.")
        }
        val duplicate = existingBookings.any { b ->
            val active = b.resolvedStatus() in setOf(BookingStatus.PENDING, BookingStatus.ASSIGNED, BookingStatus.ACTIVE)
            active &&
                normalizePhoneDigits(b.customerMobile) == normalizedMobile &&
                b.pickupLocation.trim().equals(pickup, ignoreCase = true) &&
                b.dropLocation.trim().equals(drop, ignoreCase = true) &&
                b.journeyDateEpochDay == journeyDateEpochDay &&
                b.pickupTime.trim().equals(pickupTime.trim(), ignoreCase = true)
        }
        if (duplicate) {
            return ValidationResult.Invalid("DUPLICATE_BOOKING", "Duplicate booking detected for the same route, customer, and time.")
        }
        return ValidationResult.Valid
    }
}

object DispatchValidator {
    fun validateVehicleAssignment(
        booking: Booking,
        vehicle: FleetVehicle,
        expansionConfig: FleetExpansionConfig = FleetExpansionConfig()
    ): ValidationResult {
        val status = booking.resolvedStatus()
        if (status != BookingStatus.PENDING && status != BookingStatus.ASSIGNED) {
            return ValidationResult.Invalid("INVALID_BOOKING_STATE", "Cannot assign vehicle to a ${status.displayName} booking.")
        }
        val tierEnabled = when (vehicle.resolvedTier()) {
            FleetTier.OWN -> expansionConfig.ownFleetEnabled
            FleetTier.PARTNER -> expansionConfig.partnerFleetEnabled
            FleetTier.INDEPENDENT -> expansionConfig.independentFleetEnabled
        }
        if (!tierEnabled) {
            return ValidationResult.Invalid("FLEET_TIER_DISABLED", "${vehicle.resolvedTier().displayName} is currently disabled in Master Remote Control.")
        }
        if (!vehicle.onDuty) {
            return ValidationResult.Invalid("DRIVER_OFF_DUTY", "Driver ${vehicle.driverName} is currently OFF DUTY.")
        }
        if (vehicle.resolvedAvailability() != VehicleAvailability.AVAILABLE) {
            return ValidationResult.Invalid("VEHICLE_UNAVAILABLE", "Vehicle ${vehicle.regNumber} is currently ${vehicle.resolvedAvailability().displayName}.")
        }
        return ValidationResult.Valid
    }

    fun validateStatusTransition(booking: Booking, targetStatus: BookingStatus): ValidationResult {
        val current = booking.resolvedStatus()
        if (current == BookingStatus.COMPLETED || current == BookingStatus.CANCELLED) {
            return ValidationResult.Invalid("TERMINAL_STATE", "Trip is already ${current.displayName} and cannot be modified.")
        }
        return when (targetStatus) {
            BookingStatus.ASSIGNED -> {
                if (current == BookingStatus.PENDING || current == BookingStatus.ASSIGNED) ValidationResult.Valid
                else ValidationResult.Invalid("INVALID_TRANSITION", "Cannot assign vehicle from ${current.displayName}.")
            }
            BookingStatus.ACTIVE -> {
                if ((current == BookingStatus.ASSIGNED || current == BookingStatus.ACTIVE) && booking.assignedVehicleId.isNotBlank()) {
                    ValidationResult.Valid
                } else {
                    ValidationResult.Invalid("UNASSIGNED_TRIP", "Assign a cab and driver before starting the trip.")
                }
            }
            BookingStatus.COMPLETED -> {
                if (current == BookingStatus.ACTIVE) ValidationResult.Valid
                else ValidationResult.Invalid("NOT_ACTIVE", "Only an active on-trip booking can be completed.")
            }
            BookingStatus.CANCELLED -> ValidationResult.Valid
            BookingStatus.PENDING -> ValidationResult.Invalid("INVALID_TRANSITION", "Cannot revert trip back to Pending.")
        }
    }
}

data class DindigulLocationPreset(
    val name: String,
    val areaTag: String,
    val distanceFromCenterKm: Double,
    val defaultTripType: TripType,
    val latitude: Double,
    val longitude: Double
)

object DindigulLocations {
    const val CENTER_LAT = 10.3673
    const val CENTER_LNG = 77.9803

    val presets: List<DindigulLocationPreset> = listOf(
        DindigulLocationPreset("Dindigul Bus Stand", "Town Center", 1.0, TripType.LOCAL, 10.3624, 77.9752),
        DindigulLocationPreset("Dindigul Railway Junction", "Station Road", 2.5, TripType.LOCAL, 10.3549, 77.9835),
        DindigulLocationPreset("Dindigul Rockfort", "Malaikottai", 2.0, TripType.LOCAL, 10.3608, 77.9616),
        DindigulLocationPreset("Gandhigram University", "NH 44 South", 11.5, TripType.LOCAL, 10.2785, 77.9345),
        DindigulLocationPreset("PSNA Engineering College", "Kothandaraman Nagar", 12.0, TripType.LOCAL, 10.4220, 77.9020),
        DindigulLocationPreset("Dindigul Collectorate", "Velunatchiyar Complex", 4.8, TripType.LOCAL, 10.3471, 77.9598),
        DindigulLocationPreset("Palani Murugan Temple", "SH 35 West", 58.0, TripType.OUTSTATION, 10.4494, 77.5209),
        DindigulLocationPreset("Kodaikanal Hill Station", "Ghat Road", 96.0, TripType.OUTSTATION, 10.2381, 77.4892),
        DindigulLocationPreset("Oddanchatram Market", "Palani Highway", 31.0, TripType.OUTSTATION, 10.4839, 77.7524),
        DindigulLocationPreset("Batlagundu Town", "Kodai Junction", 38.0, TripType.OUTSTATION, 10.1636, 77.7595),
        DindigulLocationPreset("Madurai Airport (IXM)", "NH 44 Express", 76.0, TripType.AIRPORT, 9.8345, 78.0934),
        DindigulLocationPreset("Trichy Airport (TRZ)", "NH 83 Highway", 104.0, TripType.AIRPORT, 10.7654, 78.7097)
    )

    fun estimateDistanceKm(pickup: String, drop: String, tripType: TripType): Double {
        val p = presets.firstOrNull { pickup.contains(it.name, ignoreCase = true) }
        val d = presets.firstOrNull { drop.contains(it.name, ignoreCase = true) }
        return when {
            tripType == TripType.AIRPORT -> {
                if (drop.contains("Trichy", ignoreCase = true) || pickup.contains("Trichy", ignoreCase = true)) 104.0
                else 76.0
            }
            p != null && d != null -> {
                val raw = kotlin.math.abs(p.distanceFromCenterKm - d.distanceFromCenterKm)
                if (raw < 4.0) 6.5 else raw + 3.5
            }
            d != null -> d.distanceFromCenterKm.coerceAtLeast(6.0)
            p != null && tripType == TripType.OUTSTATION -> 65.0
            tripType == TripType.OUTSTATION -> 80.0
            else -> 9.0
        }
    }

    fun calculateEstimatedFare(
        tripType: TripType,
        distanceKm: Double,
        tariff: TariffPlan?
    ): Long {
        val baseFare = tariff?.baseFareInr ?: 250L
        val baseKm = tariff?.baseKmIncluded ?: 5L
        val localRate = tariff?.perKmRateInr ?: 16L
        val outstationRate = tariff?.outstationPerKmInr ?: 14L
        val batta = tariff?.driverBattaInr ?: 400L
        val airportFlat = tariff?.airportFlatFareInr ?: 1650L

        return when (tripType) {
            TripType.AIRPORT -> {
                if (distanceKm > 90.0) (airportFlat + (distanceKm - 76.0) * outstationRate).roundToLong()
                else airportFlat
            }
            TripType.OUTSTATION -> {
                val billedKm = distanceKm.coerceAtLeast(60.0)
                (billedKm * outstationRate).roundToLong() + batta
            }
            TripType.LOCAL -> {
                val extraKm = (distanceKm - baseKm).coerceAtLeast(0.0)
                baseFare + (extraKm * localRate).roundToLong()
            }
        }
    }

    fun nearestLandmarkName(lat: Double, lng: Double): Pair<String, String> {
        val nearest = presets.minByOrNull { preset ->
            val dLat = preset.latitude - lat
            val dLng = preset.longitude - lng
            dLat * dLat + dLng * dLng
        } ?: return "Dindigul Central" to "NH 44 Corridor"
        return nearest.name to nearest.areaTag
    }
}
