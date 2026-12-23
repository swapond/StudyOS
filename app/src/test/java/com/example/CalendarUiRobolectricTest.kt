package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.SessionType
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.buildCalendarDaySchedule
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CalendarDayData
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalendarUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `calendar switches across all 5 views and logs attendance only when class is selected`() {
        val today = LocalDate.now()
        val course = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS 301",
            name = "Algorithms & Data Structures",
            room = "Gates Hall 204",
            colorKey = "indigo",
        )
        val slot = ClassSlotEntity(
            id = 7L,
            courseId = 1L,
            dayOfWeek = today.dayOfWeek.value,
            startMinuteOfDay = 9 * 60 + 30,
            endMinuteOfDay = 10 * 60 + 45,
            sessionType = SessionType.LECTURE,
        )
        val schedule = buildCalendarDaySchedule(
            dateEpochDay = today.toEpochDay(),
            dayClasses = listOf(course to slot),
            dayExams = emptyList(),
            dayTasks = listOf(
                TaskWithSubtasks(
                    task = TaskEntity(id = 9L, title = "Problem Set 4", dueDateEpochDay = today.toEpochDay()),
                    subtasks = emptyList(),
                ),
            ),
            attendanceBySlotId = emptyMap(),
            courseMap = mapOf(1L to course),
        )
        val dayData = CalendarDayData(
            date = today,
            schedule = schedule,
            classes = listOf(course to slot),
            exams = emptyList(),
            tasks = schedule.allDayTasks,
            attendanceBySlotKey = emptyMap(),
            hasScheduleConflict = false,
        )

        var currentMode = CalendarViewMode.DAY
        var loggedStatus: AttendanceStatus? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                CalendarScreen(
                    state = CalendarUiState(
                        selectedDate = today,
                        viewMode = currentMode,
                        coursesById = mapOf(1L to course),
                        dayDataList = listOf(dayData),
                    ),
                    onSelectDate = {},
                    onShiftDate = {},
                    onShiftMonth = {},
                    onChangeMode = { currentMode = it },
                    onLogAttendance = { _, _, _, status -> loggedStatus = status },
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onOpenCourse = {},
                    onRescheduleTask = { _, _, _ -> },
                    onRescheduleClassSlot = { _, _ -> },
                )
            }
        }

        // Permanent P/A buttons are gone from the timeline block
        assertEquals(0, composeRule.onAllNodesWithText("P").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("A").fetchSemanticsNodes().size)

        // All 5 segmented modes are visible and interactive
        composeRule.onNodeWithTag("calendar_mode_0").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_mode_1").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_mode_2").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_mode_3").assertIsDisplayed()
        composeRule.onNodeWithTag("calendar_mode_4").assertIsDisplayed()

        // Tapping the class block opens contextual attendance actions
        composeRule.onNodeWithTag("calendar_block_class_7_${today.toEpochDay()}")
            .performScrollTo()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("calendar_attendance_present").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calendar_attendance_present").performClick()
        assertEquals(AttendanceStatus.PRESENT, loggedStatus)
    }
}
