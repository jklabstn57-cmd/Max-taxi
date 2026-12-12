package com.example.data.seed

import com.example.data.model.BookingStatus
import com.example.data.model.FleetCategory
import com.example.data.model.FleetTier
import com.example.data.model.TripType
import com.example.data.model.UserRole
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.google.firebase.firestore.FieldValue

object DindigulSeedData {

    const val PHASE1_TRIAL_WORKSPACE_ID = "maxtrack_dgl_phase1_trial_9f29afcc"

    fun defaultFleetExpansionPayload(workspaceId: String = PHASE1_TRIAL_WORKSPACE_ID): Map<String, Any> = mapOf(
        "workspaceId" to workspaceId,
        "ownFleetEnabled" to true,
        "partnerFleetEnabled" to false,
        "independentFleetEnabled" to false,
        "unlimitedBookingsEnabled" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun defaultProfilePayloads(workspaceId: String = PHASE1_TRIAL_WORKSPACE_ID): List<Pair<String, Map<String, Any>>> = listOf(
        UserRole.CUSTOMER.docId to mapOf(
            "workspaceId" to workspaceId,
            "role" to UserRole.CUSTOMER.name,
            "fullName" to "Dindigul Passenger",
            "phone" to "", // Collected at booking stage, not at launch
            "email" to "",
            "addressOrBranch" to "Dindigul, Tamil Nadu",
            "badgeOrLicense" to "Standard Rider",
            "assignedVehicleReg" to "",
            "photoUri" to "",
            "notes" to "Phone number is collected during cab booking.",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        UserRole.DRIVER.docId to mapOf(
            "workspaceId" to workspaceId,
            "role" to UserRole.DRIVER.name,
            "fullName" to "Muruganandam R",
            "phone" to "9842145002",
            "email" to "driver.tn57@maxtrackdindigul.in",
            "addressOrBranch" to "Dindigul Bus Stand Bay",
            "badgeOrLicense" to "TN57-20190048215 (Commercial Badge)",
            "assignedVehicleReg" to "TN 57 AC 7824",
            "photoUri" to "",
            "notes" to "Primary Trial Driver • Android GPS enabled",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        UserRole.MANAGER.docId to mapOf(
            "workspaceId" to workspaceId,
            "role" to UserRole.MANAGER.name,
            "fullName" to "Operations Manager",
            "phone" to "7094888777",
            "email" to "dispatch@maxtrackdindigul.in",
            "addressOrBranch" to "Palani Road Dispatch HQ, Dindigul",
            "badgeOrLicense" to "MGR-DGL-01",
            "assignedVehicleReg" to "20 TN57 Vehicles",
            "photoUri" to "",
            "notes" to "24x7 Dispatch, Allocation & Live Monitoring",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        UserRole.OWNER.docId to mapOf(
            "workspaceId" to workspaceId,
            "role" to UserRole.OWNER.name,
            "fullName" to "Max Track Proprietor",
            "phone" to "0451-2 888 777",
            "email" to "owner@maxtrackdindigul.in",
            "addressOrBranch" to "MAX TRACK HQ, Palani Main Rd, Dindigul",
            "badgeOrLicense" to "OWNER-MASTER-CONTROL",
            "assignedVehicleReg" to "All Fleet Tiers",
            "photoUri" to "",
            "notes" to "Master Remote Control • Tariffs, Accounts & Expansion",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun defaultTariffPayloads(workspaceId: String = PHASE1_TRIAL_WORKSPACE_ID): List<Pair<String, Map<String, Any>>> = listOf(
        "tariff_seater_4" to mapOf(
            "workspaceId" to workspaceId,
            "category" to VehicleSeatCategory.SEATER_4.name,
            "title" to "4 Seater • Prime Sedan",
            "subtitle" to "Maruti Dzire, Toyota Etios, Hyundai Aura • AC Comfort",
            "baseFareInr" to 250L,
            "baseKmIncluded" to 5L,
            "perKmRateInr" to 16L,
            "outstationPerKmInr" to 14L,
            "driverBattaInr" to 400L,
            "waitingChargePerHourInr" to 120L,
            "airportFlatFareInr" to 1650L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "tariff_seater_7" to mapOf(
            "workspaceId" to workspaceId,
            "category" to VehicleSeatCategory.SEATER_7.name,
            "title" to "7 Seater • Executive SUV",
            "subtitle" to "Toyota Innova Crysta, Maruti Ertiga, Kia Carens • AC",
            "baseFareInr" to 400L,
            "baseKmIncluded" to 5L,
            "perKmRateInr" to 21L,
            "outstationPerKmInr" to 19L,
            "driverBattaInr" to 500L,
            "waitingChargePerHourInr" to 160L,
            "airportFlatFareInr" to 2350L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "tariff_seater_12_plus" to mapOf(
            "workspaceId" to workspaceId,
            "category" to VehicleSeatCategory.SEATER_12_PLUS.name,
            "title" to "12+ Seater • Tempo Traveller",
            "subtitle" to "Force Tempo Traveller 12/14/17 Seater • Pushback AC",
            "baseFareInr" to 850L,
            "baseKmIncluded" to 10L,
            "perKmRateInr" to 28L,
            "outstationPerKmInr" to 25L,
            "driverBattaInr" to 700L,
            "waitingChargePerHourInr" to 250L,
            "airportFlatFareInr" to 3800L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    private data class VehicleSeed(
        val id: String,
        val reg: String,
        val model: String,
        val category: FleetCategory,
        val seats: Long,
        val driver: String,
        val mobile: String,
        val license: String,
        val status: VehicleAvailability,
        val onDuty: Boolean,
        val tripRef: String,
        val location: String,
        val lat: Double,
        val lng: Double,
        val route: String,
        val insExp: String,
        val permitExp: String,
        val fcExp: String,
        val serviceDue: String,
        val alert: Boolean,
        val trips: Long,
        val revenue: Long
    )

    fun defaultVehiclePayloads(workspaceId: String = PHASE1_TRIAL_WORKSPACE_ID): List<Pair<String, Map<String, Any>>> {
        // NOTE: gpsActive is false and speedKmh is 0 until genuine Android GPS hardware streams live updates.
        val seeds = listOf(
            VehicleSeed("veh_tn57_01", "TN 57 AB 4501", "Maruti Dzire Tour S", FleetCategory.SEDAN, 4, "Senthil Kumar", "9842145001", "TN57-20180011201", VehicleAvailability.ON_TRIP, true, "MT-DGL-9012", "Palani Road Corridor (Depot)", 10.3785, 77.9410, "SH 35 Palani Road", "18 Oct 2027", "22 Nov 2027", "15 Sep 2027", "15 Jan 2027", false, 148, 214500),
            VehicleSeed("veh_tn57_02", "TN 57 AC 7824", "Toyota Etios G", FleetCategory.SEDAN, 4, "Muruganandam R", "9842145002", "TN57-20190048215", VehicleAvailability.AVAILABLE, true, "", "Dindigul Bus Stand", 10.3624, 77.9752, "Town Center Stand", "05 Dec 2027", "19 Jan 2028", "10 Oct 2027", "28 Dec 2026", true, 182, 268400),
            VehicleSeed("veh_tn57_03", "TN 57 AD 3319", "Hyundai Aura SX", FleetCategory.SEDAN, 4, "Karthikeyan P", "9842145003", "TN57-20200033410", VehicleAvailability.AVAILABLE, true, "", "Dindigul Railway Junction", 10.3549, 77.9835, "Station Road Bay", "14 Jul 2027", "11 Aug 2027", "30 Jun 2027", "20 Feb 2027", false, 129, 189200),
            VehicleSeed("veh_tn57_04", "TN 57 AE 6190", "Maruti Dzire VXi", FleetCategory.SEDAN, 4, "Vigneshwaran S", "9842145004", "TN57-20210019288", VehicleAvailability.AVAILABLE, true, "", "Rockfort West Gate", 10.3608, 77.9616, "Malaikottai Loop", "02 Sep 2027", "25 Oct 2027", "09 Aug 2027", "18 Mar 2027", false, 114, 165800),
            VehicleSeed("veh_tn57_05", "TN 57 AF 2048", "Honda Amaze VX", FleetCategory.SEDAN, 4, "Prabakaran M", "9842145005", "TN57-20170091844", VehicleAvailability.AVAILABLE, true, "", "Gandhigram Stand", 10.2920, 77.9420, "NH 44 Madurai Express", "21 Nov 2027", "12 Dec 2027", "14 Oct 2027", "04 Feb 2027", false, 161, 241000),
            VehicleSeed("veh_tn57_06", "TN 57 AG 9102", "Tata Tigor XZ+", FleetCategory.SEDAN, 4, "Aravindraj K", "9842145006", "TN57-20220055102", VehicleAvailability.AVAILABLE, true, "", "Dindigul Collectorate", 10.3471, 77.9598, "Velunatchiyar Road", "16 Jan 2028", "08 Feb 2028", "28 Nov 2027", "22 Jan 2027", false, 95, 134900),
            VehicleSeed("veh_tn57_07", "TN 57 AH 5587", "Maruti Dzire Tour S", FleetCategory.SEDAN, 4, "Saravanan V", "9842145007", "TN57-20160044912", VehicleAvailability.MAINTENANCE, false, "", "Siluvathur Service Bay", 10.3880, 78.0050, "Trichy Road Service Hub", "19 Dec 2026", "04 Jan 2027", "15 Dec 2026", "OVERDUE • 40K Service", true, 210, 312000),
            VehicleSeed("veh_tn57_08", "TN 57 AJ 4412", "Toyota Etios VD", FleetCategory.SEDAN, 4, "Balamurugan T", "9842145008", "TN57-20190081234", VehicleAvailability.AVAILABLE, true, "", "PSNA College Gate", 10.4190, 77.9050, "Kothandaraman Nagar", "27 Aug 2027", "19 Sep 2027", "12 Jul 2027", "14 Feb 2027", false, 138, 204600),
            VehicleSeed("veh_tn57_09", "TN 57 AK 8801", "Toyota Innova Crysta", FleetCategory.SUV_INNOVA, 7, "Selvakumar N", "9842145009", "TN57-20150072911", VehicleAvailability.AVAILABLE, true, "", "Batlagundu Stand", 10.2450, 77.8450, "Kodai Foothills Route", "11 Nov 2027", "30 Dec 2027", "21 Oct 2027", "09 Mar 2027", false, 194, 486500),
            VehicleSeed("veh_tn57_10", "TN 57 AL 7742", "Toyota Innova Hycross", FleetCategory.SUV_INNOVA, 7, "Dinesh Kumar G", "9842145010", "TN57-20200066120", VehicleAvailability.AVAILABLE, true, "", "Dindigul New Bus Stand", 10.3655, 77.9775, "Palani Road Hub", "04 Jan 2028", "18 Feb 2028", "12 Dec 2027", "25 Mar 2027", false, 152, 412800),
            VehicleSeed("veh_tn57_11", "TN 57 AM 6320", "Maruti Ertiga ZXi+", FleetCategory.SUV_INNOVA, 7, "Manikandan R", "9842145011", "TN57-20180054829", VehicleAvailability.AVAILABLE, true, "", "Trichy Bypass Junction", 10.3910, 78.0210, "NH 83 Trichy Corridor", "29 Jul 2027", "14 Sep 2027", "05 Aug 2027", "19 Dec 2026", true, 167, 329400),
            VehicleSeed("veh_tn57_12", "TN 57 AN 1954", "Toyota Innova Crysta", FleetCategory.SUV_INNOVA, 7, "Ramesh Babu P", "9842145012", "TN57-20170039011", VehicleAvailability.AVAILABLE, true, "", "Natham Road Circle", 10.3695, 78.0120, "SH 35 East Natham", "15 Oct 2027", "28 Nov 2027", "09 Sep 2027", "03 Feb 2027", false, 176, 445000),
            VehicleSeed("veh_tn57_13", "TN 57 AP 5019", "Kia Carens Prestige", FleetCategory.SUV_INNOVA, 7, "Sathishkumar J", "9842145013", "TN57-20210077210", VehicleAvailability.AVAILABLE, true, "", "Oddanchatram Bypass", 10.4480, 77.8100, "Palani Express Way", "23 Sep 2027", "16 Nov 2027", "04 Oct 2027", "28 Feb 2027", false, 118, 289000),
            VehicleSeed("veh_tn57_14", "TN 57 AQ 3678", "Mahindra Marazzo M6", FleetCategory.SUV_INNOVA, 7, "Rajeshwaran C", "9842145014", "TN57-20180021908", VehicleAvailability.OFFLINE, false, "", "Begambur Depot", 10.3515, 77.9680, "Night Shift Rest", "08 Jun 2027", "20 Jul 2027", "11 May 2027", "16 Jan 2027", false, 142, 318200),
            VehicleSeed("veh_tn57_15", "TN 57 AR 9245", "Toyota Innova Crysta", FleetCategory.SUV_INNOVA, 7, "Gopinath M", "9842145015", "TN57-20160088142", VehicleAvailability.AVAILABLE, true, "", "Madurai Road Four-Way", 10.3350, 77.9690, "NH 44 South Gate", "30 Nov 2027", "14 Jan 2028", "18 Oct 2027", "12 Mar 2027", false, 205, 524000),
            VehicleSeed("veh_tn57_16", "TN 57 AS 1408", "Force Tempo Traveller 14S", FleetCategory.TEMPO_TRAVELLER, 14, "Muthukumar S", "9842145016", "TN57-20150041299", VehicleAvailability.AVAILABLE, true, "", "Max Track Main Yard", 10.3712, 77.9715, "Palani Road Yard", "12 Dec 2027", "24 Jan 2028", "08 Nov 2027", "21 Jan 2027", false, 89, 396000),
            VehicleSeed("veh_tn57_17", "TN 57 AT 8032", "Force Tempo Traveller 17S", FleetCategory.TEMPO_TRAVELLER, 17, "Thirumurugan A", "9842145017", "TN57-20140062811", VehicleAvailability.AVAILABLE, true, "", "Max Track Main Yard", 10.3705, 77.9722, "Kodaikanal Tour Bay", "19 Aug 2027", "05 Oct 2027", "27 Jul 2027", "07 Feb 2027", false, 104, 498500),
            VehicleSeed("veh_tn57_18", "TN 57 AU 2765", "Force Urbania 13S", FleetCategory.TEMPO_TRAVELLER, 13, "Palaniappan K", "9842145018", "TN57-20220030918", VehicleAvailability.AVAILABLE, true, "", "Dindigul Bus Stand Annex", 10.3638, 77.9790, "Town Center Bay 2", "09 Feb 2028", "15 Mar 2028", "22 Jan 2028", "18 Mar 2027", false, 64, 342000),
            VehicleSeed("veh_tn57_19", "TN 57 AV 6591", "Force Tempo Traveller 12S", FleetCategory.TEMPO_TRAVELLER, 12, "Anandhakumar R", "9842145019", "TN57-20170055301", VehicleAvailability.AVAILABLE, true, "", "Karur Road Checkpost", 10.4050, 77.9730, "NH 44 North Corridor", "28 Dec 2026", "12 Jan 2027", "05 Jan 2027", "Due in 400 km", true, 121, 462000),
            VehicleSeed("veh_tn57_20", "TN 57 AW 9920", "Force Tempo Traveller 16S", FleetCategory.TEMPO_TRAVELLER, 16, "Vijayakumar D", "9842145020", "TN57-20160099012", VehicleAvailability.OFFLINE, false, "", "Max Track Main Yard", 10.3718, 77.9708, "Standby Tour Fleet", "17 Nov 2027", "29 Dec 2027", "14 Oct 2027", "26 Feb 2027", false, 78, 358000)
        )

        return seeds.map { v ->
            v.id to mapOf(
                "workspaceId" to workspaceId,
                "regNumber" to v.reg,
                "modelName" to v.model,
                "category" to v.category.name,
                "fleetTier" to FleetTier.OWN.name,
                "seatCapacity" to v.seats,
                "driverName" to v.driver,
                "driverMobile" to v.mobile,
                "driverLicense" to v.license,
                "availabilityStatus" to v.status.name,
                "onDuty" to v.onDuty,
                "currentTripRef" to v.tripRef,
                "currentLocationName" to v.location,
                "latitude" to v.lat,
                "longitude" to v.lng,
                "speedKmh" to 0L,
                "routeName" to v.route,
                "gpsActive" to false,
                "gpsLastUpdatedMillis" to 0L,
                "insuranceExpiry" to v.insExp,
                "permitExpiry" to v.permitExp,
                "fitnessExpiry" to v.fcExp,
                "nextServiceDue" to v.serviceDue,
                "serviceAlert" to v.alert,
                "totalTripsCount" to v.trips,
                "totalRevenueInr" to v.revenue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    }

    fun defaultBookingPayloads(workspaceId: String = PHASE1_TRIAL_WORKSPACE_ID): List<Pair<String, Map<String, Any>>> {
        val today = currentEpochDay()
        return listOf(
            "bk_trial_active_1" to mapOf(
                "workspaceId" to workspaceId,
                "bookingRef" to "MT-DGL-9012",
                "customerName" to "Arun Prakash",
                "customerMobile" to "9842188210",
                "pickupLocation" to "Dindigul Bus Stand",
                "dropLocation" to "Palani Murugan Temple",
                "tripType" to TripType.OUTSTATION.name,
                "journeyDate" to "12 Dec 2026",
                "journeyDateEpochDay" to today,
                "pickupTime" to "09:15 AM",
                "passengerCount" to 3L,
                "vehicleCategory" to VehicleSeatCategory.SEATER_4.name,
                "status" to BookingStatus.ACTIVE.name,
                "assignedVehicleId" to "veh_tn57_01",
                "assignedVehicleReg" to "TN 57 AB 4501",
                "assignedDriverName" to "Senthil Kumar",
                "assignedDriverMobile" to "9842145001",
                "estimatedDistanceKm" to 58.0,
                "estimatedFareInr" to 1240L,
                "finalFareInr" to 0L,
                "etaMinutes" to 22L,
                "progressPercent" to 45L,
                "notes" to "AC required, temple hill drop",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "bk_trial_pending_2" to mapOf(
                "workspaceId" to workspaceId,
                "bookingRef" to "MT-DGL-9024",
                "customerName" to "Meenakshi Sundaram",
                "customerMobile" to "9789451120",
                "pickupLocation" to "Dindigul Railway Junction",
                "dropLocation" to "Madurai Airport (IXM)",
                "tripType" to TripType.AIRPORT.name,
                "journeyDate" to "12 Dec 2026",
                "journeyDateEpochDay" to today,
                "pickupTime" to "02:30 PM",
                "passengerCount" to 5L,
                "vehicleCategory" to VehicleSeatCategory.SEATER_7.name,
                "status" to BookingStatus.PENDING.name,
                "assignedVehicleId" to "",
                "assignedVehicleReg" to "",
                "assignedDriverName" to "",
                "assignedDriverMobile" to "",
                "estimatedDistanceKm" to 76.0,
                "estimatedFareInr" to 2350L,
                "finalFareInr" to 0L,
                "etaMinutes" to 15L,
                "progressPercent" to 0L,
                "notes" to "IndiGo 6E-418 evening departure, 3 bags",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "bk_trial_completed_3" to mapOf(
                "workspaceId" to workspaceId,
                "bookingRef" to "MT-DGL-8988",
                "customerName" to "Dr. Lakshmi Narayanan",
                "customerMobile" to "9443210987",
                "pickupLocation" to "Gandhigram University",
                "dropLocation" to "Dindigul Collectorate",
                "tripType" to TripType.LOCAL.name,
                "journeyDate" to "11 Dec 2026",
                "journeyDateEpochDay" to (today - 1L),
                "pickupTime" to "10:00 AM",
                "passengerCount" to 2L,
                "vehicleCategory" to VehicleSeatCategory.SEATER_4.name,
                "status" to BookingStatus.COMPLETED.name,
                "assignedVehicleId" to "veh_tn57_03",
                "assignedVehicleReg" to "TN 57 AD 3319",
                "assignedDriverName" to "Karthikeyan P",
                "assignedDriverMobile" to "9842145003",
                "estimatedDistanceKm" to 14.5,
                "estimatedFareInr" to 402L,
                "finalFareInr" to 420L,
                "etaMinutes" to 0L,
                "progressPercent" to 100L,
                "notes" to "Official conference transfer",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }
}
