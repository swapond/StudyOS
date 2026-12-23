package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.material3.MaterialTheme
import com.example.data.preferences.UserPreferences
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsAttendanceUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `settings root shows compact Apple-style navigation list without developer or technical clutter`() {
        var darkBackground: Color? = null
        var backTapped = false

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                darkBackground = MaterialTheme.colorScheme.background
                SettingsScreen(
                    state = SettingsUiState(),
                    onBack = { backTapped = true },
                    onSetThemeMode = {},
                    onSetAccentPreset = {},
                    onSetDensity = {},
                    onSetGradingScale = {},
                    onSetAttendanceTarget = {},
                    onSetAttendanceMinimum = {},
                    onSetFocusDurations = { _, _, _ -> },
                    onSetRemindersEnabled = {},
                    onSetDailyDigest = { _, _, _ -> },
                    onClearAllData = {},
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        // Dark mode uses pure black
        assertEquals(Color(0xFF000000), darkBackground)

        // Root navigation rows visible
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_appearance").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_accessibility").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_academic").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_focus").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_nav_data_backup").assertIsDisplayed()

        // Obsolete / removed items absent
        assertTrue(composeRule.onAllNodesWithText("Developer").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Liquid Glass Design System Lab").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Material Dynamic Color").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Glass Rendering Quality").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("AMOLED", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Sample Semester", substring = true).fetchSemanticsNodes().isEmpty())

        // Simple back button returns from root Settings
        composeRule.onNodeWithTag("settings_back_button").performClick()
        assertTrue(backTapped)
    }

    @Test
    fun `appearance subpage has System Light Dark only and no dynamic color or AMOLED`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    state = SettingsUiState(preferences = UserPreferences(themeMode = ThemeMode.LIGHT)),
                    onSetThemeMode = {},
                    onSetAccentPreset = {},
                    onSetDensity = {},
                    onSetGradingScale = {},
                    onSetAttendanceTarget = {},
                    onSetAttendanceMinimum = {},
                    onSetFocusDurations = { _, _, _ -> },
                    onSetRemindersEnabled = {},
                    onSetDailyDigest = { _, _, _ -> },
                    onClearAllData = {},
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_nav_appearance").performClick()
        composeRule.onNodeWithTag("settings_subpage_appearance").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_theme_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_accent_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_density_row").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Material Dynamic Color").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("settings_theme_row").performClick()
        composeRule.onNodeWithTag("theme_SYSTEM").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_LIGHT").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_DARK").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("AMOLED Black").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `academic preferences attendance rows open direct plus minus 5 dialog`() {
        var savedMin: Int? = null
        var savedTarget: Int? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    state = SettingsUiState(
                        preferences = UserPreferences(
                            defaultMinimumAttendance = 60,
                            defaultAttendanceTarget = 75,
                        ),
                    ),
                    onSetThemeMode = {},
                    onSetAccentPreset = {},
                    onSetDensity = {},
                    onSetGradingScale = {},
                    onSetAttendanceTarget = { savedTarget = it },
                    onSetAttendanceMinimum = { savedMin = it },
                    onSetFocusDurations = { _, _, _ -> },
                    onSetRemindersEnabled = {},
                    onSetDailyDigest = { _, _, _ -> },
                    onClearAllData = {},
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_nav_academic").performClick()
        composeRule.onNodeWithTag("settings_subpage_academic").assertIsDisplayed()

        // Minimum attendance opens ±5 dialog directly
        composeRule.onNodeWithTag("settings_min_attendance_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Set 60%").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("percent_stepper_plus").performClick()
        composeRule.onNodeWithText("Set 65%").assertIsDisplayed().performClick()
        assertEquals(65, savedMin)

        // Safety target opens ±5 dialog directly
        composeRule.onNodeWithTag("settings_target_attendance_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Set 75%").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("percent_stepper_minus").performClick()
        composeRule.onNodeWithText("Set 70%").assertIsDisplayed().performClick()
        assertEquals(70, savedTarget)
    }

    @Test
    fun `accessibility, focus, notifications, and data backup subpages expose clean controls`() {
        var savedFocus: Triple<Int, Int, Int>? = null
        var clearedData = false

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    state = SettingsUiState(),
                    onSetThemeMode = {},
                    onSetAccentPreset = {},
                    onSetDensity = {},
                    onSetGradingScale = {},
                    onSetAttendanceTarget = {},
                    onSetAttendanceMinimum = {},
                    onSetFocusDurations = { f, b, d -> savedFocus = Triple(f, b, d) },
                    onSetRemindersEnabled = {},
                    onSetDailyDigest = { _, _, _ -> },
                    onClearAllData = { clearedData = true },
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        // Accessibility: only 3 toggles, no rendering quality / tier copy
        composeRule.onNodeWithTag("settings_nav_accessibility").performClick()
        composeRule.onNodeWithTag("settings_reduced_transparency").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_reduced_motion").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_enhanced_contrast").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Glass Rendering Quality").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Tier", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("settings_back_button").performClick()

        // Focus: presets and custom duration editing
        composeRule.onNodeWithTag("settings_nav_focus").performClick()
        composeRule.onNodeWithTag("settings_focus_preset_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_focus_duration_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("focus_duration_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("focus_duration_input").performClick()
        composeRule.onNodeWithTag("focus_duration_input").performTextClearance()
        composeRule.onNodeWithTag("focus_duration_input").performTextInput("40")
        composeRule.onNodeWithTag("focus_duration_save_button").performClick()
        assertEquals(Triple(40, 5, 50), savedFocus)
        composeRule.onNodeWithTag("settings_back_button").performClick()

        // Notifications: reminders + configurable briefing time
        composeRule.onNodeWithTag("settings_nav_notifications").performClick()
        composeRule.onNodeWithText("Task & Exam Reminders").assertIsDisplayed()
        composeRule.onNodeWithText("Morning Academic Briefing").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_briefing_time_row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        // Data & Backup: renamed actions, no Sample Semester, confirmation on Clear All Data
        composeRule.onNodeWithTag("settings_nav_data_backup").performClick()
        composeRule.onNodeWithText("Cloud Sync").assertIsDisplayed()
        composeRule.onNodeWithText("Export Backup").assertIsDisplayed()
        composeRule.onNodeWithText("Restore Backup").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Firebase Cloud Sync").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Export JSON").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Import JSON").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Sample Semester").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("settings_clear_data_row").performClick()
        composeRule.onNodeWithText("Clear All Data?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Everything").performClick()
        assertTrue(clearedData)
    }
}
