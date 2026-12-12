package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.MaxTrackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MaxTrackRobolectricUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `positive - splash opens directly to Home with zero login screen and all 4 tabs plus 9-tile Fleet navigate`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = true, splashDurationMillis = 0L)
            }
        }

        // Splash shows MAX TRACK and JK LABS TN57
        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeRule.onNodeWithText("JK LABS TN57").assertIsDisplayed()

        // Tapping splash enters Home directly (no Google Sign-In / login gate)
        composeRule.onNodeWithTag("splash_screen").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_book").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_track").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_tour").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_fleet").assertIsDisplayed()

        // Verify zero Google Sign-In button exists
        assertTrue(composeRule.onAllNodesWithText("SIGN IN WITH GOOGLE", ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Tab 2: Live Track (merged Trip Status + GPS + Digital Invoice + Support)
        composeRule.onNodeWithTag("nav_tab_track").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_trip_status_hub").assertIsDisplayed()

        // Tab 3: Tour Packages
        composeRule.onNodeWithTag("nav_tab_tour").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tour_packages_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_card_tour_kodaikanal").assertExists()

        // Tab 4: Fleet 9-Tile Command Center
        composeRule.onNodeWithTag("nav_tab_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_command_grid_9").assertIsDisplayed()
        composeRule.onNodeWithTag("fleet_tile_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dynamic_tariff_master_card").assertExists()
    }

    @Test
    fun `positive - Tamil default core language, segmented Tamil-EN toggle, minimalist header, and decluttered Tab 1`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Default language MUST be Tamil on launch
        composeRule.onNodeWithTag("header_language_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_opt_ta").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_opt_en").assertIsDisplayed()
        composeRule.onNodeWithTag("header_emergency_call_button").assertIsDisplayed()
        composeRule.onNodeWithText("பிக்-அப் இடம்").assertIsDisplayed()
        composeRule.onNodeWithText("செல்லும் இடம்").assertIsDisplayed()
        composeRule.onNodeWithText("கார்களைப் பார்க்கவும்").assertIsDisplayed()
        composeRule.onNodeWithTag("use_my_location_btn").assertIsDisplayed()

        // Zero header clutter or floating suggestion / preset location chips
        assertTrue(composeRule.onAllNodesWithTag("header_profile_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("ai_sample_tamil_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("ai_sample_sabarimala_btn").fetchSemanticsNodes().isEmpty())

        // Switch Tamil -> English via segmented pill
        composeRule.onNodeWithTag("lang_opt_en").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pickup Location").assertIsDisplayed()
        composeRule.onNodeWithText("Drop Location").assertIsDisplayed()
        composeRule.onNodeWithText("View Available Cabs").assertIsDisplayed()

        // Switch back English -> Tamil via segmented pill
        composeRule.onNodeWithTag("lang_opt_ta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("பிக்-அப் இடம்").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp-xhdpi")
    fun `compatibility - expanded tablet layout renders navigation rail and fleet command center without crash`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_book").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_tile_mytrip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_section_vehicles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_dashboard_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_add_vehicle_button").assertIsDisplayed()
    }

    @Test
    fun `positive - Travel Consultant dialog opens from clean AI bar, shows Sabarimala live-tariff breakdown, and dispatches booking to Fleet`() {
        val fake = FakeMaxTrackDataSource()
        val initialCount = fake.bookingsFlow.value.size

        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Open Live Travel Consultant dialog from the minimalist Tab 1 AI bar sparkle button
        composeRule.onNodeWithTag("ai_concierge_parse_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("travel_consultant_dialog").assertIsDisplayed()

        // Tap Sabarimala 2d • 7 Pax AC sample chip inside Consultant modal
        composeRule.onNodeWithTag("consultant_sample_sabarimala_en").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("consultant_fare_breakdown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("consultant_fare_breakdown").assertExists()

        // Scroll CTA into viewport and tap Confirm & Auto-Fill Booking -> dispatches into Owner's Fleet queue
        composeRule.onNodeWithTag("consultant_confirm_autofill_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            fake.bookingsFlow.value.size == initialCount + 1
        }
        assertTrue(
            fake.bookingsFlow.value.any {
                it.dropLocation == "Sabarimala (Pamba / Nilakkal)" && it.passengerCount == 7L
            }
        )
    }

    @Test
    fun `positive - 6-tile quick destination bar auto-fills route, More tile opens 100+ directory in Tab 3, and tapping any tile transfers back to My Trip`() {
        val fake = FakeMaxTrackDataSource()
        assertTrue(com.example.data.model.DestinationDirectory.allDestinations.size >= 100)

        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // 3x2 Quick Destination Grid appears directly on Tab 1
        composeRule.onNodeWithTag("quick_dest_grid_6").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_tile_quick_tirupati_temple").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_dest_badge").assertIsDisplayed()

        // Tap Tile 6 ("மேலும் / More +") -> switches directly to Tab 3 ("Tour") 100+ Directory
        composeRule.onNodeWithTag("quick_tile_quick_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tour_packages_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tour_search_input").assertIsDisplayed()

        // Filter by Railway Stations & search Madurai Junction
        composeRule.onNodeWithTag("tour_cat_tab_railway").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tour_search_input").performTextInput("Madurai")
        composeRule.waitForIdle()

        // Tap Madurai Junction tile -> transfers directly into Tab 1 ("My Trip")
        composeRule.onNodeWithTag("tour_card_dest_madurai_jn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_step_1").assertIsDisplayed()
        composeRule.onNodeWithText("Madurai Railway Junction (MDU)").assertExists()
    }
}
