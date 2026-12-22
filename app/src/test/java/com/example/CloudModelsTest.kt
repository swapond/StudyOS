package com.example

import com.example.data.cloud.CloudCourse
import com.example.data.cloud.CloudExam
import com.example.data.cloud.CloudFocusSession
import com.example.data.cloud.CloudTask
import com.example.data.cloud.toCreateMap
import com.example.data.cloud.toUpdateMap
import com.example.data.local.ExamType
import com.example.data.local.FocusMode
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.google.firebase.firestore.FieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudModelsTest {

    @Test
    fun `toCreateMap omits id and null optionals and uses server timestamps`() {
        val task = TaskEntity(
            id = 42L,
            title = "Prepare Algorithms Notes",
            notes = "Trees and graphs",
            courseId = 3L,
            examId = null,
            syllabusTopicId = null,
            dueDateEpochDay = 20700L,
            dueMinuteOfDay = null,
            priority = TaskPriority.HIGH,
            status = TaskStatus.TODO,
            isImportant = true,
            isUrgent = false,
            taskType = TaskType.EXAM_REVISION,
            reminderMinutesBefore = null,
            completedAtMillis = null,
            createdAtMillis = 1700000000000L,
        )

        val map = task.toCreateMap()
        assertFalse(map.containsKey("id"))
        assertFalse(map.containsKey("examId"))
        assertFalse(map.containsKey("completedAtMillis"))
        assertEquals(42L, map["localId"])
        assertEquals(3L, map["courseId"])
        assertEquals("HIGH", map["priority"])
        assertEquals(true, map["important"])
        assertTrue(map["createdAt"] is FieldValue)
        assertTrue(map["updatedAt"] is FieldValue)
    }

    @Test
    fun `toUpdateMap preserves createdAt omission and marks cleared optionals for deletion`() {
        val task = TaskEntity(
            id = 7L,
            title = "Updated Task",
            courseId = null,
            completedAtMillis = null,
            createdAtMillis = 1700000000000L,
        )

        val map = task.toUpdateMap()
        assertFalse(map.containsKey("createdAt"))
        assertFalse(map.containsKey("id"))
        assertTrue(map["updatedAt"] is FieldValue)
        assertEquals(FieldValue.delete(), map["courseId"])
        assertEquals(FieldValue.delete(), map["completedAtMillis"])
    }

    @Test
    fun `cloud DTOs fall back safely on unknown enum strings`() {
        val task = CloudTask(
            localId = 1L,
            title = "Safe Enum Task",
            priority = "UNKNOWN_PRIORITY",
            status = "UNKNOWN_STATUS",
            taskType = "UNKNOWN_TYPE",
        ).toEntity()
        assertEquals(TaskPriority.NONE, task.priority)
        assertEquals(TaskStatus.TODO, task.status)
        assertEquals(TaskType.GENERAL, task.taskType)

        val exam = CloudExam(localId = 2L, courseId = 1L, title = "Oral", examType = "LEGACY_TYPE").toEntity()
        assertEquals(ExamType.MIDTERM, exam.examType)

        val focus = CloudFocusSession(localId = 3L, durationMinutes = 25L, mode = "LEGACY_MODE").toEntity()
        assertEquals(FocusMode.POMODORO, focus.mode)

        val course = CloudCourse(localId = 4L, semesterId = 1L, code = "CS101", name = "Intro", credits = 4.0).toEntity()
        assertEquals(4.0f, course.credits)
    }
}
