package com.example.data.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class TripRouteMode(val displayEn: String, val displayTa: String) {
    ONE_WAY("One-Way", "ஒரு வழி"),
    ROUND_TRIP("Round-Trip", "சுற்றுப்பயணம்")
}

enum class AcVariant(val label: String) {
    AC("AC"),
    NON_AC("Non-AC")
}

data class TripDurationEstimate(
    val oneWayKm: Int,
    val billedDistanceKm: Int,
    val drivingMinutes: Int,
    val haltMinutes: Int,
    val totalMinutes: Int,
    val formattedDuration: String
)

data class SlotWindow(
    val startEpochMin: Long,
    val endEpochMin: Long,
    val startLabel: String,
    val endLabel: String
)

data class SlotVehicleOffer(
    val vehicle: FleetVehicle,
    val seatCategory: VehicleSeatCategory,
    val luggageBags: Int,
    val acFareInr: Long,
    val nonAcFareInr: Long,
    val perKmAcInr: Long,
    val perKmNonAcInr: Long,
    val highlightTag: String,
    val comfortNote: String,
    val tollAnalysis: RouteTollAnalysis = TollgateAnalyzer.analyzeRoute(drop = "")
)

data class SlotAvailabilityResult(
    val activeOffers: List<SlotVehicleOffer>,
    val inactiveVehicles: List<Pair<FleetVehicle, String>>,
    val duration: TripDurationEstimate,
    val window: SlotWindow
)

object SlotAvailabilityEngine {

    fun fleetCategoryToSeatCategory(cat: FleetCategory): VehicleSeatCategory = when (cat) {
        FleetCategory.SUV_INNOVA -> VehicleSeatCategory.SEATER_7
        FleetCategory.TEMPO_TRAVELLER -> VehicleSeatCategory.SEATER_12_PLUS
        FleetCategory.SEDAN -> VehicleSeatCategory.SEATER_4
    }

    fun parseTime12hToMinutes(time12h: String): Int {
        val m = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$", RegexOption.IGNORE_CASE).find(time12h.trim())
            ?: return 9 * 60
        var hr = (m.groupValues[1].toIntOrNull() ?: 9) % 12
        val min = (m.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        if (m.groupValues[3].equals("PM", ignoreCase = true)) hr += 12
        return hr * 60 + min
    }

    fun formatMinutesTo12h(totalMinsFromMidnight: Int): String {
        val wrapped = ((totalMinsFromMidnight % 1440) + 1440) % 1440
        val hr24 = wrapped / 60
        val min = wrapped % 60
        val ampm = if (hr24 >= 12) "PM" else "AM"
        val hr12 = if (hr24 % 12 == 0) 12 else hr24 % 12
        return String.format(Locale.US, "%02d:%02d %s", hr12, min, ampm)
    }

    fun formatDurationShort(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h <= 0 -> "${m}m"
            m <= 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun inferTripTypeFromRoute(pickup: String, drop: String): TripType {
        val combined = "$pickup $drop".lowercase()
        if (
            "airport" in combined || "ixm" in combined || "trz" in combined ||
            "விமான" in combined || "ஏர்போர்ட்" in combined
        ) {
            return TripType.AIRPORT
        }
        val dist = DindigulLocations.estimateDistanceKm(pickup, drop, TripType.LOCAL)
        if (
            dist >= 25.0 ||
            "palani" in combined || "பழனி" in combined ||
            "kodai" in combined || "கொடை" in combined ||
            "madurai" in combined || "மதுரை" in combined ||
            "trichy" in combined || "திருச்சி" in combined ||
            "oddanchatram" in combined || "batlagundu" in combined ||
            "munnar" in combined || "coimbatore" in combined || "rameshwaram" in combined
        ) {
            return TripType.OUTSTATION
        }
        return TripType.LOCAL
    }

    fun estimateTripDuration(
        pickup: String,
        drop: String,
        tripType: TripType,
        routeMode: TripRouteMode,
        hasSightseeingHalt: Boolean = false
    ): TripDurationEstimate {
        val oneWayKm = max(4, DindigulLocations.estimateDistanceKm(pickup, drop, tripType).roundToInt())
        val lowerDrop = drop.lowercase()
        val isHill = "kodai" in lowerDrop || "munnar" in lowerDrop || "கொடை" in lowerDrop
        val isTemple = "palani" in lowerDrop || "பழனி" in lowerDrop ||
            "temple" in lowerDrop || "meenakshi" in lowerDrop || "rameshwaram" in lowerDrop

        val avgSpeedKmh = when {
            isHill -> 34.0
            tripType == TripType.LOCAL -> 28.0
            else -> 48.0
        }
        val oneWayDriveMins = max(20, ((oneWayKm / avgSpeedKmh) * 60.0).roundToInt())
        val isRound = routeMode == TripRouteMode.ROUND_TRIP
        val drivingMinutes = if (isRound) oneWayDriveMins * 2 else oneWayDriveMins

        val haltMinutes = when {
            isRound && (hasSightseeingHalt || isTemple) -> 120
            isRound && isHill -> 180
            isRound && tripType == TripType.LOCAL -> 45
            isRound -> 90
            hasSightseeingHalt -> 60
            else -> 0
        }

        val totalMinutes = drivingMinutes + haltMinutes
        val billedDistanceKm = if (isRound) oneWayKm * 2 else oneWayKm
        return TripDurationEstimate(
            oneWayKm = oneWayKm,
            billedDistanceKm = billedDistanceKm,
            drivingMinutes = drivingMinutes,
            haltMinutes = haltMinutes,
            totalMinutes = totalMinutes,
            formattedDuration = formatDurationShort(totalMinutes)
        )
    }

    fun computeSlotWindow(
        journeyDateEpochDay: Long,
        pickupTime12h: String,
        durationMinutes: Int
    ): SlotWindow {
        val startMinOfDay = parseTime12hToMinutes(pickupTime12h)
        val startEpochMin = journeyDateEpochDay * 1440L + startMinOfDay
        val effectiveDur = max(45, durationMinutes)
        val endEpochMin = startEpochMin + effectiveDur + 30L
        return SlotWindow(
            startEpochMin = startEpochMin,
            endEpochMin = endEpochMin,
            startLabel = formatMinutesTo12h(startMinOfDay),
            endLabel = formatMinutesTo12h(startMinOfDay + effectiveDur)
        )
    }

    fun extractBookingDurationMinutes(booking: Booking): Int {
        val match = Regex("DUR:(\\d+)m", RegexOption.IGNORE_CASE).find(booking.notes)
        if (match != null) {
            val parsed = match.groupValues[1].toIntOrNull()
            if (parsed != null && parsed in 30..1440) return parsed
        }
        val isRound = Regex("ROUND_TRIP|ROUND TRIP|RETURN", RegexOption.IGNORE_CASE).containsMatchIn(booking.notes)
        return estimateTripDuration(
            pickup = booking.pickupLocation,
            drop = booking.dropLocation,
            tripType = booking.resolvedTripType(),
            routeMode = if (isRound) TripRouteMode.ROUND_TRIP else TripRouteMode.ONE_WAY
        ).totalMinutes
    }

    fun calculateVariantFare(
        tripType: TripType,
        routeMode: TripRouteMode,
        oneWayKm: Int,
        haltMinutes: Int,
        tariff: TariffPlan?,
        acVariant: AcVariant,
        modelName: String = "",
        isHillRoute: Boolean = false
    ): Pair<Long, Long> {
        val isRound = routeMode == TripRouteMode.ROUND_TRIP
        val distanceKm = (if (isRound) oneWayKm * 2 else oneWayKm).toDouble()

        val baseAcFare = DindigulLocations.calculateEstimatedFare(tripType, distanceKm, tariff)
        val lowerModel = modelName.lowercase()
        val modelPremium = when {
            "hycross" in lowerModel || "urbania" in lowerModel -> 180L
            "crysta" in lowerModel -> 120L
            "etios" in lowerModel || "carens" in lowerModel -> 40L
            else -> 0L
        }
        val waitingHours = max(0, (haltMinutes - 60) / 60)
        val waitingCharge = waitingHours * (tariff?.waitingChargePerHourInr ?: 120L)
        val hillCharge = if (isHillRoute) TourAndTariffEngine.extractHillChargeInr(tariff) else 0L

        val acFare = ((baseAcFare + modelPremium + waitingCharge + hillCharge) / 10.0).roundToLong() * 10L
        val basePerKmAc = if (tripType == TripType.LOCAL) {
            tariff?.perKmRateInr ?: 16L
        } else {
            tariff?.outstationPerKmInr ?: 14L
        }

        if (acVariant == AcVariant.AC) {
            return acFare to basePerKmAc
        }
        val nonAcPerKm = max(10L, basePerKmAc - 2L)
        val kmDiscount = max((acFare * 0.12).roundToLong(), (distanceKm * 2.0).roundToLong())
        val nonAcFare = max(180L, ((acFare - kmDiscount) / 10.0).roundToLong() * 10L)
        return nonAcFare to nonAcPerKm
    }

    private fun luggageForVehicle(v: FleetVehicle): Int = when (v.resolvedCategory()) {
        FleetCategory.TEMPO_TRAVELLER -> 12
        FleetCategory.SUV_INNOVA -> 4
        FleetCategory.SEDAN -> 2
    }

    private fun highlightForVehicle(v: FleetVehicle, pax: Int): Pair<String, String> {
        val m = v.modelName.lowercase()
        return when {
            "crysta" in m || "hycross" in m -> "Executive Comfort" to "Captain seats • Ghat-ready suspension • Dual AC"
            "urbania" in m -> "Luxury Group Van" to "Reclining pushback seats • USB ports • Extra boot"
            "tempo" in m -> "Group Special" to "Spacious family & temple tour carrier • Roof carrier"
            "ertiga" in m || "carens" in m || "marazzo" in m -> "Family Value SUV" to "Smooth 7-seater • Ideal for 5–6 passengers + bags"
            "etios" in m -> "Wide Cabin Sedan" to "Extra legroom & large 595L boot • Highway favourite"
            else -> (if (pax <= 4) "Best Value" else "Quick Dispatch") to "Fuel-efficient city & outstation sedan • Clean cabin"
        }
    }

    fun evaluateFleetSlotAvailability(
        vehicles: List<FleetVehicle>,
        existingBookings: List<Booking>,
        tariffs: List<TariffPlan>,
        pickup: String,
        drop: String,
        tripType: TripType,
        routeMode: TripRouteMode,
        journeyDateEpochDay: Long,
        pickupTime12h: String,
        passengerCount: Int,
        hasSightseeingHalt: Boolean = false,
        excludedVehicleIds: Set<String> = emptySet(),
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): SlotAvailabilityResult {
        val duration = estimateTripDuration(pickup, drop, tripType, routeMode, hasSightseeingHalt)
        val window = computeSlotWindow(journeyDateEpochDay, pickupTime12h, duration.totalMinutes)
        val activeBookings = existingBookings.filter {
            val st = it.resolvedStatus()
            st == BookingStatus.PENDING || st == BookingStatus.ASSIGNED || st == BookingStatus.ACTIVE
        }

        val nowCal = Calendar.getInstance()
        val nowEpochMin = currentEpochDay() * 1440L + (nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE))

        val activeOffers = mutableListOf<SlotVehicleOffer>()
        val inactive = mutableListOf<Pair<FleetVehicle, String>>()

        for (v in vehicles) {
            if (v.id in excludedVehicleIds) {
                inactive.add(v to "Driver marked unavailable")
                continue
            }
            if (v.seatCapacity < passengerCount) {
                inactive.add(v to "Max ${v.seatCapacity} seats (need $passengerCount)")
                continue
            }
            if (!v.onDuty || v.resolvedAvailability() == VehicleAvailability.OFFLINE) {
                inactive.add(v to "Off duty")
                continue
            }
            if (v.resolvedAvailability() == VehicleAvailability.MAINTENANCE) {
                inactive.add(v to "In service maintenance")
                continue
            }

            val conflict = activeBookings.firstOrNull { b ->
                if (b.assignedVehicleId != v.id && b.assignedVehicleReg != v.regNumber) return@firstOrNull false
                val bDur = extractBookingDurationMinutes(b)
                val bWin = computeSlotWindow(b.journeyDateEpochDay, b.pickupTime, bDur)
                window.startEpochMin < bWin.endEpochMin && bWin.startEpochMin < window.endEpochMin
            }
            if (conflict != null) {
                inactive.add(v to "Booked (${conflict.bookingRef} • ${conflict.pickupTime})")
                continue
            }

            if (v.resolvedAvailability() == VehicleAvailability.ON_TRIP && window.startEpochMin <= nowEpochMin + 90L) {
                inactive.add(v to "Currently on live trip")
                continue
            }

            val seatCat = fleetCategoryToSeatCategory(v.resolvedCategory())
            val tariff = tariffs.firstOrNull { it.resolvedCategory() == seatCat }
            val hillRoute = TourAndTariffEngine.isHillDestination("$pickup $drop")
            val (acFareBase, acPerKm) = calculateVariantFare(
                tripType, routeMode, duration.oneWayKm, duration.haltMinutes, tariff, AcVariant.AC, v.modelName, hillRoute
            )
            val (nonAcFareBase, nonAcPerKm) = calculateVariantFare(
                tripType, routeMode, duration.oneWayKm, duration.haltMinutes, tariff, AcVariant.NON_AC, v.modelName, hillRoute
            )
            val tollAnalysis = TollgateAnalyzer.analyzeRoute(
                pickup = pickup,
                drop = drop,
                routeMode = routeMode,
                vehicleCategory = seatCat,
                oneWayKmHint = duration.oneWayKm,
                config = tollgateConfig
            )
            val tollAddon = tollAnalysis.totalTollWithBufferInr.toLong()
            val acFare = acFareBase + tollAddon
            val nonAcFare = nonAcFareBase + tollAddon
            val (tag, note) = highlightForVehicle(v, passengerCount)

            activeOffers.add(
                SlotVehicleOffer(
                    vehicle = v,
                    seatCategory = seatCat,
                    luggageBags = luggageForVehicle(v),
                    acFareInr = acFare,
                    nonAcFareInr = nonAcFare,
                    perKmAcInr = acPerKm,
                    perKmNonAcInr = nonAcPerKm,
                    highlightTag = tag,
                    comfortNote = note,
                    tollAnalysis = tollAnalysis
                )
            )
        }

        val sorted = activeOffers.sortedWith(
            compareBy<SlotVehicleOffer> { it.vehicle.seatCapacity - passengerCount }
                .thenBy { it.acFareInr }
        )

        return SlotAvailabilityResult(
            activeOffers = sorted,
            inactiveVehicles = inactive,
            duration = duration,
            window = window
        )
    }

    fun buildWizardNotes(
        routeMode: TripRouteMode,
        acVariant: AcVariant,
        durationMinutes: Int,
        selectedModel: String,
        otpVerified: Boolean,
        paymentTag: String = "",
        extraNotes: String = ""
    ): String {
        val tag = "[${routeMode.name}|${acVariant.name}|DUR:${durationMinutes}m|OTP:${if (otpVerified) "OK" else "PEND"}|${selectedModel.take(26)}]"
        val pay = if (paymentTag.isNotBlank()) " ${paymentTag.trim()}" else ""
        val extra = if (extraNotes.isNotBlank()) " ${extraNotes.trim()}" else ""
        return (tag + pay + extra).take(295)
    }

    suspend fun reverseGeocodeNominatim(latitude: Double, longitude: Double): String = withContext(Dispatchers.IO) {
        val fallback = DindigulLocations.nearestLandmarkName(latitude, longitude).first + ", Dindigul"
        runCatching {
            val latStr = String.format(Locale.US, "%.6f", latitude)
            val lngStr = String.format(Locale.US, "%.6f", longitude)
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$latStr&lon=$lngStr&zoom=16&addressdetails=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "MaxTrackCallTaxiDindigul/1.0")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@runCatching fallback
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val obj = JSONObject(body)
            val addr = obj.optJSONObject("address")
            val part1 = obj.optString("name").ifBlank {
                addr?.optString("road").orEmpty().ifBlank { addr?.optString("neighbourhood").orEmpty() }
            }
            val part2 = addr?.optString("suburb").orEmpty().ifBlank {
                addr?.optString("town").orEmpty().ifBlank {
                    addr?.optString("city").orEmpty().ifBlank { addr?.optString("county").orEmpty() }
                }
            }
            val parts = listOf(part1, part2).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) parts.joinToString(", ")
            else obj.optString("display_name").split(",").take(2).joinToString(",").trim().ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
