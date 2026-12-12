package com.example.data.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TollCorridorConfig(
    val id: String,
    val corridorNameEn: String,
    val corridorNameTa: String,
    val highwayCode: String,
    val matchKeywords: List<String>,
    val oneWayPlazaCount: Int,
    val plazaNamesEn: List<String>,
    val plazaNamesTa: List<String>,
    val sedanOneWayInr: Int,
    val sedanRoundTripInr: Int,
    val suvOneWayInr: Int,
    val suvRoundTripInr: Int,
    val tempoOneWayInr: Int,
    val tempoRoundTripInr: Int,
    val isGhatNoNhToll: Boolean = false
)

data class TollgateRemoteConfig(
    val autoIncludeToll: Boolean = true,
    val tollBufferPercent: Int = 10,
    val corridors: List<TollCorridorConfig> = TollgateAnalyzer.defaultCorridors,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class RouteTollAnalysis(
    val corridorId: String,
    val corridorNameEn: String,
    val corridorNameTa: String,
    val highwayCode: String,
    val plazaCount: Int,
    val plazaNamesEn: List<String>,
    val plazaNamesTa: List<String>,
    val vehicleClassLabelEn: String,
    val vehicleClassLabelTa: String,
    val isRoundTrip: Boolean,
    val autoIncluded: Boolean,
    val baseTollInr: Int,
    val bufferPercent: Int,
    val bufferAmountInr: Int,
    val totalTollWithBufferInr: Int,
    val lineItemLabelTa: String,
    val lineItemLabelEn: String
)

object TollgateAnalyzer {

    val defaultCorridors: List<TollCorridorConfig> = listOf(
        TollCorridorConfig(
            id = "corridor_madurai",
            corridorNameEn = "Madurai & Madurai Airport",
            corridorNameTa = "மதுரை & மதுரை ஏர்போர்ட்",
            highwayCode = "NH-44",
            matchKeywords = listOf("madurai", "ixm", "meenakshi", "thiruparankundram", "alagar", "மதுரை", "மீனாட்சி"),
            oneWayPlazaCount = 1,
            plazaNamesEn = listOf("Kodai Road (Ammayanaickanur) Toll Plaza"),
            plazaNamesTa = listOf("கொடைரோடு (அம்மையநாயக்கனூர்) டோல்கேட்"),
            sedanOneWayInr = 85,
            sedanRoundTripInr = 130,
            suvOneWayInr = 135,
            suvRoundTripInr = 205,
            tempoOneWayInr = 280,
            tempoRoundTripInr = 420
        ),
        TollCorridorConfig(
            id = "corridor_palani",
            corridorNameEn = "Palani Temple & Oddanchatram",
            corridorNameTa = "பழனி கோயில் & ஒட்டன்சத்திரம்",
            highwayCode = "NH-83 / SH-37",
            matchKeywords = listOf("palani", "oddanchatram", "பழனி", "ஒட்டன்சத்திரம்"),
            oneWayPlazaCount = 1,
            plazaNamesEn = listOf("Oddanchatram Highway Toll Plaza"),
            plazaNamesTa = listOf("ஒட்டன்சத்திரம் நெடுஞ்சாலை டோல்கேட்"),
            sedanOneWayInr = 55,
            sedanRoundTripInr = 85,
            suvOneWayInr = 85,
            suvRoundTripInr = 130,
            tempoOneWayInr = 175,
            tempoRoundTripInr = 265
        ),
        TollCorridorConfig(
            id = "corridor_trichy",
            corridorNameEn = "Trichy, Srirangam & Trichy Airport",
            corridorNameTa = "திருச்சி, ஸ்ரீரங்கம் & திருச்சி ஏர்போர்ட்",
            highwayCode = "NH-38",
            matchKeywords = listOf(
                "trichy", "tiruchirappalli", "trz", "srirangam", "samayapuram",
                "thanjavur", "velankanni", "kumbakonam",
                "திருச்சி", "ஸ்ரீரங்கம்", "சமயபுரம்", "தஞ்சாவூர்", "வேளாங்கண்ணி"
            ),
            oneWayPlazaCount = 1,
            plazaNamesEn = listOf("Ponnambalapatti (Thuvarankurichi) Toll Plaza"),
            plazaNamesTa = listOf("பொன்னம்பலப்பட்டி (துவரங்குறிச்சி) டோல்கேட்"),
            sedanOneWayInr = 95,
            sedanRoundTripInr = 145,
            suvOneWayInr = 150,
            suvRoundTripInr = 225,
            tempoOneWayInr = 310,
            tempoRoundTripInr = 465
        ),
        TollCorridorConfig(
            id = "corridor_coimbatore",
            corridorNameEn = "Coimbatore, Pollachi, Isha & Ooty",
            corridorNameTa = "கோயம்புத்தூர், பொள்ளாச்சி, ஈஷா & ஊட்டி",
            highwayCode = "NH-83",
            matchKeywords = listOf(
                "coimbatore", "cjb", "pollachi", "marudhamalai", "isha", "adiyogi",
                "ooty", "coonoor", "valparai", "mettu",
                "கோயம்புத்தூர்", "கோவை", "பொள்ளாச்சி", "ஊட்டி", "ஈஷா"
            ),
            oneWayPlazaCount = 2,
            plazaNamesEn = listOf("Oddanchatram Toll Plaza", "Pollachi / Neelambur Toll Plaza"),
            plazaNamesTa = listOf("ஒட்டன்சத்திரம் டோல்கேட்", "பொள்ளாச்சி / நீலாம்பூர் டோல்கேட்"),
            sedanOneWayInr = 140,
            sedanRoundTripInr = 215,
            suvOneWayInr = 220,
            suvRoundTripInr = 335,
            tempoOneWayInr = 450,
            tempoRoundTripInr = 680
        ),
        TollCorridorConfig(
            id = "corridor_salem",
            corridorNameEn = "Salem, Karur, Erode & Yercaud",
            corridorNameTa = "சேலம், கரூர், ஈரோடு & ஏற்காடு",
            highwayCode = "NH-44",
            matchKeywords = listOf(
                "salem", "karur", "erode", "namakkal", "yercaud", "hogenakkal",
                "சேலம்", "கரூர்", "ஈரோடு", "ஏற்காடு"
            ),
            oneWayPlazaCount = 3,
            plazaNamesEn = listOf("Velanchettiyur Toll Plaza", "Karur Bypass Toll Plaza", "Rasipuram (Omalur) Toll Plaza"),
            plazaNamesTa = listOf("வேலஞ்செட்டியூர் டோல்கேட்", "கரூர் பைபாஸ் டோல்கேட்", "ராசிபுரம் (ஓமலூர்) டோல்கேட்"),
            sedanOneWayInr = 245,
            sedanRoundTripInr = 370,
            suvOneWayInr = 390,
            suvRoundTripInr = 585,
            tempoOneWayInr = 810,
            tempoRoundTripInr = 1215
        ),
        TollCorridorConfig(
            id = "corridor_chennai",
            corridorNameEn = "Chennai, Airport, Kanchipuram & Pondicherry",
            corridorNameTa = "சென்னை, ஏர்போர்ட், காஞ்சிபுரம் & புதுச்சேரி",
            highwayCode = "NH-38 / NH-45",
            matchKeywords = listOf(
                "chennai", "maa", "mahabalipuram", "kanchipuram", "melmaruvathur",
                "pondicherry", "puducherry", "villupuram", "tiruvannamalai", "vellore",
                "சென்னை", "காஞ்சிபுரம்", "புதுச்சேரி", "திருவண்ணாமலை"
            ),
            oneWayPlazaCount = 7,
            plazaNamesEn = listOf(
                "Ponnambalapatti Toll", "Samayapuram Toll", "Thirumandurai Toll",
                "Sengurichi Toll", "Vikravandi Toll", "Athur Toll", "Paranur Toll Plaza"
            ),
            plazaNamesTa = listOf(
                "பொன்னம்பலப்பட்டி", "சமயபுரம்", "திருமாந்துறை",
                "செங்குறிச்சி", "விக்கிரவாண்டி", "ஆத்தூர்", "பரனூர் டோல்கேட்"
            ),
            sedanOneWayInr = 620,
            sedanRoundTripInr = 930,
            suvOneWayInr = 980,
            suvRoundTripInr = 1470,
            tempoOneWayInr = 1980,
            tempoRoundTripInr = 2970
        ),
        TollCorridorConfig(
            id = "corridor_sabarimala",
            corridorNameEn = "Sabarimala (Pamba / Nilakkal) & Thekkady",
            corridorNameTa = "சபரிமலை (பம்பை / நிலக்கல்) & தேக்கடி",
            highwayCode = "NH-183 / Kerala Border",
            matchKeywords = listOf(
                "sabarimala", "pamba", "nilakkal", "kumily", "thekkady", "theni",
                "சபரிமலை", "பம்பை", "தேக்கடி", "தேனி"
            ),
            oneWayPlazaCount = 1,
            plazaNamesEn = listOf("Andipatti / Kumily Kerala Border Checkpost & Toll"),
            plazaNamesTa = listOf("ஆண்டிப்பட்டி / குமுளி கேரள எல்லை டோல்கேட்"),
            sedanOneWayInr = 120,
            sedanRoundTripInr = 200,
            suvOneWayInr = 185,
            suvRoundTripInr = 310,
            tempoOneWayInr = 360,
            tempoRoundTripInr = 600
        ),
        TollCorridorConfig(
            id = "corridor_tirupati",
            corridorNameEn = "Tirupati Balaji Temple & Tirumala",
            corridorNameTa = "திருப்பதி ஏழுமலையான் கோயில் & திருமலை",
            highwayCode = "NH-44 / NH-40",
            matchKeywords = listOf("tirupati", "tirumala", "balaji", "chittoor", "திருப்பதி", "திருமலை", "ஏழுமலையான்"),
            oneWayPlazaCount = 6,
            plazaNamesEn = listOf(
                "Velanchettiyur Toll", "Rasipuram Toll", "Thoppur Toll",
                "Krishnagiri Toll", "Pallikonda Toll", "Gadanki (Tirupati) Toll Plaza"
            ),
            plazaNamesTa = listOf(
                "வேலஞ்செட்டியூர்", "ராசிபுரம்", "தோப்பூர்",
                "கிருஷ்ணகிரி", "பள்ளிகொண்டா", "கடங்கி (திருப்பதி) டோல்கேட்"
            ),
            sedanOneWayInr = 540,
            sedanRoundTripInr = 810,
            suvOneWayInr = 860,
            suvRoundTripInr = 1290,
            tempoOneWayInr = 1760,
            tempoRoundTripInr = 2640
        ),
        TollCorridorConfig(
            id = "corridor_rameshwaram",
            corridorNameEn = "Rameshwaram & Dhanushkodi",
            corridorNameTa = "ராமேஸ்வரம் & தனுஷ்கோடி",
            highwayCode = "NH-44 / NH-87",
            matchKeywords = listOf("rameshwaram", "rameswaram", "dhanushkodi", "pamban", "ராமேஸ்வரம்", "தனுஷ்கோடி"),
            oneWayPlazaCount = 2,
            plazaNamesEn = listOf("Kodai Road Toll Plaza", "Bogalur (Paramakudi) Toll Plaza"),
            plazaNamesTa = listOf("கொடைரோடு டோல்கேட்", "போகலூர் (பரமக்குடி) டோல்கேட்"),
            sedanOneWayInr = 170,
            sedanRoundTripInr = 255,
            suvOneWayInr = 265,
            suvRoundTripInr = 400,
            tempoOneWayInr = 540,
            tempoRoundTripInr = 810
        ),
        TollCorridorConfig(
            id = "corridor_south_tn",
            corridorNameEn = "Tirunelveli, Tiruchendur & Kanyakumari",
            corridorNameTa = "திருநெல்வேலி, திருச்செந்தூர் & கன்னியாகுமரி",
            highwayCode = "NH-44 South",
            matchKeywords = listOf(
                "tirunelveli", "tiruchendur", "kanyakumari", "kanniyakumari",
                "tuticorin", "thoothukudi", "courtallam", "tenkasi", "nagercoil",
                "திருநெல்வேலி", "திருச்செந்தூர்", "கன்னியாகுமரி", "குற்றாலம்", "தூத்துக்குடி"
            ),
            oneWayPlazaCount = 4,
            plazaNamesEn = listOf("Kodai Road Toll", "Kappalur Toll", "Etturvattam Toll", "Salaipudur Toll Plaza"),
            plazaNamesTa = listOf("கொடைரோடு", "கப்பலூர்", "எட்டுர்வட்டம்", "சாலைப்புதூர் டோல்கேட்"),
            sedanOneWayInr = 340,
            sedanRoundTripInr = 510,
            suvOneWayInr = 540,
            suvRoundTripInr = 810,
            tempoOneWayInr = 1120,
            tempoRoundTripInr = 1680
        ),
        TollCorridorConfig(
            id = "corridor_bengaluru",
            corridorNameEn = "Bengaluru, Airport & Mysuru",
            corridorNameTa = "பெங்களூரு, ஏர்போர்ட் & மைசூரு",
            highwayCode = "NH-44 North",
            matchKeywords = listOf("bengaluru", "bangalore", "blr", "hosur", "mysuru", "mysore", "coorg", "பெங்களூரு", "மைசூரு"),
            oneWayPlazaCount = 5,
            plazaNamesEn = listOf("Velanchettiyur Toll", "Rasipuram Toll", "Thoppur Toll", "Krishnagiri Toll", "Attibele Toll Plaza"),
            plazaNamesTa = listOf("வேலஞ்செட்டியூர்", "ராசிபுரம்", "தோப்பூர்", "கிருஷ்ணகிரி", "அத்திப்பள்ளி டோல்கேட்"),
            sedanOneWayInr = 460,
            sedanRoundTripInr = 690,
            suvOneWayInr = 730,
            suvRoundTripInr = 1095,
            tempoOneWayInr = 1480,
            tempoRoundTripInr = 2220
        ),
        TollCorridorConfig(
            id = "corridor_kerala_kochi",
            corridorNameEn = "Kochi, Munnar, Guruvayur & Alleppey",
            corridorNameTa = "கொச்சி, மூணாறு, குருவாயூர் & ஆலப்புழா",
            highwayCode = "NH-85 / NH-544",
            matchKeywords = listOf(
                "kochi", "cochin", "cok", "munnar", "guruvayur", "alleppey",
                "alappuzha", "trivandrum", "thiruvananthapuram", "vagamon", "wayanad",
                "கொச்சி", "மூணாறு", "குருவாயூர்", "ஆலப்புழா"
            ),
            oneWayPlazaCount = 2,
            plazaNamesEn = listOf("Walayar / Bodimettu Border Toll", "Paliyekkara Highway Toll Plaza"),
            plazaNamesTa = listOf("வாளையாறு / போடிமெட்டு எல்லை டோல்கேட்", "பாலியக்கரை நெடுஞ்சாலை டோல்கேட்"),
            sedanOneWayInr = 180,
            sedanRoundTripInr = 270,
            suvOneWayInr = 285,
            suvRoundTripInr = 430,
            tempoOneWayInr = 580,
            tempoRoundTripInr = 870
        ),
        TollCorridorConfig(
            id = "corridor_kodaikanal",
            corridorNameEn = "Kodaikanal & Sirumalai Ghat Road",
            corridorNameTa = "கொடைக்கானல் & சிறுமலை மலைப்பாதை",
            highwayCode = "SH-156 Ghat (No NH Toll)",
            matchKeywords = listOf("kodaikanal", "kodai lake", "sirumalai", "batlagundu", "கொடைக்கானல்", "சிறுமலை"),
            oneWayPlazaCount = 0,
            plazaNamesEn = emptyList(),
            plazaNamesTa = emptyList(),
            sedanOneWayInr = 0,
            sedanRoundTripInr = 0,
            suvOneWayInr = 0,
            suvRoundTripInr = 0,
            tempoOneWayInr = 0,
            tempoRoundTripInr = 0,
            isGhatNoNhToll = true
        )
    )

    val defaultConfig: TollgateRemoteConfig = TollgateRemoteConfig(
        autoIncludeToll = true,
        tollBufferPercent = 10,
        corridors = defaultCorridors
    )

    @Volatile
    private var activeConfig: TollgateRemoteConfig = defaultConfig

    fun getActiveConfig(): TollgateRemoteConfig = activeConfig

    fun updateActiveConfig(config: TollgateRemoteConfig): TollgateRemoteConfig {
        val normalized = config.copy(
            tollBufferPercent = config.tollBufferPercent.coerceIn(0, 50),
            corridors = config.corridors.map { c ->
                c.copy(
                    oneWayPlazaCount = max(0, c.oneWayPlazaCount),
                    sedanOneWayInr = max(0, c.sedanOneWayInr),
                    sedanRoundTripInr = max(0, c.sedanRoundTripInr),
                    suvOneWayInr = max(0, c.suvOneWayInr),
                    suvRoundTripInr = max(0, c.suvRoundTripInr),
                    tempoOneWayInr = max(0, c.tempoOneWayInr),
                    tempoRoundTripInr = max(0, c.tempoRoundTripInr)
                )
            },
            updatedAtMillis = System.currentTimeMillis()
        )
        activeConfig = normalized
        return normalized
    }

    fun getVehicleTollClass(vehicleCategory: String): String {
        val upper = vehicleCategory.uppercase()
        return when {
            upper.contains("TEMPO") || upper.contains("TRAVELLER") || upper.contains("VAN") || upper.contains("12") -> "TEMPO"
            upper.contains("SUV") || upper.contains("INNOVA") || upper.contains("ERTIGA") || upper.contains("XYLO") || upper.contains("7") -> "SUV"
            else -> "SEDAN"
        }
    }

    fun analyzeRoute(
        pickup: String = "Dindigul",
        drop: String,
        routeMode: TripRouteMode,
        vehicleCategory: VehicleSeatCategory = VehicleSeatCategory.SEATER_4,
        oneWayKmHint: Int = 65,
        config: TollgateRemoteConfig = activeConfig
    ): RouteTollAnalysis = analyzeRoute(
        pickup = pickup,
        drop = drop,
        routeMode = routeMode.name,
        vehicleCategory = vehicleCategory.name,
        estimatedOneWayKm = oneWayKmHint,
        config = config
    )

    fun analyzeRoute(
        pickup: String = "Dindigul",
        drop: String,
        routeMode: String = "ONE_WAY",
        vehicleCategory: String = "SEDAN_4",
        estimatedOneWayKm: Int = 65,
        config: TollgateRemoteConfig = activeConfig
    ): RouteTollAnalysis {
        val dropLower = drop.lowercase().trim()
        val routeText = "${pickup.lowercase()} $dropLower"
        val isRoundTrip = routeMode.uppercase() == "ROUND_TRIP" || routeMode.lowercase().contains("round")
        val isLocal = routeMode.uppercase() == "LOCAL"
        val vehicleClass = getVehicleTollClass(vehicleCategory)
        val bufferPercent = config.tollBufferPercent.coerceIn(0, 50)

        val vehicleClassLabelEn = when (vehicleClass) {
            "TEMPO" -> "12+ Tempo Traveller"
            "SUV" -> "7-Seater SUV"
            else -> "4-Seater Sedan"
        }
        val vehicleClassLabelTa = when (vehicleClass) {
            "TEMPO" -> "12+ டெம்போ டிராவலர்"
            "SUV" -> "7-சீட்டர் SUV"
            else -> "4-சீட்டர் செடான்"
        }

        fun makeAnalysis(
            corridorId: String,
            corridorNameEn: String,
            corridorNameTa: String,
            highwayCode: String,
            oneWayPlazas: Int,
            plazaNamesEn: List<String>,
            plazaNamesTa: List<String>,
            rawBaseTollInr: Int
        ): RouteTollAnalysis {
            val plazaCount = if (oneWayPlazas > 0) (if (isRoundTrip) oneWayPlazas * 2 else oneWayPlazas) else 0
            val baseTollInr = if (config.autoIncludeToll && plazaCount > 0) max(0, rawBaseTollInr) else 0
            val bufferAmountInr = if (config.autoIncludeToll && baseTollInr > 0) {
                ((baseTollInr * bufferPercent) / 100.0).roundToInt()
            } else {
                0
            }
            val totalTollWithBufferInr = baseTollInr + bufferAmountInr
            val lineItemLabelTa = if (plazaCount > 0) {
                "டோல்கேட் & நெடுஞ்சாலைக் கட்டணம் (Toll & Highway Charges — $plazaCount Plazas)"
            } else {
                "டோல்கேட் & நெடுஞ்சாலைக் கட்டணம் (No Highway Toll)"
            }
            val lineItemLabelEn = if (plazaCount > 0) {
                "Toll & Highway Charges ($plazaCount Plazas, +$bufferPercent% buffer)"
            } else {
                "Toll & Highway Charges (No Highway Toll)"
            }

            return RouteTollAnalysis(
                corridorId = corridorId,
                corridorNameEn = corridorNameEn,
                corridorNameTa = corridorNameTa,
                highwayCode = highwayCode,
                plazaCount = plazaCount,
                plazaNamesEn = plazaNamesEn,
                plazaNamesTa = plazaNamesTa,
                vehicleClassLabelEn = vehicleClassLabelEn,
                vehicleClassLabelTa = vehicleClassLabelTa,
                isRoundTrip = isRoundTrip,
                autoIncluded = config.autoIncludeToll,
                baseTollInr = baseTollInr,
                bufferPercent = bufferPercent,
                bufferAmountInr = bufferAmountInr,
                totalTollWithBufferInr = totalTollWithBufferInr,
                lineItemLabelTa = lineItemLabelTa,
                lineItemLabelEn = lineItemLabelEn
            )
        }

        val localOnlyHints = listOf(
            "dindigul bus stand", "dindigul railway", "dindigul junction",
            "malaikottai", "rock fort", "dindigul local", "அபிராமி", "மலைக்கோட்டை"
        )
        if (isLocal || dropLower.isEmpty() || (localOnlyHints.any { dropLower.contains(it) } && estimatedOneWayKm <= 25)) {
            return makeAnalysis(
                "corridor_dindigul_local",
                "Dindigul City Local",
                "திண்டுக்கல் நகர உள்ளூர் வழி",
                "City Road",
                0,
                emptyList(),
                emptyList(),
                0
            )
        }

        val matched = config.corridors.firstOrNull { c ->
            c.matchKeywords.any { kw -> dropLower.contains(kw.lowercase()) }
        } ?: config.corridors.firstOrNull { c ->
            c.matchKeywords.any { kw -> routeText.contains(kw.lowercase()) }
        }

        if (matched != null) {
            val rawBase = when (vehicleClass) {
                "TEMPO" -> if (isRoundTrip) matched.tempoRoundTripInr else matched.tempoOneWayInr
                "SUV" -> if (isRoundTrip) matched.suvRoundTripInr else matched.suvOneWayInr
                else -> if (isRoundTrip) matched.sedanRoundTripInr else matched.sedanOneWayInr
            }
            return makeAnalysis(
                matched.id,
                matched.corridorNameEn,
                matched.corridorNameTa,
                matched.highwayCode,
                matched.oneWayPlazaCount,
                matched.plazaNamesEn,
                matched.plazaNamesTa,
                rawBase
            )
        }

        if (estimatedOneWayKm <= 30) {
            return makeAnalysis(
                "corridor_short_local",
                "Short District Route",
                "அருகிலுள்ள மாவட்ட வழி",
                "SH / Local",
                0,
                emptyList(),
                emptyList(),
                0
            )
        }

        val estimatedOneWayPlazas = min(8, max(1, (estimatedOneWayKm / 65.0).roundToInt()))
        val perPlazaOw = when (vehicleClass) {
            "TEMPO" -> 240
            "SUV" -> 125
            else -> 80
        }
        val rawBase = if (isRoundTrip) {
            (estimatedOneWayPlazas * perPlazaOw * 1.55).roundToInt()
        } else {
            estimatedOneWayPlazas * perPlazaOw
        }

        return makeAnalysis(
            "corridor_nh_auto",
            "NH Highway Corridor (Auto-Detected)",
            "தேசிய நெடுஞ்சாலை வழி (தானியங்கி கணிப்பு)",
            "NH Highway",
            estimatedOneWayPlazas,
            listOf("NH Fastag Plaza ($estimatedOneWayPlazas per side)"),
            listOf("தேசிய நெடுஞ்சாலை டோல்கேட் (ஒரு வழிக்கு $estimatedOneWayPlazas)"),
            rawBase
        )
    }
}
