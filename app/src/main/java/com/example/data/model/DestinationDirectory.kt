package com.example.data.model

import kotlin.math.max
import kotlin.math.roundToLong

enum class DestinationCategory(val labelTa: String, val labelEn: String) {
    ALL("அனைத்தும் (100+)", "All (100+)"),
    TEMPLES("ஆன்மீகத் தலங்கள்", "Temples"),
    TOURISM("சுற்றுலா", "Tourism"),
    AIRPORTS("ஏர்போர்ட்", "Airports"),
    RAILWAY("ரயில்வே ஸ்டேஷன்", "Railway Stations")
}

data class DirectoryDestination(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val dropLocation: String,
    val category: DestinationCategory,
    val oneWayKm: Int,
    val roundTripKm: Int,
    val durationEn: String,
    val durationTa: String,
    val days: Int,
    val isHill: Boolean,
    val tripType: TripType,
    val routeMode: TripRouteMode,
    val regionTag: String,
    val featuredPackageId: String? = null
)

data class QuickDestinationTile(
    val id: String,
    val titleTa: String,
    val titleEn: String,
    val dropLocation: String,
    val oneWayKm: Int,
    val roundTripKm: Int,
    val durationEn: String,
    val durationTa: String,
    val category: DestinationCategory,
    val tripType: TripType,
    val routeMode: TripRouteMode,
    val isHill: Boolean,
    val days: Int,
    val isMoreTile: Boolean = false
)

object DestinationDirectory {

    val quickTiles: List<QuickDestinationTile> = listOf(
        QuickDestinationTile(
            id = "quick_madurai_meenakshi",
            titleTa = "மீனாட்சி டெம்பிள்",
            titleEn = "Meenakshi Temple",
            dropLocation = "Madurai Meenakshi Amman Temple",
            oneWayKm = 70,
            roundTripKm = 140,
            durationEn = "1h 25m",
            durationTa = "1ம 25நி",
            category = DestinationCategory.TEMPLES,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            isHill = false,
            days = 1
        ),
        QuickDestinationTile(
            id = "quick_palani_temple",
            titleTa = "பழனி டெம்பிள்",
            titleEn = "Palani Temple",
            dropLocation = "Palani Murugan Temple",
            oneWayKm = 58,
            roundTripKm = 116,
            durationEn = "1h 20m",
            durationTa = "1ம 20நி",
            category = DestinationCategory.TEMPLES,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            isHill = false,
            days = 1
        ),
        QuickDestinationTile(
            id = "quick_kodaikanal",
            titleTa = "கொடைக்கானல்",
            titleEn = "Kodaikanal",
            dropLocation = "Kodaikanal Hill Station",
            oneWayKm = 96,
            roundTripKm = 192,
            durationEn = "2h 45m",
            durationTa = "2ம 45நி",
            category = DestinationCategory.TOURISM,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            isHill = true,
            days = 1
        ),
        QuickDestinationTile(
            id = "quick_sabarimala_temple",
            titleTa = "சபரிமலை டெம்பிள்",
            titleEn = "Sabarimala Temple",
            dropLocation = "Sabarimala (Pamba / Nilakkal)",
            oneWayKm = 215,
            roundTripKm = 430,
            durationEn = "5h 45m",
            durationTa = "5ம 45நி",
            category = DestinationCategory.TEMPLES,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            isHill = true,
            days = 2
        ),
        QuickDestinationTile(
            id = "quick_tirupati_temple",
            titleTa = "திருப்பதி டெம்பிள்",
            titleEn = "Tirupati Temple",
            dropLocation = "Tirupati Balaji Temple",
            oneWayKm = 425,
            roundTripKm = 850,
            durationEn = "7h 30m",
            durationTa = "7ம 30நி",
            category = DestinationCategory.TEMPLES,
            tripType = TripType.OUTSTATION,
            routeMode = TripRouteMode.ROUND_TRIP,
            isHill = false,
            days = 2
        ),
        QuickDestinationTile(
            id = "quick_madurai_airport",
            titleTa = "மதுரை ஏர்போர்ட்",
            titleEn = "Madurai Airport",
            dropLocation = "Madurai Airport (IXM)",
            oneWayKm = 76,
            roundTripKm = 76,
            durationEn = "1h 30m",
            durationTa = "1ம 30நி",
            category = DestinationCategory.AIRPORTS,
            tripType = TripType.AIRPORT,
            routeMode = TripRouteMode.ONE_WAY,
            isHill = false,
            days = 1
        )
    )

    private fun mk(
        id: String,
        nameTa: String,
        nameEn: String,
        category: DestinationCategory,
        oneWayKm: Int,
        durationEn: String,
        durationTa: String,
        dropLocation: String = nameEn,
        roundTripKm: Int? = null,
        days: Int? = null,
        isHill: Boolean = false,
        regionTag: String = "Tamil Nadu",
        featuredPackageId: String? = null
    ): DirectoryDestination {
        val isAirport = category == DestinationCategory.AIRPORTS
        val isRailway = category == DestinationCategory.RAILWAY
        val isOneWay = isAirport || isRailway
        return DirectoryDestination(
            id = id,
            nameTa = nameTa,
            nameEn = nameEn,
            dropLocation = dropLocation,
            category = category,
            oneWayKm = oneWayKm,
            roundTripKm = roundTripKm ?: if (isOneWay) oneWayKm else oneWayKm * 2,
            durationEn = durationEn,
            durationTa = durationTa,
            days = days ?: if (oneWayKm >= 210 && !isOneWay) 2 else 1,
            isHill = isHill,
            tripType = when {
                isAirport -> TripType.AIRPORT
                oneWayKm <= 35 && isRailway -> TripType.LOCAL
                else -> TripType.OUTSTATION
            },
            routeMode = if (isOneWay) TripRouteMode.ONE_WAY else TripRouteMode.ROUND_TRIP,
            regionTag = regionTag,
            featuredPackageId = featuredPackageId
        )
    }

    /**
     * 104 Curated Destinations centered from Dindigul across Temples (42),
     * Tourism & Hill Stations (30), Airports (10), and Railway Stations (22).
     */
    val allDestinations: List<DirectoryDestination> = listOf(
        // ==================== TEMPLES (42) ====================
        mk("tour_palani", "பழனி முருகன் கோவில்", "Palani Murugan Temple", DestinationCategory.TEMPLES, 58, "1h 20m", "1ம 20நி", roundTripKm = 116, regionTag = "Dindigul", featuredPackageId = "tour_palani"),
        mk("dest_sabarimala", "சபரிமலை ஐயப்பன் கோவில்", "Sabarimala Temple", DestinationCategory.TEMPLES, 215, "5h 45m", "5ம 45நி", dropLocation = "Sabarimala (Pamba / Nilakkal)", isHill = true, days = 2, regionTag = "Kerala"),
        mk("dest_tirupati", "திருப்பதி ஏழுமலையான்", "Tirupati Balaji Temple", DestinationCategory.TEMPLES, 425, "7h 30m", "7ம 30நி", days = 2, regionTag = "Andhra Pradesh"),
        mk("tour_rameshwaram", "ராமேஸ்வரம் ராமநாதசுவாமி", "Rameshwaram Temple", DestinationCategory.TEMPLES, 235, "4h 30m", "4ம 30நி", roundTripKm = 470, days = 2, regionTag = "Ramanathapuram", featuredPackageId = "tour_rameshwaram"),
        mk("dest_madurai_meenakshi", "மதுரை மீனாட்சி அம்மன்", "Madurai Meenakshi Amman Temple", DestinationCategory.TEMPLES, 64, "1h 25m", "1ம 25நி", regionTag = "Madurai"),
        mk("dest_samayapuram", "சமயபுரம் மாரியம்மன்", "Samayapuram Mariamman Temple", DestinationCategory.TEMPLES, 112, "2h 10m", "2ம 10நி", regionTag = "Trichy"),
        mk("dest_melmaruvathur", "மேல்மருவத்தூர் ஆதிபராசக்தி", "Melmaruvathur Adhiparasakthi", DestinationCategory.TEMPLES, 332, "5h 45m", "5ம 45நி", days = 2, regionTag = "Chengalpattu"),
        mk("dest_tiruchendur", "திருச்செந்தூர் முருகன் கோவில்", "Tiruchendur Murugan Temple", DestinationCategory.TEMPLES, 228, "4h 20m", "4ம 20நி", days = 2, regionTag = "Thoothukudi"),
        mk("dest_thanjavur_big", "தஞ்சாவூர் பெரிய கோவில்", "Thanjavur Big Temple", DestinationCategory.TEMPLES, 152, "3h 05m", "3ம 05நி", regionTag = "Thanjavur"),
        mk("dest_tiruvannamalai", "திருவண்ணாமலை அண்ணாமலையார்", "Tiruvannamalai Arunachaleswarar", DestinationCategory.TEMPLES, 278, "5h 15m", "5ம 15நி", days = 2, regionTag = "Tiruvannamalai"),
        mk("dest_chidambaram", "சிதம்பரம் நடராஜர் கோவில்", "Chidambaram Natarajar Temple", DestinationCategory.TEMPLES, 245, "4h 40m", "4ம 40நி", days = 2, regionTag = "Cuddalore"),
        mk("dest_srirangam", "ஸ்ரீரங்கம் ரங்கநாதர் கோவில்", "Srirangam Ranganathaswamy", DestinationCategory.TEMPLES, 102, "2h 00m", "2ம 00நி", regionTag = "Trichy"),
        mk("dest_velankanni", "வேளாங்கண்ணி மாதா பேராலயம்", "Velankanni Basilica Church", DestinationCategory.TEMPLES, 238, "4h 45m", "4ம 45நி", days = 2, regionTag = "Nagapattinam"),
        mk("dest_nagore", "நாகூர் தர்கா ஷெரீப்", "Nagore Dargah Sharif", DestinationCategory.TEMPLES, 230, "4h 35m", "4ம 35நி", days = 2, regionTag = "Nagapattinam"),
        mk("dest_guruvayur", "குருவாயூர் கிருஷ்ணர் கோவில்", "Guruvayur Krishna Temple", DestinationCategory.TEMPLES, 242, "5h 20m", "5ம 20நி", days = 2, regionTag = "Kerala"),
        mk("dest_palamudhircholai", "பழமுதிர்சோலை முருகன்", "Palamudhircholai Murugan Temple", DestinationCategory.TEMPLES, 60, "1h 20m", "1ம 20நி", regionTag = "Madurai"),
        mk("dest_thiruparankundram", "திருப்பரங்குன்றம் முருகன்", "Thiruparankundram Murugan", DestinationCategory.TEMPLES, 70, "1h 30m", "1ம 30நி", regionTag = "Madurai"),
        mk("dest_alagar_kovil", "அழகர் கோவில் கள்ளழகர்", "Alagar Kovil (Madurai)", DestinationCategory.TEMPLES, 58, "1h 15m", "1ம 15நி", regionTag = "Madurai"),
        mk("dest_marudhamalai", "மருதமலை முருகன் கோவில்", "Marudhamalai Murugan Temple", DestinationCategory.TEMPLES, 168, "3h 30m", "3ம 30நி", regionTag = "Coimbatore"),
        mk("dest_isha_yoga", "ஈஷா யோகா ஆதியோகி", "Isha Yoga Center (Adiyogi)", DestinationCategory.TEMPLES, 182, "3h 50m", "3ம 50நி", regionTag = "Coimbatore"),
        mk("dest_kanchipuram", "காஞ்சிபுரம் காமாட்சி அம்மன்", "Kanchipuram Kamakshi Temple", DestinationCategory.TEMPLES, 372, "6h 25m", "6ம 25நி", days = 2, regionTag = "Kanchipuram"),
        mk("dest_swamimalai", "சுவாமிமலை முருகன் கோவில்", "Swamimalai Murugan Temple", DestinationCategory.TEMPLES, 182, "3h 40m", "3ம 40நி", regionTag = "Thanjavur"),
        mk("dest_thirunallar", "திருநள்ளாறு சனீஸ்வரர்", "Thirunallar Saneeswaran (Navagraha)", DestinationCategory.TEMPLES, 222, "4h 25m", "4ம 25நி", days = 2, regionTag = "Karaikal"),
        mk("dest_suryanar", "சூரியனார் கோவில் (நவக்கிரகம்)", "Suryanar Kovil (Navagraha)", DestinationCategory.TEMPLES, 204, "4h 05m", "4ம 05நி", regionTag = "Thanjavur"),
        mk("dest_vaidheeswaran", "வைத்தீஸ்வரன் கோவில் (நவக்கிரகம்)", "Vaidheeswaran Kovil (Navagraha)", DestinationCategory.TEMPLES, 234, "4h 35m", "4ம 35நி", days = 2, regionTag = "Mayiladuthurai"),
        mk("dest_kumbakonam", "கும்பகோணம் நவக்கிரக கோவில்கள்", "Kumbakonam Navagraha Circuit", DestinationCategory.TEMPLES, 190, "3h 50m", "3ம 50நி", regionTag = "Thanjavur"),
        mk("dest_pillaiyarpatti", "பிள்ளையார்பட்டி விநாயகர்", "Pillaiyarpatti Karpaga Vinayagar", DestinationCategory.TEMPLES, 98, "2h 05m", "2ம 05நி", regionTag = "Sivaganga"),
        mk("dest_srivilliputhur", "ஸ்ரீவில்லிபுத்தூர் ஆண்டாள்", "Srivilliputhur Andal Temple", DestinationCategory.TEMPLES, 126, "2h 35m", "2ம 35நி", regionTag = "Virudhunagar"),
        mk("dest_sankarankovil", "சங்கரன்கோவில் சங்கரநாராயணர்", "Sankarankovil Temple", DestinationCategory.TEMPLES, 172, "3h 25m", "3ம 25நி", regionTag = "Tenkasi"),
        mk("dest_kulasekarapattinam", "குலசேகரபட்டினம் முத்தாரம்மன்", "Kulasekarapattinam Mutharamman", DestinationCategory.TEMPLES, 240, "4h 35m", "4ம 35நி", days = 2, regionTag = "Thoothukudi"),
        mk("dest_bannari_amman", "பண்ணாரி அம்மன் கோவில்", "Bannari Amman Temple", DestinationCategory.TEMPLES, 208, "4h 20m", "4ம 20நி", regionTag = "Erode"),
        mk("dest_perur_pateeswarar", "பேரூர் பட்டீஸ்வரர் கோவில்", "Perur Pateeswarar Temple", DestinationCategory.TEMPLES, 162, "3h 20m", "3ம 20நி", regionTag = "Coimbatore"),
        mk("dest_chennimalai", "சென்னிமலை முருகன் கோவில்", "Chennimalai Murugan Temple", DestinationCategory.TEMPLES, 128, "2h 40m", "2ம 40நி", regionTag = "Erode"),
        mk("dest_tiruchengode", "திருச்செங்கோடு அர்த்தநாரீஸ்வரர்", "Tiruchengode Ardhanareeswarar", DestinationCategory.TEMPLES, 138, "2h 50m", "2ம 50நி", regionTag = "Namakkal"),
        mk("dest_namakkal_anjaneyar", "நாமக்கல் ஆஞ்சநேயர் கோவில்", "Namakkal Anjaneyar Temple", DestinationCategory.TEMPLES, 118, "2h 15m", "2ம 15நி", regionTag = "Namakkal"),
        mk("dest_rockfort_trichy", "திருச்சி உச்சிப் பிள்ளையார்", "Trichy Rockfort Ucchi Pillayar", DestinationCategory.TEMPLES, 98, "1h 55m", "1ம 55நி", regionTag = "Trichy"),
        mk("dest_thiruvanaikaval", "திருவானைக்காவல் ஜம்புகேஸ்வரர்", "Thiruvanaikaval Jambukeswarar", DestinationCategory.TEMPLES, 101, "2h 00m", "2ம 00நி", regionTag = "Trichy"),
        mk("dest_dindigul_abhirami", "திண்டுக்கல் அபிராமி அம்மன்", "Dindigul Abhirami Amman Temple", DestinationCategory.TEMPLES, 5, "15m", "15நி", regionTag = "Dindigul"),
        mk("dest_thadikombu", "தாடிக்கொம்பு பெருமாள் கோவில்", "Thadikombu Soundararaja Perumal", DestinationCategory.TEMPLES, 11, "22m", "22நி", regionTag = "Dindigul"),
        mk("dest_kurinji_andavar", "குறிஞ்சி ஆண்டவர் கோவில்", "Kurinji Andavar Temple (Kodaikanal)", DestinationCategory.TEMPLES, 98, "2h 50m", "2ம 50நி", isHill = true, regionTag = "Kodaikanal"),
        mk("dest_chottanikkara", "சோட்டாணிக்கரை பகவதி அம்மன்", "Chottanikkara Bhagavathy Temple", DestinationCategory.TEMPLES, 232, "5h 15m", "5ம 15நி", days = 2, regionTag = "Kerala"),
        mk("dest_vellore_golden", "வேலூர் ஸ்ரீபுரம் தங்க கோவில்", "Vellore Sripuram Golden Temple", DestinationCategory.TEMPLES, 355, "6h 10m", "6ம 10நி", days = 2, regionTag = "Vellore"),

        // ==================== TOURISM & HILL STATIONS (30) ====================
        mk("tour_kodaikanal", "கொடைக்கானல் மலை சுற்றுலா", "Kodaikanal Hill Station", DestinationCategory.TOURISM, 96, "2h 45m", "2ம 45நி", roundTripKm = 192, isHill = true, regionTag = "Dindigul Hills", featuredPackageId = "tour_kodaikanal"),
        mk("tour_munnar", "மூணாறு தேயிலை பள்ளத்தாக்கு", "Munnar Hill Station", DestinationCategory.TOURISM, 155, "4h 15m", "4ம 15நி", roundTripKm = 310, isHill = true, days = 2, regionTag = "Kerala Hills", featuredPackageId = "tour_munnar"),
        mk("dest_valparai", "வால்பாறை மலை சுற்றுலா", "Valparai Hill Station", DestinationCategory.TOURISM, 162, "4h 10m", "4ம 10நி", isHill = true, regionTag = "Coimbatore Hills"),
        mk("dest_ooty", "ஊட்டி (உதகமண்டலம்)", "Ooty (Udhagamandalam)", DestinationCategory.TOURISM, 238, "5h 30m", "5ம 30நி", isHill = true, days = 2, regionTag = "Nilgiris"),
        mk("dest_coonoor", "குன்னூர் சிம்ஸ் பார்க்", "Coonoor Hill Station", DestinationCategory.TOURISM, 220, "5h 00m", "5ம 00நி", isHill = true, days = 2, regionTag = "Nilgiris"),
        mk("dest_yercaud", "ஏற்காடு மலை வாசஸ்தலம்", "Yercaud Hill Station", DestinationCategory.TOURISM, 205, "4h 15m", "4ம 15நி", isHill = true, regionTag = "Salem"),
        mk("dest_courtallam", "குற்றாலம் நீர்வீழ்ச்சி", "Courtallam Waterfalls", DestinationCategory.TOURISM, 208, "4h 05m", "4ம 05நி", regionTag = "Tenkasi"),
        mk("dest_thekkady", "தேக்கடி பெரியாறு ஏரி", "Thekkady Periyar Wildlife", DestinationCategory.TOURISM, 142, "3h 35m", "3ம 35நி", isHill = true, regionTag = "Kerala"),
        mk("dest_vagamon", "வாகமன் பசுமை மலை", "Vagamon Meadows", DestinationCategory.TOURISM, 198, "4h 50m", "4ம 50நி", isHill = true, days = 2, regionTag = "Kerala"),
        mk("dest_kanyakumari", "கன்னியாகுமரி கடற்கரை", "Kanyakumari Vivekananda Rock", DestinationCategory.TOURISM, 305, "5h 15m", "5ம 15நி", days = 2, regionTag = "Kanyakumari"),
        mk("dest_dhanushkodi", "தனுஷ்கோடி கடற்கரை முனை", "Dhanushkodi Beach & Point", DestinationCategory.TOURISM, 254, "5h 05m", "5ம 05நி", days = 2, regionTag = "Ramanathapuram"),
        mk("dest_hogenakkal", "ஒகேனக்கல் நீர்வீழ்ச்சி", "Hogenakkal Falls", DestinationCategory.TOURISM, 256, "4h 55m", "4ம 55நி", days = 2, regionTag = "Dharmapuri"),
        mk("dest_aliyar_dam", "ஆழியாறு அணை & மங்கி அருவி", "Aliyar Dam & Monkey Falls", DestinationCategory.TOURISM, 118, "2h 40m", "2ம 40நி", regionTag = "Pollachi"),
        mk("dest_topslip", "டாப்சிலிப் ஆனைமலை சரணாலயம்", "Topslip Anamalai Tiger Reserve", DestinationCategory.TOURISM, 132, "3h 05m", "3ம 05நி", isHill = true, regionTag = "Pollachi"),
        mk("dest_sirumalai", "சிறுமலை பசுமை மலை", "Sirumalai Hill Station", DestinationCategory.TOURISM, 26, "55m", "55நி", isHill = true, regionTag = "Dindigul"),
        mk("dest_megamalai", "மேகமலை (ஹைவேவிஸ்)", "Megamalai Highwavys", DestinationCategory.TOURISM, 138, "3h 30m", "3ம 30நி", isHill = true, regionTag = "Theni"),
        mk("dest_suruli_falls", "சுருளி நீர்வீழ்ச்சி", "Suruli Waterfalls (Theni)", DestinationCategory.TOURISM, 122, "2h 45m", "2ம 45நி", regionTag = "Theni"),
        mk("dest_kumbakkarai", "கும்பக்கரை நீர்வீழ்ச்சி", "Kumbakkarai Falls", DestinationCategory.TOURISM, 62, "1h 25m", "1ம 25நி", regionTag = "Theni"),
        mk("dest_vaigai_dam", "வைகை அணை பூங்கா", "Vaigai Dam & Park", DestinationCategory.TOURISM, 68, "1h 30m", "1ம 30நி", regionTag = "Theni"),
        mk("dest_kolli_hills", "கொல்லிமலை 70 வளைவு", "Kolli Hills (Agaya Gangai)", DestinationCategory.TOURISM, 168, "3h 45m", "3ம 45நி", isHill = true, regionTag = "Namakkal"),
        mk("dest_panchalankurichi", "பாஞ்சாலங்குறிச்சி கோட்டை", "Panchalankurichi Fort", DestinationCategory.TOURISM, 185, "3h 25m", "3ம 25நி", regionTag = "Thoothukudi"),
        mk("dest_karaikudi", "காரைக்குடி செட்டிநாடு", "Karaikudi Chettinad Heritage", DestinationCategory.TOURISM, 112, "2h 20m", "2ம 20நி", regionTag = "Sivaganga"),
        mk("dest_puducherry", "புதுச்சேரி & ஆரோவில்", "Puducherry Beach & Auroville", DestinationCategory.TOURISM, 302, "5h 20m", "5ம 20நி", days = 2, regionTag = "Puducherry"),
        mk("dest_mahabalipuram", "மாமல்லபுரம் கடற்கரை கோவில்", "Mahabalipuram Shore Temple", DestinationCategory.TOURISM, 398, "6h 45m", "6ம 45நி", days = 2, regionTag = "Chengalpattu"),
        mk("dest_alleppey", "ஆலப்புழா படகு இல்லம்", "Alleppey Backwaters", DestinationCategory.TOURISM, 265, "6h 10m", "6ம 10நி", days = 2, regionTag = "Kerala"),
        mk("dest_athirappilly", "அதிரப்பள்ளி நீர்வீழ்ச்சி", "Athirappilly Waterfalls", DestinationCategory.TOURISM, 225, "5h 15m", "5ம 15நி", isHill = true, days = 2, regionTag = "Kerala"),
        mk("dest_papanasam", "பாபநாசம் அகஸ்தியர் அருவி", "Papanasam Agasthiyar Falls", DestinationCategory.TOURISM, 234, "4h 35m", "4ம 35நி", days = 2, regionTag = "Tirunelveli"),
        mk("dest_malaikottai", "திண்டுக்கல் மலைக்கோட்டை", "Dindigul Rock Fort (Malaikottai)", DestinationCategory.TOURISM, 4, "12m", "12நி", regionTag = "Dindigul"),
        mk("dest_berijam", "பேரிஜம் ஏரி (கொடைக்கானல்)", "Berijam Lake Eco Forest", DestinationCategory.TOURISM, 116, "3h 20m", "3ம 20நி", isHill = true, regionTag = "Kodaikanal"),
        mk("dest_poombarai", "பூம்பாறை & மன்னவனூர்", "Poombarai & Mannavanur Lake", DestinationCategory.TOURISM, 112, "3h 15m", "3ம 15நி", isHill = true, regionTag = "Kodaikanal"),

        // ==================== AIRPORTS (10) ====================
        mk("tour_madurai_airport", "மதுரை ஏர்போர்ட் (IXM)", "Madurai Airport (IXM)", DestinationCategory.AIRPORTS, 76, "1h 30m", "1ம 30நி", regionTag = "NH 44 Express", featuredPackageId = "tour_madurai_airport"),
        mk("dest_trichy_airport", "திருச்சி ஏர்போர்ட் (TRZ)", "Trichy International Airport (TRZ)", DestinationCategory.AIRPORTS, 102, "1h 55m", "1ம 55நி", regionTag = "NH 38 Express"),
        mk("dest_coimbatore_airport", "கோயம்புத்தூர் ஏர்போர்ட் (CJB)", "Coimbatore Airport (CJB)", DestinationCategory.AIRPORTS, 154, "3h 05m", "3ம 05நி", regionTag = "Coimbatore"),
        mk("dest_chennai_airport", "சென்னை ஏர்போர்ட் (MAA)", "Chennai International Airport (MAA)", DestinationCategory.AIRPORTS, 418, "6h 45m", "6ம 45நி", regionTag = "Chennai"),
        mk("dest_tuticorin_airport", "தூத்துக்குடி ஏர்போர்ட் (TCR)", "Tuticorin Airport (TCR)", DestinationCategory.AIRPORTS, 198, "3h 30m", "3ம 30நி", regionTag = "Thoothukudi"),
        mk("dest_bengaluru_airport", "பெங்களூரு ஏர்போர்ட் (BLR)", "Bengaluru Airport (BLR)", DestinationCategory.AIRPORTS, 386, "6h 40m", "6ம 40நி", regionTag = "Karnataka"),
        mk("dest_kochi_airport", "கொச்சி ஏர்போர்ட் (COK)", "Kochi International Airport (COK)", DestinationCategory.AIRPORTS, 245, "5h 25m", "5ம 25நி", regionTag = "Kerala"),
        mk("dest_salem_airport", "சேலம் ஏர்போர்ட் (SXV)", "Salem Airport (SXV)", DestinationCategory.AIRPORTS, 176, "3h 15m", "3ம 15நி", regionTag = "Salem"),
        mk("dest_trivandrum_airport", "திருவனந்தபுரம் ஏர்போர்ட் (TRV)", "Thiruvananthapuram Airport (TRV)", DestinationCategory.AIRPORTS, 332, "6h 25m", "6ம 25நி", regionTag = "Kerala"),
        mk("dest_puducherry_airport", "புதுச்சேரி ஏர்போர்ட் (PNY)", "Puducherry Airport (PNY)", DestinationCategory.AIRPORTS, 304, "5h 25m", "5ம 25நி", regionTag = "Puducherry"),

        // ==================== RAILWAY STATIONS (22) ====================
        mk("dest_dindigul_jn", "திண்டுக்கல் ஜங்ஷன் (DG)", "Dindigul Railway Junction (DG)", DestinationCategory.RAILWAY, 3, "10m", "10நி", regionTag = "Dindigul"),
        mk("dest_kodaikanal_road_jn", "கொடைக்கானல் ரோடு (KQN)", "Kodaikanal Road Railway Station", DestinationCategory.RAILWAY, 23, "35m", "35நி", regionTag = "Dindigul"),
        mk("dest_palani_rlwy", "பழனி ரயில்வே ஸ்டேஷன் (PLNI)", "Palani Railway Station (PLNI)", DestinationCategory.RAILWAY, 58, "1h 20m", "1ம 20நி", regionTag = "Dindigul"),
        mk("dest_madurai_jn", "மதுரை ஜங்ஷன் (MDU)", "Madurai Railway Junction (MDU)", DestinationCategory.RAILWAY, 64, "1h 20m", "1ம 20நி", regionTag = "Madurai"),
        mk("dest_trichy_jn", "திருச்சி ஜங்ஷன் (TPJ)", "Trichy Railway Junction (TPJ)", DestinationCategory.RAILWAY, 98, "1h 50m", "1ம 50நி", regionTag = "Trichy"),
        mk("dest_coimbatore_jn", "கோயம்புத்தூர் ஜங்ஷன் (CBE)", "Coimbatore Railway Junction (CBE)", DestinationCategory.RAILWAY, 156, "3h 15m", "3ம 15நி", regionTag = "Coimbatore"),
        mk("dest_salem_jn", "சேலம் ஜங்ஷன் (SA)", "Salem Railway Junction (SA)", DestinationCategory.RAILWAY, 164, "2h 55m", "2ம 55நி", regionTag = "Salem"),
        mk("dest_erode_jn", "ஈரோடு ஜங்ஷன் (ED)", "Erode Railway Junction (ED)", DestinationCategory.RAILWAY, 136, "2h 40m", "2ம 40நி", regionTag = "Erode"),
        mk("dest_karur_jn", "கரூர் ஜங்ஷன் (KRR)", "Karur Railway Junction (KRR)", DestinationCategory.RAILWAY, 74, "1h 25m", "1ம 25நி", regionTag = "Karur"),
        mk("dest_virudhunagar_jn", "விருதுநகர் ஜங்ஷன் (VPT)", "Virudhunagar Junction (VPT)", DestinationCategory.RAILWAY, 114, "2h 05m", "2ம 05நி", regionTag = "Virudhunagar"),
        mk("dest_tirunelveli_jn", "திருநெல்வேலி ஜங்ஷன் (TEN)", "Tirunelveli Junction (TEN)", DestinationCategory.RAILWAY, 220, "3h 45m", "3ம 45நி", regionTag = "Tirunelveli"),
        mk("dest_chennai_central", "சென்னை சென்ட்ரல் (MAS)", "Chennai Central Station (MAS)", DestinationCategory.RAILWAY, 432, "7h 05m", "7ம 05நி", regionTag = "Chennai"),
        mk("dest_chennai_egmore", "சென்னை எழும்பூர் (MS)", "Chennai Egmore Station (MS)", DestinationCategory.RAILWAY, 428, "7h 00m", "7ம 00நி", regionTag = "Chennai"),
        mk("dest_oddanchatram_rlwy", "ஒட்டன்சத்திரம் ஸ்டேஷன் (ODC)", "Oddanchatram Railway Station", DestinationCategory.RAILWAY, 30, "42m", "42நி", regionTag = "Dindigul"),
        mk("dest_pollachi_jn", "பொள்ளாச்சி ஜங்ஷன் (POY)", "Pollachi Railway Junction (POY)", DestinationCategory.RAILWAY, 122, "2h 35m", "2ம 35நி", regionTag = "Coimbatore"),
        mk("dest_udumalpet_rlwy", "உடுமலைப்பேட்டை (UDT)", "Udumalpet Railway Station (UDT)", DestinationCategory.RAILWAY, 92, "2h 00m", "2ம 00நி", regionTag = "Tiruppur"),
        mk("dest_thanjavur_jn", "தஞ்சாவூர் ஜங்ஷன் (TJ)", "Thanjavur Railway Junction (TJ)", DestinationCategory.RAILWAY, 152, "3h 05m", "3ம 05நி", regionTag = "Thanjavur"),
        mk("dest_nagercoil_jn", "நாகர்கோவில் ஜங்ஷன் (NCJ)", "Nagercoil Railway Junction (NCJ)", DestinationCategory.RAILWAY, 292, "4h 55m", "4ம 55நி", regionTag = "Kanyakumari"),
        mk("dest_rameshwaram_rlwy", "ராமேஸ்வரம் ஸ்டேஷன் (RMM)", "Rameshwaram Railway Station", DestinationCategory.RAILWAY, 235, "4h 30m", "4ம 30நி", regionTag = "Ramanathapuram"),
        mk("dest_manapparai_rlwy", "மணப்பாறை ஸ்டேஷன் (MPA)", "Manapparai Railway Station (MPA)", DestinationCategory.RAILWAY, 62, "1h 10m", "1ம 10நி", regionTag = "Trichy"),
        mk("dest_kovilpatti_rlwy", "கோவில்பட்டி ஸ்டேஷன் (CVP)", "Kovilpatti Railway Station (CVP)", DestinationCategory.RAILWAY, 162, "2h 50m", "2ம 50நி", regionTag = "Thoothukudi"),
        mk("dest_tuticorin_rlwy", "தூத்துக்குடி ஸ்டேஷன் (TN)", "Tuticorin Railway Station (TN)", DestinationCategory.RAILWAY, 212, "3h 45m", "3ம 45நி", regionTag = "Thoothukudi")
    )

    fun analyzeDestinationToll(
        dest: DirectoryDestination,
        category: VehicleSeatCategory,
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): RouteTollAnalysis {
        return TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = dest.dropLocation,
            routeMode = dest.routeMode,
            vehicleCategory = category,
            oneWayKmHint = dest.oneWayKm,
            config = tollgateConfig
        )
    }

    fun computeDestinationFare(
        dest: DirectoryDestination,
        category: VehicleSeatCategory,
        tariffs: List<TariffPlan>,
        featuredPackages: List<TourPackageDefinition> = emptyList(),
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): Long {
        val tollAddon = analyzeDestinationToll(dest, category, tollgateConfig).totalTollWithBufferInr.toLong()
        if (!dest.featuredPackageId.isNullOrBlank()) {
            val matchedPkg = featuredPackages.firstOrNull { it.id == dest.featuredPackageId }
            if (matchedPkg != null) {
                return TourAndTariffEngine.computeDynamicTourPackage(matchedPkg, category, tariffs).totalPackageFareInr + tollAddon
            }
        }

        val tariff = tariffs.firstOrNull { it.resolvedCategory() == category }
        val perKmRate = tariff?.outstationPerKmInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 25L
            VehicleSeatCategory.SEATER_7 -> 19L
            VehicleSeatCategory.SEATER_4 -> 14L
        }
        val localPerKmRate = tariff?.perKmRateInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 26L
            VehicleSeatCategory.SEATER_7 -> 20L
            VehicleSeatCategory.SEATER_4 -> 15L
        }
        val baseFare = tariff?.baseFareInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 850L
            VehicleSeatCategory.SEATER_7 -> 400L
            VehicleSeatCategory.SEATER_4 -> 250L
        }
        val baseKm = (tariff?.baseKmIncluded ?: 4L).toInt()
        val dailyBatta = tariff?.driverBattaInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 700L
            VehicleSeatCategory.SEATER_7 -> 500L
            VehicleSeatCategory.SEATER_4 -> 400L
        }
        val hillUnit = TourAndTariffEngine.extractHillChargeInr(tariff)
        val airportFlat = tariff?.airportFlatFareInr ?: when (category) {
            VehicleSeatCategory.SEATER_12_PLUS -> 3800L
            VehicleSeatCategory.SEATER_7 -> 2350L
            VehicleSeatCategory.SEATER_4 -> 1650L
        }

        if (dest.category == DestinationCategory.AIRPORTS) {
            val raw = baseFare + dest.oneWayKm.toLong() * perKmRate
            return max(airportFlat, (raw / 10.0).roundToLong() * 10L) + tollAddon
        }

        if (dest.category == DestinationCategory.RAILWAY) {
            if (dest.oneWayKm <= baseKm) {
                return (baseFare / 10.0).roundToLong() * 10L + tollAddon
            }
            val rate = if (dest.oneWayKm <= 35) localPerKmRate else perKmRate
            val extraKm = max(0, dest.oneWayKm - baseKm).toLong()
            return ((baseFare + extraKm * rate) / 10.0).roundToLong() * 10L + tollAddon
        }

        val kmCharge = dest.roundTripKm.toLong() * perKmRate
        val battaTotal = dailyBatta * max(1, dest.days).toLong()
        val hillTotal = if (dest.isHill) hillUnit * max(1, dest.days).toLong() else 0L
        return ((baseFare + kmCharge + battaTotal + hillTotal) / 10.0).roundToLong() * 10L + tollAddon
    }

    fun computeQuickTileFare(
        tile: QuickDestinationTile,
        tariffs: List<TariffPlan>,
        tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
    ): Long {
        if (tile.isMoreTile) return 0L
        return computeDestinationFare(
            dest = DirectoryDestination(
                id = tile.id,
                nameTa = tile.titleTa,
                nameEn = tile.titleEn,
                dropLocation = tile.dropLocation,
                category = tile.category,
                oneWayKm = tile.oneWayKm,
                roundTripKm = tile.roundTripKm,
                durationEn = tile.durationEn,
                durationTa = tile.durationTa,
                days = tile.days,
                isHill = tile.isHill,
                tripType = tile.tripType,
                routeMode = tile.routeMode,
                regionTag = "Dindigul"
            ),
            category = VehicleSeatCategory.SEATER_4,
            tariffs = tariffs,
            tollgateConfig = tollgateConfig
        )
    }
}
