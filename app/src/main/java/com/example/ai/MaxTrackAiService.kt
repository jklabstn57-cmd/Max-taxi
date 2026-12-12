package com.example.ai

import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.DindigulLocations
import com.example.data.model.FleetVehicle
import com.example.data.model.SlotAvailabilityEngine
import com.example.data.model.SlotVehicleOffer
import com.example.data.model.TariffPlan
import com.example.data.model.TripRouteMode
import com.example.data.model.TripType
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

enum class AdvisorTripMode(val displayName: String) {
    ONE_WAY("One Way"),
    ROUND_TRIP("Round Trip"),
    LOCAL_PACKAGE("Local Package"),
    AIRPORT("Airport")
}

data class ParsedQuickBooking(
    val pickup: String,
    val drop: String,
    val tripType: TripType,
    val routeMode: TripRouteMode = TripRouteMode.ONE_WAY,
    val hasSightseeingHalt: Boolean = false,
    val estimatedDurationLabel: String = "",
    val journeyDateLabel: String,
    val journeyDateEpochDay: Long,
    val pickupTime: String,
    val passengers: Long,
    val vehicleCategory: VehicleSeatCategory,
    val notes: String,
    val matchingCarsSummary: String = "",
    val usedCloudAi: Boolean,
    val engineLabel: String,
    val summaryText: String
)

data class FareAdvisorResult(
    val pickup: String,
    val drop: String,
    val tripMode: AdvisorTripMode,
    val vehicleCategory: VehicleSeatCategory,
    val distanceKm: Int,
    val billedKm: Int,
    val estimatedDuration: String,
    val baseOrDistanceFareInr: Long,
    val driverBattaInr: Long,
    val estimatedTollPermitInr: Long,
    val totalEstimatedFareInr: Long,
    val tollPermitNotes: List<String>,
    val routeHighlights: List<String>,
    val tariffRuleApplied: String,
    val aiAdvice: String,
    val usedCloudAi: Boolean,
    val engineLabel: String
)

data class FleetEarnerMetric(
    val regNumber: String,
    val driverName: String,
    val revenueInr: Long,
    val trips: Long
)

data class FleetRouteMetric(
    val route: String,
    val count: Int
)

data class FleetServiceAlertMetric(
    val regNumber: String,
    val modelName: String,
    val reason: String
)

data class FleetIdleCabMetric(
    val regNumber: String,
    val driverName: String,
    val location: String,
    val trips: Long
)

data class FleetAiInsights(
    val generatedAt: String,
    val usedCloudAi: Boolean,
    val engineLabel: String,
    val executiveSummary: String,
    val topEarners: List<FleetEarnerMetric>,
    val topRoutes: List<FleetRouteMetric>,
    val serviceDueAlerts: List<FleetServiceAlertMetric>,
    val idlePriorityCabs: List<FleetIdleCabMetric>,
    val actionRecommendations: List<String>
)

private data class CorridorPlace(
    val canonical: String,
    val tripType: TripType,
    val oneWayKm: Int,
    val durationMinutes: Int,
    val tollPermitInr: Long,
    val permitNoteEn: String,
    val permitNoteTa: String,
    val keywords: List<String>
)

/**
 * MAX TRACK AI Service powered by keyless Firebase AI Logic (Gemini with App Check)
 * using gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) and a zero-crash local Tamil/English fallback engine.
 */
object MaxTrackAiService {
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val places = listOf(
        CorridorPlace(
            "Dindigul Bus Stand", TripType.LOCAL, 2, 10, 0L,
            "No highway toll within Dindigul town limits.",
            "திண்டுக்கல் நகர எல்லைக்குள் சுங்கக் கட்டணம் இல்லை.",
            listOf("bus stand", "பஸ் ஸ்டாண்ட்", "பேருந்து நிலையம்", "dindigul bus", "town")
        ),
        CorridorPlace(
            "Dindigul Railway Junction", TripType.LOCAL, 3, 12, 0L,
            "Station drop-off lane included (parking >10 min at actuals).",
            "ரயில் நிலையம் இறக்கும் இடம் சேர்க்கப்பட்டுள்ளது.",
            listOf("railway", "junction", "station", "ரயில்", "ஜங்ஷன்", "ரயில்வே")
        ),
        CorridorPlace(
            "Dindigul Rockfort", TripType.LOCAL, 3, 12, 0L,
            "Local Dindigul town route — zero toll.",
            "உள்ளூர் மலைக்கோட்டை வழி — சுங்கக் கட்டணம் இல்லை.",
            listOf("rockfort", "malaikottai", "மலைக்கோட்டை", "fort")
        ),
        CorridorPlace(
            "Gandhigram University", TripType.LOCAL, 12, 22, 0L,
            "Via NH 44 South (no toll gate before Gandhigram).",
            "NH 44 தெற்கு வழி — சுங்கச்சாவடி இல்லை.",
            listOf("gandhigram", "காந்திகிராமம்", "gri")
        ),
        CorridorPlace(
            "PSNA Engineering College", TripType.LOCAL, 12, 22, 0L,
            "Via Palani Road (Kothandaraman Nagar) — zero toll.",
            "பழனி சாலை வழி — சுங்கக் கட்டணம் இல்லை.",
            listOf("psna", "college", "கல்லூரி")
        ),
        CorridorPlace(
            "Dindigul Collectorate", TripType.LOCAL, 5, 15, 0L,
            "Velunatchiyar Complex — local town tariff applies.",
            "வேலுநாச்சியார் வளாகம் — உள்ளூர் கட்டணம்.",
            listOf("collectorate", "கலெக்டர்", "ஆட்சியர்")
        ),
        CorridorPlace(
            "Palani Murugan Temple", TripType.OUTSTATION, 58, 80, 60L,
            "SH 35 Palani Highway • Temple hill base parking approx. ₹60.",
            "SH 35 பழனி நெடுஞ்சாலை • கோவில் அடிவாரம் பார்க்கிங் சுமார் ₹60.",
            listOf("palani", "pazhani", "பழனி", "murugan")
        ),
        CorridorPlace(
            "Kodaikanal Hill Station", TripType.OUTSTATION, 96, 165, 250L,
            "Kodaikanal Ghat Checkpost & Green Tax / Hill Permit approx. ₹250.",
            "கொடைக்கானல் மலைப்பாதை சோதனைச்சாவடி & பசுமை வரி சுமார் ₹250.",
            listOf("kodaikanal", "kodai", "கொடைக்கானல்", "கொடை")
        ),
        CorridorPlace(
            "Oddanchatram Market", TripType.OUTSTATION, 31, 45, 0L,
            "Via Palani Highway — no toll plaza.",
            "பழனி நெடுஞ்சாலை வழி — சுங்கச்சாவடி இல்லை.",
            listOf("oddanchatram", "ஒட்டன்சத்திரம்")
        ),
        CorridorPlace(
            "Batlagundu Town", TripType.OUTSTATION, 38, 55, 65L,
            "Via NH 44 / Kodai Road Junction • Approx. ₹65 highway toll.",
            "NH 44 / கொடைரோடு வழி • சுமார் ₹65 சுங்கக் கட்டணம்.",
            listOf("batlagundu", "வத்தலகுண்டு", "vathalagundu")
        ),
        CorridorPlace(
            "Madurai Airport (IXM)", TripType.AIRPORT, 76, 95, 185L,
            "NH 44 Express (Tolls + IXM Airport Parking approx. ₹185).",
            "NH 44 விரைவுச்சாலை (சுங்கம் + மதுரை விமான நிலைய பார்க்கிங் சுமார் ₹185).",
            listOf("madurai airport", "ixm", "மதுரை விமான", "மதுரை ஏர்போர்ட்", "airport", "ஏர்போர்ட்", "விமான நிலையம்")
        ),
        CorridorPlace(
            "Madurai City / Meenakshi Temple", TripType.OUTSTATION, 66, 85, 115L,
            "NH 44 Express • Approx. ₹115 toll + temple area parking.",
            "NH 44 விரைவுச்சாலை • சுமார் ₹115 சுங்கக் கட்டணம்.",
            listOf("madurai", "மதுரை", "meenakshi")
        ),
        CorridorPlace(
            "Trichy Airport (TRZ)", TripType.AIRPORT, 104, 125, 220L,
            "NH 83 Highway • Highway tolls + TRZ Airport Parking approx. ₹220.",
            "NH 83 நெடுஞ்சாலை • சுங்கம் + திருச்சி விமான நிலைய பார்க்கிங் சுமார் ₹220.",
            listOf("trichy", "tiruchirappalli", "trz", "திருச்சி")
        ),
        CorridorPlace(
            "Munnar Hill Station", TripType.OUTSTATION, 155, 255, 550L,
            "Via Theni & Bodi Mettu • Kerala Inter-State Permit approx. ₹550.",
            "தேனி & போடி மெட்டு வழி • கேரள மாநில எல்லை அனுமதி சுமார் ₹550.",
            listOf("munnar", "மூணாறு", "மூணார்")
        ),
        CorridorPlace(
            "Coimbatore City / Airport", TripType.OUTSTATION, 156, 200, 210L,
            "Via Oddanchatram – Dharapuram – Palladam • Approx. ₹210 toll.",
            "ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம் வழி • சுமார் ₹210 சுங்கம்.",
            listOf("coimbatore", "kovai", "கோவை", "கோயம்புத்தூர்")
        ),
        CorridorPlace(
            "Rameshwaram Temple", TripType.OUTSTATION, 235, 290, 320L,
            "Via Madurai – Ramanathapuram – Pamban Bridge • Approx. ₹320 tolls.",
            "மதுரை – ராமநாதபுரம் – பாம்பன் பாலம் வழி • சுமார் ₹320 சுங்கம்.",
            listOf("rameshwaram", "ராமேஸ்வரம்")
        )
    )

    private fun formatEpochDayLabel(epochDay: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(epochDay * 86_400_000L))
    }

    private suspend fun generateStreamedTextWithFailover(
        prompt: String,
        responseSchema: Schema? = null
    ): String? {
        suspend fun runModel(modelName: String, level: ThinkingLevel, timeoutMs: Long): String? {
            return runCatching {
                withTimeout(timeoutMs) {
                    val config = generationConfig {
                        temperature = 0.25f
                        maxOutputTokens = if (responseSchema != null) 4096 else 1024
                        if (responseSchema != null) {
                            responseMimeType = "application/json"
                            this.responseSchema = responseSchema
                        }
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                    val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                        modelName = modelName,
                        generationConfig = config
                    )
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim().takeIf { it.isNotEmpty() }
                }
            }.getOrNull()
        }

        return runModel(PRIMARY_MODEL, ThinkingLevel.LOW, PRIMARY_TIMEOUT_MS)
            ?: runModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, FALLBACK_TIMEOUT_MS)
    }

    suspend fun parseQuickBook(
        userPrompt: String,
        language: AppLanguage,
        vehicles: List<FleetVehicle> = emptyList(),
        existingBookings: List<Booking> = emptyList(),
        tariffs: List<TariffPlan> = emptyList()
    ): ParsedQuickBooking {
        val trimmed = userPrompt.trim()
        val fallback = parseLocalQuickBook(trimmed, language, vehicles, existingBookings, tariffs)
        if (trimmed.isEmpty()) return fallback

        val schema = Schema.obj(
            mapOf(
                "pickup" to Schema.string("Pickup location in or around Dindigul"),
                "drop" to Schema.string("Drop destination"),
                "tripType" to Schema.enumeration(listOf("LOCAL", "OUTSTATION", "AIRPORT")),
                "routeMode" to Schema.enumeration(listOf("ONE_WAY", "ROUND_TRIP")),
                "hasSightseeingHalt" to Schema.boolean("True if customer mentions temple visit, darshan, or sightseeing halt"),
                "dayOffset" to Schema.integer("Days from today: 0 for today, 1 for tomorrow, 2 for day after"),
                "pickupTime" to Schema.string("Time in hh:mm AM/PM format, e.g., 05:00 PM"),
                "passengers" to Schema.integer("Passenger count between 1 and 17"),
                "vehicleCategory" to Schema.enumeration(listOf("SEATER_4", "SEATER_7", "SEATER_12_PLUS")),
                "notes" to Schema.string("Short optional trip note like Round Trip with temple halt")
            )
        )

        val aiPrompt = """
            You are MAX TRACK Call Taxi Dindigul (Tamil Nadu, India) bilingual AI Trip & Fleet Concierge.
            Parse this Tamil, Tanglish, or English taxi booking request:
            "$trimmed"
            Default pickup is "Dindigul Bus Stand" if omitted.
            Respond strictly matching the JSON schema.
        """.trimIndent()

        val rawJson = generateStreamedTextWithFailover(aiPrompt, responseSchema = schema)
            ?: return fallback

        return runCatching {
            val clean = rawJson.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val obj = JSONObject(clean)
            val pickup = obj.optString("pickup").ifBlank { fallback.pickup }
            val drop = obj.optString("drop").ifBlank { fallback.drop }
            val tripType = TripType.fromRaw(obj.optString("tripType").ifBlank { fallback.tripType.name })
            val routeMode = if (obj.optString("routeMode").equals("ROUND_TRIP", ignoreCase = true)) {
                TripRouteMode.ROUND_TRIP
            } else if (obj.optString("routeMode").equals("ONE_WAY", ignoreCase = true)) {
                TripRouteMode.ONE_WAY
            } else {
                fallback.routeMode
            }
            val hasHalt = if (obj.has("hasSightseeingHalt")) obj.optBoolean("hasSightseeingHalt") else fallback.hasSightseeingHalt
            val dayOffset = obj.optInt("dayOffset", 0).coerceIn(0, 60)
            val epochDay = currentEpochDay() + dayOffset
            val dateLabel = formatEpochDayLabel(epochDay)
            val time = obj.optString("pickupTime").ifBlank { fallback.pickupTime }
            val pax = obj.optLong("passengers", fallback.passengers).coerceIn(1L, 17L)
            val category = VehicleSeatCategory.fromRaw(
                obj.optString("vehicleCategory").ifBlank { fallback.vehicleCategory.name }
            )
            val notes = obj.optString("notes").ifBlank { fallback.notes }
            val (carsSummary, durLabel) = buildCarsSummary(
                pickup, drop, tripType, routeMode, epochDay, time, pax.toInt(), hasHalt,
                vehicles, existingBookings, tariffs, language
            )
            ParsedQuickBooking(
                pickup = pickup,
                drop = drop,
                tripType = tripType,
                routeMode = routeMode,
                hasSightseeingHalt = hasHalt,
                estimatedDurationLabel = durLabel,
                journeyDateLabel = dateLabel,
                journeyDateEpochDay = epochDay,
                pickupTime = time,
                passengers = pax,
                vehicleCategory = category,
                notes = notes,
                matchingCarsSummary = carsSummary,
                usedCloudAi = true,
                engineLabel = "Firebase Gemini Concierge",
                summaryText = if (language == AppLanguage.TA) {
                    "✨ AI நிரப்பியது: $pickup → $drop • ${if (routeMode == TripRouteMode.ROUND_TRIP) "போய் வர" else "ஒரு வழி"} • $time"
                } else {
                    "✨ Gemini AI filled: $pickup → $drop • ${if (routeMode == TripRouteMode.ROUND_TRIP) "Round-Trip" else "One-Way"} • $time"
                }
            )
        }.getOrElse { fallback }
    }

    fun parseLocalQuickBook(
        prompt: String,
        language: AppLanguage,
        vehicles: List<FleetVehicle> = emptyList(),
        existingBookings: List<Booking> = emptyList(),
        tariffs: List<TariffPlan> = emptyList()
    ): ParsedQuickBooking {
        val lower = prompt.lowercase()
        val matched = findPlaces(prompt)

        var pickup = "Dindigul Bus Stand"
        var drop = "Palani Murugan Temple"
        when {
            matched.size >= 2 -> {
                pickup = matched[0].first.canonical
                drop = matched[1].first.canonical
            }
            matched.size == 1 -> {
                val p = matched[0].first
                if (p.canonical == "Dindigul Bus Stand") {
                    pickup = p.canonical
                    drop = "Dindigul Railway Junction"
                } else {
                    drop = p.canonical
                }
            }
            else -> {
                val regex = Regex("from\\s+([^,]+?)\\s+to\\s+([^,.]+)", RegexOption.IGNORE_CASE)
                val m = regex.find(prompt)
                if (m != null) {
                    pickup = m.groupValues[1].trim()
                    drop = m.groupValues[2].trim()
                }
            }
        }

        val dayOffset = when {
            "day after" in lower || "நாளை மறுநாள்" in lower -> 2L
            "tomorrow" in lower || "நாளை" in lower || "naalai" in lower -> 1L
            else -> 0L
        }
        val epochDay = currentEpochDay() + dayOffset
        val dateLabel = formatEpochDayLabel(epochDay)
        val pickupTime = parseTimeString(prompt)

        var passengers = parsePassengersCount(lower)

        val category = when {
            "tempo" in lower || "12" in lower || "14" in lower || "டெம்போ" in lower || passengers > 7L -> {
                if (passengers <= 7L) passengers = 10L
                VehicleSeatCategory.SEATER_12_PLUS
            }
            "innova" in lower || "suv" in lower || "tavera" in lower || "marazzo" in lower ||
                "7 seater" in lower || "7-seater" in lower || "7 சீட்டர்" in lower ||
                "இன்னோவா" in lower || passengers > 4L -> {
                if (passengers <= 4L) passengers = 5L
                VehicleSeatCategory.SEATER_7
            }
            else -> VehicleSeatCategory.SEATER_4
        }

        val isRound = "round" in lower || "return" in lower || "back to" in lower ||
            "போய் வர" in lower || "திரும்ப" in lower || "விட்ரனும்" in lower || "சுத்தி பார்த்துட்டு" in lower
        val hasHalt = "கோயிலை" in lower || "கோவில்" in lower || "சுத்தி" in lower ||
            "darshan" in lower || "sightseeing" in lower || "temple" in lower || "viewpoint" in lower
        val routeMode = if (isRound) TripRouteMode.ROUND_TRIP else TripRouteMode.ONE_WAY

        val dropPlace = matched.firstOrNull { it.first.canonical == drop }?.first
        val tripType = when {
            "airport" in lower || "flight" in lower || "விமான" in lower || "ஏர்போர்ட்" in lower ||
                dropPlace?.tripType == TripType.AIRPORT -> TripType.AIRPORT
            "outstation" in lower || isRound || "வெளியூர்" in lower ||
                dropPlace?.tripType == TripType.OUTSTATION -> TripType.OUTSTATION
            else -> TripType.LOCAL
        }

        val notes = when {
            isRound && hasHalt -> "Round-Trip with temple/sightseeing halt"
            isRound -> "Round-Trip return booking"
            else -> "AI Concierge auto-filled"
        }

        val (carsSummary, durLabel) = buildCarsSummary(
            pickup, drop, tripType, routeMode, epochDay, pickupTime, passengers.toInt(), hasHalt,
            vehicles, existingBookings, tariffs, language
        )

        return ParsedQuickBooking(
            pickup = pickup,
            drop = drop,
            tripType = tripType,
            routeMode = routeMode,
            hasSightseeingHalt = hasHalt,
            estimatedDurationLabel = durLabel,
            journeyDateLabel = dateLabel,
            journeyDateEpochDay = epochDay,
            pickupTime = pickupTime,
            passengers = passengers,
            vehicleCategory = category,
            notes = notes,
            matchingCarsSummary = carsSummary,
            usedCloudAi = false,
            engineLabel = if (language == AppLanguage.TA) "ஸ்மார்ட் தமிழ்/EN AI Concierge" else "MAX TRACK Smart Concierge",
            summaryText = if (language == AppLanguage.TA) {
                "$pickup → $drop • ${if (isRound) "போய் வர (Return)" else "ஒரு வழி"} • $pickupTime • $passengers பேர்"
            } else {
                "$pickup → $drop • ${if (isRound) "Round-Trip" else "One-Way"} • $pickupTime • $passengers Pax"
            }
        )
    }

    private fun parsePassengersCount(lower: String): Long {
        val paxRegex = Regex("(\\d{1,2})\\s*(pax|people|persons|members|passengers|பேர்|நபர்|seats)", RegexOption.IGNORE_CASE)
        paxRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let { return it.coerceIn(1L, 17L) }
        val words = listOf(
            Regex("\\b(twelve|12)\\b|பன்னிரண்டு|பன்னெண்டு") to 12L,
            Regex("\\b(ten|10)\\b|பத்து") to 10L,
            Regex("\\b(nine|9)\\b|ஒன்பது") to 9L,
            Regex("\\b(eight|8)\\b|எட்டு") to 8L,
            Regex("\\b(seven|7)\\b|ஏழு") to 7L,
            Regex("\\b(six|6)\\b|ஆறு") to 6L,
            Regex("\\b(five|5)\\b|அஞ்சு|ஐந்து") to 5L,
            Regex("\\b(four|4)\\b|நாலு|நான்கு") to 4L,
            Regex("\\b(three|3)\\b|மூணு|மூன்று") to 3L,
            Regex("\\b(two|2)\\b|ரெண்டு|இரண்டு") to 2L,
            Regex("\\b(one|1)\\b|ஒண்ணு|ஒருவர்") to 1L
        )
        for ((rx, count) in words) {
            if (rx.containsMatchIn(lower)) return count
        }
        return 2L
    }

    private fun buildCarsSummary(
        pickup: String,
        drop: String,
        tripType: TripType,
        routeMode: TripRouteMode,
        epochDay: Long,
        pickupTime: String,
        passengers: Int,
        hasHalt: Boolean,
        vehicles: List<FleetVehicle>,
        existingBookings: List<Booking>,
        tariffs: List<TariffPlan>,
        language: AppLanguage
    ): Pair<String, String> {
        val dur = SlotAvailabilityEngine.estimateTripDuration(pickup, drop, tripType, routeMode, hasHalt)
        val durLabel = if (dur.haltMinutes > 0) {
            "${dur.formattedDuration} (incl. ${dur.haltMinutes / 60}h halt)"
        } else {
            dur.formattedDuration
        }
        if (vehicles.isEmpty()) return "" to durLabel

        val slot = SlotAvailabilityEngine.evaluateFleetSlotAvailability(
            vehicles = vehicles,
            existingBookings = existingBookings,
            tariffs = tariffs,
            pickup = pickup,
            drop = drop,
            tripType = tripType,
            routeMode = routeMode,
            journeyDateEpochDay = epochDay,
            pickupTime12h = pickupTime,
            passengerCount = passengers,
            hasSightseeingHalt = hasHalt
        )
        if (slot.activeOffers.isEmpty()) {
            val emptyMsg = if (language == AppLanguage.TA) {
                "இந்த நேரத்திற்கு $passengers பேருக்கான கார்கள் பிஸியாக உள்ளன — நேரத்தை சிறிது மாற்றவும்."
            } else {
                "No active ${passengers}+ seater cabs free in this exact slot — try shifting pickup time."
            }
            return emptyMsg to durLabel
        }
        val topModels = slot.activeOffers.take(3).joinToString(" • ") {
            "${it.vehicle.modelName} (₹${it.acFareInr} AC / ₹${it.nonAcFareInr} Non-AC)"
        }
        val summary = if (language == AppLanguage.TA) {
            "${slot.activeOffers.size} கார்கள் தயார் (${slot.window.startLabel}–${slot.window.endLabel}, ~$durLabel): $topModels"
        } else {
            "${slot.activeOffers.size} active cabs available (${slot.window.startLabel}–${slot.window.endLabel}, ~$durLabel): $topModels"
        }
        return summary to durLabel
    }

    suspend fun explainAvailableCars(
        offers: List<SlotVehicleOffer>,
        pickup: String,
        drop: String,
        routeMode: TripRouteMode,
        passengers: Int,
        durationLabel: String,
        language: AppLanguage
    ): Pair<String, String> {
        if (offers.isEmpty()) {
            return (if (language == AppLanguage.TA) "AI கார் ஆலோசகர்" else "AI Car Advisor") to
                (if (language == AppLanguage.TA) {
                    "இந்த நேரத்தில் கார்கள் கிடைக்கவில்லை. நேரத்தை சிறிது மாற்றி பார்க்கவும்."
                } else {
                    "All matching vehicles have overlapping slots. Adjust pickup time by 30–60 mins."
                })
        }
        val top = offers.take(4)
        val best = top.first()
        val premium = top.firstOrNull {
            val m = it.vehicle.modelName.lowercase()
            "crysta" in m || "hycross" in m || "urbania" in m
        } ?: top.last()

        val localAdvice = if (language == AppLanguage.TA) {
            "$pickup → $drop (${if (routeMode == TripRouteMode.ROUND_TRIP) "போய் வர" else "ஒரு வழி"}, $passengers பேர், ~$durationLabel): ${offers.size} கார்கள் தயார். சிக்கன தேர்வு: ${best.vehicle.modelName} (${best.vehicle.seatCapacity}S) — AC ₹${best.acFareInr} (₹${best.perKmAcInr}/km) / Non-AC ₹${best.nonAcFareInr}. சொகுசு தேர்வு: ${premium.vehicle.modelName} — ${premium.comfortNote} (AC ₹${premium.acFareInr})."
        } else {
            "For $pickup → $drop (${if (routeMode == TripRouteMode.ROUND_TRIP) "Round-Trip" else "One-Way"}, $passengers Pax, ~$durationLabel), ${offers.size} active cabs fit your slot. Best Value: ${best.vehicle.modelName} (${best.vehicle.seatCapacity} seats, ${best.luggageBags} bags) at ₹${best.acFareInr} AC (₹${best.perKmAcInr}/km) or ₹${best.nonAcFareInr} Non-AC (save ₹${best.acFareInr - best.nonAcFareInr}). Comfort Pick: ${premium.vehicle.modelName} (${premium.comfortNote}) at ₹${premium.acFareInr} AC."
        }

        val prompt = """
            You are MAX TRACK Call Taxi Dindigul's AI Fleet Concierge.
            Trip: $pickup to $drop, ${routeMode.name}, $passengers passengers, est. duration $durationLabel.
            Active available cars:
            ${top.joinToString("\n") { "- ${it.vehicle.modelName} (${it.vehicle.regNumber}, ${it.vehicle.seatCapacity}S, ${it.luggageBags} bags): AC ₹${it.acFareInr} (₹${it.perKmAcInr}/km), Non-AC ₹${it.nonAcFareInr} — ${it.comfortNote}" }}
            Write a crisp 3-sentence comparison in ${if (language == AppLanguage.TA) "Tamil (தமிழ்)" else "English"} covering comfort, AC vs Non-AC rate savings, and best pick. Plain text only.
        """.trimIndent()

        val aiText = generateStreamedTextWithFailover(prompt, responseSchema = null)
        return if (!aiText.isNullOrBlank()) {
            "Firebase Gemini Car Advisor" to aiText.replace("**", "").trim()
        } else {
            (if (language == AppLanguage.TA) "MAX TRACK AI கார் ஆலோசகர்" else "MAX TRACK AI Car Advisor") to localAdvice
        }
    }

    suspend fun adviseTripFare(
        pickup: String,
        drop: String,
        tripMode: AdvisorTripMode,
        vehicleCategory: VehicleSeatCategory,
        tariffs: List<TariffPlan>,
        language: AppLanguage
    ): FareAdvisorResult {
        val local = computeLocalFareAdvisor(pickup, drop, tripMode, vehicleCategory, tariffs, language)
        val langName = if (language == AppLanguage.TA) "Tamil (தமிழ்)" else "English"
        val prompt = """
            You are MAX TRACK Call Taxi Dindigul's route and fare advisor.
            Route: ${local.pickup} to ${local.drop} (${tripMode.displayName}), Category: ${vehicleCategory.displayName}.
            Exact live MAX TRACK tariff totals (keep these numbers unchanged):
            Distance: ${local.distanceKm} km (Billed ${local.billedKm} km), Base/Km Fare: ₹${local.baseOrDistanceFareInr}, Driver Batta: ₹${local.driverBattaInr}, Approx Toll/Permit: ₹${local.estimatedTollPermitInr}, Total: ₹${local.totalEstimatedFareInr}.
            Give a crisp 2-sentence route & departure tip in $langName. Plain text only, no markdown.
        """.trimIndent()

        val aiTip = generateStreamedTextWithFailover(prompt) ?: return local
        return local.copy(
            aiAdvice = aiTip.replace("**", "").trim(),
            usedCloudAi = true,
            engineLabel = "Firebase Gemini AI + Live Tariff"
        )
    }

    fun computeLocalFareAdvisor(
        pickupRaw: String,
        dropRaw: String,
        tripMode: AdvisorTripMode,
        vehicleCategory: VehicleSeatCategory,
        tariffs: List<TariffPlan>,
        language: AppLanguage
    ): FareAdvisorResult {
        val pickup = pickupRaw.trim().ifBlank { "Dindigul Bus Stand" }
        val drop = dropRaw.trim().ifBlank { "Palani Murugan Temple" }
        val tariff = tariffs.firstOrNull { it.resolvedCategory() == vehicleCategory }

        val baseFare = tariff?.baseFareInr ?: 250L
        val baseKm = tariff?.baseKmIncluded ?: 5L
        val localPerKm = tariff?.perKmRateInr ?: 16L
        val outstationPerKm = tariff?.outstationPerKmInr ?: 14L
        val driverBatta = tariff?.driverBattaInr ?: 400L
        val airportFlat = tariff?.airportFlatFareInr ?: 1650L
        val waitPerHr = tariff?.waitingChargePerHourInr ?: 120L

        val matched = findPlaces("$pickup $drop")
        val dropKnown = matched.firstOrNull {
            drop.contains(it.first.keywords.first(), ignoreCase = true) ||
                it.first.canonical.equals(drop, ignoreCase = true)
        }?.first ?: matched.lastOrNull()?.first

        val baseTripType = when (tripMode) {
            AdvisorTripMode.AIRPORT -> TripType.AIRPORT
            AdvisorTripMode.LOCAL_PACKAGE -> TripType.LOCAL
            else -> TripType.OUTSTATION
        }
        val fallbackDist = DindigulLocations.estimateDistanceKm(pickup, drop, baseTripType).toInt()
        val oneWayKm = if (dropKnown != null && !dropKnown.canonical.equals(pickup, ignoreCase = true)) {
            dropKnown.oneWayKm
        } else {
            fallbackDist
        }

        val distanceKm: Int
        val billedKm: Int
        val baseOrDistFare: Long
        val appliedBatta: Long
        val ruleLabel: String

        when (tripMode) {
            AdvisorTripMode.AIRPORT -> {
                distanceKm = if (drop.contains("trichy", ignoreCase = true)) 104 else 76
                billedKm = distanceKm
                baseOrDistFare = DindigulLocations.calculateEstimatedFare(TripType.AIRPORT, distanceKm.toDouble(), tariff)
                appliedBatta = 0L
                ruleLabel = "Airport Flat ₹$airportFlat (76 km IXM) + ₹$outstationPerKm/km extra"
            }
            AdvisorTripMode.LOCAL_PACKAGE -> {
                distanceKm = oneWayKm.coerceIn(8, 40)
                billedKm = maxOf(baseKm.toInt(), distanceKm)
                baseOrDistFare = DindigulLocations.calculateEstimatedFare(TripType.LOCAL, billedKm.toDouble(), tariff)
                appliedBatta = 0L
                ruleLabel = "Local Base ₹$baseFare ($baseKm km) + ₹$localPerKm/km extra"
            }
            AdvisorTripMode.ROUND_TRIP -> {
                distanceKm = oneWayKm * 2
                billedKm = maxOf(120, distanceKm)
                baseOrDistFare = billedKm * outstationPerKm
                appliedBatta = driverBatta
                ruleLabel = "Round Trip $billedKm km × ₹$outstationPerKm/km + Batta ₹$driverBatta"
            }
            AdvisorTripMode.ONE_WAY -> {
                distanceKm = oneWayKm
                billedKm = maxOf(60, distanceKm)
                baseOrDistFare = billedKm * outstationPerKm
                appliedBatta = driverBatta
                ruleLabel = "Outstation Min $billedKm km × ₹$outstationPerKm/km + Batta ₹$driverBatta"
            }
        }

        val isHill = com.example.data.model.TourAndTariffEngine.isHillDestination("$pickup $drop")
        val ownerHillCharge = if (isHill) com.example.data.model.TourAndTariffEngine.extractHillChargeInr(tariff) else 0L
        val singleToll = dropKnown?.tollPermitInr ?: if (tripMode == AdvisorTripMode.LOCAL_PACKAGE) 0L else 90L
        val tollPermit = (if (tripMode == AdvisorTripMode.ROUND_TRIP) (singleToll * 1.6).roundToLong() else singleToll) + ownerHillCharge
        val oneWayMins = dropKnown?.durationMinutes ?: maxOf(20, (oneWayKm * 60) / 48)
        val totalMins = if (tripMode == AdvisorTripMode.ROUND_TRIP) oneWayMins * 2 else oneWayMins
        val durationStr = formatDuration(totalMins, language)

        val tollNotes = buildList {
            if (ownerHillCharge > 0L) {
                add(
                    if (language == AppLanguage.TA) "உரிமையாளர் மலைப்பாதை கட்டணம் (Hill Charge): ₹$ownerHillCharge சேர்க்கப்பட்டுள்ளது."
                    else "Owner live Hill Station Charge applied: ₹$ownerHillCharge."
                )
            }
            add(
                if (dropKnown != null) {
                    if (language == AppLanguage.TA) dropKnown.permitNoteTa else dropKnown.permitNoteEn
                } else if (tollPermit > 0L) {
                    if (language == AppLanguage.TA) "நெடுஞ்சாலை சுங்கம் & பார்க்கிங் சுமார் ₹$tollPermit (உண்மையான ரசீதுப்படி)."
                    else "Highway FASTag tolls & parking approx. ₹$tollPermit (billed at actuals)."
                } else {
                    if (language == AppLanguage.TA) "உள்ளூர் வழித்தடம் — சுங்கக் கட்டணம் இல்லை."
                    else "Dindigul local zone — no highway tolls."
                }
            )
        }

        val highlights = if (language == AppLanguage.TA) {
            listOf(
                "வழித்தடம்: $pickup → $drop ($distanceKm கி.மீ)",
                "பயண நேரம்: $durationStr • TN57 AC வாகனம்",
                "காத்திருப்பு கட்டணம்: ₹$waitPerHr/மணி (முதல் 15 நிமிடம் இலவசம்)"
            )
        } else {
            listOf(
                "Route: $pickup → $drop ($distanceKm km)",
                "Travel Time: $durationStr • Verified TN57 AC Cab",
                "Waiting Charge: ₹$waitPerHr/hr (15 mins complimentary)"
            )
        }

        val total = baseOrDistFare + appliedBatta + tollPermit
        val advice = if (language == AppLanguage.TA) {
            "திண்டுக்கல்லில் இருந்து $drop செல்ல காலை நேரத்தில் புறப்பட்டால் போக்குவரத்து நெரிசல் இன்றி செல்லலாம். MAX TRACK நேரடி கட்டணப்படி மொத்த உத்தேச செலவு ₹$total."
        } else {
            "Starting early from Dindigul toward $drop avoids highway peak traffic. Estimated total using MAX TRACK live tariffs + approx. tolls/permits is ₹$total."
        }

        return FareAdvisorResult(
            pickup = pickup,
            drop = drop,
            tripMode = tripMode,
            vehicleCategory = vehicleCategory,
            distanceKm = distanceKm,
            billedKm = billedKm,
            estimatedDuration = durationStr,
            baseOrDistanceFareInr = baseOrDistFare,
            driverBattaInr = appliedBatta,
            estimatedTollPermitInr = tollPermit,
            totalEstimatedFareInr = total,
            tollPermitNotes = tollNotes,
            routeHighlights = highlights,
            tariffRuleApplied = ruleLabel,
            aiAdvice = advice,
            usedCloudAi = false,
            engineLabel = if (language == AppLanguage.TA) "MAX TRACK உள்ளூர் கட்டண கணிப்பான்" else "MAX TRACK Live Tariff Engine"
        )
    }

    suspend fun generateFleetInsights(
        vehicles: List<FleetVehicle>,
        bookings: List<Booking>,
        language: AppLanguage
    ): FleetAiInsights {
        val local = computeLocalFleetInsights(vehicles, bookings, language)
        val langName = if (language == AppLanguage.TA) "Tamil (தமிழ்)" else "English"
        val prompt = """
            You are the AI Fleet Operations Advisor for MAX TRACK Call Taxi Dindigul (Tamil Nadu).
            Live Firestore Fleet Data:
            - Fleet size: ${vehicles.size} TN57 vehicles, Bookings: ${bookings.size}
            - Top Earners: ${local.topEarners.joinToString("; ") { "${it.regNumber} (${it.driverName}: ₹${it.revenueInr}, ${it.trips} trips)" }}
            - Top Routes: ${local.topRoutes.joinToString("; ") { "${it.route} (${it.count})" }.ifBlank { "Dindigul Local & Outstation" }}
            - Service Alerts: ${local.serviceDueAlerts.joinToString("; ") { "${it.regNumber} (${it.reason})" }.ifBlank { "None" }}
            - Idle On-Duty Priority Cabs: ${local.idlePriorityCabs.joinToString("; ") { "${it.regNumber} at ${it.location} (${it.trips} trips)" }.ifBlank { "None" }}
            Write a crisp 2-3 sentence executive owner briefing in $langName highlighting top earners, dispatch priority for idle cabs, and maintenance focus. Plain text only.
        """.trimIndent()

        val aiBrief = generateStreamedTextWithFailover(prompt) ?: return local
        return local.copy(
            executiveSummary = aiBrief.replace("**", "").trim(),
            usedCloudAi = true,
            engineLabel = "Firebase Gemini AI + Live Fleet Data"
        )
    }

    fun computeLocalFleetInsights(
        vehicles: List<FleetVehicle>,
        bookings: List<Booking>,
        language: AppLanguage
    ): FleetAiInsights {
        val topEarners = vehicles
            .sortedByDescending { it.totalRevenueInr }
            .take(4)
            .map { FleetEarnerMetric(it.regNumber, it.driverName, it.totalRevenueInr, it.totalTripsCount) }

        val topRoutes = bookings
            .groupingBy { "${it.pickupLocation} → ${it.dropLocation}" }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { FleetRouteMetric(it.key, it.value) }

        val serviceAlerts = vehicles
            .filter { it.serviceAlert || it.resolvedAvailability() == VehicleAvailability.MAINTENANCE }
            .map {
                val reason = if (it.resolvedAvailability() == VehicleAvailability.MAINTENANCE) {
                    "In Maintenance Bay • Service Due: ${it.nextServiceDue}"
                } else {
                    "Service Alert • Next Service: ${it.nextServiceDue} | FC: ${it.fitnessExpiry}"
                }
                FleetServiceAlertMetric(it.regNumber, it.modelName, reason)
            }

        val idleCabs = vehicles
            .filter { it.onDuty && it.resolvedAvailability() == VehicleAvailability.AVAILABLE }
            .sortedWith(compareBy<FleetVehicle> { it.totalTripsCount }.thenBy { it.totalRevenueInr })
            .take(4)
            .map { FleetIdleCabMetric(it.regNumber, it.driverName, it.currentLocationName, it.totalTripsCount) }

        val pendingCount = bookings.count { it.resolvedStatus() == BookingStatus.PENDING }
        val totalRev = vehicles.sumOf { it.totalRevenueInr }
        val topEarnerLabel = topEarners.firstOrNull()?.let { "${it.regNumber} (₹${it.revenueInr})" } ?: "N/A"

        val summary = if (language == AppLanguage.TA) {
            "மொத்தம் ${vehicles.size} TN57 வாகனங்கள் மற்றும் ${bookings.size} முன்பதிவுகள் ஆய்வு செய்யப்பட்டன. அதிக வருவாய்: $topEarnerLabel. ${idleCabs.size} தயார் வண்டிகளுக்கு முன்னுரிமை ஒதுக்கீடு செய்யலாம்; ${serviceAlerts.size} வாகனங்களுக்கு பராமரிப்பு கவனம் தேவை."
        } else {
            "Analyzed ${vehicles.size} TN57 cabs and ${bookings.size} live bookings (Fleet YTD ₹$totalRev). Top earner is $topEarnerLabel, with ${idleCabs.size} idle on-duty cabs ready for dispatch priority and ${serviceAlerts.size} service alerts."
        }

        val recommendations = if (language == AppLanguage.TA) {
            listOf(
                if (pendingCount > 0 && idleCabs.isNotEmpty()) {
                    "நிலுவையில் உள்ள $pendingCount முன்பதிவுகளுக்கு ${idleCabs.first().regNumber} (${idleCabs.first().driverName}) வண்டியை முதலில் ஒதுக்கவும்."
                } else {
                    "அனைத்து முன்பதிவுகளும் ஒதுக்கப்பட்டுள்ளன — பழனி & மதுரை ஏர்போர்ட் வழித்தடங்களில் தயார் வண்டிகளை நிலைநிறுத்தவும்."
                },
                if (serviceAlerts.isNotEmpty()) {
                    "${serviceAlerts.joinToString(", ") { it.regNumber }} வாகனங்களின் பராமரிப்பு & ஆவணங்களை உடனே சரிபார்க்கவும்."
                } else {
                    "அனைத்து TN57 வாகனங்களின் பராமரிப்பும் ஆவணங்களும் சரியாக உள்ளன."
                },
                topRoutes.firstOrNull()?.let {
                    "அதிகம் பதிவாகும் வழித்தடம்: ${it.route} (${it.count} பயணங்கள்) — இதற்காக 7-சீட்டர் வண்டிகளை தயார் வைக்கவும்."
                } ?: "பழனி & கொடைக்கானல் தொகுப்புகளுக்கு வாட்ஸ்அப் மூலம் தகவலை பகிரவும்."
            )
        } else {
            listOf(
                if (pendingCount > 0 && idleCabs.isNotEmpty()) {
                    "Prioritize idle cab ${idleCabs.first().regNumber} (${idleCabs.first().driverName}) for the $pendingCount pending dispatch booking(s)."
                } else {
                    "Dispatch queue is clear — stage idle cabs near Dindigul Bus Stand & NH 44 Express."
                },
                if (serviceAlerts.isNotEmpty()) {
                    "Schedule service & compliance review for ${serviceAlerts.joinToString(", ") { it.regNumber }} before peak hours."
                } else {
                    "All fleet vehicles are compliant with zero pending service alerts."
                },
                topRoutes.firstOrNull()?.let {
                    "Highest demand corridor: ${it.route} (${it.count} trips) — keep 7-Seater Innovas ready."
                } ?: "Share Kodaikanal & Madurai Airport packages using WhatsApp Dispatch Cards."
            )
        }

        val nowStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        return FleetAiInsights(
            generatedAt = nowStr,
            usedCloudAi = false,
            engineLabel = if (language == AppLanguage.TA) "நேரடி தரவு பகுப்பாய்வு (ஆஃப்லைன்)" else "Live Firestore Analytics Engine",
            executiveSummary = summary,
            topEarners = topEarners,
            topRoutes = topRoutes,
            serviceDueAlerts = serviceAlerts,
            idlePriorityCabs = idleCabs,
            actionRecommendations = recommendations
        )
    }

    private fun findPlaces(text: String): List<Pair<CorridorPlace, Int>> {
        val lower = text.lowercase()
        val candidates = mutableListOf<Triple<CorridorPlace, Int, Int>>()
        val seen = mutableSetOf<String>()
        for (p in places) {
            var bestStart = -1
            var bestLen = 0
            for (kw in p.keywords) {
                val k = kw.lowercase()
                val idx = lower.indexOf(k)
                if (idx != -1 && (bestStart == -1 || k.length > bestLen || (k.length == bestLen && idx < bestStart))) {
                    bestStart = idx
                    bestLen = k.length
                }
            }
            if (bestStart != -1 && seen.add(p.canonical)) {
                candidates.add(Triple(p, bestStart, bestStart + bestLen))
            }
        }
        candidates.sortWith(compareByDescending<Triple<CorridorPlace, Int, Int>> { it.third - it.second }.thenBy { it.second })
        val accepted = mutableListOf<Triple<CorridorPlace, Int, Int>>()
        for (cand in candidates) {
            val overlaps = accepted.any { acc -> cand.second < acc.third && cand.third > acc.second }
            if (!overlaps) {
                accepted.add(cand)
            }
        }
        return accepted.sortedBy { it.second }.map { it.first to it.second }
    }

    private fun parseTimeString(text: String): String {
        val lower = text.lowercase()
        val ampmRegex = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)", RegexOption.IGNORE_CASE)
        ampmRegex.find(lower)?.let { m ->
            val hr = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 8
            val min = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val suffix = m.groupValues[3].uppercase()
            return String.format(Locale.US, "%02d:%02d %s", hr, min, suffix)
        }
        val tamilRegex = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(மணி|மணிக்கு|mani|o'?clock)", RegexOption.IGNORE_CASE)
        tamilRegex.find(lower)?.let { m ->
            val hr = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 8
            val min = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val isPm = "சாயந்திரம்" in lower || "சாயங்காலம்" in lower || "மாலை" in lower ||
                "இரவு" in lower || "மதியம்" in lower || "evening" in lower || "night" in lower || "afternoon" in lower
            val isAm = "காலை" in lower || "அதிகாலை" in lower || "morning" in lower || "early" in lower
            val suffix = if (isPm) "PM" else if (isAm) "AM" else if (hr in 5..11) "AM" else "PM"
            return String.format(Locale.US, "%02d:%02d %s", hr, min, suffix)
        }
        return when {
            "அதிகாலை" in lower || "early morning" in lower -> "05:30 AM"
            "காலை" in lower || "morning" in lower -> "07:00 AM"
            "மதியம்" in lower || "afternoon" in lower -> "02:00 PM"
            "மாலை" in lower || "சாயந்திரம்" in lower || "சாயங்காலம்" in lower || "evening" in lower -> "05:00 PM"
            "இரவு" in lower || "night" in lower -> "09:00 PM"
            else -> "08:00 AM"
        }
    }

    private fun formatDuration(totalMinutes: Int, language: AppLanguage): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h == 0 -> if (language == AppLanguage.TA) "$m நிமிடம்" else "$m mins"
            m == 0 -> if (language == AppLanguage.TA) "$h மணி நேரம்" else "$h hr"
            else -> if (language == AppLanguage.TA) "$h மணி $m நிமிடம்" else "$h hr $m min"
        }
    }
}
