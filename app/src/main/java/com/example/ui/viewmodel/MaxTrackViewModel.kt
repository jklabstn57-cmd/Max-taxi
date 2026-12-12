package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.MaxTrackDataSource
import com.example.data.model.Booking
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.BookingValidator
import com.example.data.model.CustomerProfileStore
import com.example.data.model.DindigulLocations
import com.example.data.model.DispatchValidator
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.GpsFixSample
import com.example.data.model.GpsTelemetryStore
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.TariffPlan
import com.example.data.model.TaxiMasterTelemetry
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TripType
import com.example.data.model.UserProfileRecord
import com.example.data.model.UserRole
import com.example.data.model.ValidationResult
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.VehicleShiftTelemetry
import com.example.data.model.currentEpochDay
import com.example.ui.components.MainNavTab
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class DataUiState<out T> {
    data object Loading : DataUiState<Nothing>()
    data class Success<T>(val data: T) : DataUiState<T>()
    data class Error(val message: String) : DataUiState<Nothing>()
}

data class FleetSummaryMetrics(
    val totalVehicles: Int = 0,
    val availableVehicles: Int = 0,
    val vehiclesOnTrip: Int = 0,
    val driversOnDuty: Int = 0,
    val pendingBookings: Int = 0,
    val activeTrips: Int = 0,
    val completedTrips: Int = 0,
    val serviceAlerts: Int = 0,
    val totalFleetRevenueInr: Long = 0L
)

class MaxTrackViewModel(
    private val repository: MaxTrackDataSource
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainNavTab.BOOK)
    val selectedTab: StateFlow<MainNavTab> = _selectedTab.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.TA)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _activeProfileRole = MutableStateFlow(UserRole.OWNER)
    val activeProfileRole: StateFlow<UserRole> = _activeProfileRole.asStateFlow()

    private val _selectedDriverVehicleId = MutableStateFlow("veh_tn57_02")
    val selectedDriverVehicleId: StateFlow<String> = _selectedDriverVehicleId.asStateFlow()

    private val _focusedTrackBookingId = MutableStateFlow<String?>(null)
    val focusedTrackBookingId: StateFlow<String?> = _focusedTrackBookingId.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _bookingsState = MutableStateFlow<DataUiState<List<Booking>>>(DataUiState.Loading)
    val bookingsState: StateFlow<DataUiState<List<Booking>>> = _bookingsState.asStateFlow()

    private val _vehiclesState = MutableStateFlow<DataUiState<List<FleetVehicle>>>(DataUiState.Loading)
    val vehiclesState: StateFlow<DataUiState<List<FleetVehicle>>> = _vehiclesState.asStateFlow()

    private val _tariffsState = MutableStateFlow<DataUiState<List<TariffPlan>>>(DataUiState.Loading)
    val tariffsState: StateFlow<DataUiState<List<TariffPlan>>> = _tariffsState.asStateFlow()

    private val _profilesState = MutableStateFlow<DataUiState<List<UserProfileRecord>>>(DataUiState.Loading)
    val profilesState: StateFlow<DataUiState<List<UserProfileRecord>>> = _profilesState.asStateFlow()

    private val _expansionConfig = MutableStateFlow(FleetExpansionConfig())
    val expansionConfig: StateFlow<FleetExpansionConfig> = _expansionConfig.asStateFlow()

    private val _tollgateConfig = MutableStateFlow(TollgateAnalyzer.getActiveConfig())
    val tollgateConfig: StateFlow<TollgateRemoteConfig> = _tollgateConfig.asStateFlow()

    val paymentConfig: StateFlow<OwnerPaymentMasterConfig> = OwnerPaymentMasterStore.activeConfigFlow
    val paymentVerifications: StateFlow<Map<String, BookingPaymentVerification>> =
        OwnerPaymentMasterStore.verificationsFlow

    val vehicleTelemetryMap: StateFlow<Map<String, VehicleShiftTelemetry>> = GpsTelemetryStore.telemetryMap

    val activeCustomerPhone: StateFlow<String> = CustomerProfileStore.activePhoneFlow
    val localCustomerProfiles: StateFlow<List<UserProfileRecord>> = CustomerProfileStore.localProfilesFlow
    private var appContext: Context? = null

    fun initCustomerProfileStore(context: Context?) {
        appContext = context?.applicationContext ?: context
        CustomerProfileStore.init(appContext)
    }

    val fleetSummary: StateFlow<FleetSummaryMetrics> = combine(
        _vehiclesState,
        _bookingsState
    ) { vState, bState ->
        val vehicles = (vState as? DataUiState.Success)?.data.orEmpty()
        val bookings = (bState as? DataUiState.Success)?.data.orEmpty()
        FleetSummaryMetrics(
            totalVehicles = vehicles.size,
            availableVehicles = vehicles.count {
                it.resolvedAvailability() == VehicleAvailability.AVAILABLE && it.onDuty
            },
            vehiclesOnTrip = vehicles.count { it.resolvedAvailability() == VehicleAvailability.ON_TRIP },
            driversOnDuty = vehicles.count { it.onDuty },
            pendingBookings = bookings.count { it.resolvedStatus() == BookingStatus.PENDING },
            activeTrips = bookings.count {
                val s = it.resolvedStatus()
                s == BookingStatus.ACTIVE || s == BookingStatus.ASSIGNED
            },
            completedTrips = bookings.count { it.resolvedStatus() == BookingStatus.COMPLETED },
            serviceAlerts = vehicles.count { it.serviceAlert || it.resolvedAvailability() == VehicleAvailability.MAINTENANCE },
            totalFleetRevenueInr = vehicles.sumOf { it.totalRevenueInr }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FleetSummaryMetrics())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSubmittingBooking = MutableStateFlow(false)
    val isSubmittingBooking: StateFlow<Boolean> = _isSubmittingBooking.asStateFlow()

    private val _lastConfirmedBookingRef = MutableStateFlow<String?>(null)
    val lastConfirmedBookingRef: StateFlow<String?> = _lastConfirmedBookingRef.asStateFlow()

    private var bookingsJob: Job? = null
    private var vehiclesJob: Job? = null
    private var tariffsJob: Job? = null
    private var profilesJob: Job? = null
    private var expansionJob: Job? = null

    init {
        startTrialWorkspaceSync()
    }

    fun startTrialWorkspaceSync() {
        viewModelScope.launch {
            repository.ensureSeedDataInitialized().onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Workspace initializing from cache."
            }
            attachRealtimeListeners()
        }
    }

    private fun attachRealtimeListeners() {
        bookingsJob?.cancel()
        vehiclesJob?.cancel()
        tariffsJob?.cancel()
        profilesJob?.cancel()
        expansionJob?.cancel()

        bookingsJob = viewModelScope.launch {
            repository.observeBookings()
                .catch { e -> _bookingsState.value = DataUiState.Error(e.localizedMessage ?: "Unable to sync bookings") }
                .collect { _bookingsState.value = DataUiState.Success(it) }
        }
        vehiclesJob = viewModelScope.launch {
            repository.observeVehicles()
                .catch { e -> _vehiclesState.value = DataUiState.Error(e.localizedMessage ?: "Unable to sync fleet") }
                .collect { _vehiclesState.value = DataUiState.Success(it) }
        }
        tariffsJob = viewModelScope.launch {
            repository.observeTariffs()
                .catch { e -> _tariffsState.value = DataUiState.Error(e.localizedMessage ?: "Unable to sync tariffs") }
                .collect { _tariffsState.value = DataUiState.Success(it) }
        }
        profilesJob = viewModelScope.launch {
            repository.observeProfiles()
                .catch { e -> _profilesState.value = DataUiState.Error(e.localizedMessage ?: "Unable to sync profiles") }
                .collect { _profilesState.value = DataUiState.Success(it) }
        }
        expansionJob = viewModelScope.launch {
            repository.observeFleetExpansionConfig()
                .catch { /* Keep defaults on transient error */ }
                .collect { _expansionConfig.value = it }
        }
    }

    fun selectTab(tab: MainNavTab) {
        _selectedTab.value = tab
    }

    fun selectDriverVehicle(vehicleId: String) {
        _selectedDriverVehicleId.value = vehicleId
    }

    fun focusBookingOnLiveTrack(bookingId: String?) {
        _focusedTrackBookingId.value = bookingId
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.EN) AppLanguage.TA else AppLanguage.EN
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun setActiveProfileRole(role: UserRole) {
        _activeProfileRole.value = role
    }

    fun updateNetworkStatus(online: Boolean) {
        val wasOffline = !_isOnline.value
        _isOnline.value = online
        if (online && wasOffline) {
            _statusBanner.value = "Network restored • Syncing live with Cloud Firestore"
            startTrialWorkspaceSync()
        }
    }

    fun postStatusBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearConfirmedBookingRef() {
        _lastConfirmedBookingRef.value = null
    }

    fun createBooking(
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
        notes: String,
        todayEpochDay: Long = currentEpochDay(),
        estimatedDistanceOverrideKm: Double? = null,
        estimatedFareOverrideInr: Long? = null,
        autoAssignVehicle: FleetVehicle? = null,
        onCreated: ((String) -> Unit)? = null
    ) {
        val existing = (bookingsState.value as? DataUiState.Success)?.data.orEmpty()
        val validation = BookingValidator.validateBookingInput(
            customerName = customerName,
            customerMobile = customerMobile,
            pickupLocation = pickupLocation,
            dropLocation = dropLocation,
            journeyDateEpochDay = journeyDateEpochDay,
            todayEpochDay = todayEpochDay,
            pickupTime = pickupTime,
            passengerCount = passengerCount,
            existingBookings = existing
        )
        if (validation is ValidationResult.Invalid) {
            _statusBanner.value = validation.message
            return
        }

        val tariffs = (tariffsState.value as? DataUiState.Success)?.data.orEmpty()
        val tariff = tariffs.firstOrNull { it.resolvedCategory() == vehicleCategory }
        val distanceKm = estimatedDistanceOverrideKm
            ?: DindigulLocations.estimateDistanceKm(pickupLocation, dropLocation, tripType)
        val estimatedFare = estimatedFareOverrideInr
            ?: DindigulLocations.calculateEstimatedFare(tripType, distanceKm, tariff)

        viewModelScope.launch {
            _isSubmittingBooking.value = true
            val normalizedMobile = BookingValidator.normalizePhoneDigits(customerMobile)
            val result = repository.createBooking(
                customerName = customerName,
                customerMobile = normalizedMobile,
                pickupLocation = pickupLocation,
                dropLocation = dropLocation,
                tripType = tripType,
                journeyDate = journeyDate,
                journeyDateEpochDay = journeyDateEpochDay,
                pickupTime = pickupTime,
                passengerCount = passengerCount,
                vehicleCategory = vehicleCategory,
                estimatedDistanceKm = distanceKm,
                estimatedFareInr = estimatedFare,
                notes = notes
            )
            result.onSuccess { refCode ->
                if (autoAssignVehicle != null) {
                    val created = Booking(
                        id = "bkg_${refCode.lowercase()}",
                        workspaceId = autoAssignVehicle.workspaceId,
                        bookingRef = refCode,
                        customerName = customerName,
                        customerMobile = normalizedMobile,
                        pickupLocation = pickupLocation,
                        dropLocation = dropLocation,
                        tripType = tripType.name,
                        journeyDate = journeyDate,
                        journeyDateEpochDay = journeyDateEpochDay,
                        pickupTime = pickupTime,
                        passengerCount = passengerCount,
                        vehicleCategory = vehicleCategory.name,
                        status = BookingStatus.PENDING.name,
                        estimatedDistanceKm = distanceKm,
                        estimatedFareInr = estimatedFare,
                        notes = notes
                    )
                    repository.assignBookingToVehicle(created, autoAssignVehicle)
                }
                ensureCustomerProfileOnBooking(
                    customerName = customerName,
                    normalizedMobile = normalizedMobile,
                    pickupLocation = pickupLocation
                )
                _isSubmittingBooking.value = false
                _lastConfirmedBookingRef.value = refCode
                _statusBanner.value = if (autoAssignVehicle != null) {
                    "Booking $refCode confirmed & dispatched to ${autoAssignVehicle.regNumber}."
                } else {
                    "Booking $refCode confirmed & queued for dispatch."
                }
                onCreated?.invoke(refCode)
            }.onFailure { err ->
                _isSubmittingBooking.value = false
                _statusBanner.value = err.localizedMessage ?: "Failed to save booking. Please retry."
            }
        }
    }

    private suspend fun ensureCustomerProfileOnBooking(
        customerName: String,
        normalizedMobile: String,
        pickupLocation: String
    ) {
        val cleanPhone = CustomerProfileStore.normalizePhone10(normalizedMobile)
        if (cleanPhone.length != 10) return
        val docId = CustomerProfileStore.profileDocId(cleanPhone)
        val remoteProfiles = (_profilesState.value as? DataUiState.Success)?.data.orEmpty()
        val combined = CustomerProfileStore.localProfilesFlow.value + remoteProfiles
        val existing = combined.firstOrNull {
            it.resolvedRole() == UserRole.CUSTOMER &&
                (it.id == docId || CustomerProfileStore.normalizePhone10(it.phone) == cleanPhone)
        }
        val nextRecord = UserProfileRecord(
            id = docId,
            workspaceId = existing?.workspaceId.orEmpty().ifBlank { "dindigul_phase1_trial" },
            role = UserRole.CUSTOMER.name,
            fullName = customerName.trim().ifBlank { existing?.fullName.orEmpty().ifBlank { "MAX TRACK Passenger" } },
            phone = cleanPhone,
            email = existing?.email.orEmpty(),
            addressOrBranch = existing?.addressOrBranch.orEmpty().ifBlank { pickupLocation.trim() },
            badgeOrLicense = existing?.badgeOrLicense.orEmpty(),
            assignedVehicleReg = "",
            photoUri = existing?.photoUri.orEmpty(),
            notes = existing?.notes.orEmpty()
        )
        CustomerProfileStore.saveActivePhone(appContext, cleanPhone)
        CustomerProfileStore.upsertLocalProfile(appContext, nextRecord)
        repository.saveUserProfile(
            role = UserRole.CUSTOMER,
            fullName = nextRecord.fullName,
            phone = nextRecord.phone,
            email = nextRecord.email,
            addressOrBranch = nextRecord.addressOrBranch,
            badgeOrLicense = nextRecord.badgeOrLicense,
            assignedVehicleReg = "",
            photoUri = nextRecord.photoUri,
            notes = nextRecord.notes,
            docId = docId
        )
    }

    fun assignCab(booking: Booking, vehicle: FleetVehicle) {
        val validation = DispatchValidator.validateVehicleAssignment(booking, vehicle, _expansionConfig.value)
        if (validation is ValidationResult.Invalid) {
            _statusBanner.value = validation.message
            return
        }
        viewModelScope.launch {
            repository.assignBookingToVehicle(booking, vehicle)
                .onSuccess {
                    _statusBanner.value = "${vehicle.regNumber} (${vehicle.driverName}) assigned to ${booking.bookingRef}"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to assign cab" }
        }
    }

    fun reassignBookingFallback(booking: Booking, nextVehicle: FleetVehicle, note: String) {
        viewModelScope.launch {
            repository.assignBookingToVehicle(booking, nextVehicle)
                .onSuccess { _statusBanner.value = note }
                .onFailure { _statusBanner.value = note }
        }
    }

    fun startTrip(booking: Booking) {
        val validation = DispatchValidator.validateStatusTransition(booking, BookingStatus.ACTIVE)
        if (validation is ValidationResult.Invalid) {
            _statusBanner.value = validation.message
            return
        }
        viewModelScope.launch {
            repository.startTrip(booking)
                .onSuccess { _statusBanner.value = "Trip ${booking.bookingRef} is now LIVE" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to start trip" }
        }
    }

    fun advanceTripProgress(booking: Booking, nextProgress: Long, nextEta: Long) {
        viewModelScope.launch {
            repository.updateActiveTripProgress(booking, nextProgress, nextEta)
                .onSuccess { _statusBanner.value = "Trip ${booking.bookingRef} updated ($nextProgress%)" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to update trip progress" }
        }
    }

    fun completeTrip(booking: Booking, finalFareInr: Long) {
        val vehicles = (vehiclesState.value as? DataUiState.Success)?.data.orEmpty()
        val assignedVehicle = vehicles.firstOrNull { it.id == booking.assignedVehicleId }
        viewModelScope.launch {
            repository.completeTrip(booking, assignedVehicle, finalFareInr)
                .onSuccess {
                    _statusBanner.value = "Trip ${booking.bookingRef} completed • Bill ₹$finalFareInr"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to complete trip" }
        }
    }

    fun cancelBooking(booking: Booking, reason: String = "Cancelled via Max Track Phase 1 Trial") {
        val vehicles = (vehiclesState.value as? DataUiState.Success)?.data.orEmpty()
        val assignedVehicle = vehicles.firstOrNull { it.id == booking.assignedVehicleId }
        viewModelScope.launch {
            repository.cancelBooking(booking, assignedVehicle, reason)
                .onSuccess { _statusBanner.value = "Booking ${booking.bookingRef} cancelled" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to cancel booking" }
        }
    }

    fun toggleVehicleDuty(vehicle: FleetVehicle, onDuty: Boolean) {
        viewModelScope.launch {
            repository.toggleVehicleDuty(vehicle, onDuty)
                .onSuccess {
                    val label = if (onDuty) "ON DUTY" else "OFF DUTY"
                    _statusBanner.value = "${vehicle.regNumber} • ${vehicle.driverName} is now $label"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Unable to update duty status" }
        }
    }

    fun addVehicle(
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
    ) {
        viewModelScope.launch {
            repository.addVehicle(
                regNumber = regNumber,
                modelName = modelName,
                category = category,
                fleetTier = fleetTier,
                seatCapacity = seatCapacity,
                driverName = driverName,
                driverMobile = driverMobile,
                driverLicense = driverLicense,
                insuranceExpiry = insuranceExpiry,
                permitExpiry = permitExpiry,
                fitnessExpiry = fitnessExpiry,
                nextServiceDue = nextServiceDue
            ).onSuccess {
                _statusBanner.value = "Added ${regNumber.uppercase()} (${fleetTier.displayName}) to fleet"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to add vehicle"
            }
        }
    }

    fun updateVehicleDetails(
        vehicle: FleetVehicle,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        availabilityStatus: VehicleAvailability
    ) {
        viewModelScope.launch {
            repository.updateVehicleDetails(
                vehicle = vehicle,
                modelName = modelName,
                category = category,
                fleetTier = fleetTier,
                seatCapacity = seatCapacity,
                driverName = driverName,
                driverMobile = driverMobile,
                driverLicense = driverLicense,
                availabilityStatus = availabilityStatus
            ).onSuccess {
                _statusBanner.value = "Updated ${vehicle.regNumber} & driver ${driverName.trim()}"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to update vehicle"
            }
        }
    }

    fun updateVehicleCompliance(
        vehicle: FleetVehicle,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String,
        serviceAlert: Boolean,
        availabilityStatus: VehicleAvailability
    ) {
        viewModelScope.launch {
            repository.updateVehicleCompliance(
                vehicle = vehicle,
                insuranceExpiry = insuranceExpiry,
                permitExpiry = permitExpiry,
                fitnessExpiry = fitnessExpiry,
                nextServiceDue = nextServiceDue,
                serviceAlert = serviceAlert,
                availabilityStatus = availabilityStatus
            ).onSuccess {
                _statusBanner.value = "Compliance updated for ${vehicle.regNumber}"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to update compliance"
            }
        }
    }

    fun pushDriverLiveGps(
        vehicle: FleetVehicle,
        latitude: Double,
        longitude: Double,
        speedKmh: Long,
        timestampMillis: Long
    ) {
        val (landmark, route) = DindigulLocations.nearestLandmarkName(latitude, longitude)
        viewModelScope.launch {
            repository.updateVehicleGps(
                vehicleId = vehicle.id,
                latitude = latitude,
                longitude = longitude,
                speedKmh = speedKmh,
                locationName = "Near $landmark (Live GPS)",
                routeName = route,
                gpsTimestampMillis = timestampMillis
            )
        }
    }

    fun updateTariff(
        tariff: TariffPlan,
        baseFareInr: Long,
        baseKmIncluded: Long,
        perKmRateInr: Long,
        outstationPerKmInr: Long,
        driverBattaInr: Long,
        waitingChargePerHourInr: Long,
        airportFlatFareInr: Long,
        hillChargeInr: Long? = null
    ) {
        viewModelScope.launch {
            repository.updateTariffPlan(
                tariff = tariff,
                baseFareInr = baseFareInr,
                baseKmIncluded = baseKmIncluded,
                perKmRateInr = perKmRateInr,
                outstationPerKmInr = outstationPerKmInr,
                driverBattaInr = driverBattaInr,
                waitingChargePerHourInr = waitingChargePerHourInr,
                airportFlatFareInr = airportFlatFareInr,
                hillChargeInr = hillChargeInr
            ).onSuccess {
                _statusBanner.value = "Synced live tariff for ${tariff.title}"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to update tariff"
            }
        }
    }

    fun updateTollgateConfig(config: TollgateRemoteConfig) {
        val sanitized = config.copy(
            tollBufferPercent = config.tollBufferPercent.coerceIn(0, 50),
            updatedAtMillis = System.currentTimeMillis()
        )
        TollgateAnalyzer.updateActiveConfig(sanitized)
        _tollgateConfig.value = sanitized
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "டோல்கேட் விதிகள் (+${sanitized.tollBufferPercent}% பஃபர்) அனைத்து பக்கங்களிலும் புதுப்பிக்கப்பட்டது!"
        } else {
            "Tollgate rules (+${sanitized.tollBufferPercent}% buffer) synced across Booking, Tour, AI & Invoices!"
        }
    }

    fun updatePaymentConfig(context: Context?, config: OwnerPaymentMasterConfig) {
        val saved = OwnerPaymentMasterStore.saveConfig(context, config)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "முன்பணம் (${saved.advancePercent}%) & நிறுவன QR அனைத்து பக்கங்களிலும் புதுப்பிக்கப்பட்டது!"
        } else {
            "Advance Rule (${saved.advancePercent}%) & Company QR synced across Booking, Tours, Live Track & Invoices!"
        }
    }

    fun verifyBookingAdvance(
        context: Context?,
        bookingRef: String,
        advanceAmountInr: Int,
        utrRef: String = ""
    ) {
        OwnerPaymentMasterStore.markBookingPaymentVerified(
            context = context,
            bookingRef = bookingRef,
            advanceAmountInr = advanceAmountInr,
            utrRef = utrRef
        )
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "$bookingRef முன்பணம் (₹$advanceAmountInr) பெறப்பட்டது உறுதி செய்யப்பட்டது!"
        } else {
            "Advance payment ₹$advanceAmountInr marked PAID for $bookingRef."
        }
    }

    fun ensureTelemetryInitialized(
        vehicles: List<FleetVehicle>,
        taxiTelemetry: Map<String, TaxiMasterTelemetry>
    ) {
        GpsTelemetryStore.ensureInitialized(vehicles, taxiTelemetry)
    }

    fun startDriverShift(vehicle: FleetVehicle, morningOdometerKm: Int) {
        GpsTelemetryStore.startDriverShift(vehicle, morningOdometerKm)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "${vehicle.regNumber} காலை ஓடோமீட்டர் $morningOdometerKm km — ஷிப்ட் & GPS தொடங்கியது!"
        } else {
            "Shift started for ${vehicle.regNumber} at $morningOdometerKm km with Live GPS."
        }
    }

    fun recordGpsFix(vehicleId: String, fix: GpsFixSample) {
        GpsTelemetryStore.recordGpsFix(vehicleId, fix)
    }

    fun endDriverShift(vehicleId: String) {
        GpsTelemetryStore.endDriverShift(vehicleId)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "ஓட்டுநர் ஷிப்ட் முடிந்து பதிவானது."
        } else {
            "Driver shift ended & logged."
        }
    }

    fun updateManualClosingOdometer(vehicleId: String, manualClosingOdometerKm: Int) {
        GpsTelemetryStore.updateManualClosingOdometer(vehicleId, manualClosingOdometerKm)
    }

    fun verifyShiftAudit(vehicleId: String) {
        GpsTelemetryStore.verifyShiftAudit(vehicleId)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "ஓடோமீட்டர் ஷிப்ட் பதிவு சரிபார்க்கப்பட்டது."
        } else {
            "Shift odometer audit verified."
        }
    }

    fun flagShiftDiscrepancy(vehicleId: String, note: String? = null) {
        GpsTelemetryStore.flagShiftDiscrepancy(vehicleId, note)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "ஓடோமீட்டர் முரண்பாடு கொடியிடப்பட்டது!"
        } else {
            "Odometer vs GPS discrepancy flagged for inspection."
        }
    }

    fun resetDailyShift(vehicle: FleetVehicle, fallbackOdometerKm: Int) {
        GpsTelemetryStore.resetDailyShift(vehicle, fallbackOdometerKm)
        _statusBanner.value = if (_language.value == AppLanguage.TA) {
            "${vehicle.regNumber} தினசரி ஷிப்ட் & நிறுத்தப் பதிவு மீட்டமைக்கப்பட்டது."
        } else {
            "Daily shift & stoppage log reset for ${vehicle.regNumber}."
        }
    }

    fun saveProfile(
        role: UserRole,
        fullName: String,
        phone: String,
        email: String,
        addressOrBranch: String,
        badgeOrLicense: String,
        assignedVehicleReg: String,
        photoUri: String,
        notes: String,
        docId: String? = null
    ) {
        val cleanPhone = CustomerProfileStore.normalizePhone10(phone)
        val resolvedDocId = if (role == UserRole.CUSTOMER) {
            docId ?: CustomerProfileStore.profileDocId(cleanPhone.ifBlank { phone })
        } else {
            docId
        }
        if (role == UserRole.CUSTOMER) {
            CustomerProfileStore.upsertLocalProfile(
                appContext,
                UserProfileRecord(
                    id = resolvedDocId.orEmpty(),
                    role = UserRole.CUSTOMER.name,
                    fullName = fullName.trim(),
                    phone = cleanPhone.ifBlank { phone.trim() },
                    email = email.trim(),
                    addressOrBranch = addressOrBranch.trim(),
                    badgeOrLicense = badgeOrLicense.trim(),
                    assignedVehicleReg = "",
                    photoUri = photoUri.trim(),
                    notes = notes.trim()
                )
            )
        }
        viewModelScope.launch {
            repository.saveUserProfile(
                role = role,
                fullName = fullName,
                phone = if (role == UserRole.CUSTOMER) cleanPhone.ifBlank { phone } else phone,
                email = email,
                addressOrBranch = addressOrBranch,
                badgeOrLicense = badgeOrLicense,
                assignedVehicleReg = assignedVehicleReg,
                photoUri = photoUri,
                notes = notes,
                docId = resolvedDocId
            ).onSuccess {
                _activeProfileRole.value = role
                _statusBanner.value = "${role.displayName} profile saved to Firestore"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to save profile"
            }
        }
    }

    fun updateFleetExpansion(
        ownFleetEnabled: Boolean,
        partnerFleetEnabled: Boolean,
        independentFleetEnabled: Boolean,
        unlimitedBookingsEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            repository.updateFleetExpansionConfig(
                ownFleetEnabled = ownFleetEnabled,
                partnerFleetEnabled = partnerFleetEnabled,
                independentFleetEnabled = independentFleetEnabled,
                unlimitedBookingsEnabled = unlimitedBookingsEnabled
            ).onSuccess {
                _statusBanner.value = "Fleet expansion modules updated"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Unable to update fleet expansion settings"
            }
        }
    }

    class Factory(private val repository: MaxTrackDataSource) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MaxTrackViewModel(repository) as T
        }
    }
}
