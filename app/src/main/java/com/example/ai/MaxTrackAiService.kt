package com.example.ai

import android.util.Log
import com.example.data.model.AcVariant
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.DindigulLocations
import com.example.data.model.FleetVehicle
import com.example.data.model.RouteTollAnalysis
import com.example.data.model.SlotAvailabilityEngine
import com.example.data.model.SlotVehicleOffer
import com.example.data.model.TariffPlan
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TourAndTariffEngine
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
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.max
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
    val tripDays: Int = 1,
    val acVariant: AcVariant = AcVariant.AC,
    val estimatedDurationLabel: String = "",
    val journeyDateLabel: String,
    val journeyDateEpochDay: Long,
    val pickupTime: String,
    val passengers: Long,
    val vehicleCategory: VehicleSeatCategory,
    val notes: String,
    val matchingCarsSummary: String = "",
    val detectedLanguage: AppLanguage = AppLanguage.EN,
    val ttsLocaleCode: String = "en-IN",
    val usedCloudAi: Boolean,
    val engineLabel: String,
    val summaryText: String
)

data class ConsultantFareBreakdown(
    val roundTripDistanceKm: Int,
    val billedKm: Int,
    val appliedPerKmRateInr: Long,
    val distanceFareInr: Long,
    val tripDays: Int,
    val driverBattaPerDayInr: Long,
    val driverBattaTotalInr: Long,
    val ownerHillChargeInr: Long,
    val permitAndTollEstimateInr: Long,
    val nonAcDiscountInr: Long,
    val totalEstimatedFareInr: Long,
    val acVariant: AcVariant,
    val tariffRuleLabel: String,
    val tollAnalysis: RouteTollAnalysis? = null
)

data class TravelConsultantReply(
    val id: String,
    val userQuery: String,
    val detectedLanguage: AppLanguage,
    val ttsLocaleCode: String,
    val conversationalGreeting: String,
    val recommendedCabTitle: String,
    val recommendedVehicleId: String,
    val recommendedVehicleReg: String,
    val recommendedDriverName: String,
    val availableMatchingCount: Int,
    val timePlanSummary: String,
    val consultantAdvice: String,
    val spokenScript: String,
    val fareBreakdown: ConsultantFareBreakdown,
    val extractedBooking: ParsedQuickBooking,
    val usedCloudAi: Boolean,
    val engineLabel: String
)

data class ConsultantHistoryTurn(
    val isUser: Boolean,
    val text: String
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
    val canonicalTa: String,
    val tripType: TripType,
    val oneWayKm: Int,
    val durationMinutes: Int,
    val tollPermitInr: Long,
    val permitNoteEn: String,
    val permitNoteTa: String,
    val routeHighwayEn: String,
    val routeHighwayTa: String,
    val keywords: List<String>
)

/**
 * MAX TRACK Live Travel & Fleet Business Consultant AI Service powered by keyless Firebase AI Logic
 * (gemini-4-hydrogen ThinkingLevel.LOW with automatic failover to gemini-3.5-flash-lite ThinkingLevel.MINIMAL)
 * with strict Automatic Language Mirroring (Tamil/Tanglish -> Tamil ta-IN | English -> English en-IN)
 * and a zero-crash offline bilingual engine.
 */
object MaxTrackAiService {
    private const val TAG = "MaxTrackAiService"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val places = listOf(
        CorridorPlace(
            "Dindigul Bus Stand", "திண்டுக்கல் பேருந்து நிலையம்", TripType.LOCAL, 2, 10, 0L,
            "No highway toll within Dindigul town limits.",
            "திண்டுக்கல் நகர எல்லைக்குள் சுங்கக் கட்டணம் இல்லை.",
            "Dindigul Town Center", "திண்டுக்கல் நகர மையம்",
            listOf("bus stand", "பஸ் ஸ்டாண்ட்", "பேருந்து நிலையம்", "dindigul bus", "town")
        ),
        CorridorPlace(
            "Dindigul Railway Junction", "திண்டுக்கல் ரயில்வே ஜங்ஷன்", TripType.LOCAL, 3, 12, 0L,
            "Station drop-off lane included (parking >10 min at actuals).",
            "ரயில் நிலையம் இறக்கும் இடம் சேர்க்கப்பட்டுள்ளது.",
            "Dindigul Station Road", "திண்டுக்கல் ரயில் நிலைய சாலை",
            listOf("railway", "junction", "station", "ரயில்", "ஜங்ஷன்", "ரயில்வே")
        ),
        CorridorPlace(
            "Dindigul Rockfort", "திண்டுக்கல் மலைக்கோட்டை", TripType.LOCAL, 3, 12, 0L,
            "Local Dindigul town route — zero toll.",
            "உள்ளூர் மலைக்கோட்டை வழி — சுங்கக் கட்டணம் இல்லை.",
            "Rockfort Main Road", "மலைக்கோட்டை பிரதான சாலை",
            listOf("rockfort", "malaikottai", "மலைக்கோட்டை", "fort")
        ),
        CorridorPlace(
            "Gandhigram University", "காந்திகிராமம் பல்கலைக்கழகம்", TripType.LOCAL, 12, 22, 0L,
            "Via NH 44 South (no toll gate before Gandhigram).",
            "NH 44 தெற்கு வழி — சுங்கச்சாவடி இல்லை.",
            "NH 44 South", "NH 44 தெற்கு வழி",
            listOf("gandhigram", "காந்திகிராமம்", "gri")
        ),
        CorridorPlace(
            "PSNA Engineering College", "PSNA பொறியியல் கல்லூரி", TripType.LOCAL, 12, 22, 0L,
            "Via Palani Road (Kothandaraman Nagar) — zero toll.",
            "பழனி சாலை வழி — சுங்கக் கட்டணம் இல்லை.",
            "Palani Main Road", "பழனி பிரதான சாலை",
            listOf("psna", "college", "கல்லூரி")
        ),
        CorridorPlace(
            "Dindigul Collectorate", "திண்டுக்கல் ஆட்சியர் அலுவலகம்", TripType.LOCAL, 5, 15, 0L,
            "Velunatchiyar Complex — local town tariff applies.",
            "வேலுநாச்சியார் வளாகம் — உள்ளூர் கட்டணம்.",
            "Velunatchiyar Complex Road", "வேலுநாச்சியார் வளாக சாலை",
            listOf("collectorate", "கலெக்டர்", "ஆட்சியர்")
        ),
        CorridorPlace(
            "Palani Murugan Temple", "பழனி முருகன் கோவில்", TripType.OUTSTATION, 58, 80, 60L,
            "SH 35 Palani Highway • Temple hill base parking approx. ₹60.",
            "SH 35 பழனி நெடுஞ்சாலை • கோவில் அடிவாரம் பார்க்கிங் சுமார் ₹60.",
            "SH 35 via Oddanchatram", "ஒட்டன்சத்திரம் வழியாக பழனி நெடுஞ்சாலை",
            listOf("palani", "pazhani", "பழனி", "murugan")
        ),
        CorridorPlace(
            "Kodaikanal Hill Station", "கொடைக்கானல் மலைவாசஸ்தலம்", TripType.OUTSTATION, 96, 165, 250L,
            "Kodaikanal Ghat Checkpost & Green Tax / Hill Permit approx. ₹250 (AC off on steep hairpins).",
            "கொடைக்கானல் மலைப்பாதை சோதனைச்சாவடி & பசுமை வரி சுமார் ₹250 (செங்குத்து வளைவுகளில் ஏசி நிறுத்தப்படும்).",
            "Batlagundu – Silver Cascade Ghat Road", "வத்தலகுண்டு – சில்வர் கேஸ்கேட் மலைப்பாதை",
            listOf("kodaikanal", "kodai", "கொடைக்கானல்", "கொடை")
        ),
        CorridorPlace(
            "Sabarimala (Pamba / Nilakkal)", "சபரிமலை (பம்பை / நிலக்கல்)", TripType.OUTSTATION, 220, 345, 1200L,
            "Via Theni – Kumily – Vandiperiyar – Erumeli • Kerala Inter-State Permit & Nilakkal/Pamba Forest Checkpost approx. ₹1,200.",
            "தேனி – குமுளி – வண்டிப்பெரியாறு – எருமேலி வழி • கேரள மாநில எல்லை அனுமதி & நிலக்கல்/பம்பை சோதனைச்சாவடி சுமார் ₹1,200.",
            "Theni – Kumily – Erumeli – Nilakkal / Pamba", "தேனி – குமுளி – எருமேலி – நிலக்கல் / பம்பை",
            listOf("sabarimala", "sabarimalai", "pamba", "nilakkal", "ayyappan", "சபரிமலை", "பம்பை", "நிலக்கல்", "ஐயப்பன்")
        ),
        CorridorPlace(
            "Oddanchatram Market", "ஒட்டன்சத்திரம் சந்தை", TripType.OUTSTATION, 31, 45, 0L,
            "Via Palani Highway — no toll plaza.",
            "பழனி நெடுஞ்சாலை வழி — சுங்கச்சாவடி இல்லை.",
            "SH 35 Palani Road", "பழனி நெடுஞ்சாலை",
            listOf("oddanchatram", "ஒட்டன்சத்திரம்")
        ),
        CorridorPlace(
            "Batlagundu Town", "வத்தலகுண்டு நகரம்", TripType.OUTSTATION, 38, 55, 65L,
            "Via NH 44 / Kodai Road Junction • Approx. ₹65 highway toll.",
            "NH 44 / கொடைரோடு வழி • சுமார் ₹65 சுங்கக் கட்டணம்.",
            "Kodai Road – Batlagundu Highway", "கொடைரோடு – வத்தலகுண்டு சாலை",
            listOf("batlagundu", "வத்தலகுண்டு", "vathalagundu")
        ),
        CorridorPlace(
            "Madurai Airport (IXM)", "மதுரை விமான நிலையம்", TripType.AIRPORT, 76, 95, 185L,
            "NH 44 Express (Tolls + IXM Airport Parking approx. ₹185).",
            "NH 44 விரைவுச்சாலை (சுங்கம் + மதுரை விமான நிலைய பார்க்கிங் சுமார் ₹185).",
            "NH 44 Four-Lane Express", "NH 44 நான்கு வழி விரைவுச்சாலை",
            listOf("madurai airport", "ixm", "மதுரை விமான", "மதுரை ஏர்போர்ட்", "airport", "ஏர்போர்ட்", "விமான நிலையம்")
        ),
        CorridorPlace(
            "Madurai City / Meenakshi Temple", "மதுரை மீனாட்சி அம்மன் கோவில்", TripType.OUTSTATION, 66, 85, 115L,
            "NH 44 Express • Approx. ₹115 toll + temple area parking.",
            "NH 44 விரைவுச்சாலை • சுமார் ₹115 சுங்கக் கட்டணம்.",
            "NH 44 South Express", "NH 44 தெற்கு விரைவுச்சாலை",
            listOf("madurai", "மதுரை", "meenakshi")
        ),
        CorridorPlace(
            "Trichy Airport (TRZ)", "திருச்சி விமான நிலையம்", TripType.AIRPORT, 104, 125, 220L,
            "NH 83 Highway • Highway tolls + TRZ Airport Parking approx. ₹220.",
            "NH 83 நெடுஞ்சாலை • சுங்கம் + திருச்சி விமான நிலைய பார்க்கிங் சுமார் ₹220.",
            "NH 83 via Manapparai", "மணப்பாறை வழியாக NH 83",
            listOf("trichy", "tiruchirappalli", "trz", "திருச்சி")
        ),
        CorridorPlace(
            "Munnar Hill Station", "மூணாறு மலைவாசஸ்தலம்", TripType.OUTSTATION, 155, 255, 550L,
            "Via Theni & Bodi Mettu • Kerala Inter-State Permit approx. ₹550.",
            "தேனி & போடி மெட்டு வழி • கேரள மாநில எல்லை அனுமதி சுமார் ₹550.",
            "Theni – Bodi Mettu – Pooppara – Munnar", "தேனி – போடி மெட்டு – மூணாறு",
            listOf("munnar", "மூணாறு", "மூணார்")
        ),
        CorridorPlace(
            "Ooty (Udhagamandalam)", "ஊட்டி (உதகமண்டலம்)", TripType.OUTSTATION, 225, 330, 350L,
            "Via Coimbatore – Mettupalayam – Coonoor Ghat • Toll & Nilgiris E-Pass approx. ₹350.",
            "கோவை – மேட்டுப்பாளையம் – குன்னூர் மலைப்பாதை • சுங்கம் & நீலகிரி அனுமதி சுமார் ₹350.",
            "Oddanchatram – Coimbatore – Mettupalayam – Ooty", "ஒட்டன்சத்திரம் – கோவை – மேட்டுப்பாளையம் – ஊட்டி",
            listOf("ooty", "udhagamandalam", "ஊட்டி", "உதகை")
        ),
        CorridorPlace(
            "Coimbatore City / Airport", "கோயம்புத்தூர் நகரம் / விமான நிலையம்", TripType.OUTSTATION, 156, 200, 210L,
            "Via Oddanchatram – Dharapuram – Palladam • Approx. ₹210 toll.",
            "ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம் வழி • சுமார் ₹210 சுங்கம்.",
            "Oddanchatram – Dharapuram – Palladam", "ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம்",
            listOf("coimbatore", "kovai", "கோவை", "கோயம்புத்தூர்")
        ),
        CorridorPlace(
            "Rameshwaram Temple", "ராமேஸ்வரம் ராமநாதசுவாமி கோவில்", TripType.OUTSTATION, 235, 290, 320L,
            "Via Madurai – Ramanathapuram – Pamban Bridge • Approx. ₹320 tolls.",
            "மதுரை – ராமநாதபுரம் – பாம்பன் பாலம் வழி • சுமார் ₹320 சுங்கம்.",
            "Madurai – Ramanathapuram – Pamban Bridge", "மதுரை – ராமநாதபுரம் – பாம்பன் பாலம்",
            listOf("rameshwaram", "ராமேஸ்வரம்")
        ),
        CorridorPlace(
            "Velankanni Basilica", "வேளாங்கண்ணி பேராலயம்", TripType.OUTSTATION, 240, 300, 280L,
            "Via Trichy – Thanjavur – Nagapattinam • Approx. ₹280 highway tolls.",
            "திருச்சி – தஞ்சாவூர் – நாகப்பட்டினம் வழி • சுமார் ₹280 சுங்கக் கட்டணம்.",
            "Trichy – Thanjavur – Velankanni", "திருச்சி – தஞ்சாவூர் – வேளாங்கண்ணி",
            listOf("velankanni", "வேளாங்கண்ணி")
        ),
        CorridorPlace(
            "Chennai", "சென்னை", TripType.OUTSTATION, 430, 460, 680L,
            "NH 38 / NH 45 Express via Trichy – Ulundurpet • Approx. ₹680 FASTag tolls.",
            "NH 38 / NH 45 திருச்சி – உளுந்தூர்பேட்டை வழி • சுமார் ₹680 FASTag சுங்கம்.",
            "NH 38 / NH 45 via Trichy – Ulundurpet", "திருச்சி – உளுந்தூர்பேட்டை விரைவுச்சாலை",
            listOf("chennai", "சென்னை")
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
        systemInstructionText: String,
        responseSchema: Schema? = null
    ): String? {
        suspend fun runModel(modelName: String, level: ThinkingLevel, timeoutMs: Long): String? {
            return try {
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
                        generationConfig = config,
                        systemInstruction = content { text(systemInstructionText) }
                    )
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim().takeIf { it.isNotEmpty() }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "$modelName timed out after ${timeoutMs}ms", e)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "$modelName inference fell back to next layer: ${e.message}")
                null
            }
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

        val detectedLang = fallback.detectedLanguage
        val schema = Schema.obj(
            mapOf(
                "pickup" to Schema.string("Pickup location in or around Dindigul"),
                "drop" to Schema.string("Drop destination"),
                "tripType" to Schema.enumeration(listOf("LOCAL", "OUTSTATION", "AIRPORT")),
                "routeMode" to Schema.enumeration(listOf("ONE_WAY", "ROUND_TRIP")),
                "hasSightseeingHalt" to Schema.boolean("True if customer mentions temple visit, darshan, or sightseeing halt"),
                "tripDays" to Schema.integer("Trip duration in days between 1 and 15"),
                "acVariant" to Schema.enumeration(listOf("AC", "NON_AC")),
                "dayOffset" to Schema.integer("Days from today: 0 for today, 1 for tomorrow, 2 for day after"),
                "pickupTime" to Schema.string("Time in hh:mm AM/PM format, e.g., 05:00 PM"),
                "passengers" to Schema.integer("Passenger count between 1 and 17"),
                "vehicleCategory" to Schema.enumeration(listOf("SEATER_4", "SEATER_7", "SEATER_12_PLUS")),
                "notes" to Schema.string("Short optional trip note in the user's detected language")
            )
        )

        val aiPrompt = """
            Parse this customer taxi booking request:
            "$trimmed"
            Default pickup is "Dindigul Bus Stand" if omitted.
            Respond strictly matching the JSON schema.
        """.trimIndent()

        val rawJson = generateStreamedTextWithFailover(
            prompt = aiPrompt,
            systemInstructionText = LanguageMirrorEngine.buildLanguageMirrorSystemInstruction(detectedLang),
            responseSchema = schema
        ) ?: return fallback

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
            val tripDays = obj.optInt("tripDays", fallback.tripDays).coerceIn(1, 15)
            val acVariant = if (obj.optString("acVariant").equals("NON_AC", ignoreCase = true)) AcVariant.NON_AC else fallback.acVariant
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
                vehicles, existingBookings, tariffs, detectedLang
            )
            ParsedQuickBooking(
                pickup = pickup,
                drop = drop,
                tripType = tripType,
                routeMode = routeMode,
                hasSightseeingHalt = hasHalt,
                tripDays = tripDays,
                acVariant = acVariant,
                estimatedDurationLabel = durLabel,
                journeyDateLabel = dateLabel,
                journeyDateEpochDay = epochDay,
                pickupTime = time,
                passengers = pax,
                vehicleCategory = category,
                notes = notes,
                matchingCarsSummary = carsSummary,
                detectedLanguage = detectedLang,
                ttsLocaleCode = LanguageMirrorEngine.ttsLocaleCode(detectedLang),
                usedCloudAi = true,
                engineLabel = if (detectedLang == AppLanguage.TA) "Gemini நேரடி தமிழ் பயண ஆலோசகர்" else "Firebase Gemini Travel Consultant",
                summaryText = if (detectedLang == AppLanguage.TA) {
                    "✨ $pickup → $drop • ${if (tripDays > 1) "$tripDays நாள் " else ""}${if (routeMode == TripRouteMode.ROUND_TRIP) "போய் வர" else "ஒரு வழி"} • $time"
                } else {
                    "✨ $pickup → $drop • ${if (tripDays > 1) "$tripDays Days " else ""}${if (routeMode == TripRouteMode.ROUND_TRIP) "Round-Trip" else "One-Way"} • $time"
                }
            )
        }.getOrElse { fallback }
    }

    fun parseLocalQuickBook(
        prompt: String,
        uiLanguage: AppLanguage,
        vehicles: List<FleetVehicle> = emptyList(),
        existingBookings: List<Booking> = emptyList(),
        tariffs: List<TariffPlan> = emptyList()
    ): ParsedQuickBooking {
        val detectedLang = LanguageMirrorEngine.detectPromptLanguage(prompt, uiLanguage)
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
        val tripDays = parseTripDays(lower)
        val acVariant = parseAcVariant(lower)

        var passengers = parsePassengersCount(lower)

        val category = when {
            "tempo" in lower || "12 seater" in lower || "14 seater" in lower || "டெம்போ" in lower || "traveller" in lower || passengers > 7L -> {
                if (passengers <= 7L) passengers = 10L
                VehicleSeatCategory.SEATER_12_PLUS
            }
            "innova" in lower || "suv" in lower || "tavera" in lower || "marazzo" in lower ||
                "ertiga" in lower || "எர்டிகா" in lower ||
                "7 seater" in lower || "7-seater" in lower || "7 சீட்டர்" in lower ||
                "இன்னோவா" in lower || passengers > 4L -> {
                if (passengers <= 4L) passengers = 5L
                VehicleSeatCategory.SEATER_7
            }
            else -> VehicleSeatCategory.SEATER_4
        }

        val isRound = tripDays >= 2 || "round" in lower || "return" in lower || "back to" in lower ||
            "family trip" in lower || "tour" in lower || "package" in lower ||
            "குடும்ப" in lower || "சுற்றுலா" in lower ||
            "போய் வர" in lower || "திரும்ப" in lower || "விட்ரனும்" in lower ||
            "சுத்தி பார்த்துட்டு" in lower || "poyitu" in lower || "thirumba" in lower

        val hasHalt = tripDays >= 2 || "கோயிலை" in lower || "கோவில்" in lower || "சுத்தி" in lower ||
            "darshan" in lower || "sightseeing" in lower || "temple" in lower ||
            "sabarimala" in lower || "சபரிமலை" in lower || "viewpoint" in lower
        val routeMode = if (isRound) TripRouteMode.ROUND_TRIP else TripRouteMode.ONE_WAY

        val dropPlace = matched.firstOrNull { it.first.canonical == drop }?.first
        val tripType = when {
            "airport" in lower || "flight" in lower || "விமான" in lower || "ஏர்போர்ட்" in lower ||
                dropPlace?.tripType == TripType.AIRPORT -> TripType.AIRPORT
            "outstation" in lower || isRound || tripDays >= 2 || "வெளியூர்" in lower ||
                dropPlace?.tripType == TripType.OUTSTATION -> TripType.OUTSTATION
            else -> TripType.LOCAL
        }

        val notes = if (detectedLang == AppLanguage.TA) {
            "${if (tripDays > 1) "$tripDays நாள் " else ""}${if (isRound) "போய் வர சுற்றுலா" else "ஒரு வழி பயணம்"} • ${if (acVariant == AcVariant.AC) "ஏசி" else "நான்-ஏசி"}"
        } else {
            "${if (tripDays > 1) "$tripDays-Day " else ""}${if (isRound) "Round-Trip" else "One-Way"} • ${if (acVariant == AcVariant.AC) "AC" else "Non-AC"}"
        }

        val (carsSummary, durLabel) = buildCarsSummary(
            pickup, drop, tripType, routeMode, epochDay, pickupTime, passengers.toInt(), hasHalt,
            vehicles, existingBookings, tariffs, detectedLang
        )

        return ParsedQuickBooking(
            pickup = pickup,
            drop = drop,
            tripType = tripType,
            routeMode = routeMode,
            hasSightseeingHalt = hasHalt,
            tripDays = tripDays,
            acVariant = acVariant,
            estimatedDurationLabel = durLabel,
            journeyDateLabel = dateLabel,
            journeyDateEpochDay = epochDay,
            pickupTime = pickupTime,
            passengers = passengers,
            vehicleCategory = category,
            notes = notes,
            matchingCarsSummary = carsSummary,
            detectedLanguage = detectedLang,
            ttsLocaleCode = LanguageMirrorEngine.ttsLocaleCode(detectedLang),
            usedCloudAi = false,
            engineLabel = if (detectedLang == AppLanguage.TA) "MAX TRACK ஆஃப்லைன் தமிழ் ஆலோசகர்" else "MAX TRACK Offline Travel Consultant",
            summaryText = if (detectedLang == AppLanguage.TA) {
                "$pickup → $drop • ${if (tripDays > 1) "$tripDays நாள் " else ""}${if (isRound) "போய் வர" else "ஒரு வழி"} • $pickupTime • $passengers பேர்"
            } else {
                "$pickup → $drop • ${if (tripDays > 1) "$tripDays Days " else ""}${if (isRound) "Round-Trip" else "One-Way"} • $pickupTime • $passengers Pax"
            }
        )
    }

    /**
     * Live Conversational Travel & Fleet Business Consultant (Firebase AI Logic + Offline Bilingual Fallback).
     * Strictly mirrors Tamil/Tanglish -> pure Tamil (ta-IN) and English -> pure English (en-IN).
     */
    suspend fun consultTravelAndFleet(
        query: String,
        uiLanguage: AppLanguage,
        vehicles: List<FleetVehicle> = emptyList(),
        existingBookings: List<Booking> = emptyList(),
        tariffs: List<TariffPlan> = emptyList(),
        history: List<ConsultantHistoryTurn> = emptyList(),
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): TravelConsultantReply {
        val trimmed = query.trim()
        val parsed = parseQuickBook(trimmed, uiLanguage, vehicles, existingBookings, tariffs)
        val localReply = buildLocalConsultantReply(trimmed, parsed, vehicles, existingBookings, tariffs, tollgateConfig)
        if (trimmed.isEmpty()) return localReply

        val lang = localReply.detectedLanguage
        val bd = localReply.fareBreakdown
        val recentTurns = history.takeLast(4).joinToString("\n") { turn ->
            "${if (turn.isUser) "Customer" else "Consultant"}: ${turn.text}"
        }

        val schema = Schema.obj(
            mapOf(
                "conversationalGreeting" to Schema.string("1 warm sentence confirming the customer trip request"),
                "timePlanSummary" to Schema.string("2 concise sentences with departure time, highway/ghat route, and day-wise or halt plan"),
                "consultantAdvice" to Schema.string("2-3 conversational sentences explaining recommended cab, exact total fare ₹${bd.totalEstimatedFareInr}, and permit/hill tip"),
                "spokenScript" to Schema.string("2-3 short natural spoken sentences for ${localReply.ttsLocaleCode} TTS without markdown or symbols")
            )
        )

        val prompt = """
            ${if (recentTurns.isNotBlank()) "Recent conversation:\n$recentTurns\n\n" else ""}Customer message: "$trimmed"

            Verified MAX TRACK Live Fleet & Owner Tariff Numbers (KEEP THESE NUMBERS UNCHANGED):
            - Route: ${parsed.pickup} -> ${parsed.drop} (${parsed.routeMode.name}, ${bd.tripDays} day(s), ${parsed.passengers} passengers, ${bd.acVariant.name})
            - Recommended Cab: ${localReply.recommendedCabTitle} (${localReply.availableMatchingCount} matching cabs currently live)
            - Distance: ${bd.roundTripDistanceKm} km (Billed ${bd.billedKm} km)
            - Distance Fare: ₹${bd.distanceFareInr} (${bd.billedKm} km × ₹${bd.appliedPerKmRateInr}/km)
            - Driver Batta: ₹${bd.driverBattaTotalInr} (${bd.tripDays} day × ₹${bd.driverBattaPerDayInr}/day)
            - Owner Hill Charge: ₹${bd.ownerHillChargeInr}
            - Automated Highway Toll (${bd.tollAnalysis?.plazaCount ?: 0} Plazas, +${bd.tollAnalysis?.bufferPercent ?: 10}% Buffer): ₹${bd.tollAnalysis?.totalTollWithBufferInr ?: 0}
            - Est. State Permit / Tolls / Parking: ₹${bd.permitAndTollEstimateInr}
            - Transparent Total Estimate: ₹${bd.totalEstimatedFareInr}

            Respond strictly matching the JSON schema in ${if (lang == AppLanguage.TA) "100% pure natural Tamil script (தமிழ்) ONLY" else "100% pure natural English ONLY"}.
        """.trimIndent()

        val rawJson = generateStreamedTextWithFailover(
            prompt = prompt,
            systemInstructionText = LanguageMirrorEngine.buildLanguageMirrorSystemInstruction(lang),
            responseSchema = schema
        ) ?: return localReply

        return runCatching {
            val clean = rawJson.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val obj = JSONObject(clean)
            localReply.copy(
                conversationalGreeting = obj.optString("conversationalGreeting").ifBlank { localReply.conversationalGreeting },
                timePlanSummary = obj.optString("timePlanSummary").ifBlank { localReply.timePlanSummary },
                consultantAdvice = obj.optString("consultantAdvice").ifBlank { localReply.consultantAdvice },
                spokenScript = obj.optString("spokenScript").ifBlank { localReply.spokenScript },
                usedCloudAi = true,
                engineLabel = if (lang == AppLanguage.TA) {
                    "Gemini நேரடி பயண & பிசினஸ் ஆலோசகர்"
                } else {
                    "Firebase Gemini Travel Consultant"
                }
            )
        }.getOrElse { localReply }
    }

    fun buildLocalConsultantReply(
        query: String,
        parsed: ParsedQuickBooking,
        vehicles: List<FleetVehicle>,
        existingBookings: List<Booking>,
        tariffs: List<TariffPlan>,
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): TravelConsultantReply {
        val lang = parsed.detectedLanguage
        val ttsLocaleCode = LanguageMirrorEngine.ttsLocaleCode(lang)
        val tariff = tariffs.firstOrNull { it.resolvedCategory() == parsed.vehicleCategory }

        val matched = findPlaces("${parsed.pickup} ${parsed.drop}")
        val dropKnown = matched.firstOrNull {
            parsed.drop.contains(it.first.keywords.first(), ignoreCase = true) ||
                it.first.canonical.equals(parsed.drop, ignoreCase = true)
        }?.first ?: matched.lastOrNull()?.first

        val oneWayKm = if (dropKnown != null && !dropKnown.canonical.equals(parsed.pickup, ignoreCase = true)) {
            dropKnown.oneWayKm
        } else {
            max(12, DindigulLocations.estimateDistanceKm(parsed.pickup, parsed.drop, parsed.tripType).toInt())
        }

        val isRound = parsed.routeMode == TripRouteMode.ROUND_TRIP || parsed.tripDays >= 2
        val roundTripKm = if (isRound) oneWayKm * 2 else oneWayKm
        val minKmForDays = if (parsed.tripDays >= 2) parsed.tripDays * 250 else if (isRound) 120 else 60
        val billedKm = when (parsed.tripType) {
            TripType.LOCAL -> max((tariff?.baseKmIncluded ?: 5L).toInt(), roundTripKm)
            TripType.AIRPORT -> oneWayKm
            TripType.OUTSTATION -> max(minKmForDays, roundTripKm)
        }

        val basePerKm = if (parsed.tripType == TripType.LOCAL) {
            tariff?.perKmRateInr ?: when (parsed.vehicleCategory) {
                VehicleSeatCategory.SEATER_12_PLUS -> 28L
                VehicleSeatCategory.SEATER_7 -> 20L
                VehicleSeatCategory.SEATER_4 -> 16L
            }
        } else {
            tariff?.outstationPerKmInr ?: when (parsed.vehicleCategory) {
                VehicleSeatCategory.SEATER_12_PLUS -> 25L
                VehicleSeatCategory.SEATER_7 -> 19L
                VehicleSeatCategory.SEATER_4 -> 14L
            }
        }

        val nonAcDelta = if (parsed.acVariant == AcVariant.NON_AC) 2L else 0L
        val appliedPerKm = max(10L, basePerKm - nonAcDelta)

        val rawDistFareAc = when (parsed.tripType) {
            TripType.AIRPORT -> DindigulLocations.calculateEstimatedFare(TripType.AIRPORT, billedKm.toDouble(), tariff)
            TripType.LOCAL -> DindigulLocations.calculateEstimatedFare(TripType.LOCAL, billedKm.toDouble(), tariff)
            TripType.OUTSTATION -> billedKm.toLong() * basePerKm
        }
        val nonAcDiscount = if (parsed.acVariant == AcVariant.NON_AC) billedKm.toLong() * nonAcDelta else 0L
        val distanceFare = max(0L, rawDistFareAc - nonAcDiscount)

        val battaPerDay = if (parsed.tripType == TripType.OUTSTATION || parsed.tripDays >= 2) {
            tariff?.driverBattaInr ?: when (parsed.vehicleCategory) {
                VehicleSeatCategory.SEATER_12_PLUS -> 700L
                VehicleSeatCategory.SEATER_7 -> 500L
                VehicleSeatCategory.SEATER_4 -> 400L
            }
        } else 0L
        val battaTotal = battaPerDay * parsed.tripDays

        val isHill = TourAndTariffEngine.isHillDestination("${parsed.pickup} ${parsed.drop}")
        val ownerHillCharge = if (isHill) TourAndTariffEngine.extractHillChargeInr(tariff) else 0L

        val tollAnalysis = TollgateAnalyzer.analyzeRoute(
            pickup = parsed.pickup,
            drop = parsed.drop,
            routeMode = if (isRound) TripRouteMode.ROUND_TRIP else parsed.routeMode,
            vehicleCategory = parsed.vehicleCategory,
            oneWayKmHint = oneWayKm,
            config = tollgateConfig
        )
        val automatedTollInr = tollAnalysis.totalTollWithBufferInr.toLong()
        val basePermitOnly = if (parsed.tripType == TripType.LOCAL) {
            0L
        } else {
            val rawPermit = dropKnown?.tollPermitInr ?: 0L
            if (rawPermit > 450L) (rawPermit - tollAnalysis.baseTollInr).coerceAtLeast(0L) else 0L
        }
        val permitToll = automatedTollInr + basePermitOnly

        val totalFare = ((distanceFare + battaTotal + ownerHillCharge + permitToll) / 10.0).roundToLong() * 10L

        val tariffRuleLabel = if (lang == AppLanguage.TA) {
            "$billedKm கி.மீ × ₹$appliedPerKm/கி.மீ${if (battaTotal > 0L) " + ஓட்டுநர் பேட்டா ₹$battaTotal" else ""}${if (ownerHillCharge > 0L) " + மலைக் கட்டணம் ₹$ownerHillCharge" else ""}${if (automatedTollInr > 0L) " + டோல்கேட் (${tollAnalysis.plazaCount} சாவடிகள், +${tollAnalysis.bufferPercent}%) ₹$automatedTollInr" else ""}"
        } else {
            "$billedKm km × ₹$appliedPerKm/km${if (battaTotal > 0L) " + Driver Batta ₹$battaTotal" else ""}${if (ownerHillCharge > 0L) " + Hill ₹$ownerHillCharge" else ""}${if (automatedTollInr > 0L) " + Toll (${tollAnalysis.plazaCount} Plazas, +${tollAnalysis.bufferPercent}%) ₹$automatedTollInr" else ""}"
        }

        val breakdown = ConsultantFareBreakdown(
            roundTripDistanceKm = roundTripKm,
            billedKm = billedKm,
            appliedPerKmRateInr = appliedPerKm,
            distanceFareInr = distanceFare,
            tripDays = parsed.tripDays,
            driverBattaPerDayInr = battaPerDay,
            driverBattaTotalInr = battaTotal,
            ownerHillChargeInr = ownerHillCharge,
            permitAndTollEstimateInr = permitToll,
            nonAcDiscountInr = nonAcDiscount,
            totalEstimatedFareInr = totalFare,
            acVariant = parsed.acVariant,
            tariffRuleLabel = tariffRuleLabel,
            tollAnalysis = tollAnalysis
        )

        var recVehicle: FleetVehicle? = null
        var availableCount = 0
        if (vehicles.isNotEmpty()) {
            val slot = SlotAvailabilityEngine.evaluateFleetSlotAvailability(
                vehicles = vehicles,
                existingBookings = existingBookings,
                tariffs = tariffs,
                pickup = parsed.pickup,
                drop = parsed.drop,
                tripType = parsed.tripType,
                routeMode = parsed.routeMode,
                journeyDateEpochDay = parsed.journeyDateEpochDay,
                pickupTime12h = parsed.pickupTime,
                passengerCount = parsed.passengers.toInt(),
                hasSightseeingHalt = parsed.hasSightseeingHalt,
                tollgateConfig = tollgateConfig
            )
            availableCount = slot.activeOffers.size
            recVehicle = slot.activeOffers.firstOrNull()?.vehicle
        }

        val acEn = if (parsed.acVariant == AcVariant.AC) "AC" else "Non-AC"
        val acTa = if (parsed.acVariant == AcVariant.AC) "ஏசி" else "நான்-ஏசி"

        val cabEn = when (parsed.vehicleCategory) {
            VehicleSeatCategory.SEATER_12_PLUS -> "12–16 Seater $acEn Tempo Traveller / Urbania"
            VehicleSeatCategory.SEATER_7 -> "7-Seater $acEn Toyota Innova Crysta / Maruti Ertiga"
            VehicleSeatCategory.SEATER_4 -> "4-Seater $acEn Swift Dzire / Toyota Etios"
        }
        val cabTa = when (parsed.vehicleCategory) {
            VehicleSeatCategory.SEATER_12_PLUS -> "12–16 இருக்கை $acTa டெம்போ டிராவலர் / அர்பானியா"
            VehicleSeatCategory.SEATER_7 -> "7-இருக்கை $acTa இன்னோவா கிரிஸ்டா / எர்டிகா"
            VehicleSeatCategory.SEATER_4 -> "4-இருக்கை $acTa ஸ்விஃப்ட் டிசையர் / எட்டியோஸ்"
        }

        val recCabTitle = if (recVehicle != null) {
            if (lang == AppLanguage.TA) "$cabTa (${recVehicle.modelName} • ${recVehicle.regNumber})"
            else "$cabEn (${recVehicle.modelName} • ${recVehicle.regNumber})"
        } else {
            if (lang == AppLanguage.TA) cabTa else cabEn
        }

        val oneWayMins = dropKnown?.durationMinutes ?: max(45, (oneWayKm * 60) / 46)
        val oneWayHrs = String.format(Locale.US, "%.1f", oneWayMins / 60.0).removeSuffix(".0")
        val dropNameTa = dropKnown?.canonicalTa ?: parsed.drop
        val hwEn = dropKnown?.routeHighwayEn ?: "Dindigul Express Corridor"
        val hwTa = dropKnown?.routeHighwayTa ?: "திண்டுக்கல் நெடுஞ்சாலை வழி"

        val timePlan = if (lang == AppLanguage.TA) {
            if (parsed.tripDays >= 2) {
                "நாள் 1: திண்டுக்கல்லில் இருந்து ${parsed.pickupTime} மணிக்கு புறப்பட்டு $hwTa வழியாக ~$oneWayHrs மணி நேரத்தில் $dropNameTa சென்றடைவீர்கள் (தரிசனம் / சுற்றிப் பார்த்தல் & ஓய்வு). நாள் ${parsed.tripDays}: காலை தரிசனம் முடித்து பாதுகாப்பாக திண்டுக்கல் திரும்புதல் (மொத்தம் சுமார் $roundTripKm கி.மீ)."
            } else {
                "திண்டுக்கல்லில் இருந்து ${parsed.pickupTime} மணிக்கு புறப்பட்டு $hwTa வழியாக ~$oneWayHrs மணி நேரத்தில் $dropNameTa சென்றடைவீர்கள். ${if (isRound) "தரிசனம் முடித்து அதே நாளில் பாதுகாப்பாக திண்டுக்கல் திரும்பலாம் (மொத்தம் சுமார் $roundTripKm கி.மீ)." else "மொத்த தூரம் சுமார் $roundTripKm கி.மீ."}"
            }
        } else {
            if (parsed.tripDays >= 2) {
                "Day 1: Depart Dindigul at ${parsed.pickupTime} via $hwEn (~$oneWayHrs hrs one-way) to reach ${parsed.drop} for darshan/sightseeing & overnight halt. Day ${parsed.tripDays}: Morning visit and relaxed return to Dindigul (~$roundTripKm km total round-trip)."
            } else {
                "Depart Dindigul at ${parsed.pickupTime} via $hwEn (~$oneWayHrs hrs one-way) to reach ${parsed.drop}. ${if (isRound) "Includes waiting time for darshan/sightseeing and same-day return (~$roundTripKm km round-trip)." else "Estimated distance is ~$roundTripKm km."}"
            }
        }

        val greeting = if (lang == AppLanguage.TA) {
            "வணக்கம்! உங்கள் ${parsed.passengers} பேர் $dropNameTa ${if (parsed.tripDays > 1) "${parsed.tripDays} நாள் " else ""}பயணத்திற்கான முழு திட்டம் மற்றும் நேரடி கட்டண விவரம் இதோ:"
        } else {
            "Hello! Here is your complete MAX TRACK trip plan and live transparent fare breakdown for ${parsed.passengers} passengers to ${parsed.drop}${if (parsed.tripDays > 1) " (${parsed.tripDays} days)" else ""}:"
        }

        val permitNote = if (dropKnown != null) {
            if (lang == AppLanguage.TA) dropKnown.permitNoteTa else dropKnown.permitNoteEn
        } else {
            if (lang == AppLanguage.TA) "நெடுஞ்சாலை சுங்கம் மற்றும் பார்க்கிங் உண்மையான ரசீதுப்படி."
            else "Highway FASTag tolls and parking are billed transparently at actuals."
        }

        val advice = if (lang == AppLanguage.TA) {
            "${parsed.passengers} பேர் சௌகரியமாக பயணிக்க $cabTa மிகச் சிறந்த தேர்வாகும். உரிமையாளரின் நேரடி கட்டண அட்டவணைப்படி $billedKm கி.மீ (₹$appliedPerKm/கி.மீ)${if (battaTotal > 0L) " + ${parsed.tripDays} நாள் ஓட்டுநர் பேட்டா (₹$battaTotal)" else ""}${if (ownerHillCharge > 0L) " + மலைக் கட்டணம் (₹$ownerHillCharge)" else ""}${if (permitToll > 0L) " + சுங்கம்/அனுமதி உத்தேசம் (₹$permitToll)" else ""} சேர்த்து மொத்த உத்தேச கட்டணம் ₹$totalFare. $permitNote"
        } else {
            "For ${parsed.passengers} passengers, a $cabEn offers ideal comfort and luggage space. Based on our Owner's live fleet tariff, $billedKm billed km at ₹$appliedPerKm/km${if (battaTotal > 0L) " + ${parsed.tripDays}-day Driver Batta (₹$battaTotal)" else ""}${if (ownerHillCharge > 0L) " + Hill Charge (₹$ownerHillCharge)" else ""}${if (permitToll > 0L) " + Est. Permit/Tolls (₹$permitToll)" else ""} totals ₹$totalFare. $permitNote"
        }

        val spoken = if (lang == AppLanguage.TA) {
            "வணக்கம். $dropNameTa ${if (parsed.tripDays > 1) "${parsed.tripDays} நாள் " else ""}பயணத்திற்கு ${parsed.passengers} பேருக்கு $cabTa பரிந்துரைக்கிறோம். மொத்த தூரம் சுமார் $roundTripKm கிலோமீட்டர். நேரடி கட்டணப்படி மொத்த உத்தேச செலவு $totalFare ரூபாய். கீழே உள்ள உறுதி பொத்தானை அழுத்தி உடனே முன்பதிவு செய்யலாம்."
        } else {
            "Hello from MAX TRACK Dindigul. For ${parsed.passengers} passengers traveling to ${parsed.drop}${if (parsed.tripDays > 1) " for ${parsed.tripDays} days" else ""}, we recommend our $cabEn. Estimated distance is $roundTripKm kilometers, and the transparent total estimate based on our live tariff is $totalFare rupees. Tap Confirm and Auto-Fill Booking to lock your cab right away."
        }

        return TravelConsultantReply(
            id = "cons_${UUID.randomUUID().toString().take(8)}",
            userQuery = query,
            detectedLanguage = lang,
            ttsLocaleCode = ttsLocaleCode,
            conversationalGreeting = greeting,
            recommendedCabTitle = recCabTitle,
            recommendedVehicleId = recVehicle?.id.orEmpty(),
            recommendedVehicleReg = recVehicle?.regNumber ?: "TN 57 MAX TRACK",
            recommendedDriverName = recVehicle?.driverName ?: "Verified TN57 Driver",
            availableMatchingCount = availableCount,
            timePlanSummary = timePlan,
            consultantAdvice = advice,
            spokenScript = spoken,
            fareBreakdown = breakdown,
            extractedBooking = parsed,
            usedCloudAi = false,
            engineLabel = if (lang == AppLanguage.TA) "MAX TRACK ஆஃப்லைன் தமிழ் ஆலோசகர்" else "MAX TRACK Live Tariff Consultant"
        )
    }

    private fun parseTripDays(lower: String): Int {
        val rx = Regex("(\\d{1,2})\\s*(days?|nights?|நாள்|நாட்கள்|நாள்கள்|naal|naatkal|d\\s*/)", RegexOption.IGNORE_CASE)
        rx.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { if (it in 1..15) return it }
        return when {
            Regex("ரெண்டு\\s*நாள்|இரண்டு\\s*நாள்|two\\s*days|overnight|1\\s*night", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> 2
            Regex("மூணு\\s*நாள்|மூன்று\\s*நாள்|three\\s*days", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> 3
            Regex("நாலு\\s*நாள்|நான்கு\\s*நாள்|four\\s*days", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> 4
            Regex("அஞ்சு\\s*நாள்|ஐந்து\\s*நாள்|five\\s*days", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> 5
            else -> 1
        }
    }

    private fun parseAcVariant(lower: String): AcVariant {
        val nonAcRx = Regex("non[\\s-]?ac|without\\s*ac|no\\s*ac|ஏசி\\s*இல்லாம|நான்[\\s-]?ஏசி", RegexOption.IGNORE_CASE)
        return if (nonAcRx.containsMatchIn(lower)) AcVariant.NON_AC else AcVariant.AC
    }

    private fun parsePassengersCount(lower: String): Long {
        val paxRegex = Regex(
            "(\\d{1,2})\\s*(pax|people|persons|members|passengers|family\\s*members|பேர்|பேருக்கு|நபர்|நபர்கள்|per|peru|peruku|seats)",
            RegexOption.IGNORE_CASE
        )
        paxRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let { return it.coerceIn(1L, 17L) }
        val cleaned = lower.replace(
            Regex("\\d{1,2}\\s*(days?|nights?|நாள்|நாட்கள்|naal|am|pm|மணி|மணிக்கு|mani)", RegexOption.IGNORE_CASE),
            ""
        )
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
            if (rx.containsMatchIn(cleaned)) return count
        }
        if ("family" in lower || "குடும்ப" in lower) return 6L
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
            if (language == AppLanguage.TA) "${dur.formattedDuration} (${dur.haltMinutes / 60} மணி நிறுத்தம்)"
            else "${dur.formattedDuration} (incl. ${dur.haltMinutes / 60}h halt)"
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
            if (language == AppLanguage.TA) "${it.vehicle.modelName} (ஏசி ₹${it.acFareInr} / நான்-ஏசி ₹${it.nonAcFareInr})"
            else "${it.vehicle.modelName} (₹${it.acFareInr} AC / ₹${it.nonAcFareInr} Non-AC)"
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
            "$pickup → $drop (${if (routeMode == TripRouteMode.ROUND_TRIP) "போய் வர" else "ஒரு வழி"}, $passengers பேர், ~$durationLabel): ${offers.size} கார்கள் தயார். சிக்கன தேர்வு: ${best.vehicle.modelName} (${best.vehicle.seatCapacity} இருக்கை) — ஏசி ₹${best.acFareInr} (₹${best.perKmAcInr}/கி.மீ) / நான்-ஏசி ₹${best.nonAcFareInr}. சொகுசு தேர்வு: ${premium.vehicle.modelName} (ஏசி ₹${premium.acFareInr})."
        } else {
            "For $pickup → $drop (${if (routeMode == TripRouteMode.ROUND_TRIP) "Round-Trip" else "One-Way"}, $passengers Pax, ~$durationLabel), ${offers.size} active cabs fit your slot. Best Value: ${best.vehicle.modelName} (${best.vehicle.seatCapacity} seats, ${best.luggageBags} bags) at ₹${best.acFareInr} AC (₹${best.perKmAcInr}/km) or ₹${best.nonAcFareInr} Non-AC (save ₹${best.acFareInr - best.nonAcFareInr}). Comfort Pick: ${premium.vehicle.modelName} (${premium.comfortNote}) at ₹${premium.acFareInr} AC."
        }

        val prompt = """
            Trip: $pickup to $drop, ${routeMode.name}, $passengers passengers, est. duration $durationLabel.
            Active available cars:
            ${top.joinToString("\n") { "- ${it.vehicle.modelName} (${it.vehicle.regNumber}, ${it.vehicle.seatCapacity}S, ${it.luggageBags} bags): AC ₹${it.acFareInr} (₹${it.perKmAcInr}/km), Non-AC ₹${it.nonAcFareInr} — ${it.comfortNote}" }}
            Write a crisp 3-sentence comparison covering comfort, AC vs Non-AC rate savings, and best pick. Plain text only.
        """.trimIndent()

        val aiText = generateStreamedTextWithFailover(
            prompt = prompt,
            systemInstructionText = LanguageMirrorEngine.buildLanguageMirrorSystemInstruction(language),
            responseSchema = null
        )
        return if (!aiText.isNullOrBlank()) {
            (if (language == AppLanguage.TA) "Gemini AI கார் ஆலோசகர்" else "Firebase Gemini Car Advisor") to aiText.replace("**", "").trim()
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
        val effectiveLang = LanguageMirrorEngine.detectPromptLanguage("$pickup $drop", language)
        val local = computeLocalFareAdvisor(pickup, drop, tripMode, vehicleCategory, tariffs, effectiveLang)
        val prompt = """
            Route: ${local.pickup} to ${local.drop} (${tripMode.displayName}), Category: ${vehicleCategory.displayName}.
            Exact live MAX TRACK tariff totals (keep these numbers unchanged):
            Distance: ${local.distanceKm} km (Billed ${local.billedKm} km), Base/Km Fare: ₹${local.baseOrDistanceFareInr}, Driver Batta: ₹${local.driverBattaInr}, Approx Toll/Permit: ₹${local.estimatedTollPermitInr}, Total: ₹${local.totalEstimatedFareInr}.
            Give a crisp 2-sentence route & departure tip. Plain text only, no markdown.
        """.trimIndent()

        val aiTip = generateStreamedTextWithFailover(
            prompt = prompt,
            systemInstructionText = LanguageMirrorEngine.buildLanguageMirrorSystemInstruction(effectiveLang)
        ) ?: return local
        return local.copy(
            aiAdvice = aiTip.replace("**", "").trim(),
            usedCloudAi = true,
            engineLabel = if (effectiveLang == AppLanguage.TA) "Gemini நேரடி கட்டண ஆலோசகர்" else "Firebase Gemini AI + Live Tariff"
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

        val isHill = TourAndTariffEngine.isHillDestination("$pickup $drop")
        val ownerHillCharge = if (isHill) TourAndTariffEngine.extractHillChargeInr(tariff) else 0L
        val singleToll = dropKnown?.tollPermitInr ?: if (tripMode == AdvisorTripMode.LOCAL_PACKAGE) 0L else 90L
        val tollPermit = (if (tripMode == AdvisorTripMode.ROUND_TRIP) (singleToll * 1.6).roundToLong() else singleToll) + ownerHillCharge
        val oneWayMins = dropKnown?.durationMinutes ?: maxOf(20, (oneWayKm * 60) / 48)
        val totalMins = if (tripMode == AdvisorTripMode.ROUND_TRIP) oneWayMins * 2 else oneWayMins
        val durationStr = formatDuration(totalMins, language)

        val tollNotes = buildList {
            if (ownerHillCharge > 0L) {
                add(
                    if (language == AppLanguage.TA) "உரிமையாளர் மலைப்பாதை கட்டணம்: ₹$ownerHillCharge சேர்க்கப்பட்டுள்ளது."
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
                "பயண நேரம்: $durationStr • TN57 ஏசி வாகனம்",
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
        val prompt = """
            Live Firestore Fleet Data:
            - Fleet size: ${vehicles.size} TN57 vehicles, Bookings: ${bookings.size}
            - Top Earners: ${local.topEarners.joinToString("; ") { "${it.regNumber} (${it.driverName}: ₹${it.revenueInr}, ${it.trips} trips)" }}
            - Top Routes: ${local.topRoutes.joinToString("; ") { "${it.route} (${it.count})" }.ifBlank { "Dindigul Local & Outstation" }}
            - Service Alerts: ${local.serviceDueAlerts.joinToString("; ") { "${it.regNumber} (${it.reason})" }.ifBlank { "None" }}
            - Idle On-Duty Priority Cabs: ${local.idlePriorityCabs.joinToString("; ") { "${it.regNumber} at ${it.location} (${it.trips} trips)" }.ifBlank { "None" }}
            Write a crisp 2-3 sentence executive owner briefing highlighting top earners, dispatch priority for idle cabs, and maintenance focus. Plain text only.
        """.trimIndent()

        val aiBrief = generateStreamedTextWithFailover(
            prompt = prompt,
            systemInstructionText = LanguageMirrorEngine.buildLanguageMirrorSystemInstruction(language)
        ) ?: return local
        return local.copy(
            executiveSummary = aiBrief.replace("**", "").trim(),
            usedCloudAi = true,
            engineLabel = if (language == AppLanguage.TA) "Gemini நேரடி பிசினஸ் ஆலோசகர்" else "Firebase Gemini AI + Live Fleet Data"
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
        val tamilRegex = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(மணி|மணிக்கு|mani|manikku|o'?clock)", RegexOption.IGNORE_CASE)
        tamilRegex.find(lower)?.let { m ->
            val hr = m.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 8
            val min = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val isPm = "சாயந்திரம்" in lower || "சாயங்காலம்" in lower || "மாலை" in lower ||
                "இரவு" in lower || "மதியம்" in lower || "saayangalam" in lower ||
                "evening" in lower || "night" in lower || "afternoon" in lower
            val isAm = "காலை" in lower || "அதிகாலை" in lower || "kaalai" in lower || "morning" in lower || "early" in lower
            val suffix = if (isPm) "PM" else if (isAm) "AM" else if (hr in 5..11) "AM" else "PM"
            return String.format(Locale.US, "%02d:%02d %s", hr, min, suffix)
        }
        return when {
            "அதிகாலை" in lower || "early morning" in lower -> "05:00 AM"
            "காலை" in lower || "kaalai" in lower || "morning" in lower -> "06:30 AM"
            "மதியம்" in lower || "afternoon" in lower -> "02:00 PM"
            "மாலை" in lower || "சாயந்திரம்" in lower || "சாயங்காலம்" in lower || "evening" in lower -> "05:00 PM"
            "இரவு" in lower || "night" in lower -> "09:00 PM"
            else -> "06:00 AM"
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
