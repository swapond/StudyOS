package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.CourseColor
import com.example.data.local.ClassSlotEntity
import com.example.data.local.SessionType
import com.example.ui.screens.courses.AddOrEditCourseSheet
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class CourseEditorUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `new course sheet excludes instructor and room, removes redundant save button, and saves valid course`() {
        var savedCode: String? = null
        var savedName: String? = null
        var savedCredits: Float? = null
        var savedMinPct: Int? = null
        var savedTargetPct: Int? = null
        var savedSlots: List<ClassSlotEntity> = emptyList()

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                AddOrEditCourseSheet(
                    existing = null,
                    existingSlots = emptyList(),
                    defaultMinimum = 60,
                    defaultTarget = 75,
                    onDismiss = {},
                    onSave = { code, name, credits, _, minPct, targetPct, slots ->
                        savedCode = code
                        savedName = name
                        savedCredits = credits
                        savedMinPct = minPct
                        savedTargetPct = targetPct
                        savedSlots = slots
                    },
                )
            }
        }

        // Core course fields exist
        composeRule.onNodeWithTag("course_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("course_code_input").assertIsDisplayed()
        composeRule.onNodeWithTag("course_credits_input").assertIsDisplayed()

        // Separated attendance policy rows exist
        composeRule.onNodeWithTag("course_min_attendance_row").assertIsDisplayed()
        composeRule.onNodeWithTag("course_target_attendance_row").assertIsDisplayed()

        // Unnecessary default and caution explanatory texts are removed
        assertTrue(composeRule.onAllNodesWithText("Default", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("shows caution", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Color swatches scroll horizontally without squishing the rightmost swatch
        val lastColor = CourseColor.entries.last()
        val lastSwatchBounds = composeRule.onNodeWithTag("course_color_${lastColor.key}")
            .performScrollTo()
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        assertEquals(lastSwatchBounds.width, lastSwatchBounds.height, 2f)
        composeRule.onNodeWithTag("course_color_${lastColor.key}").performClick()
        composeRule.onNodeWithText(lastColor.label).assertIsDisplayed()

        // Instructor and Room/Lab inputs are removed
        assertTrue(composeRule.onAllNodesWithText("Instructor", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Room / Lab", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())

        // Redundant bottom Save Course button is removed
        assertTrue(composeRule.onAllNodesWithText("Save Course").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Create Course").fetchSemanticsNodes().isEmpty())

        // Fill course fields and add a class slot via the dedicated slot editor
        composeRule.onNodeWithTag("course_name_input").performTextInput("Algorithms")
        composeRule.onNodeWithTag("course_code_input").performTextInput("CS 301")
        composeRule.onNodeWithTag("add_class_slot_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("slot_editor_save_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("slot_editor_save_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("slot_editor_save_button").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("save_course_button").performClick()

        assertEquals("CS 301", savedCode)
        assertEquals("Algorithms", savedName)
        assertEquals(3.0f, savedCredits)
        assertEquals(60, savedMinPct)
        assertEquals(75, savedTargetPct)
        assertEquals(1, savedSlots.size)
    }

    @Test
    fun `add class opens dedicated slot editor with all seven weekdays, times, and class type`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                AddOrEditCourseSheet(
                    existing = null,
                    existingSlots = listOf(
                        ClassSlotEntity(
                            courseId = 0L,
                            dayOfWeek = 1,
                            startMinuteOfDay = 9 * 60,
                            endMinuteOfDay = 10 * 60,
                            sessionType = SessionType.LECTURE,
                        ),
                    ),
                    defaultMinimum = 60,
                    defaultTarget = 75,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("add_class_slot_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Add Class").fetchSemanticsNodes().isNotEmpty()
        }

        // All 7 weekdays are selectable
        (1..7).forEach { dow ->
            composeRule.onNodeWithTag("slot_day_$dow").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("slot_start_time_row").assertIsDisplayed()
        composeRule.onNodeWithTag("slot_end_time_row").assertIsDisplayed()
        composeRule.onNodeWithTag("slot_type_row").assertIsDisplayed()
    }

    @Test
    fun `closing after editing shows discard changes confirmation dialog`() {
        var dismissed = false
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                AddOrEditCourseSheet(
                    existing = null,
                    existingSlots = emptyList(),
                    defaultMinimum = 60,
                    defaultTarget = 75,
                    onDismiss = { dismissed = true },
                    onSave = { _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("course_name_input").performTextInput("Unsaved Draft")
        composeRule.onNodeWithTag("task_editor_close_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Discard changes?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Discard").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `tapping attendance rows opens custom percentage sheet directly without presets`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                AddOrEditCourseSheet(
                    existing = null,
                    existingSlots = emptyList(),
                    defaultMinimum = 60,
                    defaultTarget = 75,
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("course_min_attendance_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Set 60%").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Custom percentage…").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("percent_stepper_minus").performClick()
        composeRule.onNodeWithText("Set 55%").assertIsDisplayed()
        composeRule.onNodeWithTag("percent_stepper_plus").performClick()
        composeRule.onNodeWithTag("percent_stepper_plus").performClick()
        composeRule.onNodeWithText("Set 65%").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("course_target_attendance_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Set 75%").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("Custom percentage…").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("percent_stepper_plus").performClick()
        composeRule.onNodeWithText("Set 80%").assertIsDisplayed()
    }
}
