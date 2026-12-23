package com.example

import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.SessionType
import com.example.domain.CourseScheduleValidator
import com.example.domain.ScheduleIssueSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseScheduleValidatorTest {

    private fun sampleCourse(id: Long = 10L, code: String = "MATH 240") = CourseEntity(
        id = id,
        semesterId = 1L,
        code = code,
        name = "Linear Algebra",
        credits = 3f,
    )

    private fun slot(
        day: Int,
        start: Int,
        end: Int,
        type: SessionType = SessionType.LECTURE,
        courseId: Long = 1L,
    ) = ClassSlotEntity(
        courseId = courseId,
        dayOfWeek = day,
        startMinuteOfDay = start,
        endMinuteOfDay = end,
        sessionType = type,
    )

    @Test
    fun `validateAttendancePolicy accepts valid thresholds and rejects invalid ones`() {
        assertNull(CourseScheduleValidator.validateAttendancePolicy(60, 75))
        assertNull(CourseScheduleValidator.validateAttendancePolicy(75, 75))
        assertNull(CourseScheduleValidator.validateAttendancePolicy(30, 99))

        assertNotNull(CourseScheduleValidator.validateAttendancePolicy(29, 75))
        assertNotNull(CourseScheduleValidator.validateAttendancePolicy(96, 98))
        assertNotNull(CourseScheduleValidator.validateAttendancePolicy(60, 100))
        val orderError = CourseScheduleValidator.validateAttendancePolicy(80, 75)
        assertNotNull(orderError)
        assertTrue(orderError!!.contains("below minimum"))
    }

    @Test
    fun `validateSlotTimeRange rejects end equal to or before start`() {
        assertNull(CourseScheduleValidator.validateSlotTimeRange(9 * 60, 10 * 60))
        assertNotNull(CourseScheduleValidator.validateSlotTimeRange(10 * 60, 10 * 60))
        assertNotNull(CourseScheduleValidator.validateSlotTimeRange(11 * 60, 10 * 60))
        assertNotNull(CourseScheduleValidator.validateSlotTimeRange(-1, 60))
        assertNotNull(CourseScheduleValidator.validateSlotTimeRange(60, 24 * 60 + 1))
    }

    @Test
    fun `findScheduleIssues flags exact duplicates as error and overlaps as warning`() {
        val otherCourse = sampleCourse(id = 2L, code = "CS 320")
        val otherSlot = slot(day = 3, start = 14 * 60, end = 15 * 60 + 30, courseId = 2L)

        val drafts = listOf(
            slot(day = 1, start = 9 * 60, end = 10 * 60, type = SessionType.LECTURE),
            // Exact duplicate of index 0 -> ERROR
            slot(day = 1, start = 9 * 60, end = 10 * 60, type = SessionType.LECTURE),
            // Intra-course overlap with index 0 (different type/time) -> WARNING
            slot(day = 1, start = 9 * 60 + 30, end = 10 * 60 + 30, type = SessionType.LAB),
            // Back-to-back on same day -> no issue
            slot(day = 1, start = 10 * 60 + 30, end = 11 * 60 + 30, type = SessionType.TUTORIAL),
            // Conflicts with other course CS 320 -> WARNING
            slot(day = 3, start = 14 * 60 + 30, end = 16 * 60, type = SessionType.LECTURE),
        )

        val issues = CourseScheduleValidator.findScheduleIssues(drafts, listOf(otherCourse to otherSlot))
        val dupIssue = issues.firstOrNull { it.slotIndex == 1 && it.severity == ScheduleIssueSeverity.ERROR }
        assertNotNull(dupIssue)
        assertTrue(dupIssue!!.message.contains("Duplicate"))

        val intraIssue = issues.firstOrNull { it.slotIndex == 2 && it.severity == ScheduleIssueSeverity.WARNING }
        assertNotNull(intraIssue)
        assertTrue(intraIssue!!.message.contains("Overlaps"))

        assertTrue(issues.none { it.slotIndex == 3 })

        val crossIssue = issues.firstOrNull { it.slotIndex == 4 && it.severity == ScheduleIssueSeverity.WARNING }
        assertNotNull(crossIssue)
        assertTrue(crossIssue!!.message.contains("CS 320"))
    }

    @Test
    fun `validateCandidateSlot ignores self when editing`() {
        val existing = listOf(
            slot(day = 1, start = 9 * 60, end = 10 * 60, type = SessionType.LECTURE),
            slot(day = 3, start = 11 * 60, end = 12 * 60, type = SessionType.LAB),
        )

        // Editing index 0 with identical slot should not flag itself as duplicate
        val (err, warn) = CourseScheduleValidator.validateCandidateSlot(
            candidate = existing[0],
            editingIndex = 0,
            allDraftSlots = existing,
            otherCourseSlots = emptyList(),
        )
        assertNull(err)
        assertNull(warn)

        // Adding a new slot matching index 0 should return duplicate error
        val (dupErr, _) = CourseScheduleValidator.validateCandidateSlot(
            candidate = existing[0],
            editingIndex = null,
            allDraftSlots = existing,
            otherCourseSlots = emptyList(),
        )
        assertNotNull(dupErr)
        assertEquals("This exact class slot already exists in this course.", dupErr)
    }

    @Test
    fun `timesOverlap treats intervals as half-open`() {
        assertTrue(CourseScheduleValidator.timesOverlap(540, 600, 570, 630))
        assertEquals(false, CourseScheduleValidator.timesOverlap(540, 600, 600, 660))
        assertEquals(false, CourseScheduleValidator.timesOverlap(600, 660, 540, 600))
    }
}
