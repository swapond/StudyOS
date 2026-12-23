package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScholarUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `launch app, load sample semester, quick add task, and navigate primary hubs`() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Load Sample Semester").fetchSemanticsNodes().isNotEmpty()
        }

        // Empty state shows Load Sample Semester button
        composeRule.onNodeWithTag("load_sample_semester_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Today's Classes").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Quick Add via FAB and add a task
        composeRule.onNodeWithTag("quick_add_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            runCatching {
                composeRule.onNodeWithTag("quick_add_title_input").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("quick_add_title_input")
            .performTextInput("CS301 Review Binary Heaps today !high")
        composeRule.onNodeWithTag("quick_add_submit_button").performClick()

        // Wait for async Room save + Flow emission, then scroll Today LazyColumn to reveal the new task
        composeRule.waitUntil(timeoutMillis = 15_000) {
            runCatching {
                composeRule.onNodeWithTag("today_list")
                    .performScrollToNode(hasText("Review Binary Heaps"))
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("Review Binary Heaps").assertIsDisplayed()

        // Navigate across primary tabs
        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_courses").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("CS 301 · 4.0 cr").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_focus").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("25:00").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("focus_timer_readout").assertIsDisplayed()

        // Open Exams & Analytics from top bar
        composeRule.onNodeWithTag("top_exams_button").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Linear Algebra Quiz 3").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("top_analytics_button").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Academic Analytics").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("7-Day Study Focus").assertIsDisplayed()

        // Open Cloud Sync and verify auth-gated Google Sign-In screen
        composeRule.onNodeWithTag("top_cloud_button").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Cloud Sync & Backup").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithText("Sign in with Google").assertIsDisplayed()

        // Navigate sequentially across Inbox, Next 7 Days, and All Tasks from the drawer
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("drawer_inbox").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("drawer_inbox").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("smart_list_title").assertTextEquals("Inbox")
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("drawer_next_7_days").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("drawer_next_7_days").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("smart_list_title").assertTextEquals("Next 7 Days")
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("drawer_all_tasks").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("drawer_all_tasks").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("smart_list_title").assertTextEquals("All Tasks")
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithText("Show Completed").assertIsDisplayed()

        // Multi-select & bulk management flow on All Tasks
        composeRule.onNodeWithTag("toggle_select_mode_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("task_selection_header").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("bulk_select_all_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("task_bulk_action_bar").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        // Bulk update priority to High
        composeRule.onNodeWithTag("bulk_priority_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("bulk_priority_high").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("bulk_priority_high").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Done").fetchSemanticsNodes().isEmpty()
        }

        // Re-enter selection mode, select all, and bulk reschedule to Tomorrow
        composeRule.onNodeWithTag("toggle_select_mode_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("bulk_select_all_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("bulk_select_all_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("bulk_reschedule_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("bulk_reschedule_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("bulk_schedule_tomorrow").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("bulk_schedule_tomorrow").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("toggle_select_mode_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
    }
}
