package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.CourseEntity
import com.example.data.local.SemesterEntity
import com.example.domain.AlertSeverity
import com.example.domain.AttendanceCalculator
import com.example.domain.CourseGradeSummary
import com.example.domain.CriticalAlert
import com.example.domain.CriticalAlertEvaluator
import com.example.ui.screens.courses.CoursesScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CourseOverviewCardModel
import com.example.ui.viewmodel.CoursesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoursesUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `courses screen shows semester selector, removes redundant button, fixes pluralization, and opens details`() {
        val sem1 = SemesterEntity(id = 1L, name = "Spring Semester", startDateEpochDay = 1L, endDateEpochDay = 100L, isActive = true)
        val sem2 = SemesterEntity(id = 2L, name = "Fall Semester", startDateEpochDay = 101L, endDateEpochDay = 200L, isActive = false)
        val course = CourseEntity(
            id = 5L,
            semesterId = 1L,
            code = "CS 320",
            name = "Operating Systems",
            instructor = "Dr. Kenji Sato",
            room = "Systems Lab B14",
            credits = 4.0f,
            colorKey = "amber",
            attendanceTargetPercent = 75,
        )
        val attRecords = (1..7).map {
            AttendanceRecordEntity(courseId = 5L, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (8..10).map {
            AttendanceRecordEntity(courseId = 5L, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }

        val model = CourseOverviewCardModel(
            course = course,
            slots = emptyList(),
            nextClassLabel = "Today · 2:00 PM – 3:30 PM",
            attendance = AttendanceCalculator.calculate(attRecords, targetPercent = 75, minimumPercent = 60),
            pendingTasksCount = 1,
            syllabusDoneCount = 1,
            syllabusTotalCount = 3,
            gradeSummary = CourseGradeSummary(
                courseId = 5L,
                gradedWeightPercent = 60f,
                totalDefinedWeightPercent = 100f,
                currentAveragePercent = 87f,
                letterGrade = "B+",
                gpa4Point = 3.3f,
                cgpa10Point = 8.7f,
            ),
        )

        var openedCourseId: Long? = null
        var selectedSemesterId: Long? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                CoursesScreen(
                    state = CoursesUiState(
                        semesters = listOf(sem1, sem2),
                        activeSemester = sem1,
                        courses = listOf(model),
                    ),
                    onOpenCourseDetail = { openedCourseId = it },
                    onCreateCourse = { _, _, _, _, _, _, _ -> },
                    onLoadSampleSemester = {},
                    onSelectSemester = { selectedSemesterId = it },
                )
            }
        }

        // Redundant header button is gone
        assertTrue(composeRule.onAllNodesWithText("New Course").fetchSemanticsNodes().isEmpty())

        // Proper singular pluralization ("1 task" instead of "1 tasks")
        composeRule.onNodeWithTag("course_tasks_label_5", useUnmergedTree = true).assertTextEquals("1 task")

        // Next scheduled class and Attendance label shown
        composeRule.onNodeWithText("Next: Today · 2:00 PM – 3:30 PM").assertIsDisplayed()
        composeRule.onNodeWithText("Attendance").assertIsDisplayed()
        composeRule.onNodeWithText("Syllabus").assertIsDisplayed()

        // Instructor and room labels are no longer shown on course cards
        assertTrue(composeRule.onAllNodesWithText("Dr. Kenji Sato", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Systems Lab B14", substring = true).fetchSemanticsNodes().isEmpty())

        // Semester selector opens menu and switches semester
        composeRule.onNodeWithTag("semester_selector_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Fall Semester").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Fall Semester").performClick()
        assertEquals(2L, selectedSemesterId)

        // Course card click opens detail screen
        composeRule.onNodeWithTag("course_card_5").performClick()
        assertEquals(5L, openedCourseId)

        // Calm overview: no routine safe/recovery guidance and Needs attention is completely hidden
        assertTrue(composeRule.onAllNodesWithText("Safe to miss", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Attend next", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Needs attention").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `courses screen shows Needs attention only when critical alerts exist and routes to owning tab`() {
        val alert = CriticalAlert(
            id = "weights_over_course_7",
            severity = AlertSeverity.CRITICAL,
            title = "CS 301 weights exceed 100%",
            detail = "105% configured",
            courseId = 7L,
            initialTab = CriticalAlertEvaluator.TAB_GRADES,
        )
        var routedCourseId: Long? = null
        var routedTab: Int? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                CoursesScreen(
                    state = CoursesUiState(
                        criticalAlerts = listOf(alert),
                    ),
                    onOpenCourseDetail = { routedCourseId = it },
                    onOpenCourseDetailTab = { id, tab ->
                        routedCourseId = id
                        routedTab = tab
                    },
                    onCreateCourse = { _, _, _, _, _, _, _ -> },
                    onLoadSampleSemester = {},
                )
            }
        }

        composeRule.onNodeWithTag("needs_attention_section").assertIsDisplayed()
        composeRule.onNodeWithText("Needs attention").assertIsDisplayed()
        composeRule.onNodeWithTag("needs_attention_item_weights_over_course_7").performClick()

        assertEquals(7L, routedCourseId)
        assertEquals(CriticalAlertEvaluator.TAB_GRADES, routedTab)
    }
}
