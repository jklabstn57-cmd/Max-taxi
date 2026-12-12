package com.example.data

import com.example.data.model.Booking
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
import kotlinx.coroutines.flow.Flow

interface MaxTrackDataSource {
    suspend fun ensureSeedDataInitialized(): Result<Unit>

    fun observeBookings(): Flow<List<Booking>>
    fun observeVehicles(): Flow<List<FleetVehicle>>
    fun observeTariffs(): Flow<List<TariffPlan>>
    fun observeProfiles(): Flow<List<UserProfileRecord>>
    fun observeFleetExpansionConfig(): Flow<FleetExpansionConfig>

    suspend fun createBooking(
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
    ): Result<String>

    suspend fun assignBookingToVehicle(booking: Booking, vehicle: FleetVehicle): Result<Unit>
    suspend fun startTrip(booking: Booking): Result<Unit>
    suspend fun updateActiveTripProgress(booking: Booking, progressPercent: Long, etaMinutes: Long): Result<Unit>
    suspend fun completeTrip(booking: Booking, vehicle: FleetVehicle?, finalFareInr: Long): Result<Unit>
    suspend fun cancelBooking(booking: Booking, assignedVehicle: FleetVehicle?, reason: String): Result<Unit>

    suspend fun toggleVehicleDuty(vehicle: FleetVehicle, onDuty: Boolean): Result<Unit>
    suspend fun addVehicle(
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
    ): Result<String>

    suspend fun updateVehicleDetails(
        vehicle: FleetVehicle,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        availabilityStatus: VehicleAvailability
    ): Result<Unit>

    suspend fun updateVehicleCompliance(
        vehicle: FleetVehicle,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String,
        serviceAlert: Boolean,
        availabilityStatus: VehicleAvailability
    ): Result<Unit>

    suspend fun updateVehicleGps(
        vehicleId: String,
        latitude: Double,
        longitude: Double,
        speedKmh: Long,
        locationName: String,
        routeName: String,
        gpsTimestampMillis: Long
    ): Result<Unit>

    suspend fun markVehicleGpsInactive(vehicleId: String): Result<Unit>

    suspend fun updateTariffPlan(
        tariff: TariffPlan,
        baseFareInr: Long,
        baseKmIncluded: Long,
        perKmRateInr: Long,
        outstationPerKmInr: Long,
        driverBattaInr: Long,
        waitingChargePerHourInr: Long,
        airportFlatFareInr: Long,
        hillChargeInr: Long? = null
    ): Result<Unit>

    suspend fun saveUserProfile(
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
    ): Result<Unit>

    suspend fun updateFleetExpansionConfig(
        ownFleetEnabled: Boolean,
        partnerFleetEnabled: Boolean,
        independentFleetEnabled: Boolean,
        unlimitedBookingsEnabled: Boolean
    ): Result<Unit>
}
