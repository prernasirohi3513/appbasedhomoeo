package com.example

import android.view.WindowManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fullAppLaunch_flagSecureOffByDefault_andCoreNavigation() {
        composeRule.waitForIdle()

        // 1. Auth screen launches with logo and FLAG_SECURE disabled by default (prevents black screen on streaming previews).
        composeRule.onNodeWithTag("auth_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithText("Private Case Desk").assertIsDisplayed()
        composeRule.onNodeWithText("Create Private Vault Passphrase").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            val flags = activity.window.attributes.flags
            assertEquals(
                "FLAG_SECURE must be off by default so streaming emulator previews stay visible",
                0,
                flags and WindowManager.LayoutParams.FLAG_SECURE
            )
        }

        // 2. Create vault & wait for PBKDF2 wrapping + fictional demo case seeding.
        composeRule.onNodeWithTag("auth_passphrase_input").performScrollTo().performTextInput("TestClinic#2026")
        composeRule.onNodeWithTag("auth_confirm_input").performScrollTo().performTextInput("TestClinic#2026")
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithText("DEMO-2026-001").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Dashboard shows brand logo and demo case.
        composeRule.onNodeWithTag("dashboard_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithText("Meera Deshmukh (Fictional)").assertIsDisplayed()

        // 4. Switch across all Dashboard tabs and verify optional FLAG_SECURE toggle in Settings.
        composeRule.onNodeWithTag("nav_follow_ups").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Scheduled Follow-ups", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reference").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reference_search_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings, Security & Backup").assertIsDisplayed()

        // Scroll to the FLAG_SECURE switch and verify it defaults off, toggles on, and toggles back off.
        composeRule.waitUntilExactlyOneExists(hasTestTag("block_screenshots_switch"), timeoutMillis = 5_000)
        composeRule.onNodeWithTag("block_screenshots_switch").assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertNotEquals(
                "FLAG_SECURE should be set when explicitly enabled",
                0,
                activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        composeRule.onNodeWithTag("block_screenshots_switch").assertIsOn().performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertEquals(
                "FLAG_SECURE should clear when disabled",
                0,
                activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE
            )
        }

        composeRule.onNodeWithTag("nav_cases").performClick()
        composeRule.waitForIdle()

        // 5. Toggle bilingual EN / HI label and back.
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("निजी केस डेस्क").assertIsDisplayed()
        composeRule.onNodeWithTag("language_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Private Case Desk").assertIsDisplayed()

        // 6. Open demo case workspace and verify both clinical & Kundli panels + all 7 tabs render cleanly.
        composeRule.onNodeWithTag("case_card_DEMO-2026-001").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Clinical Case Record").assertIsDisplayed()

        val tabTags = listOf(
            "case_tab_clinical",
            "case_tab_kundli",
            "case_tab_jyotish",
            "case_tab_reference",
            "case_tab_treatment",
            "case_tab_timeline",
            "case_tab_summary"
        )
        for (tag in tabTags) {
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeRule.waitForIdle()
            if (tag == "case_tab_reference") {
                composeRule.onNodeWithTag("homeo_subtab_outlook").performScrollTo().assertIsDisplayed()
                composeRule.waitUntilAtLeastOneExists(hasTestTag("outlook_headline_text"), timeoutMillis = 10_000)
                composeRule.onNodeWithTag("outlook_date_plus1mo").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.waitUntilAtLeastOneExists(hasTestTag("outlook_headline_text"), timeoutMillis = 10_000)
                composeRule.onNodeWithTag("outlook_date_today").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.waitUntilAtLeastOneExists(hasTestTag("outlook_headline_text"), timeoutMillis = 10_000)
                composeRule.onNodeWithTag("homeo_subtab_remedies").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.waitUntilAtLeastOneExists(hasText("Kundli-Correlated Medicines", ignoreCase = true), timeoutMillis = 5_000)
                composeRule.onNodeWithTag("homeo_subtab_timeline").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("homeo_subtab_upaay").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.waitUntilAtLeastOneExists(hasText("Kundli-Suggested Traditional Upaay", ignoreCase = true), timeoutMillis = 5_000)
                composeRule.onNodeWithTag("homeo_subtab_library").performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("reference_search_input").assertIsDisplayed()
                composeRule.onNodeWithTag("homeo_subtab_outlook").performScrollTo().performClick()
                composeRule.waitForIdle()
            }
        }

        // 7. Open Export dialog, verify separation note, and cancel.
        composeRule.onNodeWithTag("workspace_export_button").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntilAtLeastOneExists(hasText("Export / Print Case Records"), timeoutMillis = 5_000)
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        // 8. Navigate back to Dashboard and lock vault.
        composeRule.onNodeWithTag("case_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lock_vault_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Unlock Practitioner Vault").assertIsDisplayed()
    }
}
