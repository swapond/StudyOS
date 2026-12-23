package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.AttendanceCalculator
import com.example.domain.GradeCalculator
import com.example.ui.screens.courses.CourseDetailScreen
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CourseDetailUiState
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class CourseDetailUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): CourseDetailUiState {
        val today = LocalDate.now().toEpochDay()
        val course = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS 320",
            name = "Operating Systems",
            credits = 4.0f,
            instructor = "Dr. Secret Hidden",
            room = "Room 999 Hidden",
            attendanceMinimumPercent = 60,
            attendanceTargetPercent = 75,
        )
        val attRecords = (1..7).map {
            AttendanceRecordEntity(id = it.toLong(), courseId = 1L, dateEpochDay = today - it, status = AttendanceStatus.PRESENT)
        } + (8..10).map {
            AttendanceRecordEntity(id = it.toLong(), courseId = 1L, dateEpochDay = today - it, status = AttendanceStatus.ABSENT)
        }
        val topics = listOf(
            SyllabusTopicEntity(
                id = 10L,
                courseId = 1L,
                moduleName = "Memory Management",
                title = "Paging & TLB",
                isCompleted = true,
                masteryLevel = MasteryLevel.LEARNING,
                estimatedMinutes = 60,
                actualMinutesStudied = 25,
                sortOrder = 0,
            ),
        )
        val assessments = listOf(
            AssessmentItemEntity(
                id = 20L,
                courseId = 1L,
                title = "Midterm Exam",
                category = AssessmentCategory.MIDTERM,
                weightPercent = 40f,
                maxScore = 100f,
                earnedScore = 85f,
            ),
        )
        val exams = listOf(
            ExamEntity(
                id = 30L,
                courseId = 1L,
                title = "Final Exam",
                examType = ExamType.FINAL,
                dateEpochDay = today + 10,
                weightPercent = 60f,
            ),
        )
        val tasks = listOf(
            TaskWithSubtasks(
                TaskEntity(id = 40L, title = "Complete Lab 3", courseId = 1L, dueDateEpochDay = today),
                emptyList(),
            ),
        )
        return CourseDetailUiState(
            course = course,
            attendanceRecords = attRecords,
            attendanceSummary = AttendanceCalculator.calculate(attRecords, targetPercent = 75, minimumPercent = 60, unmarkedCount = 2),
            syllabusTopics = topics,
            tasks = tasks,
            exams = exams,
            assessments = assessments,
            gradeSummary = GradeCalculator.calculateCourseGrade(1L, assessments),
        )
    }

    @Test
    fun `course detail hides instructor and room, moves edit delete into overflow, and displays record attendance`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, _ -> },
                    onToggleTopicCompleted = {},
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        // Full course name & code/credits shown; Instructor & Room hidden
        composeRule.onNodeWithText("Operating Systems").assertIsDisplayed()
        composeRule.onNodeWithText("CS 320 · 4.0 credits").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Dr. Secret Hidden").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Room 999 Hidden").fetchSemanticsNodes().isEmpty())

        // Record Attendance action visible
        composeRule.onNodeWithTag("record_attendance_button").assertIsDisplayed()

        // Overflow menu holds Edit Course and Delete Course
        composeRule.onNodeWithTag("course_detail_overflow_button").performClick()
        composeRule.onNodeWithText("Edit Course").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Course").assertIsDisplayed()
    }

    @Test
    fun `syllabus tab opens 5-status mastery sheet without tap suffix and keeps coverage independent`() {
        var selectedMastery: MasteryLevel? = null
        var toggledTopicId: Long? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, level -> selectedMastery = level },
                    onToggleTopicCompleted = { toggledTopicId = it.id },
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        // Switch to Syllabus tab
        composeRule.onNodeWithTag("course_detail_tab_1").performClick()
        composeRule.onNodeWithText("Memory Management").assertIsDisplayed()
        composeRule.onNodeWithText("Paging & TLB").assertIsDisplayed()

        // Single coverage progress bar only; no Mastery bar, Recommended Next, Est/Actual, or "(tap)" suffix on main list
        composeRule.onNodeWithText("Coverage").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Recommended Next", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Est 60m", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Actual 25m", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("(tap)", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Mastery 25%", substring = true).fetchSemanticsNodes().isEmpty())

        // Simple covered/total count shown in module header
        composeRule.onNodeWithText("1/1").assertIsDisplayed()

        // Single "+" menu contains Add Topic, Add Module, and Bulk Add
        composeRule.onNodeWithTag("syllabus_add_menu_button").performClick()
        composeRule.onNodeWithTag("syllabus_menu_add_topic").assertIsDisplayed()
        composeRule.onNodeWithTag("syllabus_menu_add_module").assertIsDisplayed()
        composeRule.onNodeWithTag("syllabus_menu_bulk_add").assertIsDisplayed()
        composeRule.onNodeWithTag("syllabus_menu_add_topic").performClick()
        composeRule.onNodeWithTag("topic_title_input").assertIsDisplayed()
    }

    @Test
    fun `syllabus tab secondary progress sheet, topic details disclosure, and 5-status mastery selector work cleanly`() {
        var selectedMastery: MasteryLevel? = null
        var toggledTopicId: Long? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, level -> selectedMastery = level },
                    onToggleTopicCompleted = { toggledTopicId = it.id },
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        composeRule.onNodeWithTag("course_detail_tab_1").performClick()

        // Circular coverage checkbox toggles independently without changing mastery
        composeRule.onNodeWithTag("topic_coverage_checkbox_10").performClick()
        assertEquals(10L, toggledTopicId)
        assertEquals(null, selectedMastery)

        // Tap mastery text to open 5-status mastery sheet
        composeRule.onNodeWithTag("topic_mastery_pill_10").performClick()
        composeRule.onNodeWithTag("mastery_option_not_started").assertIsDisplayed()
        composeRule.onNodeWithTag("mastery_option_learning").assertIsDisplayed()
        composeRule.onNodeWithTag("mastery_option_familiar").assertIsDisplayed()
        composeRule.onNodeWithTag("mastery_option_needs_review").assertIsDisplayed()
        composeRule.onNodeWithTag("mastery_option_mastered").assertIsDisplayed()
        composeRule.onNodeWithTag("mastery_option_familiar").performClick()
        assertEquals(MasteryLevel.FAMILIAR, selectedMastery)

        // Tap topic row to reveal Topic Details sheet with hidden metadata & actions
        composeRule.onNodeWithTag("syllabus_topic_row_10").performClick()
        composeRule.onNodeWithTag("topic_detail_start_focus").assertIsDisplayed()
        composeRule.onNodeWithTag("topic_detail_schedule_revision").assertIsDisplayed()
        composeRule.onNodeWithText("60 min").assertIsDisplayed()
        composeRule.onNodeWithText("25 min").assertIsDisplayed()
    }

    @Test
    fun `tapping coverage progress opens secondary mastery breakdown sheet`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, _ -> },
                    onToggleTopicCompleted = {},
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        composeRule.onNodeWithTag("course_detail_tab_1").performClick()
        composeRule.onNodeWithTag("syllabus_progress_details_trigger").performClick()
        composeRule.onNodeWithText("Mastery Distribution", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText("By Module", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText("Est 60m · Actual 25m").assertIsDisplayed()
    }

    @Test
    fun `tasks tab hides redundant course code badge and grades tab shows weight warning and target calculator`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, _ -> },
                    onToggleTopicCompleted = {},
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        // Switch to Tasks tab: task displayed without redundant CS 320 chip
        composeRule.onNodeWithTag("course_detail_tab_2").performClick()
        composeRule.onNodeWithText("Complete Lab 3").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("CS 320").fetchSemanticsNodes().isEmpty())

        // Switch to Grades tab: single average + letter grade, no GPA label, no permanently visible calculator/projection
        composeRule.onNodeWithTag("course_detail_tab_3").performClick()
        composeRule.onNodeWithText("85.0%").assertIsDisplayed()
        composeRule.onNodeWithText("B").assertIsDisplayed()
        composeRule.onNodeWithText("40% of course weight graded").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("GPA", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Projected final", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("target_grade_plus_5").fetchSemanticsNodes().isEmpty())

        // Compact "+ Add" action offers Link Exam when unlinked exam exists
        composeRule.onNodeWithTag("add_assessment_button").performClick()
        composeRule.onNodeWithTag("link_exam_grade_button").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_add_assessment").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_add_assessment").performClick()
        composeRule.onNodeWithTag("assessment_title_input").assertIsDisplayed()
    }

    @Test
    fun `grades tab opens assessment breakdown sheet and target grade calculator sheet`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, _ -> },
                    onToggleTopicCompleted = {},
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        composeRule.onNodeWithTag("course_detail_tab_3").performClick()
        composeRule.onNodeWithTag("grades_weight_warning", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Assessment Breakdown").assertIsDisplayed()
        composeRule.onNodeWithText("Graded").assertIsDisplayed()
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        composeRule.onNodeWithText("Unconfigured").assertIsDisplayed()
        composeRule.onNodeWithText("Course grade point (4.0)").assertIsDisplayed()
    }

    @Test
    fun `target grade calculator opens in dedicated bottom sheet`() {
        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.LIGHT) {
                CourseDetailScreen(
                    state = sampleState(),
                    onBack = {},
                    onUpdateCourse = { _, _, _, _, _, _, _ -> },
                    onDeleteCourse = {},
                    onRecordAttendance = { _, _, _, _, _ -> },
                    onUpdateAttendance = {},
                    onBulkRecordAttendance = { _, _, _, _ -> },
                    onRestoreAttendance = {},
                    onDeleteAttendance = {},
                    onAddSyllabusTopic = { _, _, _, _, _, _, _, _ -> },
                    onSaveSyllabusTopic = {},
                    onBulkAddSyllabusTopics = { _, _, _, _, _ -> },
                    onSetTopicMastery = { _, _ -> },
                    onToggleTopicCompleted = {},
                    onMoveTopic = { _, _, _ -> },
                    onScheduleStudyTask = { _, _ -> },
                    onStartFocusForTopic = { _, _ -> },
                    onDeleteSyllabusTopic = {},
                    onSaveAssessment = {},
                    onLinkExamToGrade = { _, _ -> },
                    onDeleteAssessment = {},
                    onToggleTask = {},
                    onOpenTaskDetail = {},
                    onSnoozeTaskTomorrow = {},
                    onStartFocusForTask = {},
                    onDeleteTask = {},
                    onQuickAddForCourse = {},
                )
            }
        }

        composeRule.onNodeWithTag("course_detail_tab_3").performClick()
        composeRule.onNodeWithTag("open_target_calculator_row").performClick()
        composeRule.onNodeWithTag("target_grade_result").assertIsDisplayed()
        composeRule.onNodeWithTag("target_grade_plus_5").performClick()
        composeRule.onNodeWithTag("target_grade_result").assertIsDisplayed()
    }
}
