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
    fun `positive - splash opens directly to Home with zero login screen and all 5 tabs navigate`() {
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
        composeRule.onNodeWithTag("nav_tab_trips").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_track").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_contact").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_fleet").assertIsDisplayed()

        // Verify zero Google Sign-In button exists
        assertTrue(composeRule.onAllNodesWithText("SIGN IN WITH GOOGLE", ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Navigate across all 5 tabs cleanly
        composeRule.onNodeWithTag("nav_tab_trips").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("MT-DGL-9012").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_track").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gps_no_fix_notice").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_contact").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_call_landline").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("contact_call_mobile_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("contact_call_mobile_2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_fleet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_section_control").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_dashboard_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expansion_toggle_own").assertExists()
        composeRule.onNodeWithTag("expansion_toggle_partner").assertExists()
        composeRule.onNodeWithTag("expansion_toggle_independent").assertExists()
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
    fun `negative and positive - booking form rejects invalid input then confirms valid cab booking`() {
        val fake = FakeMaxTrackDataSource()
        composeRule.setContent {
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = fake, startOnSplash = false)
            }
        }
        composeRule.waitForIdle()

        // Negative: submit with empty fields -> shows validation error card
        composeRule.onNodeWithTag("book_cab_now_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("booking_validation_error").assertIsDisplayed()

        // Fill valid booking details
        composeRule.onNodeWithTag("drop_location_input").performScrollTo().performTextInput("Madurai Airport (IXM)")
        composeRule.onNodeWithTag("customer_name_input").performScrollTo().performTextInput("Selvamani K")
        composeRule.onNodeWithTag("customer_mobile_input").performScrollTo().performTextInput("9842188999")
        composeRule.onNodeWithTag("book_cab_now_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Positive confirmation modal displays generated booking ref
        composeRule.onNodeWithTag("confirmed_booking_ref_text").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp-xhdpi")
    fun `compatibility - expanded tablet layout renders navigation rail and fleet controls without crash`() {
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
        composeRule.onNodeWithTag("fleet_section_vehicles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_dashboard_list").performScrollToIndex(1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fleet_add_vehicle_button").assertIsDisplayed()
    }
}
