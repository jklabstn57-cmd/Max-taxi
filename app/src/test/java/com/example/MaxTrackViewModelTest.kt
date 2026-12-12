package com.example

import com.example.data.MaxTrackDataSource
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.UserProfileRecord
import com.example.data.model.UserRole
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.i18n.AppLanguage
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MaxTrackViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeMaxTrackDataSource : MaxTrackDataSource {
    var failNextWriteWith: Throwable? = null

    val bookingsFlow = MutableStateFlow<List<Booking>>(
        listOf(
            Booking(
                id = "bk_seed_1",
                workspaceId = "trial",
                bookingRef = "MT-DGL-9012",
                customerName = "Arun Prakash",
                customerMobile = "9842188210",
                pickupLocation = "Dindigul Bus Stand",
                dropLocation = "Palani Murugan Temple",
                tripType = TripType.OUTSTATION.name,
                journeyDate = "12 Dec 2026",
                journeyDateEpochDay = currentEpochDay(),
                pickupTime = "09:15 AM",
                passengerCount = 3L,
                vehicleCategory = VehicleSeatCategory.SEATER_4.name,
                status = BookingStatus.ACTIVE.name,
                assignedVehicleId = "veh_tn57_01",
                assignedVehicleReg = "TN 57 AB 4501",
                assignedDriverName = "Senthil Kumar",
                assignedDriverMobile = "9842145001",
                estimatedDistanceKm = 58.0,
                estimatedFareInr = 1240L
            )
        )
    )

    val vehiclesFlow = MutableStateFlow<List<FleetVehicle>>(
        (1..20).map { i ->
            val num = i.toString().padStart(2, '0')
            FleetVehicle(
                id = "veh_tn57_$num",
                workspaceId = "trial",
                regNumber = "TN 57 AB 45$num",
                modelName = if (i <= 8) "Maruti Dzire" else if (i <= 15) "Toyota Innova" else "Tempo Traveller",
                category = if (i <= 8) FleetCategory.SEDAN.name else if (i <= 15) FleetCategory.SUV_INNOVA.name else FleetCategory.TEMPO_TRAVELLER.name,
                fleetTier = FleetTier.OWN.name,
                seatCapacity = if (i <= 8) 4L else if (i <= 15) 7L else 14L,
                driverName = "Driver $i",
                driverMobile = "98421450$num",
                driverLicense = "TN57-202000$num",
                availabilityStatus = if (i == 1) VehicleAvailability.ON_TRIP.name else VehicleAvailability.AVAILABLE.name,
                onDuty = i != 14 && i != 20,
                currentTripRef = if (i == 1) "MT-DGL-9012" else "",
                gpsActive = false,
                speedKmh = 0L
            )
        }
    )

    val tariffsFlow = MutableStateFlow<List<TariffPlan>>(
        listOf(
            TariffPlan(id = "t4", category = VehicleSeatCategory.SEATER_4.name, title = "4 Seater", baseFareInr = 250L, baseKmIncluded = 5L, perKmRateInr = 16L, outstationPerKmInr = 14L, driverBattaInr = 400L, airportFlatFareInr = 1650L),
            TariffPlan(id = "t7", category = VehicleSeatCategory.SEATER_7.name, title = "7 Seater", baseFareInr = 400L, baseKmIncluded = 5L, perKmRateInr = 21L, outstationPerKmInr = 19L, driverBattaInr = 500L, airportFlatFareInr = 2350L),
            TariffPlan(id = "t12", category = VehicleSeatCategory.SEATER_12_PLUS.name, title = "12+ Seater", baseFareInr = 850L, baseKmIncluded = 10L, perKmRateInr = 28L, outstationPerKmInr = 25L, driverBattaInr = 700L, airportFlatFareInr = 3800L)
        )
    )

    val profilesFlow = MutableStateFlow<List<UserProfileRecord>>(
        listOf(
            UserProfileRecord(id = UserRole.CUSTOMER.docId, role = UserRole.CUSTOMER.name, fullName = "Dindigul Passenger", phone = ""),
            UserProfileRecord(id = UserRole.DRIVER.docId, role = UserRole.DRIVER.name, fullName = "Muruganandam R", phone = "9842145002"),
            UserProfileRecord(id = UserRole.MANAGER.docId, role = UserRole.MANAGER.name, fullName = "Operations Manager", phone = "7094888777"),
            UserProfileRecord(id = UserRole.OWNER.docId, role = UserRole.OWNER.name, fullName = "Max Track Proprietor", phone = "0451-2 888 777")
        )
    )

    val expansionFlow = MutableStateFlow(
        FleetExpansionConfig(
            ownFleetEnabled = true,
            partnerFleetEnabled = false,
            independentFleetEnabled = false,
            unlimitedBookingsEnabled = true
        )
    )

    private var seq = 100

    private fun checkFail(): Throwable? {
        val err = failNextWriteWith
        failNextWriteWith = null
        return err
    }

    override suspend fun ensureSeedDataInitialized(): Result<Unit> = Result.success(Unit)
    override fun observeBookings(): Flow<List<Booking>> = bookingsFlow
    override fun observeVehicles(): Flow<List<FleetVehicle>> = vehiclesFlow
    override fun observeTariffs(): Flow<List<TariffPlan>> = tariffsFlow
    override fun observeProfiles(): Flow<List<UserProfileRecord>> = profilesFlow
    override fun observeFleetExpansionConfig(): Flow<FleetExpansionConfig> = expansionFlow

    override suspend fun createBooking(
        customerName: String,
        customerMobile: String,
        pickupLocation: String,
        dropLocation: String,
        tripType: TripType,
        journeyDate: String,
        journeyDateEpochDay: Long,
        pickupTime: String,
        passengerCount: Long,
        vehicleCategory: VehicleSeatCategory,
        estimatedDistanceKm: Double,
        estimatedFareInr: Long,
        notes: String
    ): Result<String> {
        checkFail()?.let { return Result.failure(it) }
        seq++
        val ref = "MT-DGL-$seq"
        val created = Booking(
            id = "bk_$seq",
            workspaceId = "trial",
            bookingRef = ref,
            customerName = customerName,
            customerMobile = customerMobile,
            pickupLocation = pickupLocation,
            dropLocation = dropLocation,
            tripType = tripType.name,
            journeyDate = journeyDate,
            journeyDateEpochDay = journeyDateEpochDay,
            pickupTime = pickupTime,
            passengerCount = passengerCount,
            vehicleCategory = vehicleCategory.name,
            status = BookingStatus.PENDING.name,
            estimatedDistanceKm = estimatedDistanceKm,
            estimatedFareInr = estimatedFareInr,
            notes = notes
        )
        bookingsFlow.value = listOf(created) + bookingsFlow.value
        return Result.success(ref)
    }

    override suspend fun assignBookingToVehicle(booking: Booking, vehicle: FleetVehicle): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == booking.id) it.copy(
                status = BookingStatus.ASSIGNED.name,
                assignedVehicleId = vehicle.id,
                assignedVehicleReg = vehicle.regNumber,
                assignedDriverName = vehicle.driverName,
                assignedDriverMobile = vehicle.driverMobile
            ) else it
        }
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicle.id) it.copy(
                availabilityStatus = VehicleAvailability.ON_TRIP.name,
                currentTripRef = booking.bookingRef
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun startTrip(booking: Booking): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == booking.id) it.copy(status = BookingStatus.ACTIVE.name, progressPercent = 15L) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateActiveTripProgress(booking: Booking, progressPercent: Long, etaMinutes: Long): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == booking.id) it.copy(progressPercent = progressPercent, etaMinutes = etaMinutes) else it
        }
        return Result.success(Unit)
    }

    override suspend fun completeTrip(booking: Booking, vehicle: FleetVehicle?, finalFareInr: Long): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == booking.id) it.copy(status = BookingStatus.COMPLETED.name, finalFareInr = finalFareInr, progressPercent = 100L) else it
        }
        if (vehicle != null) {
            vehiclesFlow.value = vehiclesFlow.value.map {
                if (it.id == vehicle.id) it.copy(
                    availabilityStatus = VehicleAvailability.AVAILABLE.name,
                    currentTripRef = "",
                    totalTripsCount = it.totalTripsCount + 1L,
                    totalRevenueInr = it.totalRevenueInr + finalFareInr
                ) else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun cancelBooking(booking: Booking, assignedVehicle: FleetVehicle?, reason: String): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        bookingsFlow.value = bookingsFlow.value.map {
            if (it.id == booking.id) it.copy(status = BookingStatus.CANCELLED.name, notes = reason) else it
        }
        if (assignedVehicle != null) {
            vehiclesFlow.value = vehiclesFlow.value.map {
                if (it.id == assignedVehicle.id) it.copy(availabilityStatus = VehicleAvailability.AVAILABLE.name, currentTripRef = "") else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleVehicleDuty(vehicle: FleetVehicle, onDuty: Boolean): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicle.id) it.copy(
                onDuty = onDuty,
                availabilityStatus = if (onDuty) VehicleAvailability.AVAILABLE.name else VehicleAvailability.OFFLINE.name
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun addVehicle(
        regNumber: String,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String
    ): Result<String> {
        checkFail()?.let { return Result.failure(it) }
        seq++
        val id = "veh_new_$seq"
        vehiclesFlow.value = vehiclesFlow.value + FleetVehicle(
            id = id,
            regNumber = regNumber.uppercase(),
            modelName = modelName,
            category = category.name,
            fleetTier = fleetTier.name,
            seatCapacity = seatCapacity,
            driverName = driverName,
            driverMobile = driverMobile,
            driverLicense = driverLicense,
            availabilityStatus = VehicleAvailability.AVAILABLE.name,
            onDuty = true,
            gpsActive = false
        )
        return Result.success(id)
    }

    override suspend fun updateVehicleDetails(
        vehicle: FleetVehicle,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        availabilityStatus: VehicleAvailability
    ): Result<Unit> {
        checkFail()?.let { return Result.failure(it) }
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicle.id) it.copy(
                modelName = modelName,
                category = category.name,
                fleetTier = fleetTier.name,
                seatCapacity = seatCapacity,
                driverName = driverName,
                driverMobile = driverMobile,
                driverLicense = driverLicense,
                availabilityStatus = availabilityStatus.name
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateVehicleCompliance(
        vehicle: FleetVehicle,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String,
        serviceAlert: Boolean,
        availabilityStatus: VehicleAvailability
    ): Result<Unit> {
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicle.id) it.copy(
                insuranceExpiry = insuranceExpiry,
                permitExpiry = permitExpiry,
                fitnessExpiry = fitnessExpiry,
                nextServiceDue = nextServiceDue,
                serviceAlert = serviceAlert,
                availabilityStatus = availabilityStatus.name
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateVehicleGps(
        vehicleId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Long,
        locationName: String,
        routeName: String,
        gpsTimestampMillis: Long
    ): Result<Unit> {
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicleId) it.copy(
                latitude = latitude,
                longitude = longitude,
                speedKmh = speedKmh,
                currentLocationName = locationName,
                routeName = routeName,
                gpsActive = true,
                gpsLastUpdatedMillis = gpsTimestampMillis
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun markVehicleGpsInactive(vehicleId: String): Result<Unit> {
        vehiclesFlow.value = vehiclesFlow.value.map {
            if (it.id == vehicleId) it.copy(gpsActive = false, speedKmh = 0L) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateTariffPlan(
        tariff: TariffPlan,
        baseFareInr: Long,
        baseKmIncluded: Long,
        perKmRateInr: Long,
        outstationPerKmInr: Long,
        driverBattaInr: Long,
        waitingChargePerHourInr: Long,
        airportFlatFareInr: Long,
        hillChargeInr: Long?
    ): Result<Unit> {
        tariffsFlow.value = tariffsFlow.value.map {
            if (it.id == tariff.id) it.copy(
                subtitle = if (hillChargeInr != null) {
                    com.example.data.model.TourAndTariffEngine.encodeHillChargeInSubtitle(it.subtitle, hillChargeInr)
                } else it.subtitle,
                baseFareInr = baseFareInr,
                baseKmIncluded = baseKmIncluded,
                perKmRateInr = perKmRateInr,
                outstationPerKmInr = outstationPerKmInr,
                driverBattaInr = driverBattaInr,
                waitingChargePerHourInr = waitingChargePerHourInr,
                airportFlatFareInr = airportFlatFareInr
            ) else it
        }
        return Result.success(Unit)
    }

    override suspend fun saveUserProfile(
        role: UserRole,
        fullName: String,
        phone: String,
        email: String,
        addressOrBranch: String,
        badgeOrLicense: String,
        assignedVehicleReg: String,
        photoUri: String,
        notes: String,
        docId: String?
    ): Result<Unit> {
        val targetId = docId?.trim()?.ifBlank { null } ?: role.docId
        val exists = profilesFlow.value.any { it.id == targetId || (docId == null && it.resolvedRole() == role) }
        profilesFlow.value = if (exists) {
            profilesFlow.value.map {
                val matches = if (docId != null) it.id == targetId else it.resolvedRole() == role
                if (matches) it.copy(
                    fullName = fullName,
                    phone = phone,
                    email = email,
                    addressOrBranch = addressOrBranch,
                    badgeOrLicense = badgeOrLicense,
                    assignedVehicleReg = assignedVehicleReg,
                    photoUri = photoUri,
                    notes = notes
                ) else it
            }
        } else {
            profilesFlow.value + UserProfileRecord(
                id = targetId,
                workspaceId = "trial",
                role = role.name,
                fullName = fullName,
                phone = phone,
                email = email,
                addressOrBranch = addressOrBranch,
                badgeOrLicense = badgeOrLicense,
                assignedVehicleReg = assignedVehicleReg,
                photoUri = photoUri,
                notes = notes
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateFleetExpansionConfig(
        ownFleetEnabled: Boolean,
        partnerFleetEnabled: Boolean,
        independentFleetEnabled: Boolean,
        unlimitedBookingsEnabled: Boolean
    ): Result<Unit> {
        expansionFlow.value = expansionFlow.value.copy(
            ownFleetEnabled = ownFleetEnabled,
            partnerFleetEnabled = partnerFleetEnabled,
            independentFleetEnabled = independentFleetEnabled,
            unlimitedBookingsEnabled = unlimitedBookingsEnabled
        )
        return Result.success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MaxTrackViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `positive - end-to-end booking creation, dispatch assignment, start, live progress, and completion`() = runTest {
        val fake = FakeMaxTrackDataSource()
        val vm = MaxTrackViewModel(fake)
        advanceUntilIdle()

        var createdRef: String? = null
        vm.createBooking(
            customerName = "Ramesh Kumar",
            customerMobile = "9842155667",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Madurai Airport (IXM)",
            tripType = TripType.AIRPORT,
            journeyDate = "15 Dec 2026",
            journeyDateEpochDay = currentEpochDay(),
            pickupTime = "05:30 AM",
            passengerCount = 4L,
            vehicleCategory = VehicleSeatCategory.SEATER_4,
            notes = "Terminal 1",
            onCreated = { createdRef = it }
        )
        advanceUntilIdle()

        assertNotNull(createdRef)
        val bookings = (vm.bookingsState.value as DataUiState.Success).data
        val newBooking = bookings.first { it.bookingRef == createdRef }
        assertEquals(BookingStatus.PENDING, newBooking.resolvedStatus())

        val availableCab = (vm.vehiclesState.value as DataUiState.Success).data.first { it.id == "veh_tn57_02" }
        vm.assignCab(newBooking, availableCab)
        advanceUntilIdle()

        val assignedBooking = (vm.bookingsState.value as DataUiState.Success).data.first { it.id == newBooking.id }
        assertEquals(BookingStatus.ASSIGNED, assignedBooking.resolvedStatus())
        assertEquals("TN 57 AB 4502", assignedBooking.assignedVehicleReg)

        vm.startTrip(assignedBooking)
        advanceUntilIdle()

        val activeBooking = (vm.bookingsState.value as DataUiState.Success).data.first { it.id == newBooking.id }
        assertEquals(BookingStatus.ACTIVE, activeBooking.resolvedStatus())

        vm.advanceTripProgress(activeBooking, 65L, 12L)
        advanceUntilIdle()
        val progressed = (vm.bookingsState.value as DataUiState.Success).data.first { it.id == newBooking.id }
        assertEquals(65L, progressed.progressPercent)

        vm.completeTrip(progressed, 1750L)
        advanceUntilIdle()
        val completed = (vm.bookingsState.value as DataUiState.Success).data.first { it.id == newBooking.id }
        assertEquals(BookingStatus.COMPLETED, completed.resolvedStatus())
        assertEquals(1750L, completed.finalFareInr)
    }

    @Test
    fun `positive - fleet expansion beyond 20 vehicles, vehicle edit, expansion toggles, profiles, and language switching`() = runTest {
        val fake = FakeMaxTrackDataSource()
        val vm = MaxTrackViewModel(fake)
        advanceUntilIdle()

        assertEquals(20, (vm.vehiclesState.value as DataUiState.Success).data.size)
        assertTrue(vm.expansionConfig.value.ownFleetEnabled)
        assertFalse(vm.expansionConfig.value.partnerFleetEnabled)
        assertFalse(vm.expansionConfig.value.independentFleetEnabled)

        // Add 21st vehicle (Partner Fleet)
        vm.addVehicle(
            regNumber = "TN 57 PX 2026",
            modelName = "Toyota Innova Hycross",
            category = FleetCategory.SUV_INNOVA,
            fleetTier = FleetTier.PARTNER,
            seatCapacity = 7L,
            driverName = "Muthuvel P",
            driverMobile = "9842177889",
            driverLicense = "TN57-2023007788",
            insuranceExpiry = "31 Dec 2027",
            permitExpiry = "31 Dec 2027",
            fitnessExpiry = "31 Dec 2027",
            nextServiceDue = "30 Jun 2027"
        )
        advanceUntilIdle()
        val vehiclesAfterAdd = (vm.vehiclesState.value as DataUiState.Success).data
        assertEquals(21, vehiclesAfterAdd.size)

        // Toggle Partner Fleet ON
        vm.updateFleetExpansion(ownFleetEnabled = true, partnerFleetEnabled = true, independentFleetEnabled = false)
        advanceUntilIdle()
        assertTrue(vm.expansionConfig.value.partnerFleetEnabled)

        // Edit vehicle & driver details
        val target = vehiclesAfterAdd.first { it.regNumber == "TN 57 PX 2026" }
        vm.updateVehicleDetails(
            vehicle = target,
            modelName = "Toyota Innova Crysta ZX",
            category = FleetCategory.SUV_INNOVA,
            fleetTier = FleetTier.PARTNER,
            seatCapacity = 7L,
            driverName = "Muthuvel Pandian",
            driverMobile = "9842177890",
            driverLicense = "TN57-2023007788",
            availabilityStatus = VehicleAvailability.AVAILABLE
        )
        advanceUntilIdle()
        val edited = (vm.vehiclesState.value as DataUiState.Success).data.first { it.id == target.id }
        assertEquals("Muthuvel Pandian", edited.driverName)

        // Save Driver profile & switch Tamil/English live
        vm.saveProfile(
            role = UserRole.DRIVER,
            fullName = "Muruganandam R",
            phone = "9842145002",
            email = "driver@maxtrackdindigul.in",
            addressOrBranch = "Palani Road Hub",
            badgeOrLicense = "TN57-BADGE-02",
            assignedVehicleReg = "TN 57 AC 7824",
            photoUri = "content://picker/driver_photo",
            notes = "Live GPS verified"
        )
        advanceUntilIdle()
        val driverProf = (vm.profilesState.value as DataUiState.Success).data.first { it.resolvedRole() == UserRole.DRIVER }
        assertEquals("content://picker/driver_photo", driverProf.photoUri)

        assertEquals(AppLanguage.TA, vm.language.value)
        vm.toggleLanguage()
        assertEquals(AppLanguage.EN, vm.language.value)
        vm.toggleLanguage()
        assertEquals(AppLanguage.TA, vm.language.value)
        vm.setLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, vm.language.value)
    }

    @Test
    fun `negative - duplicate booking, Firestore write error handling, and network disconnect reconnect recovery`() = runTest {
        val fake = FakeMaxTrackDataSource()
        val vm = MaxTrackViewModel(fake)
        advanceUntilIdle()

        val today = currentEpochDay()
        // First booking succeeds
        vm.createBooking(
            customerName = "Deepak",
            customerMobile = "9842100112",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Gandhigram University",
            tripType = TripType.LOCAL,
            journeyDate = "12 Dec 2026",
            journeyDateEpochDay = today,
            pickupTime = "11:00 AM",
            passengerCount = 2L,
            vehicleCategory = VehicleSeatCategory.SEATER_4,
            notes = ""
        )
        advanceUntilIdle()
        val countAfterFirst = (vm.bookingsState.value as DataUiState.Success).data.size

        // Duplicate booking is rejected cleanly
        vm.createBooking(
            customerName = "Deepak",
            customerMobile = "9842100112",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Gandhigram University",
            tripType = TripType.LOCAL,
            journeyDate = "12 Dec 2026",
            journeyDateEpochDay = today,
            pickupTime = "11:00 AM",
            passengerCount = 2L,
            vehicleCategory = VehicleSeatCategory.SEATER_4,
            notes = ""
        )
        advanceUntilIdle()
        assertEquals(countAfterFirst, (vm.bookingsState.value as DataUiState.Success).data.size)
        assertTrue(vm.statusBanner.value.orEmpty().contains("Duplicate", ignoreCase = true))

        // Firestore write error surfaces clean message without crash
        fake.failNextWriteWith = IllegalStateException("Firestore unavailable (simulated)")
        vm.createBooking(
            customerName = "Vijay",
            customerMobile = "9842100223",
            pickupLocation = "Dindigul Collectorate",
            dropLocation = "Dindigul Rockfort",
            tripType = TripType.LOCAL,
            journeyDate = "12 Dec 2026",
            journeyDateEpochDay = today,
            pickupTime = "12:00 PM",
            passengerCount = 2L,
            vehicleCategory = VehicleSeatCategory.SEATER_4,
            notes = ""
        )
        advanceUntilIdle()
        assertTrue(vm.statusBanner.value.orEmpty().contains("Firestore unavailable"))

        // Network offline -> online reconnection recovery
        vm.updateNetworkStatus(false)
        assertFalse(vm.isOnline.value)
        vm.updateNetworkStatus(true)
        advanceUntilIdle()
        assertTrue(vm.isOnline.value)
        assertTrue(vm.statusBanner.value.orEmpty().contains("Network restored"))
    }

    @Test
    fun `performance - unlimited booking capacity accepts 120 distinct bookings without limit`() = runTest {
        val fake = FakeMaxTrackDataSource()
        val vm = MaxTrackViewModel(fake)
        advanceUntilIdle()
        val today = currentEpochDay()

        for (i in 1..120) {
            vm.createBooking(
                customerName = "Rider $i",
                customerMobile = "98421${(10000 + i)}",
                pickupLocation = "Dindigul Bus Stand",
                dropLocation = "Palani Murugan Temple",
                tripType = TripType.OUTSTATION,
                journeyDate = "15 Dec 2026",
                journeyDateEpochDay = today + (i % 10),
                pickupTime = "${(i % 12) + 1}:00 AM",
                passengerCount = 3L,
                vehicleCategory = VehicleSeatCategory.SEATER_4,
                notes = "Stress batch $i"
            )
        }
        advanceUntilIdle()
        val total = (vm.bookingsState.value as DataUiState.Success).data.size
        assertTrue("Expected at least 121 bookings (no artificial cap), got $total", total >= 121)
    }
}
