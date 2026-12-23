package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.ui.components.QuickAddSheet
import com.example.ui.components.TaskDetailSheet
import com.example.ui.theme.ScholarOsTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaskEditorUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleCourses = listOf(
        CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS 301",
            name = "Algorithms & Data Structures",
            colorKey = "indigo",
        ),
        CourseEntity(
            id = 2L,
            semesterId = 1L,
            code = "CS 320",
            name = "Operating Systems",
            colorKey = "teal",
        ),
    )

    @Test
    fun `task detail sheet supports property pickers, focus action, subtasks, advanced options, delete confirm, and save`() {
        val baseTask = TaskEntity(
            id = 10L,
            title = "Debug Semaphore Deadlock",
            notes = "Check mutex ordering",
            courseId = 2L,
            dueDateEpochDay = LocalDate.now().toEpochDay(),
            dueMinuteOfDay = 17 * 60,
            priority = TaskPriority.HIGH,
            status = TaskStatus.TODO,
            taskType = TaskType.ASSIGNMENT,
        )
        val initialSubtasks = listOf(
            SubtaskEntity(id = 1L, taskId = 10L, title = "Reproduce race", isCompleted = false, sortOrder = 0),
        )

        var savedTask: TaskEntity? = null
        var focusStartedTask: TaskEntity? = null
        var addedSubtaskTitle: String? = null
        var toggledSubtaskId: Long? = null
        var deletedTaskId: Long? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                TaskDetailSheet(
                    item = TaskWithSubtasks(task = baseTask, subtasks = initialSubtasks),
                    courses = sampleCourses,
                    onDismiss = {},
                    onSave = { savedTask = it },
                    onToggleSubtask = { toggledSubtaskId = it.id },
                    onAddSubtask = { _, title, _ -> addedSubtaskTitle = title },
                    onDeleteSubtask = {},
                    onStartFocus = { focusStartedTask = it },
                    onDeleteTask = { deletedTaskId = it },
                )
            }
        }

        // Header save status starts as Saved and focus action is clearly labeled
        composeRule.onNodeWithText("Saved").assertIsDisplayed()
        composeRule.onNodeWithTag("task_detail_start_focus_button").assertIsDisplayed().performClick()
        assertEquals(10L, focusStartedTask?.id)

        // Open Priority picker bottom sheet and select Medium
        composeRule.onNodeWithTag("task_detail_priority_row").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Medium").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Medium").performClick()

        // Status reflects Unsaved changes after editing priority
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Unsaved changes").fetchSemanticsNodes().isNotEmpty()
        }

        // Expand Advanced Options and verify Eisenhower controls appear
        composeRule.onNodeWithTag("task_editor_advanced_toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Important").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_editor_important_switch").performScrollTo().performClick()

        // Add inline subtask
        composeRule.onNodeWithTag("task_editor_subtask_input").performScrollTo().performTextInput("Write unit test")
        composeRule.onNodeWithTag("task_editor_add_subtask_button").performScrollTo().performClick()
        assertEquals("Write unit test", addedSubtaskTitle)

        // Verify Delete is in overflow menu with destructive confirmation
        composeRule.onNodeWithTag("task_editor_overflow_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Delete task").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_editor_delete_menu_item").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Delete Task?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, deletedTaskId)

        // Save updates and assert modified fields persisted
        composeRule.onNodeWithTag("task_detail_save_button").performClick()
        assertEquals(TaskPriority.MEDIUM, savedTask?.priority)
        assertTrue(savedTask?.isImportant == true)
    }

    @Test
    fun `quick add sheet uses grouped property rows and creates task with smart parsing`() {
        var createdTitle: String? = null
        var createdCourseId: Long? = null
        var createdPriority: TaskPriority? = null
        var createdReminder: Int? = null
        var createdRecurrence: RecurrenceRule? = null

        composeRule.setContent {
            ScholarOsTheme(themeMode = ThemeMode.DARK) {
                QuickAddSheet(
                    courses = sampleCourses,
                    onDismiss = {},
                    onCreateTask = { title, _, courseId, _, _, priority, _, reminder, recurrence ->
                        createdTitle = title
                        createdCourseId = courseId
                        createdPriority = priority
                        createdReminder = reminder
                        createdRecurrence = recurrence
                    },
                )
            }
        }

        // Verify grouped property rows exist
        composeRule.onNodeWithTag("quick_add_date_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_time_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_reminder_row").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_repeat_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_priority_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_course_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_add_category_row").performScrollTo().assertIsDisplayed()

        // Pick Reminder & Repeat via contextual sheets
        composeRule.onNodeWithTag("quick_add_reminder_row").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("30 min before").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("30 min before").performClick()

        composeRule.onNodeWithTag("quick_add_repeat_row").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Weekly").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Weekly").performClick()

        // Smart-parsed title input
        composeRule.onNodeWithTag("quick_add_title_input")
            .performScrollTo()
            .performTextInput("CS301 Study Graphs today !high")
        composeRule.onNodeWithTag("quick_add_submit_button").performClick()

        assertEquals("Study Graphs", createdTitle)
        assertEquals(1L, createdCourseId)
        assertEquals(TaskPriority.HIGH, createdPriority)
        assertEquals(30, createdReminder)
        assertEquals(RecurrenceRule.WEEKLY, createdRecurrence)
    }
}
