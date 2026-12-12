package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
    fun `positive - bilingual Tamil and English toggle and 4-role Profiles modal from Global Title Card`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Toggle English -> Tamil live without restart
        composeRule.onNodeWithTag("header_language_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("திண்டுக்கல்").assertIsDisplayed()

        // Toggle back Tamil -> English
        composeRule.onNodeWithTag("header_language_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("DINDIGUL").assertIsDisplayed()

        // Open User Profiles from Home Screen Global Title Card avatar
        composeRule.onNodeWithTag("header_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("user_profiles_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_customer").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_driver").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_manager").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_role_tab_owner").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_pick_photo_button").assertIsDisplayed()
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
}
