package com.example

import com.example.ai.MaxTrackAiService
import com.example.data.model.DestinationDirectory
import com.example.data.model.SlotAvailabilityEngine
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TripRouteMode
import com.example.data.model.TripType
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TollgateAnalyzerTest {

    @Before
    fun setUp() {
        TollgateAnalyzer.updateActiveConfig(TollgateAnalyzer.defaultConfig)
    }

    @After
    fun tearDown() {
        TollgateAnalyzer.updateActiveConfig(TollgateAnalyzer.defaultConfig)
    }

    @Test
    fun maduraiAirport_oneWay_and_roundTrip_sedan_vs_suv_withDefault10PercentBuffer() {
        val owSedan = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Madurai Airport (IXM)",
            routeMode = TripRouteMode.ONE_WAY,
            vehicleCategory = VehicleSeatCategory.SEATER_4
        )
        assertTrue(owSedan.autoIncluded)
        assertEquals(1, owSedan.plazaCount)
        assertEquals(85, owSedan.baseTollInr)
        assertEquals(10, owSedan.bufferPercent)
        assertEquals(9, owSedan.bufferAmountInr)
        assertEquals(94, owSedan.totalTollWithBufferInr)
        assertTrue(owSedan.lineItemLabelTa.contains("டோல்கேட் கட்டணம்"))
        assertTrue(owSedan.lineItemLabelTa.contains("1 டோல் பிளாசா"))
        assertTrue(owSedan.lineItemLabelEn.contains("1 Plaza"))
        assertFalse(owSedan.lineItemLabelTa.contains("%"))
        assertFalse(owSedan.lineItemLabelEn.contains("buffer", ignoreCase = true))

        val rtSuv = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Madurai Airport (IXM)",
            routeMode = TripRouteMode.ROUND_TRIP,
            vehicleCategory = VehicleSeatCategory.SEATER_7
        )
        assertEquals(2, rtSuv.plazaCount)
        assertTrue(rtSuv.baseTollInr > owSedan.baseTollInr)
        assertEquals(
            rtSuv.baseTollInr + kotlin.math.round(rtSuv.baseTollInr * 0.10 + 1e-9).toInt(),
            rtSuv.totalTollWithBufferInr
        )
    }

    @Test
    fun chennai_sabarimala_tirupati_and_kodaikanalGhat_detection() {
        val chennaiRt = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Chennai Central Station",
            routeMode = TripRouteMode.ROUND_TRIP,
            vehicleCategory = VehicleSeatCategory.SEATER_4
        )
        assertEquals(14, chennaiRt.plazaCount)
        assertTrue(chennaiRt.totalTollWithBufferInr > 800)

        val tirupatiRt = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Tirupati Balaji Temple",
            routeMode = TripRouteMode.ROUND_TRIP,
            vehicleCategory = VehicleSeatCategory.SEATER_7
        )
        assertEquals(12, tirupatiRt.plazaCount)
        assertTrue(tirupatiRt.totalTollWithBufferInr > 1200)

        val kodaiGhat = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Kodaikanal Hill Station",
            routeMode = TripRouteMode.ROUND_TRIP,
            vehicleCategory = VehicleSeatCategory.SEATER_4
        )
        assertEquals(0, kodaiGhat.plazaCount)
        assertEquals(0, kodaiGhat.totalTollWithBufferInr)
    }

    @Test
    fun ownerRemoteControl_bufferOverride_and_toggle_syncAcrossBookingTourAndAi() = runBlocking {
        val fake = FakeMaxTrackDataSource()
        val tariffs = fake.tariffsFlow.value
        val vehicles = fake.vehiclesFlow.value
        val maduraiDest = DestinationDirectory.allDestinations.first { it.id == "tour_madurai_airport" }

        val base10Fare = DestinationDirectory.computeDestinationFare(maduraiDest, VehicleSeatCategory.SEATER_4, tariffs)

        // Update owner config: +20% buffer and Madurai Sedan OW toll ₹150 (total = ₹180, delta = +₹86 vs ₹94)
        val updatedCorridors = TollgateAnalyzer.defaultCorridors.map {
            if (it.id == "corridor_madurai") it.copy(sedanOneWayInr = 150, sedanRoundTripInr = 233) else it
        }
        val config20 = TollgateRemoteConfig(
            autoIncludeToll = true,
            tollBufferPercent = 20,
            corridors = updatedCorridors
        )
        TollgateAnalyzer.updateActiveConfig(config20)

        val updated20Fare = DestinationDirectory.computeDestinationFare(maduraiDest, VehicleSeatCategory.SEATER_4, tariffs, tollgateConfig = config20)
        assertEquals(base10Fare + 86L, updated20Fare)

        // Verify SlotAvailabilityEngine attaches updated tollAnalysis to offers
        val slot = SlotAvailabilityEngine.evaluateFleetSlotAvailability(
            vehicles = vehicles,
            existingBookings = emptyList(),
            tariffs = tariffs,
            pickup = "Dindigul Bus Stand",
            drop = "Madurai Airport (IXM)",
            tripType = TripType.AIRPORT,
            routeMode = TripRouteMode.ONE_WAY,
            journeyDateEpochDay = currentEpochDay() + 1,
            pickupTime12h = "09:00 AM",
            passengerCount = 3,
            tollgateConfig = config20
        )
        assertTrue(slot.activeOffers.isNotEmpty())
        val sedanOffer = slot.activeOffers.first { it.seatCategory == VehicleSeatCategory.SEATER_4 }
        assertEquals(180, sedanOffer.tollAnalysis.totalTollWithBufferInr)
        assertEquals(20, sedanOffer.tollAnalysis.bufferPercent)

        // Verify AI Travel Consultant uses live owner tollgateConfig
        val parsed = MaxTrackAiService.parseLocalQuickBook("Madurai Airport 3 people", AppLanguage.EN, vehicles, emptyList(), tariffs)
        val aiReply = MaxTrackAiService.buildLocalConsultantReply(
            query = "Madurai Airport 3 people",
            parsed = parsed,
            vehicles = vehicles,
            existingBookings = emptyList(),
            tariffs = tariffs,
            tollgateConfig = config20
        )
        assertEquals(180, aiReply.fareBreakdown.tollAnalysis?.totalTollWithBufferInr)

        // Verify autoIncludeToll = false drops toll to ₹0
        val disabledConfig = config20.copy(autoIncludeToll = false)
        val disabledToll = TollgateAnalyzer.analyzeRoute(
            pickup = "Dindigul Bus Stand",
            drop = "Madurai Airport (IXM)",
            routeMode = TripRouteMode.ONE_WAY,
            vehicleCategory = VehicleSeatCategory.SEATER_4,
            config = disabledConfig
        )
        assertFalse(disabledToll.autoIncluded)
        assertEquals(0, disabledToll.totalTollWithBufferInr)
    }
}
