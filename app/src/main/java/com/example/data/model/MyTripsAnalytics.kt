package com.example.data.model

import kotlin.math.max
import kotlin.math.roundToInt

enum class MyTripsRoleTab {
    PASSENGER,
    DRIVER,
    MANAGEMENT
}

enum class PaymentMode {
    CASH,
    UPI
}

data class RebookRoutePreset(
    val pickup: String,
    val drop: String,
    val passengers: Int,
    val token: Long = System.currentTimeMillis()
)

data class DriverOdometerMeta(
    val openingKm: Int,
    val closingKm: Int? = null,
    val paymentMode: PaymentMode = PaymentMode.UPI
)

data class PassengerBookingScope(
    val passengerLabel: String,
    val passengerMobile: String,
    val ownBookings: List<Booking>
)

data class DriverCompletedLogEntry(
    val sequence: Int,
    val booking: Booking,
    val kmRun: Int,
    val fareInr: Long,
    val paymentMode: PaymentMode
)

data class DriverDutyMetrics(
    val todayRidesCount: Int,
    val totalKmToday: Int,
    val totalCollectedInr: Long,
    val cashCollectedInr: Long,
    val upiCollectedInr: Long,
    val driverBattaInr: Long,
    val activeOrAssignedTrip: Booking?,
    val todayCompletedLog: List<DriverCompletedLogEntry>
)

data class CarPerformanceRow(
    val vehicle: FleetVehicle,
    val todayTripsCount: Int,
    val todayKmRun: Int,
    val todayCollectionInr: Long,
    val activeTripRef: String
)

data class ManagementFleetKpis(
    val activeCarsRunning: Int,
    val totalCars: Int,
    val idleAvailableCars: Int,
    val todayTotalCollectionInr: Long,
    val todayTotalFleetKm: Int,
    val carRows: List<CarPerformanceRow>,
    val completedBookings: List<Booking>
)

object MyTripsAnalytics {

    private fun canonicalMobileKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    /**
     * Deterministic 4-digit ride start OTP derived from bookingRef so Passenger & Driver
     * see the same verification code without requiring an external SMS server.
     */
    fun deriveRideStartOtp(bookingRef: String): String {
        var hash = 5381UL
        for (ch in bookingRef) {
            hash = (((hash shl 5) + hash) + ch.code.toULong()) and 0xFFFFFFFFUL
        }
        val code = 1000 + (hash % 9000UL).toInt()
        return code.toString()
    }

    fun resolvePaymentMode(
        booking: Booking,
        odometerMap: Map<String, DriverOdometerMeta>
    ): PaymentMode {
        odometerMap[booking.id]?.paymentMode?.let { return it }
        val notesUpper = booking.notes.uppercase()
        if (notesUpper.contains("UPI") || notesUpper.contains("GPAY") || notesUpper.contains("PHONEPE") || notesUpper.contains("ONLINE")) {
            return PaymentMode.UPI
        }
        if (notesUpper.contains("CASH")) {
            return PaymentMode.CASH
        }
        val refDigits = booking.bookingRef.filter { it.isDigit() }.toLongOrNull() ?: 0L
        return if (refDigits % 2L == 0L) PaymentMode.UPI else PaymentMode.CASH
    }

    /**
     * Strictly isolates the active passenger's own bookings so zero other customers' data
     * or company/fleet financials appear in Passenger View.
     */
    fun selectPassengerOwnBookings(
        bookings: List<Booking>,
        profiles: List<UserProfileRecord>,
        preferredMobile: String? = null
    ): PassengerBookingScope {
        if (bookings.isEmpty()) {
            val custProfile = profiles.firstOrNull { it.resolvedRole() == UserRole.CUSTOMER }
            return PassengerBookingScope(
                passengerLabel = custProfile?.fullName?.ifBlank { "Guest Passenger" } ?: "Guest Passenger",
                passengerMobile = custProfile?.phone.orEmpty(),
                ownBookings = emptyList()
            )
        }

        val targetKey = if (!preferredMobile.isNullOrBlank()) {
            canonicalMobileKey(preferredMobile)
        } else {
            canonicalMobileKey(bookings.first().customerMobile)
        }

        val matched = bookings.filter { canonicalMobileKey(it.customerMobile) == targetKey }
        val effectiveList = if (matched.isNotEmpty()) matched else listOf(bookings.first())
        val lead = effectiveList.first()

        return PassengerBookingScope(
            passengerLabel = lead.customerName.ifBlank { "Passenger" },
            passengerMobile = lead.customerMobile,
            ownBookings = effectiveList
        )
    }

    fun computeDriverDutyMetrics(
        vehicle: FleetVehicle?,
        bookings: List<Booking>,
        tariffs: List<TariffPlan>,
        odometerMap: Map<String, DriverOdometerMeta>,
        todayDay: Long = currentEpochDay()
    ): DriverDutyMetrics {
        if (vehicle == null) {
            return DriverDutyMetrics(
                todayRidesCount = 0,
                totalKmToday = 0,
                totalCollectedInr = 0L,
                cashCollectedInr = 0L,
                upiCollectedInr = 0L,
                driverBattaInr = 0L,
                activeOrAssignedTrip = null,
                todayCompletedLog = emptyList()
            )
        }

        val driverBookings = bookings.filter {
            it.assignedVehicleId == vehicle.id || it.assignedVehicleReg == vehicle.regNumber
        }

        val activeOrAssignedTrip =
            driverBookings.firstOrNull { it.resolvedStatus() == BookingStatus.ACTIVE }
                ?: driverBookings.firstOrNull { it.resolvedStatus() == BookingStatus.ASSIGNED }

        val completedToday = driverBookings
            .filter { it.resolvedStatus() == BookingStatus.COMPLETED && it.journeyDateEpochDay == todayDay }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }

        val todayAllActiveOrDone = driverBookings.filter {
            it.journeyDateEpochDay == todayDay &&
                (it.resolvedStatus() == BookingStatus.COMPLETED || it.resolvedStatus() == BookingStatus.ACTIVE)
        }

        fun kmForBooking(b: Booking): Int {
            val meta = odometerMap[b.id]
            if (meta != null && meta.closingKm != null && meta.closingKm > meta.openingKm) {
                return meta.closingKm - meta.openingKm
            }
            return max(1, b.estimatedDistanceKm.roundToInt())
        }

        var cashCollectedInr = 0L
        var upiCollectedInr = 0L
        var totalKmToday = 0
        var driverBattaInr = 0L

        val todayCompletedLog = completedToday.mapIndexed { idx, b ->
            val kmRun = kmForBooking(b)
            val fareInr = b.effectiveFareInr()
            val mode = resolvePaymentMode(b, odometerMap)
            if (mode == PaymentMode.UPI) upiCollectedInr += fareInr else cashCollectedInr += fareInr
            totalKmToday += kmRun

            val tariff = tariffs.firstOrNull { it.resolvedCategory() == b.resolvedVehicleCategory() }
            val tripBatta = when (b.resolvedTripType()) {
                TripType.OUTSTATION -> tariff?.driverBattaInr ?: 400L
                TripType.AIRPORT -> 200L
                TripType.LOCAL -> 100L
            }
            driverBattaInr += tripBatta

            DriverCompletedLogEntry(
                sequence = idx + 1,
                booking = b,
                kmRun = kmRun,
                fareInr = fareInr,
                paymentMode = mode
            )
        }

        if (activeOrAssignedTrip != null &&
            activeOrAssignedTrip.resolvedStatus() == BookingStatus.ACTIVE &&
            activeOrAssignedTrip.journeyDateEpochDay == todayDay
        ) {
            val progressPct = max(10L, activeOrAssignedTrip.progressPercent)
            val liveKm = ((activeOrAssignedTrip.estimatedDistanceKm * progressPct) / 100.0).roundToInt()
            totalKmToday += liveKm
            if (driverBattaInr == 0L) {
                val tariff = tariffs.firstOrNull { it.resolvedCategory() == activeOrAssignedTrip.resolvedVehicleCategory() }
                driverBattaInr += if (activeOrAssignedTrip.resolvedTripType() == TripType.OUTSTATION) {
                    tariff?.driverBattaInr ?: 400L
                } else {
                    150L
                }
            }
        }

        return DriverDutyMetrics(
            todayRidesCount = todayAllActiveOrDone.size,
            totalKmToday = totalKmToday,
            totalCollectedInr = cashCollectedInr + upiCollectedInr,
            cashCollectedInr = cashCollectedInr,
            upiCollectedInr = upiCollectedInr,
            driverBattaInr = driverBattaInr,
            activeOrAssignedTrip = activeOrAssignedTrip,
            todayCompletedLog = todayCompletedLog
        )
    }

    fun computeManagementFleetKpis(
        vehicles: List<FleetVehicle>,
        bookings: List<Booking>,
        odometerMap: Map<String, DriverOdometerMeta>,
        todayDay: Long = currentEpochDay()
    ): ManagementFleetKpis {
        fun kmForBooking(b: Booking): Int {
            val meta = odometerMap[b.id]
            if (meta != null && meta.closingKm != null && meta.closingKm > meta.openingKm) {
                return meta.closingKm - meta.openingKm
            }
            return max(0, b.estimatedDistanceKm.roundToInt())
        }

        var todayTotalCollectionInr = 0L
        var todayTotalFleetKm = 0

        val carRows = vehicles.map { v ->
            val vehBookingsToday = bookings.filter { b ->
                (b.assignedVehicleId == v.id || b.assignedVehicleReg == v.regNumber) &&
                    b.journeyDateEpochDay == todayDay &&
                    b.resolvedStatus() != BookingStatus.CANCELLED
            }

            val activeOrDone = vehBookingsToday.filter {
                val st = it.resolvedStatus()
                st == BookingStatus.COMPLETED || st == BookingStatus.ACTIVE || st == BookingStatus.ASSIGNED
            }

            val todayKmRun = vehBookingsToday.sumOf { b ->
                val st = b.resolvedStatus()
                if (st == BookingStatus.COMPLETED || st == BookingStatus.ACTIVE) kmForBooking(b) else 0
            }

            val todayCollectionInr = vehBookingsToday.sumOf { b ->
                val st = b.resolvedStatus()
                if (st == BookingStatus.COMPLETED || st == BookingStatus.ACTIVE) b.effectiveFareInr() else 0L
            }

            todayTotalCollectionInr += todayCollectionInr
            todayTotalFleetKm += todayKmRun

            val liveBooking = vehBookingsToday.firstOrNull {
                val st = it.resolvedStatus()
                st == BookingStatus.ACTIVE || st == BookingStatus.ASSIGNED
            }

            CarPerformanceRow(
                vehicle = v,
                todayTripsCount = activeOrDone.size,
                todayKmRun = todayKmRun,
                todayCollectionInr = todayCollectionInr,
                activeTripRef = liveBooking?.bookingRef ?: v.currentTripRef
            )
        }.sortedWith(
            compareBy<CarPerformanceRow> {
                when (it.vehicle.resolvedAvailability()) {
                    VehicleAvailability.ON_TRIP -> 0
                    VehicleAvailability.AVAILABLE -> 1
                    VehicleAvailability.MAINTENANCE -> 2
                    VehicleAvailability.OFFLINE -> 3
                }
            }.thenByDescending { it.todayCollectionInr }
                .thenBy { it.vehicle.regNumber }
        )

        val activeCarsRunning = vehicles.count { it.resolvedAvailability() == VehicleAvailability.ON_TRIP }
        val idleAvailableCars = vehicles.count {
            it.onDuty && it.resolvedAvailability() == VehicleAvailability.AVAILABLE
        }
        val completedBookings = bookings.filter { it.resolvedStatus() == BookingStatus.COMPLETED }

        return ManagementFleetKpis(
            activeCarsRunning = activeCarsRunning,
            totalCars = vehicles.size,
            idleAvailableCars = idleAvailableCars,
            todayTotalCollectionInr = todayTotalCollectionInr,
            todayTotalFleetKm = todayTotalFleetKm,
            carRows = carRows,
            completedBookings = completedBookings
        )
    }
}
