package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

data class TourPackageDefinition(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val destination: String,
    val pickupDefault: String,
    val taglineEn: String,
    val taglineTa: String,
    val badgeEn: String,
    val badgeTa: String,
    val roundTripKm: Int,
    val days: Int,
    val isHillStation: Boolean,
    val isAirportTransfer: Boolean,
    val tripType: TripType,
    val routeMode: TripRouteMode,
    val highlightsEn: List<String>,
    val highlightsTa: List<String>,
    val enabled: Boolean = true
)

data class ComputedTourPackage(
    val pkg: TourPackageDefinition,
    val category: VehicleSeatCategory,
    val distanceChargeInr: Long,
    val baseOrMinFareInr: Long,
    val driverBattaInr: Long,
    val hillChargeInr: Long,
    val perKmRateInr: Long,
    val totalPackageFareInr: Long,
    val formulaLabelEn: String,
    val formulaLabelTa: String
)

enum class ExpenseCategory(val label: String) {
    DIESEL("Diesel"),
    SPARES("Spares"),
    TOLL_PERMIT("Toll / Permit"),
    SERVICE("Service")
}

data class FleetExpenseEntry(
    val id: String,
    val dateLabel: String,
    val vehicleReg: String,
    val category: ExpenseCategory,
    val description: String,
    val amountInr: Long
)

data class TaxiServiceEntry(
    val id: String,
    val dateLabel: String,
    val odometerKm: Int,
    val partOrService: String,
    val costInr: Long
)

data class TaxiMasterTelemetry(
    val odometerKm: Int,
    val fuelEfficiencyKmpl: Double,
    val lastOilChangeKm: Int,
    val spareLogs: List<TaxiServiceEntry>
)

enum class DocAlertSeverity {
    EXPIRED,
    URGENT_30D,
    OK
}

data class DocumentAlertItem(
    val vehicleId: String,
    val regNumber: String,
    val driverName: String,
    val docType: String,
    val expiryLabel: String,
    val daysRemaining: Int,
    val severity: DocAlertSeverity
)

data class CorporateAccountRecord(
    val id: String,
    val companyName: String,
    val accountType: String,
    val contactPerson: String,
    val phone: String,
    val creditLimitInr: Long,
    val outstandingCreditInr: Long,
    val totalRides: Int
)

data class RepeatCustomerSummary(
    val customerName: String,
    val customerMobile: String,
    val ridesCount: Int,
    val totalSpentInr: Long,
    val lastRoute: String,
    val lastDate: String
)

object TourAndTariffEngine {

    val defaultTourPackages: List<TourPackageDefinition> = listOf(
        TourPackageDefinition(
            id = "tour_kodaikanal",
            titleEn = "Kodaikanal Hill Escape",
            titleTa = "கொடைக்கானல் மலை சுற்றுலா",
            destination = "Kodaikanal Hill Station",
            pickupDefault = "Dindigul Bus Stand",
            taglineEn = "Coaker's Walk • Bryant Park • Pillar Rocks • Silver Cascade",
            taglineTa = "கோக்கர்ஸ் வாக் • பிரையன்ட் பூங்கா • பில்லர் ராக்ஸ் • வெள்ளி நீர்வீழ்ச்சி",
            badgeEn = "HILL SPECIAL",
            badgeTa = "மலை சிறப்பு",
            roundTripKm = 192,
            days = 1,
            isHillStation = true,
            isAirportTransfer = false,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            highlightsEn = listOf("192 km Round Trip", "Ghat Experienced Driver", "Sightseeing Included"),
            highlightsTa = listOf("192 கி.மீ போய் வர", "மலைப்பாதை அனுபவ ஓட்டுநர்", "சுற்றுலா பார்வை")
        ),
        TourPackageDefinition(
            id = "tour_palani",
            titleEn = "Palani Murugan Darshan",
            titleTa = "பழனி முருகன் கோவில் தரிசனம்",
            destination = "Palani Murugan Temple",
            pickupDefault = "Dindigul Bus Stand",
            taglineEn = "Hill Temple Darshan • Winch / Rope Car Drop • Return to Dindigul",
            taglineTa = "மலைக்கோவில் தரிசனம் • வின்ச் / ரோப் கார் • திண்டுக்கல் திரும்பல்",
            badgeEn = "TEMPLE EXPRESS",
            badgeTa = "கோவில் சிறப்பு",
            roundTripKm = 116,
            days = 1,
            isHillStation = false,
            isAirportTransfer = false,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            highlightsEn = listOf("116 km Round Trip", "3 Hrs Darshan Halt", "Family AC Comfort"),
            highlightsTa = listOf("116 கி.மீ போய் வர", "3 மணி நேர தரிசன காத்திருப்பு", "குடும்ப AC பயணம்")
        ),
        TourPackageDefinition(
            id = "tour_munnar",
            titleEn = "Munnar Tea Valley 2-Day Tour",
            titleTa = "மூணாறு தேயிலை பள்ளத்தாக்கு (2 நாள்)",
            destination = "Munnar Hill Station",
            pickupDefault = "Dindigul Bus Stand",
            taglineEn = "Via Theni & Bodi Mettu • Eravikulam • Mattupetty Dam • Echo Point",
            taglineTa = "தேனி & போடி மெட்டு வழி • எரவிகுளம் • மாட்டுப்பட்டி அணை • எக்கோ பாயிண்ட்",
            badgeEn = "2-DAY HILL",
            badgeTa = "2 நாள் மலை",
            roundTripKm = 310,
            days = 2,
            isHillStation = true,
            isAirportTransfer = false,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            highlightsEn = listOf("310 km Round Trip", "2 Days Driver Batta", "Kerala Ghat Hill Rate"),
            highlightsTa = listOf("310 கி.மீ போய் வர", "2 நாள் ஓட்டுநர் பட்டா", "மலைப்பாதை கட்டணம்")
        ),
        TourPackageDefinition(
            id = "tour_rameshwaram",
            titleEn = "Rameshwaram & Pamban Pilgrimage",
            titleTa = "ராமேஸ்வரம் & பாம்பன் ஆன்மீக பயணம்",
            destination = "Rameshwaram Temple",
            pickupDefault = "Dindigul Bus Stand",
            taglineEn = "Ramanathaswamy Temple • Pamban Bridge • APJ Kalam Memorial • Dhanushkodi",
            taglineTa = "ராமநாதசுவாமி கோவில் • பாம்பன் பாலம் • கலாம் நினைவிடம் • தனுஷ்கோடி",
            badgeEn = "PILGRIMAGE",
            badgeTa = "ஆன்மீக சுற்றுலா",
            roundTripKm = 470,
            days = 2,
            isHillStation = false,
            isAirportTransfer = false,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            highlightsEn = listOf("470 km Round Trip", "2 Days Full AC", "Dhanushkodi Corridor"),
            highlightsTa = listOf("470 கி.மீ போய் வர", "2 நாள் முழு AC", "தனுஷ்கோடி வழி")
        ),
        TourPackageDefinition(
            id = "tour_madurai_airport",
            titleEn = "Madurai Airport (IXM) Express",
            titleTa = "மதுரை விமான நிலையம் (IXM) எக்ஸ்பிரஸ்",
            destination = "Madurai Airport (IXM)",
            pickupDefault = "Dindigul Bus Stand",
            taglineEn = "Guaranteed On-Time Flight Pickup & Drop via NH 44 Express Highway",
            taglineTa = "NH 44 விரைவுச்சாலை வழியாக சரியான நேர விமான நிலைய பிக்கப் & டிராப்",
            badgeEn = "AIRPORT FLAT",
            badgeTa = "விமான நிலையம்",
            roundTripKm = 76,
            days = 1,
            isHillStation = false,
            isAirportTransfer = true,
            tripType = TripType.AIRPORT,
            routeMode = TripRouteMode.ONE_WAY,
            highlightsEn = listOf("76 km NH 44 Express", "24x7 Flight Tracking", "Zero Waiting Hidden Fee"),
            highlightsTa = listOf("76 கி.மீ NH 44", "24x7 விமான நேர கண்காணிப்பு", "மறைமுக கட்டணம் இல்லை")
        )
    )

    fun defaultHillChargeFor(category: VehicleSeatCategory): Long = when (category) {
        VehicleSeatCategory.SEATER_4 -> 350L
        VehicleSeatCategory.SEATER_7 -> 500L
        VehicleSeatCategory.SEATER_12_PLUS -> 750L
    }

    fun isHillDestination(text: String): Boolean {
        val lower = text.lowercase()
        return "kodai" in lower || "munnar" in lower || "ooty" in lower ||
            "yercaud" in lower || "valparai" in lower || "sabarimala" in lower ||
            "pamba" in lower || "nilakkal" in lower || "megamalai" in lower ||
            "கொடை" in lower || "மூணா" in lower || "சபரிமலை" in lower ||
            "பம்பை" in lower || "ஊட்டி" in lower
    }

    private val hillRegex = Regex("Hill\\s*[₹Rs.\\s]*(\\d{2,5})", RegexOption.IGNORE_CASE)

    fun extractHillChargeInr(tariff: TariffPlan?): Long {
        if (tariff == null) return 350L
        val match = hillRegex.find(tariff.subtitle)
        val parsed = match?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (parsed != null && parsed >= 0L) return parsed
        return defaultHillChargeFor(tariff.resolvedCategory())
    }

    fun encodeHillChargeInSubtitle(subtitle: String, hillChargeInr: Long): String {
        val clean = subtitle.replace(Regex("\\s*\\|\\s*Hill\\s*[₹Rs.\\s]*\\d{1,5}", RegexOption.IGNORE_CASE), "").trim()
        val suffix = " | Hill ₹${max(0L, hillChargeInr)}"
        val maxBaseLen = max(10, 118 - suffix.length)
        return "${clean.take(maxBaseLen)}$suffix"
    }

    fun computeDynamicTourPackage(
        pkg: TourPackageDefinition,
        category: VehicleSeatCategory,
        tariffs: List<TariffPlan>
    ): ComputedTourPackage {
        val tariff = tariffs.firstOrNull { it.resolvedCategory() == category }
        val perKmRate = tariff?.outstationPerKmInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 25L
            VehicleSeatCategory.SEATER_7 -> 19L
            VehicleSeatCategory.SEATER_4 -> 14L
        }
        val baseFare = tariff?.baseFareInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 850L
            VehicleSeatCategory.SEATER_7 -> 400L
            VehicleSeatCategory.SEATER_4 -> 250L
        }
        val dailyBatta = tariff?.driverBattaInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 700L
            VehicleSeatCategory.SEATER_7 -> 500L
            VehicleSeatCategory.SEATER_4 -> 400L
        }
        val hillUnit = extractHillChargeInr(tariff)
        val airportFlat = tariff?.airportFlatFareInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 3800L
            VehicleSeatCategory.SEATER_7 -> 2350L
            VehicleSeatCategory.SEATER_4 -> 1650L
        }

        if (pkg.isAirportTransfer) {
            val kmComponent = pkg.roundTripKm.toLong() * perKmRate
            val dynamicAirportFare = max(airportFlat, ((baseFare + kmComponent) / 10.0).roundToLong() * 10L)
            return ComputedTourPackage(
                pkg = pkg,
                category = category,
                distanceChargeInr = kmComponent,
                baseOrMinFareInr = baseFare,
                driverBattaInr = 0L,
                hillChargeInr = 0L,
                perKmRateInr = perKmRate,
                totalPackageFareInr = dynamicAirportFare,
                formulaLabelEn = "Base ₹$baseFare + ${pkg.roundTripKm} km × ₹$perKmRate/km (min flat ₹$airportFlat)",
                formulaLabelTa = "அடிப்படை ₹$baseFare + ${pkg.roundTripKm} கி.மீ × ₹$perKmRate/கி.மீ"
            )
        }

        val distanceChargeInr = pkg.roundTripKm.toLong() * perKmRate
        val driverBattaInr = dailyBatta * max(1, pkg.days).toLong()
        val hillChargeInr = if (pkg.isHillStation) hillUnit * max(1, pkg.days).toLong() else 0L
        val totalPackageFareInr =
            (((baseFare + distanceChargeInr + driverBattaInr + hillChargeInr) / 10.0).roundToLong()) * 10L

        val hillPartEn = if (hillChargeInr > 0L) " + Hill ₹$hillChargeInr" else ""
        val hillPartTa = if (hillChargeInr > 0L) " + மலை ₹$hillChargeInr" else ""

        return ComputedTourPackage(
            pkg = pkg,
            category = category,
            distanceChargeInr = distanceChargeInr,
            baseOrMinFareInr = baseFare,
            driverBattaInr = driverBattaInr,
            hillChargeInr = hillChargeInr,
            perKmRateInr = perKmRate,
            totalPackageFareInr = totalPackageFareInr,
            formulaLabelEn = "Base ₹$baseFare + ${pkg.roundTripKm} km × ₹$perKmRate + Batta ₹$driverBattaInr$hillPartEn",
            formulaLabelTa = "அடிப்படை ₹$baseFare + ${pkg.roundTripKm} கி.மீ × ₹$perKmRate + பட்டா ₹$driverBattaInr$hillPartTa"
        )
    }

    fun parseExpiryDaysRemaining(dateStr: String, nowMs: Long = System.currentTimeMillis()): Int {
        val formats = listOf("dd MMM yyyy", "d MMM yyyy", "yyyy-MM-dd", "dd/MM/yyyy")
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = sdf.parse(dateStr.trim())
                if (date != null) {
                    return ceil((date.time - nowMs) / 86_400_000.0).toInt()
                }
            }
        }
        return 180
    }

    fun buildDocumentExpiryAlerts(
        vehicles: List<FleetVehicle>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DocumentAlertItem> {
        val alerts = mutableListOf<DocumentAlertItem>()
        vehicles.forEachIndexed { idx, v ->
            val taxDate = if (idx % 5 == 1) "28 Dec 2026" else "31 Mar 2027"
            val licDate = if (idx % 6 == 2) "02 Jan 2027" else "15 Oct 2028"
            val entries = listOf(
                "Insurance" to v.insuranceExpiry,
                "FC (Fitness)" to v.fitnessExpiry,
                "Permit" to v.permitExpiry,
                "Road Tax" to taxDate,
                "Driver License" to licDate
            )
            entries.forEach { (docType, expiry) ->
                val days = parseExpiryDaysRemaining(expiry, nowMs)
                val severity = when {
                    days <= 0 -> DocAlertSeverity.EXPIRED
                    days <= 30 -> DocAlertSeverity.URGENT_30D
                    else -> DocAlertSeverity.OK
                }
                alerts.add(
                    DocumentAlertItem(
                        vehicleId = v.id,
                        regNumber = v.regNumber,
                        driverName = v.driverName,
                        docType = docType,
                        expiryLabel = expiry,
                        daysRemaining = days,
                        severity = severity
                    )
                )
            }
        }
        return alerts.sortedBy { it.daysRemaining }
    }

    fun buildDefaultTaxiTelemetry(vehicles: List<FleetVehicle>): Map<String, TaxiMasterTelemetry> {
        return vehicles.mapIndexed { idx, v ->
            val baseOdo = 38_400 + idx * 4_250
            val mileage = when (v.resolvedCategory()) {
                FleetCategory.TEMPO_TRAVELLER -> 10.5
                FleetCategory.SUV_INNOVA -> 13.8
                FleetCategory.SEDAN -> 19.4
            }
            v.id to TaxiMasterTelemetry(
                odometerKm = baseOdo,
                fuelEfficiencyKmpl = mileage,
                lastOilChangeKm = baseOdo - 2_800,
                spareLogs = listOf(
                    TaxiServiceEntry(
                        id = "sp_${v.id}_1",
                        dateLabel = "02 Dec 2026",
                        odometerKm = baseOdo - 1_200,
                        partOrService = if (idx % 2 == 0) "Engine Oil + Filter + Alignment" else "Front Brake Pad Replacement",
                        costInr = if (idx % 2 == 0) 3450L else 2850L
                    )
                )
            )
        }.toMap()
    }

    val initialExpenses: List<FleetExpenseEntry> = listOf(
        FleetExpenseEntry("exp_1", "12 Dec 2026", "TN 57 AC 7824", ExpenseCategory.DIESEL, "Full Tank Diesel — Palani Rd HP Bunk", 2800L),
        FleetExpenseEntry("exp_2", "11 Dec 2026", "TN 57 AB 8801", ExpenseCategory.SPARES, "AC Filter + Wiper Blades Replacement", 1450L),
        FleetExpenseEntry("exp_3", "10 Dec 2026", "TN 57 CD 8803", ExpenseCategory.TOLL_PERMIT, "Kodaikanal Ghat Checkpost & FASTag Top-up", 950L)
    )

    val initialCorporateAccounts: List<CorporateAccountRecord> = listOf(
        CorporateAccountRecord("corp_1", "Hotel Vivera Grande, Dindigul", "HOTEL", "Suresh Babu (Front Desk)", "9842144510", 50000L, 14200L, 28),
        CorporateAccountRecord("corp_2", "PSNA College of Engineering", "COLLEGE", "Dr. Ramesh Transport Cell", "9443188200", 75000L, 8600L, 19),
        CorporateAccountRecord("corp_3", "City Hospital & Trauma Care DGL", "HOSPITAL", "Admin Desk", "9789055123", 40000L, 5400L, 14)
    )

    fun aggregateRepeatCustomers(bookings: List<Booking>): List<RepeatCustomerSummary> {
        val grouped = linkedMapOf<String, RepeatCustomerSummary>()
        bookings.forEach { b ->
            if (b.resolvedStatus() == BookingStatus.CANCELLED) return@forEach
            val digits = b.customerMobile.filter { it.isDigit() }.takeLast(10)
            val key = digits.ifBlank { b.customerName.lowercase() }
            val existing = grouped[key]
            val fare = b.effectiveFareInr()
            if (existing != null) {
                grouped[key] = existing.copy(
                    ridesCount = existing.ridesCount + 1,
                    totalSpentInr = existing.totalSpentInr + fare
                )
            } else {
                grouped[key] = RepeatCustomerSummary(
                    customerName = b.customerName.ifBlank { "Guest Passenger" },
                    customerMobile = b.customerMobile,
                    ridesCount = 1,
                    totalSpentInr = fare,
                    lastRoute = "${b.pickupLocation} ➔ ${b.dropLocation}",
                    lastDate = b.journeyDate
                )
            }
        }
        return grouped.values.sortedByDescending { it.totalSpentInr }
    }
}
