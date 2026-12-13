package com.example

import android.content.Context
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
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomerProfileStore
import com.example.ui.theme.MaxTrackTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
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

    @Before
    fun setUp() {
        CustomerProfileStore.clearForTest(ApplicationProvider.getApplicationContext<Context>())
    }

    @After
    fun tearDown() {
        CustomerProfileStore.clearForTest(ApplicationProvider.getApplicationContext<Context>())
    }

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
    fun `positive - Tamil default core language, circular EN-Tamil and install header buttons, and symmetrical 3-zone route card`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Default language MUST be Tamil on launch; circular toggle displays "EN"
        composeRule.onNodeWithTag("header_install_button").assertIsDisplayed()
        composeRule.onNodeWithTag("header_language_toggle").assertIsDisplayed()
        composeRule.onNodeWithText("EN").assertIsDisplayed()
        composeRule.onNodeWithTag("header_emergency_call_button").assertIsDisplayed()
        composeRule.onNodeWithText("பிக்-அப் இடம்").assertIsDisplayed()
        composeRule.onNodeWithText("செல்லும் இடம்", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("கார்களைப் பார்க்கவும்").assertExists()

        // Clean header with Menu, Install, Circular Language, Call icon only (no 24x7 SOS), Profile; symmetrical 3-zone inputs
        composeRule.onNodeWithTag("header_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("header_profile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("clean_location_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pickup_voice_btn").assertExists()
        composeRule.onNodeWithTag("use_my_location_btn").assertExists()
        composeRule.onNodeWithTag("ai_voice_btn").assertExists()
        composeRule.onNodeWithTag("drop_pin_selector_btn").assertExists()
        assertTrue(composeRule.onAllNodesWithText("24x7 SOS", ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("route_ai_strip").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("ai_concierge_input").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("step1_toll_summary").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("lang_opt_ta").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("lang_opt_en").fetchSemanticsNodes().isEmpty())

        // Tapping circular Install button opens App Download modal
        composeRule.onNodeWithTag("header_install_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_download_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("மூடு").performClick()
        composeRule.waitForIdle()

        // Tapping Drop 📍 pin button opens Popular Drop Selector dialog
        composeRule.onNodeWithTag("drop_pin_selector_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drop_pin_selector_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("மூடு").performClick()
        composeRule.waitForIdle()

        // Switch Tamil -> English via single circular toggle -> button flips to "தமிழ்"
        composeRule.onNodeWithTag("header_language_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("தமிழ்").assertIsDisplayed()
        composeRule.onNodeWithText("Pickup Location").assertIsDisplayed()
        composeRule.onNodeWithText("Drop Location", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("View Available Cabs").assertExists()

        // Switch back English -> Tamil via single circular toggle -> button flips to "EN"
        composeRule.onNodeWithTag("header_language_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("EN").assertIsDisplayed()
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

        // Open Live Travel Consultant dialog from integrated 🎤 voice button inside Route Card
        composeRule.onNodeWithTag("ai_voice_btn").performClick()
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

    @Test
    fun `positive - Left Side Drawer exposes 5 core items plus JK RD Partner dialog and Profile icon opens editable Customer Profile`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // 1. Open Left Side Drawer from Hamburger icon
        composeRule.onNodeWithTag("header_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("side_menu_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_about").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_bookings").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_tariff").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_terms").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_privacy").assertIsDisplayed()

        // 2. Tap Partner Card at drawer bottom -> JK RD INNOVATIONS dialog
        composeRule.onNodeWithTag("drawer_partner_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("jkrd_partner_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("JK RD INNOVATIONS").assertExists()
        composeRule.onNodeWithText("மூடு").performClick()
        composeRule.waitForIdle()

        // 3. Tap top-right Profile icon -> full-screen Profile page with top-left Back arrow & 3 segments (no X modal)
        composeRule.onNodeWithTag("header_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_profiles_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_back_button").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("close_profiles_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("profile_role_tab_customer").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_driver").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_fleet").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("profile_role_tab_manager").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("profile_role_tab_owner").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("customer_member_pass_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextInput("Karthik Raja")
        composeRule.onNodeWithTag("profile_phone_input").performScrollTo().performTextInput("9842100998")
        composeRule.onNodeWithTag("profile_emergency_input").performScrollTo().performTextInput("9443311220")
        composeRule.onNodeWithTag("save_profile_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(
            fake.profilesFlow.value.any {
                it.role == "CUSTOMER" && it.badgeOrLicense.contains("9443311220")
            }
        )

        // 4. Switch to Driver tab -> verify Smart ID card, Live GPS toggle, and 5 clean driver fields
        composeRule.onNodeWithTag("profile_role_tab_driver").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("driver_smart_id_card").assertIsDisplayed()
        composeRule.onNodeWithTag("driver_live_gps_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_license_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_address_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_odometer_input").performScrollTo().assertIsDisplayed()

        // 5. Switch to unified Fleet segment and navigate back cleanly with top-left Back arrow
        composeRule.onNodeWithTag("profile_role_tab_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ஃப்ளீட் உரிமையாளர் & மேலாளர்").assertExists()
        composeRule.onNodeWithTag("profile_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_step_1").assertIsDisplayed()
    }
}
