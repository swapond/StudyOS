package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class FocusUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `focus screen supports grouped selectors, custom duration, active mode, reset confirm, and session history`() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Load Sample Semester").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("load_sample_semester_button").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Today's Classes").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Focus tab
        composeRule.onNodeWithTag("nav_focus").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("25:00").fetchSemanticsNodes().isNotEmpty()
        }

        // Idle state: show only Start (Reset and End hidden)
        composeRule.onNodeWithTag("focus_timer_readout").assertTextEquals("25:00")
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_timer_section"))
        composeRule.onNodeWithText("Start").assertIsDisplayed()
        composeRule.onNodeWithTag("focus_reset_button").assertDoesNotExist()
        composeRule.onNodeWithTag("focus_end_button").assertDoesNotExist()
        composeRule.onNodeWithText("Log").assertDoesNotExist()

        // Course picker opens searchable sheet with No Course + sample courses
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_course_selector_row"))
        composeRule.onNodeWithTag("focus_course_selector_row").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("focus_course_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("focus_course_option_CS 301").performClick()
        composeRule.waitForIdle()

        // Task picker opens filtered by CS 301 with Free Study preserved
        composeRule.onNodeWithTag("focus_task_selector_row").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("focus_task_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("focus_task_option_free_study").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Scroll to Recent Sessions and verify at most 3 rows + See All sheet
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_recent_session_row_0"))
        composeRule.onNodeWithTag("focus_recent_session_row_0").assertIsDisplayed()
        composeRule.onNodeWithTag("focus_recent_session_row_3").assertDoesNotExist()
        composeRule.onNodeWithTag("focus_see_all_sessions").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Session History").fetchSemanticsNodes().isNotEmpty()
        }
        // Verify Session History sheet shows grouped date header and close it
        composeRule.onNodeWithText("Session History").assertIsDisplayed()
        composeRule.onNodeWithText("TODAY").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close Session History").performClick()
        composeRule.waitForIdle()

        // Scroll back to top and open custom duration selector
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_custom_duration_trigger"))
        composeRule.onNodeWithTag("focus_custom_duration_trigger").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("focus_custom_duration_apply").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("40m").performClick()
        composeRule.onNodeWithText("Set 40m").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_timer_readout"))
        composeRule.onNodeWithTag("focus_timer_readout").assertTextEquals("40:00")

        // Start timer -> Running state shows only Pause (Reset and End hidden)
        composeRule.onNodeWithTag("focus_list")
            .performScrollToNode(hasTestTag("focus_timer_section"))
        composeRule.onNodeWithTag("focus_start_pause_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_reset_button").assertDoesNotExist()
        composeRule.onNodeWithTag("focus_end_button").assertDoesNotExist()

        // Wait >1s so elapsedSeconds > 0, then Pause -> Paused state shows Reset, Resume, and End
        Thread.sleep(1_150L)
        composeRule.onNodeWithTag("focus_start_pause_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Resume").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("focus_reset_button").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("focus_end_button").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithText("End").assertIsDisplayed()

        // Tapping Reset while paused opens confirmation dialog
        composeRule.onNodeWithTag("focus_reset_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Reset timer?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Reset timer?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
    }
}
