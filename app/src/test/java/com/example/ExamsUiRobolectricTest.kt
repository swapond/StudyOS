package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.CriticalAlertEvaluator
import com.example.domain.ExamReadiness
import com.example.domain.ExamReadinessCalculator
import com.example.ui.screens.exams.ExamsScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ExamCardModel
import com.example.ui.viewmodel.ExamsUiState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExamsUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleCourse(id: Long, code: String) = CourseEntity(
        id = id,
        semesterId = 1L,
        code = code,
        name = "Course $code",
    )

    private fun sampleModel(
        id: Long,
        courseId: Long,
        code: String,
        title: String,
        daysFromToday: Long,
        startMinute: Int = 11 * 60 + 15,
        readinessPercent: Int = 34,
        syllabusPercent: Int = 55,
    ): ExamCardModel {
        val date = LocalDate.now().plusDays(daysFromToday)
        return ExamCardModel(
            exam = ExamEntity(
                id = id,
                courseId = courseId,
                title = title,
                examType = ExamType.QUIZ,
                dateEpochDay = date.toEpochDay(),
                startMinuteOfDay = startMinute,
                durationMinutes = 90,
                location = "Euler Center 112",
                weightPercent = 15f,
                syllabusScope = "Eigenvalues & Orthogonal Projections",
            ),
            course = sampleCourse(courseId, code),
            readiness = ExamReadiness(
                examId = id,
                readinessPercent = readinessPercent,
                syllabusProgressPercent = syllabusPercent,
                revisionTasksDone = 0,
                revisionTasksTotal = 1,
                focusedMinutesLogged = 75,
                daysRemaining = daysFromToday,
            ),
            courseTopics = emptyList(),
        )
    }

    @Test
    fun `dark and light exams screens share simplified layout with no false alerts`() {
        val upcoming = listOf(
            sampleModel(1L, 1L, "MATH 240", "Linear Algebra Quiz 3", daysFromToday = 3, readinessPercent = 34),
            sampleModel(2L, 2L, "CS 301", "Algorithms Midterm II", daysFromToday = 6, readinessPercent = 42),
        )
        val completed = listOf(
            sampleModel(3L, 1L, "MATH 240", "Linear Algebra Quiz 1", daysFromToday = -10, readinessPercent = 90),
        )
        val state = ExamsUiState(
            courses = listOf(sampleCourse(1L, "MATH 240"), sampleCourse(2L, "CS 301")),
            upcomingExams = upcoming,
            pastExams = completed,
            criticalAlerts = CriticalAlertEvaluator.evaluateExamAlerts(upcoming.map { it.exam }),
        )

        // Low readiness (34%, 42%) and ordinary countdowns (3d, 6d) must NOT trigger Needs attention
        assertTrue(state.criticalAlerts.isEmpty())

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                ExamsScreen(
                    state = state,
                    onSaveExam = {},
                    onDeleteExam = {},
                    onPreviewStudyPlan = { emptyList() },
                    onCommitStudyPlan = {},
                )
            }
        }

        // Renamed to Exams; subtitle, location, readiness, inline study plan, and second Add Exam button removed
        composeRule.onNodeWithText("Exams").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Exams & Prep").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Euler Center 112", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Readiness", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Generate Pre-Exam Study Plan").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Needs attention").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Add Exam").fetchSemanticsNodes().isEmpty())

        // Single + header icon button present
        composeRule.onNodeWithTag("add_exam_button").assertIsDisplayed()

        // Completed section starts collapsed
        composeRule.onNodeWithTag("completed_exams_toggle").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Linear Algebra Quiz 1").fetchSemanticsNodes().isEmpty())

        // Expand completed section and scroll to reveal row in Robolectric viewport
        composeRule.onNodeWithTag("completed_exams_toggle").performClick()
        composeRule.onNodeWithTag("exams_list").performScrollToNode(hasText("Linear Algebra Quiz 1"))
        composeRule.onNodeWithText("Linear Algebra Quiz 1").assertIsDisplayed()

        // Scroll back up to exam 1 and open Exam Details sheet
        composeRule.onNodeWithTag("exams_list").performScrollToNode(hasText("Linear Algebra Quiz 3"))
        composeRule.onNodeWithTag("exam_row_1").performClick()
        composeRule.onNodeWithTag("exam_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Euler Center 112").assertIsDisplayed()
        composeRule.onNodeWithText("Readiness").assertIsDisplayed()
        composeRule.onNodeWithTag("generate_study_plan_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("edit_exam_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("delete_exam_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `overlapping exams trigger single Needs attention alert`() {
        val m1 = sampleModel(10L, 1L, "MATH 240", "Quiz A", daysFromToday = 4, startMinute = 600)
        val m2 = sampleModel(11L, 2L, "CS 301", "Quiz B", daysFromToday = 4, startMinute = 630)
        val alerts = CriticalAlertEvaluator.evaluateExamAlerts(listOf(m1.exam, m2.exam))

        assertEquals(1, alerts.size)
        assertTrue(alerts[0].title.contains("Schedule conflict"))
    }

    @Test
    fun `new exam editor uses minimal glass header, compact rows, optional weight, and unsaved guard`() {
        val course = sampleCourse(1L, "CS 301")
        val topics = listOf(
            SyllabusTopicEntity(
                id = 101L,
                courseId = 1L,
                moduleName = "Graphs",
                title = "Dijkstra Shortest Path",
                masteryLevel = MasteryLevel.LEARNING,
            ),
            SyllabusTopicEntity(
                id = 102L,
                courseId = 1L,
                moduleName = "DP",
                title = "Knapsack Problem",
                masteryLevel = MasteryLevel.NOT_STARTED,
            ),
        )
        val state = ExamsUiState(
            courses = listOf(course),
            topicsByCourse = mapOf(1L to topics),
        )

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                ExamsScreen(
                    state = state,
                    onSaveExam = {},
                    onDeleteExam = {},
                    onPreviewStudyPlan = { emptyList() },
                    onCommitStudyPlan = {},
                )
            }
        }

        composeRule.onNodeWithTag("add_exam_button").performClick()
        composeRule.onNodeWithTag("exam_editor_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_editor_close_button").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_editor_save_button").assertIsDisplayed()

        // No large bottom Save Exam button or removed fields
        assertTrue(composeRule.onAllNodesWithText("Save Exam").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Room / Location").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Instructor").fetchSemanticsNodes().isEmpty())

        // Compact selection rows present
        composeRule.onNodeWithTag("exam_course_row").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_row").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_date_row").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_time_row").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_reminder_row").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_topics_row").performScrollTo().assertIsDisplayed()

        // All 6 exam types available in picker
        composeRule.onNodeWithTag("exam_type_row").performClick()
        composeRule.onNodeWithTag("exam_type_option_CLASS_TEST").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_QUIZ").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_MIDTERM").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_FINAL").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_PRACTICAL").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_VIVA").assertIsDisplayed()
        composeRule.onNodeWithTag("exam_type_option_CLASS_TEST").performClick()

        // Advanced Options collapsed by default; expanding shows blank optional Weight (%)
        assertTrue(composeRule.onAllNodesWithText("Duration (min)").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("exam_advanced_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("exam_weight_input").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("25").fetchSemanticsNodes().isEmpty())

        // Closing after editing prompts to discard unsaved changes
        composeRule.onNodeWithTag("exam_title_input").performScrollTo().performTextInput("CT 1")
        composeRule.onNodeWithTag("exam_editor_close_button").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
    }

    @Test
    fun `study plan uses selected syllabus topics and custom topics`() {
        val today = LocalDate.now()
        val exam = ExamEntity(
            id = 5L,
            courseId = 1L,
            title = "CT 2",
            examType = ExamType.CLASS_TEST,
            dateEpochDay = today.plusDays(4).toEpochDay(),
            startMinuteOfDay = 9 * 60,
            durationMinutes = 45,
            weightPercent = 0f,
            syllabusScope = "Past Paper Walkthrough",
            selectedTopicIdsCsv = "101",
        )
        val allTopics = listOf(
            SyllabusTopicEntity(
                id = 101L,
                courseId = 1L,
                moduleName = "Graphs",
                title = "Dijkstra Shortest Path",
                masteryLevel = MasteryLevel.NOT_STARTED,
            ),
            SyllabusTopicEntity(
                id = 102L,
                courseId = 1L,
                moduleName = "DP",
                title = "Knapsack Problem",
                masteryLevel = MasteryLevel.NOT_STARTED,
            ),
        )

        val tasks = ExamReadinessCalculator.generateStudyPlanTasks(
            exam = exam,
            courseCode = "CS 301",
            courseTopics = allTopics,
            todayEpochDay = today.toEpochDay(),
        )
        val titles = tasks.map { it.title }
        assertTrue(titles.any { it.contains("Dijkstra Shortest Path") })
        assertTrue(titles.any { it.contains("Past Paper Walkthrough") })
        assertFalse(titles.any { it.contains("Knapsack Problem") })
    }
}
