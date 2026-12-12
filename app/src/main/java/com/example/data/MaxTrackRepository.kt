package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.DindigulLocations
import com.example.data.model.DispatchValidator
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.UserProfileRecord
import com.example.data.model.UserRole
import com.example.data.model.ValidationResult
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.seed.DindigulSeedData
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class MaxTrackRepository(
    context: Context,
    private val workspaceId: String = DindigulSeedData.PHASE1_TRIAL_WORKSPACE_ID
) : MaxTrackDataSource {

    // Always bind to the provisioned named Firestore database from firebase_applet_config.xml
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun workspaceDoc() = db.collection("trial_workspaces").document(workspaceId)
    private fun bookingsCollection() = workspaceDoc().collection("bookings")
    private fun vehiclesCollection() = workspaceDoc().collection("vehicles")
    private fun tariffsCollection() = workspaceDoc().collection("tariffs")
    private fun profilesCollection() = workspaceDoc().collection("profiles")
    private fun expansionConfigDoc() = workspaceDoc().collection("config").document("fleet_expansion")

    override suspend fun ensureSeedDataInitialized(): Result<Unit> {
        return try {
            val vehiclesSnap = vehiclesCollection().limit(1).get().await()
            val tariffsSnap = tariffsCollection().limit(1).get().await()
            val bookingsSnap = bookingsCollection().limit(1).get().await()
            val profilesSnap = profilesCollection().limit(1).get().await()
            val configSnap = expansionConfigDoc().get().await()

            val batch = db.batch()
            var hasWrites = false

            if (tariffsSnap.isEmpty) {
                DindigulSeedData.defaultTariffPayloads(workspaceId).forEach { (id, data) ->
                    batch.set(tariffsCollection().document(id), data)
                    hasWrites = true
                }
            }
            if (vehiclesSnap.isEmpty) {
                DindigulSeedData.defaultVehiclePayloads(workspaceId).forEach { (id, data) ->
                    batch.set(vehiclesCollection().document(id), data)
                    hasWrites = true
                }
            }
            if (bookingsSnap.isEmpty) {
                DindigulSeedData.defaultBookingPayloads(workspaceId).forEach { (id, data) ->
                    batch.set(bookingsCollection().document(id), data)
                    hasWrites = true
                }
            }
            if (profilesSnap.isEmpty) {
                DindigulSeedData.defaultProfilePayloads(workspaceId).forEach { (id, data) ->
                    batch.set(profilesCollection().document(id), data)
                    hasWrites = true
                }
            }
            if (!configSnap.exists()) {
                batch.set(expansionConfigDoc(), DindigulSeedData.defaultFleetExpansionPayload(workspaceId))
                hasWrites = true
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "trial_workspaces/$workspaceId/seed")
            Result.failure(e)
        }
    }

    override fun observeBookings(): Flow<List<Booking>> = callbackFlow {
        val path = "trial_workspaces/$workspaceId/bookings"
        val registration = bookingsCollection()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeVehicles(): Flow<List<FleetVehicle>> = callbackFlow {
        val path = "trial_workspaces/$workspaceId/vehicles"
        val registration = vehiclesCollection()
            .orderBy("regNumber", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FleetVehicle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeTariffs(): Flow<List<TariffPlan>> = callbackFlow {
        val path = "trial_workspaces/$workspaceId/tariffs"
        val registration = tariffsCollection()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val order = mapOf(
                    VehicleSeatCategory.SEATER_4.name to 0,
                    VehicleSeatCategory.SEATER_7.name to 1,
                    VehicleSeatCategory.SEATER_12_PLUS.name to 2
                )
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(TariffPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty().sortedBy { order[it.category] ?: 9 }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeProfiles(): Flow<List<UserProfileRecord>> = callbackFlow {
        val path = "trial_workspaces/$workspaceId/profiles"
        val registration = profilesCollection()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val order = mapOf(
                    UserRole.CUSTOMER.name to 0,
                    UserRole.DRIVER.name to 1,
                    UserRole.MANAGER.name to 2,
                    UserRole.OWNER.name to 3
                )
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(UserProfileRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty().sortedBy { order[it.role] ?: 9 }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeFleetExpansionConfig(): Flow<FleetExpansionConfig> = callbackFlow {
        val path = "trial_workspaces/$workspaceId/config/fleet_expansion"
        val registration = expansionConfigDoc()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    close(error)
                    return@addSnapshotListener
                }
                val cfg = snapshot?.toObject(
                    FleetExpansionConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: FleetExpansionConfig(workspaceId = workspaceId)
                trySend(cfg)
            }
        awaitClose { registration.remove() }
    }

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
        val refCode = "MT-DGL-${Random.nextInt(1000, 9999)}"
        val docRef = bookingsCollection().document("bkg_${refCode.lowercase()}")
        val payload = mapOf(
            "workspaceId" to workspaceId,
            "bookingRef" to refCode,
            "customerName" to customerName.trim().take(80),
            "customerMobile" to customerMobile.trim().take(20),
            "pickupLocation" to pickupLocation.trim().take(140),
            "dropLocation" to dropLocation.trim().take(140),
            "tripType" to tripType.name,
            "journeyDate" to journeyDate.trim().take(32),
            "journeyDateEpochDay" to journeyDateEpochDay.coerceIn(19000L, 40000L),
            "pickupTime" to pickupTime.trim().take(24),
            "passengerCount" to passengerCount.coerceIn(1L, 24L),
            "vehicleCategory" to vehicleCategory.name,
            "status" to BookingStatus.PENDING.name,
            "assignedVehicleId" to "",
            "assignedVehicleReg" to "",
            "assignedDriverName" to "",
            "assignedDriverMobile" to "",
            "estimatedDistanceKm" to estimatedDistanceKm.coerceIn(0.0, 5000.0),
            "estimatedFareInr" to estimatedFareInr.coerceIn(0L, 500000L),
            "finalFareInr" to 0L,
            "etaMinutes" to 12L,
            "progressPercent" to 0L,
            "notes" to notes.trim().take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(refCode)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun assignBookingToVehicle(booking: Booking, vehicle: FleetVehicle): Result<Unit> {
        val validation = DispatchValidator.validateVehicleAssignment(booking, vehicle)
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalStateException(validation.message))
        }
        val bookingDoc = bookingsCollection().document(booking.id)
        val vehicleDoc = vehiclesCollection().document(vehicle.id)
        return try {
            val batch = db.batch()
            if (booking.assignedVehicleId.isNotBlank() && booking.assignedVehicleId != vehicle.id) {
                val prevVehicleDoc = vehiclesCollection().document(booking.assignedVehicleId)
                batch.update(
                    prevVehicleDoc,
                    mapOf(
                        "availabilityStatus" to VehicleAvailability.AVAILABLE.name,
                        "currentTripRef" to "",
                        "speedKmh" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                bookingDoc,
                mapOf(
                    "status" to BookingStatus.ASSIGNED.name,
                    "assignedVehicleId" to vehicle.id,
                    "assignedVehicleReg" to vehicle.regNumber,
                    "assignedDriverName" to vehicle.driverName,
                    "assignedDriverMobile" to vehicle.driverMobile,
                    "etaMinutes" to 10L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                vehicleDoc,
                mapOf(
                    "availabilityStatus" to VehicleAvailability.ON_TRIP.name,
                    "onDuty" to true,
                    "currentTripRef" to booking.bookingRef,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun startTrip(booking: Booking): Result<Unit> {
        val validation = DispatchValidator.validateStatusTransition(booking, BookingStatus.ACTIVE)
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalStateException(validation.message))
        }
        val bookingDoc = bookingsCollection().document(booking.id)
        return try {
            bookingDoc.update(
                mapOf(
                    "status" to BookingStatus.ACTIVE.name,
                    "etaMinutes" to 25L,
                    "progressPercent" to 15L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun updateActiveTripProgress(
        booking: Booking,
        progressPercent: Long,
        etaMinutes: Long
    ): Result<Unit> {
        val validation = DispatchValidator.validateStatusTransition(booking, BookingStatus.ACTIVE)
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalStateException(validation.message))
        }
        val bookingDoc = bookingsCollection().document(booking.id)
        return try {
            bookingDoc.update(
                mapOf(
                    "status" to BookingStatus.ACTIVE.name,
                    "progressPercent" to progressPercent.coerceIn(0L, 100L),
                    "etaMinutes" to etaMinutes.coerceIn(0L, 1440L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun completeTrip(
        booking: Booking,
        vehicle: FleetVehicle?,
        finalFareInr: Long
    ): Result<Unit> {
        val validation = DispatchValidator.validateStatusTransition(booking, BookingStatus.COMPLETED)
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalStateException(validation.message))
        }
        val safeFare = finalFareInr.coerceIn(0L, 500000L)
        val bookingDoc = bookingsCollection().document(booking.id)
        return try {
            val batch = db.batch()
            batch.update(
                bookingDoc,
                mapOf(
                    "status" to BookingStatus.COMPLETED.name,
                    "finalFareInr" to safeFare,
                    "etaMinutes" to 0L,
                    "progressPercent" to 100L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (vehicle != null && vehicle.id.isNotBlank()) {
                val vehicleDoc = vehiclesCollection().document(vehicle.id)
                batch.update(
                    vehicleDoc,
                    mapOf(
                        "availabilityStatus" to VehicleAvailability.AVAILABLE.name,
                        "currentTripRef" to "",
                        "speedKmh" to 0L,
                        "totalTripsCount" to (vehicle.totalTripsCount + 1L),
                        "totalRevenueInr" to (vehicle.totalRevenueInr + safeFare),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun cancelBooking(
        booking: Booking,
        assignedVehicle: FleetVehicle?,
        reason: String
    ): Result<Unit> {
        val validation = DispatchValidator.validateStatusTransition(booking, BookingStatus.CANCELLED)
        if (validation is ValidationResult.Invalid) {
            return Result.failure(IllegalStateException(validation.message))
        }
        val bookingDoc = bookingsCollection().document(booking.id)
        return try {
            val batch = db.batch()
            batch.update(
                bookingDoc,
                mapOf(
                    "status" to BookingStatus.CANCELLED.name,
                    "etaMinutes" to 0L,
                    "notes" to reason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (assignedVehicle != null && assignedVehicle.id.isNotBlank()) {
                val vehicleDoc = vehiclesCollection().document(assignedVehicle.id)
                batch.update(
                    vehicleDoc,
                    mapOf(
                        "availabilityStatus" to if (assignedVehicle.onDuty) VehicleAvailability.AVAILABLE.name else VehicleAvailability.OFFLINE.name,
                        "currentTripRef" to "",
                        "speedKmh" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleVehicleDuty(vehicle: FleetVehicle, onDuty: Boolean): Result<Unit> {
        val vehicleDoc = vehiclesCollection().document(vehicle.id)
        val nextAvailability = when {
            !onDuty -> VehicleAvailability.OFFLINE.name
            vehicle.currentTripRef.isNotBlank() -> VehicleAvailability.ON_TRIP.name
            else -> VehicleAvailability.AVAILABLE.name
        }
        return try {
            vehicleDoc.update(
                mapOf(
                    "onDuty" to onDuty,
                    "availabilityStatus" to nextAvailability,
                    "speedKmh" to if (onDuty) vehicle.speedKmh else 0L,
                    "gpsActive" to if (onDuty) vehicle.gpsActive else false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, vehicleDoc.path)
            Result.failure(e)
        }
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
        val cleanReg = regNumber.trim().uppercase().take(24)
        if (cleanReg.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid registration number (e.g., TN 57 AX 1234)."))
        }
        val cleanModel = modelName.trim().take(60)
        if (cleanModel.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a valid vehicle model name."))
        }
        val cleanDriver = driverName.trim().take(80)
        if (cleanDriver.length < 2) {
            return Result.failure(IllegalArgumentException("Enter driver name (at least 2 characters)."))
        }
        val cleanMobile = driverMobile.replace("[\\s\\-()]".toRegex(), "").take(20)
        if (cleanMobile.length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit driver mobile number."))
        }

        val docId = "veh_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
        val docRef = vehiclesCollection().document(docId)
        val payload = mapOf(
            "workspaceId" to workspaceId,
            "regNumber" to cleanReg,
            "modelName" to cleanModel,
            "category" to category.name,
            "fleetTier" to fleetTier.name,
            "seatCapacity" to seatCapacity.coerceIn(4L, 24L),
            "driverName" to cleanDriver,
            "driverMobile" to cleanMobile,
            "driverLicense" to driverLicense.trim().take(40),
            "availabilityStatus" to VehicleAvailability.AVAILABLE.name,
            "onDuty" to true,
            "currentTripRef" to "",
            "currentLocationName" to "Max Track Main Yard (Depot)",
            "latitude" to DindigulLocations.CENTER_LAT,
            "longitude" to DindigulLocations.CENTER_LNG,
            "speedKmh" to 0L,
            "routeName" to "Dindigul Central Hub",
            "gpsActive" to false,
            "gpsLastUpdatedMillis" to 0L,
            "insuranceExpiry" to insuranceExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
            "permitExpiry" to permitExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
            "fitnessExpiry" to fitnessExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
            "nextServiceDue" to nextServiceDue.trim().ifBlank { "15 Jun 2027" }.take(40),
            "serviceAlert" to false,
            "totalTripsCount" to 0L,
            "totalRevenueInr" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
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
        val cleanModel = modelName.trim().take(60)
        val cleanDriver = driverName.trim().take(80)
        val cleanMobile = driverMobile.replace("[\\s\\-()]".toRegex(), "").take(20)
        if (cleanModel.length < 2 || cleanDriver.length < 2 || cleanMobile.length < 10) {
            return Result.failure(IllegalArgumentException("Provide valid model, driver name, and 10-digit mobile."))
        }
        val vehicleDoc = vehiclesCollection().document(vehicle.id)
        return try {
            vehicleDoc.update(
                mapOf(
                    "modelName" to cleanModel,
                    "category" to category.name,
                    "fleetTier" to fleetTier.name,
                    "seatCapacity" to seatCapacity.coerceIn(4L, 24L),
                    "driverName" to cleanDriver,
                    "driverMobile" to cleanMobile,
                    "driverLicense" to driverLicense.trim().take(40),
                    "availabilityStatus" to availabilityStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, vehicleDoc.path)
            Result.failure(e)
        }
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
        val vehicleDoc = vehiclesCollection().document(vehicle.id)
        return try {
            vehicleDoc.update(
                mapOf(
                    "insuranceExpiry" to insuranceExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
                    "permitExpiry" to permitExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
                    "fitnessExpiry" to fitnessExpiry.trim().ifBlank { "31 Dec 2027" }.take(24),
                    "nextServiceDue" to nextServiceDue.trim().ifBlank { "15 Jun 2027" }.take(40),
                    "serviceAlert" to serviceAlert,
                    "availabilityStatus" to availabilityStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, vehicleDoc.path)
            Result.failure(e)
        }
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
        val vehicleDoc = vehiclesCollection().document(vehicleId)
        return try {
            vehicleDoc.update(
                mapOf(
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "speedKmh" to speedKmh.coerceIn(0L, 220L),
                    "currentLocationName" to locationName.trim().take(120),
                    "routeName" to routeName.trim().take(120),
                    "onDuty" to true,
                    "gpsActive" to true,
                    "gpsLastUpdatedMillis" to gpsTimestampMillis.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, vehicleDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun markVehicleGpsInactive(vehicleId: String): Result<Unit> {
        val vehicleDoc = vehiclesCollection().document(vehicleId)
        return try {
            vehicleDoc.update(
                mapOf(
                    "gpsActive" to false,
                    "speedKmh" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, vehicleDoc.path)
            Result.failure(e)
        }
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
        val tariffDoc = tariffsCollection().document(tariff.id)
        val nextSubtitle = if (hillChargeInr != null) {
            com.example.data.model.TourAndTariffEngine.encodeHillChargeInSubtitle(tariff.subtitle, hillChargeInr)
        } else {
            tariff.subtitle
        }
        return try {
            tariffDoc.update(
                mapOf(
                    "subtitle" to nextSubtitle.take(120),
                    "baseFareInr" to baseFareInr.coerceIn(0L, 100000L),
                    "baseKmIncluded" to baseKmIncluded.coerceIn(0L, 500L),
                    "perKmRateInr" to perKmRateInr.coerceIn(0L, 500L),
                    "outstationPerKmInr" to outstationPerKmInr.coerceIn(0L, 500L),
                    "driverBattaInr" to driverBattaInr.coerceIn(0L, 10000L),
                    "waitingChargePerHourInr" to waitingChargePerHourInr.coerceIn(0L, 5000L),
                    "airportFlatFareInr" to airportFlatFareInr.coerceIn(0L, 50000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, tariffDoc.path)
            Result.failure(e)
        }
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
        val cleanName = fullName.trim().take(80)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Profile name must be at least 2 characters."))
        }
        val targetDocId = docId?.trim()?.ifBlank { null } ?: role.docId
        val docRef = profilesCollection().document(targetDocId)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "phone" to phone.trim().take(20),
                        "email" to email.trim().take(100),
                        "addressOrBranch" to addressOrBranch.trim().take(160),
                        "badgeOrLicense" to badgeOrLicense.trim().take(60),
                        "assignedVehicleReg" to assignedVehicleReg.trim().take(32),
                        "photoUri" to photoUri.trim().take(500),
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "workspaceId" to workspaceId,
                        "role" to role.name,
                        "fullName" to cleanName,
                        "phone" to phone.trim().take(20),
                        "email" to email.trim().take(100),
                        "addressOrBranch" to addressOrBranch.trim().take(160),
                        "badgeOrLicense" to badgeOrLicense.trim().take(60),
                        "assignedVehicleReg" to assignedVehicleReg.trim().take(32),
                        "photoUri" to photoUri.trim().take(500),
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateFleetExpansionConfig(
        ownFleetEnabled: Boolean,
        partnerFleetEnabled: Boolean,
        independentFleetEnabled: Boolean,
        unlimitedBookingsEnabled: Boolean
    ): Result<Unit> {
        val docRef = expansionConfigDoc()
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "ownFleetEnabled" to ownFleetEnabled,
                        "partnerFleetEnabled" to partnerFleetEnabled,
                        "independentFleetEnabled" to independentFleetEnabled,
                        "unlimitedBookingsEnabled" to unlimitedBookingsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "workspaceId" to workspaceId,
                        "ownFleetEnabled" to ownFleetEnabled,
                        "partnerFleetEnabled" to partnerFleetEnabled,
                        "independentFleetEnabled" to independentFleetEnabled,
                        "unlimitedBookingsEnabled" to unlimitedBookingsEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }
}
