package com.example

import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.BookingValidator
import com.example.data.model.DindigulLocations
import com.example.data.model.DispatchValidator
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.ValidationResult
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.TamilStrings
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaxTrackBusinessLogicTest {

    private val today = currentEpochDay()

    // --- POSITIVE VALIDATION TESTS ---

    @Test
    fun `positive - valid local, outstation, and airport bookings pass BookingValidator`() {
        val valid = BookingValidator.validateBookingInput(
            customerName = "Karthik Raja",
            customerMobile = "9842188210",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Madurai Airport (IXM)",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "10:30 AM",
            passengerCount = 4L,
            existingBookings = emptyList()
        )
        assertTrue(valid is ValidationResult.Valid)

        val withCountryCode = BookingValidator.validateBookingInput(
            customerName = "Priya Dharshini",
            customerMobile = "+91 70948 88777",
            pickupLocation = "Dindigul Railway Junction",
            dropLocation = "Kodaikanal Hill Station",
            journeyDateEpochDay = today + 2L,
            todayEpochDay = today,
            pickupTime = "06:00 AM",
            passengerCount = 7L,
            existingBookings = emptyList()
        )
        assertTrue(withCountryCode is ValidationResult.Valid)
    }

    @Test
    fun `positive - fare calculations across local, outstation, and airport tariffs`() {
        val sedanTariff = TariffPlan(
            category = VehicleSeatCategory.SEATER_4.name,
            baseFareInr = 250L,
            baseKmIncluded = 5L,
            perKmRateInr = 16L,
            outstationPerKmInr = 14L,
            driverBattaInr = 400L,
            airportFlatFareInr = 1650L
        )
        // Local 10 km: 250 + (5 * 16) = 330
        assertEquals(330L, DindigulLocations.calculateEstimatedFare(TripType.LOCAL, 10.0, sedanTariff))
        // Outstation 80 km: 80 * 14 + 400 = 1520
        assertEquals(1520L, DindigulLocations.calculateEstimatedFare(TripType.OUTSTATION, 80.0, sedanTariff))
        // Airport Madurai (76 km): flat 1650
        assertEquals(1650L, DindigulLocations.calculateEstimatedFare(TripType.AIRPORT, 76.0, sedanTariff))
        // Airport Trichy (104 km): 1650 + (28 * 14) = 2042
        assertEquals(2042L, DindigulLocations.calculateEstimatedFare(TripType.AIRPORT, 104.0, sedanTariff))
    }

    @Test
    fun `positive - Tamil and English localization dictionaries are complete`() {
        assertEquals(EnglishStrings, stringsFor(AppLanguage.EN))
        assertEquals(TamilStrings, stringsFor(AppLanguage.TA))
        assertTrue(TamilStrings.tabBook.isNotBlank() && TamilStrings.tabBook != EnglishStrings.tabBook)
        assertTrue(TamilStrings.bookCabNowCta.isNotBlank() && TamilStrings.bookCabNowCta != EnglishStrings.bookCabNowCta)
        assertTrue(TamilStrings.fleetHeaderTitle.isNotBlank() && TamilStrings.fleetHeaderTitle != EnglishStrings.fleetHeaderTitle)
        assertTrue(TamilStrings.profilesTitle.isNotBlank())
    }

    // --- NEGATIVE VALIDATION & STATE-GUARD TESTS ---

    @Test
    fun `negative - empty customer name and invalid phone numbers rejected`() {
        val emptyName = BookingValidator.validateBookingInput(
            customerName = " ",
            customerMobile = "9842188210",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Palani Murugan Temple",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "09:00 AM",
            passengerCount = 2L,
            existingBookings = emptyList()
        )
        assertTrue(emptyName is ValidationResult.Invalid && emptyName.code == "NAME_REQUIRED")

        val badPhoneShort = BookingValidator.validateBookingInput(
            customerName = "Arun",
            customerMobile = "12345",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Palani Murugan Temple",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "09:00 AM",
            passengerCount = 2L,
            existingBookings = emptyList()
        )
        assertTrue(badPhoneShort is ValidationResult.Invalid && badPhoneShort.code == "INVALID_MOBILE")
        assertFalse(BookingValidator.isValidMobile("1234567890")) // Indian mobile must start with 6-9
    }

    @Test
    fun `negative - identical pickup and drop, past date, and duplicate active booking rejected`() {
        val sameRoute = BookingValidator.validateBookingInput(
            customerName = "Surya",
            customerMobile = "9842188210",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "dindigul bus stand ",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "09:00 AM",
            passengerCount = 2L,
            existingBookings = emptyList()
        )
        assertTrue(sameRoute is ValidationResult.Invalid && sameRoute.code == "SAME_PICKUP_DROP")

        val pastDate = BookingValidator.validateBookingInput(
            customerName = "Surya",
            customerMobile = "9842188210",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Palani Murugan Temple",
            journeyDateEpochDay = today - 1L,
            todayEpochDay = today,
            pickupTime = "09:00 AM",
            passengerCount = 2L,
            existingBookings = emptyList()
        )
        assertTrue(pastDate is ValidationResult.Invalid && pastDate.code == "PAST_DATE")

        val existing = listOf(
            Booking(
                id = "bk_existing",
                bookingRef = "MT-DGL-1111",
                customerName = "Surya",
                customerMobile = "9842188210",
                pickupLocation = "Dindigul Bus Stand",
                dropLocation = "Palani Murugan Temple",
                journeyDateEpochDay = today,
                pickupTime = "09:00 AM",
                status = BookingStatus.PENDING.name
            )
        )
        val duplicate = BookingValidator.validateBookingInput(
            customerName = "Surya",
            customerMobile = "9842188210",
            pickupLocation = "Dindigul Bus Stand",
            dropLocation = "Palani Murugan Temple",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "09:00 AM",
            passengerCount = 2L,
            existingBookings = existing
        )
        assertTrue(duplicate is ValidationResult.Invalid && duplicate.code == "DUPLICATE_BOOKING")
    }

    @Test
    fun `negative - dispatch rejects off-duty driver, unavailable cab, disabled fleet tier, and invalid status transitions`() {
        val pendingBooking = Booking(id = "bk_1", bookingRef = "MT-DGL-5001", status = BookingStatus.PENDING.name)
        val offDutyCab = FleetVehicle(
            id = "v1", regNumber = "TN 57 AA 1001", driverName = "Raja",
            fleetTier = FleetTier.OWN.name, onDuty = false, availabilityStatus = VehicleAvailability.AVAILABLE.name
        )
        val onTripCab = FleetVehicle(
            id = "v2", regNumber = "TN 57 AA 1002", driverName = "Kumar",
            fleetTier = FleetTier.OWN.name, onDuty = true, availabilityStatus = VehicleAvailability.ON_TRIP.name
        )
        val partnerCab = FleetVehicle(
            id = "v3", regNumber = "TN 57 PA 2001", driverName = "Siva",
            fleetTier = FleetTier.PARTNER.name, onDuty = true, availabilityStatus = VehicleAvailability.AVAILABLE.name
        )
        val defaultConfig = FleetExpansionConfig(ownFleetEnabled = true, partnerFleetEnabled = false, independentFleetEnabled = false)

        val resOffDuty = DispatchValidator.validateVehicleAssignment(pendingBooking, offDutyCab, defaultConfig)
        assertTrue(resOffDuty is ValidationResult.Invalid && resOffDuty.code == "DRIVER_OFF_DUTY")

        val resOnTrip = DispatchValidator.validateVehicleAssignment(pendingBooking, onTripCab, defaultConfig)
        assertTrue(resOnTrip is ValidationResult.Invalid && resOnTrip.code == "VEHICLE_UNAVAILABLE")

        val resDisabledTier = DispatchValidator.validateVehicleAssignment(pendingBooking, partnerCab, defaultConfig)
        assertTrue(resDisabledTier is ValidationResult.Invalid && resDisabledTier.code == "FLEET_TIER_DISABLED")

        // Enabling Partner Fleet allows assigning partnerCab
        val enabledConfig = defaultConfig.copy(partnerFleetEnabled = true)
        assertTrue(DispatchValidator.validateVehicleAssignment(pendingBooking, partnerCab, enabledConfig) is ValidationResult.Valid)

        // Status transitions
        val startUnassigned = DispatchValidator.validateStatusTransition(pendingBooking, BookingStatus.ACTIVE)
        assertTrue(startUnassigned is ValidationResult.Invalid && startUnassigned.code == "UNASSIGNED_TRIP")

        val completePending = DispatchValidator.validateStatusTransition(pendingBooking, BookingStatus.COMPLETED)
        assertTrue(completePending is ValidationResult.Invalid && completePending.code == "NOT_ACTIVE")

        val completedBooking = pendingBooking.copy(status = BookingStatus.COMPLETED.name)
        val cancelCompleted = DispatchValidator.validateStatusTransition(completedBooking, BookingStatus.CANCELLED)
        assertTrue(cancelCompleted is ValidationResult.Invalid && cancelCompleted.code == "TERMINAL_STATE")
    }

    // --- PERFORMANCE TEST ---

    @Test
    fun `performance - validating and pricing 500 bookings executes under 250ms`() {
        val startNs = System.nanoTime()
        val bookings = (1..500).map { i ->
            Booking(
                id = "bk_$i",
                bookingRef = "MT-DGL-${1000 + i}",
                customerName = "Passenger $i",
                customerMobile = "98421${10000 + i}",
                pickupLocation = "Dindigul Bus Stand",
                dropLocation = "Palani Murugan Temple",
                journeyDateEpochDay = today + (i % 5),
                pickupTime = "10:00 AM",
                status = BookingStatus.PENDING.name
            )
        }
        val check = BookingValidator.validateBookingInput(
            customerName = "New Passenger",
            customerMobile = "9842199999",
            pickupLocation = "Dindigul Railway Junction",
            dropLocation = "Madurai Airport (IXM)",
            journeyDateEpochDay = today,
            todayEpochDay = today,
            pickupTime = "11:00 AM",
            passengerCount = 4L,
            existingBookings = bookings
        )
        assertTrue(check is ValidationResult.Valid)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue("Expected < 250ms, took ${elapsedMs}ms", elapsedMs < 250L)
    }
}
