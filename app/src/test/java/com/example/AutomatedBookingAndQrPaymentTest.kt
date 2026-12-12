package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AcVariant
import com.example.data.model.Booking
import com.example.data.model.BookingAdvanceStatus
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.CustomerProfileStore
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.SlotAvailabilityEngine
import com.example.data.model.TripRouteMode
import com.example.data.model.TripType
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.theme.MaxTrackTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class AutomatedBookingAndQrPaymentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        OwnerPaymentMasterStore.updateInMemoryConfig(OwnerPaymentMasterConfig())
        CustomerProfileStore.clearForTest(ApplicationProvider.getApplicationContext<Context>())
    }

    @After
    fun tearDown() {
        OwnerPaymentMasterStore.updateInMemoryConfig(OwnerPaymentMasterConfig())
        CustomerProfileStore.clearForTest(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun `unit - OwnerPaymentMasterEngine computes advance breakdown, UPI deep link, and notes tag under 300 chars`() {
        val cfg25 = OwnerPaymentMasterConfig(advancePercent = 25, upiId = "jkrd999444@okicici")
        val bd25 = OwnerPaymentMasterEngine.computeAdvanceBreakdown(totalFareInr = 4000, config = cfg25)
        assertEquals(25, bd25.advancePercent)
        assertEquals(1000, bd25.advanceAmountInr)
        assertEquals(3000, bd25.balanceAfterRideInr)

        val cfg30 = cfg25.copy(advancePercent = 30)
        val bd30 = OwnerPaymentMasterEngine.computeAdvanceBreakdown(totalFareInr = 4000, config = cfg30)
        assertEquals(1200, bd30.advanceAmountInr)
        assertEquals(2800, bd30.balanceAfterRideInr)

        val upi = OwnerPaymentMasterEngine.buildUpiPaymentUri(
            upiId = "jkrd999444@okicici",
            merchantName = "MAX TRACK CALL TAXI",
            amountInr = 1200,
            bookingRef = "MT-PAY-101"
        )
        assertTrue(upi.startsWith("upi://pay?pa=jkrd999444%40okicici"))
        assertTrue(upi.contains("am=1200.00"))
        assertTrue(upi.contains("cu=INR"))

        val paidTag = OwnerPaymentMasterEngine.buildAdvancePaymentTag(
            paid = true,
            advanceAmountInr = 1200,
            utrRef = "412890123456"
        )
        assertEquals("[PAY:PAID|ADV:1200|UTR:412890123456]", paidTag)

        val notes = SlotAvailabilityEngine.buildWizardNotes(
            routeMode = TripRouteMode.ROUND_TRIP,
            acVariant = AcVariant.AC,
            durationMinutes = 120,
            selectedModel = "Maruti Dzire",
            otpVerified = true,
            paymentTag = paidTag,
            extraNotes = "Dindigul-Palani-Highway (2 Plazas +10% Buffer: Rs.240)"
        )
        assertTrue("Booking notes must stay < 300 chars for Firestore rules", notes.length <= 295)
        assertTrue(notes.contains(paidTag))

        val booking = Booking(
            id = "bk_u1",
            bookingRef = "MT-PAY-101",
            estimatedFareInr = 4000L,
            notes = notes
        )
        val parsed = OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
            booking = booking,
            config = cfg30,
            verifications = emptyMap()
        )
        assertEquals(BookingAdvanceStatus.PAID, parsed.status)
        assertEquals(1200, parsed.advanceAmountInr)
        assertEquals(2800, parsed.balanceAfterRideInr)
        assertEquals("412890123456", parsed.utrRef)

        val verifiedOverride = OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
            booking = Booking(id = "bk_u2", bookingRef = "MT-PEND-202", estimatedFareInr = 3600L, notes = "[PAY:PEND|ADV:900]"),
            config = cfg25,
            verifications = mapOf(
                "MT-PEND-202" to BookingPaymentVerification(
                    status = BookingAdvanceStatus.PAID,
                    advanceAmountInr = 900,
                    utrRef = "UTR9988"
                )
            )
        )
        assertEquals(BookingAdvanceStatus.PAID, verifiedOverride.status)
        assertEquals(2700, verifiedOverride.balanceAfterRideInr)
    }

    @Test
    fun `positive - Owner updates Advance Percent in Fleet Tile 4 and syncs live to Tab 3 Tours`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Navigate to Tab 4 Fleet -> Tile 4
        composeRule.onNodeWithTag("nav_tab_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_tile_fleet").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("owner_payment_qr_master_card").performScrollTo().assertExists()
        composeRule.onNodeWithTag("owner_adv_pill_30").performScrollTo().performClick()
        composeRule.onNodeWithTag("owner_payment_save_sync_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("owner_payment_sync_banner").assertExists()

        // Switch to Tab 3 Tours and verify 30% Advance propagates live
        composeRule.onNodeWithTag("nav_tab_tour").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tour_live_tariff_strip").onChild().assertTextContains("30%", substring = true)
        composeRule.onNodeWithTag("tour_directory_grid")
            .performScrollToNode(hasTestTag("tour_card_tour_palani"))
        composeRule.onNodeWithTag("tour_advance_tour_palani", useUnmergedTree = true)
            .assertTextContains("30%", substring = true)
    }

    @Test
    fun `positive - Tab 1 Step 3 shows Advance QR card, accepts UTR and Paid toggle, and saves PAY PAID booking`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Step 1 -> select Palani quick tile & proceed to Step 2
        composeRule.onNodeWithTag("quick_tile_quick_palani_temple").performClick()
        composeRule.onNodeWithTag("wizard_step1_next").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_step_2").assertIsDisplayed()

        // Step 2 -> proceed to Step 3
        composeRule.onNodeWithTag("wizard_step2_next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_step_3").assertIsDisplayed()

        // Step 3 -> Verify Advance QR card & mark paid with UTR
        composeRule.onNodeWithTag("step3_advance_qr_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("merchant_qr_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("step3_advance_status_badge").assertTextContains("PAYMENT PENDING", substring = true)

        composeRule.onNodeWithTag("utr_ref_input").performScrollTo().performTextInput("412890123456")
        composeRule.onNodeWithTag("mark_advance_paid_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("step3_advance_status_badge").assertTextContains("ADVANCE PAID ✔", substring = true)

        // Complete OTP verification
        composeRule.onNodeWithTag("wizard_mobile_input").performScrollTo().performTextInput("9876543210")
        composeRule.onNodeWithTag("get_otp_btn").performClick()
        composeRule.waitForIdle()

        val otpTextNode = composeRule.onAllNodesWithText("OTP:", substring = true)
            .fetchSemanticsNodes()
            .firstOrNull()
        val rawOtp = otpTextNode?.config?.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text }
            .orEmpty()
        val digits = rawOtp.filter { it.isDigit() }.takeLast(4)

        composeRule.onNodeWithTag("otp_code_input").performScrollTo().performTextInput(digits)
        composeRule.waitForIdle()

        // Allow the OTP sent Snackbar to auto-dismiss so it does not overlap the pinned confirm button
        composeRule.mainClock.advanceTimeBy(4_500L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("confirm_booking_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertTrue(
            "Expected booking with UTR:412890123456 in ${fake.bookingsFlow.value.map { it.bookingRef + ':' + it.notes }}",
            fake.bookingsFlow.value.any { it.notes.contains("UTR:412890123456") }
        )

        composeRule.onNodeWithTag("booking_confirmed_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmed_payment_badge").assertTextContains("ADVANCE PAID ✔", substring = true)

        val savedBooking = fake.bookingsFlow.value.first { it.notes.contains("UTR:412890123456") }
        assertTrue(savedBooking.notes.contains("[PAY:PAID|ADV:"))
        assertTrue(savedBooking.notes.length <= 295)
    }

    @Test
    fun `positive - Live Track displays PAYMENT PENDING and flips to ADVANCE PAID when verified`() {
        val fake = FakeMaxTrackDataSource()
        fake.bookingsFlow.value = listOf(
            Booking(
                id = "bk_pend_1",
                workspaceId = "trial",
                bookingRef = "MT-PEND-777",
                customerName = "Ramesh",
                customerMobile = "9842100777",
                pickupLocation = "Dindigul Bus Stand",
                dropLocation = "Madurai Airport (IXM)",
                tripType = TripType.AIRPORT.name,
                journeyDate = "12 Dec 2026",
                journeyDateEpochDay = currentEpochDay(),
                pickupTime = "10:00 AM",
                passengerCount = 3L,
                vehicleCategory = VehicleSeatCategory.SEATER_4.name,
                status = BookingStatus.ASSIGNED.name,
                assignedVehicleId = "veh_tn57_02",
                assignedVehicleReg = "TN 57 AB 4502",
                assignedDriverName = "Driver 2",
                assignedDriverMobile = "9842145002",
                estimatedDistanceKm = 136.0,
                estimatedFareInr = 3600L,
                notes = "Airport pickup [PAY:PEND|ADV:900]"
            )
        )

        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_track").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("live_hub_payment_badge")
            .performScrollTo()
            .assertTextContains("PAYMENT PENDING", substring = true)

        composeRule.onNodeWithTag("live_hub_verify_advance_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("live_hub_payment_badge")
            .performScrollTo()
            .assertTextContains("ADVANCE PAID ✔", substring = true)
    }
}
