package com.example

import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.SessionType
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskWithSubtasks
import com.example.domain.buildCalendarDaySchedule
import com.example.domain.deduplicateExactClassSlots
import com.example.domain.findConflictingBlockKeys
import com.example.domain.layoutTimelineBlocks
import com.example.domain.snapMinuteToQuarterHour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarTimelineEngineTest {

    private val cs301 = CourseEntity(
        id = 1L,
        semesterId = 1L,
        code = "CS 301",
        name = "Algorithms & Data Structures",
        room = "Gates Hall 204",
        colorKey = "indigo",
    )

    private val math240 = CourseEntity(
        id = 2L,
        semesterId = 1L,
        code = "MATH 240",
        name = "Linear Algebra",
        room = "Euler 112",
        colorKey = "teal",
    )

    @Test
    fun `deduplicateExactClassSlots collapses identical duplicates but keeps legitimate overlaps`() {
        val slots = listOf(
            ClassSlotEntity(id = 1L, courseId = 1L, dayOfWeek = 3, startMinuteOfDay = 570, endMinuteOfDay = 645, sessionType = SessionType.LECTURE),
            // Exact duplicate legacy row with a different ID
            ClassSlotEntity(id = 2L, courseId = 1L, dayOfWeek = 3, startMinuteOfDay = 570, endMinuteOfDay = 645, sessionType = SessionType.LECTURE),
            // Legitimate overlapping different course
            ClassSlotEntity(id = 3L, courseId = 2L, dayOfWeek = 3, startMinuteOfDay = 600, endMinuteOfDay = 675, sessionType = SessionType.LECTURE),
            // Legitimate different session type same course
            ClassSlotEntity(id = 4L, courseId = 1L, dayOfWeek = 3, startMinuteOfDay = 570, endMinuteOfDay = 645, sessionType = SessionType.LAB),
        )

        val unique = deduplicateExactClassSlots(slots)
        assertEquals(3, unique.size)
        assertEquals(listOf(1L, 3L, 4L), unique.map { it.id })
    }

    @Test
    fun `back to back events do not conflict and stay full width`() {
        val schedule = buildCalendarDaySchedule(
            dateEpochDay = 20000L,
            dayClasses = listOf(
                cs301 to ClassSlotEntity(id = 1L, courseId = 1L, dayOfWeek = 3, startMinuteOfDay = 600, endMinuteOfDay = 660),
                math240 to ClassSlotEntity(id = 2L, courseId = 2L, dayOfWeek = 3, startMinuteOfDay = 660, endMinuteOfDay = 720),
            ),
            dayExams = emptyList(),
            dayTasks = emptyList(),
            attendanceBySlotId = emptyMap(),
            courseMap = mapOf(1L to cs301, 2L to math240),
        )

        assertFalse(schedule.hasScheduleConflict)
        assertTrue(findConflictingBlockKeys(schedule.timedBlocks).isEmpty())
        assertTrue(schedule.positionedBlocks.all { it.totalColumns == 1 && it.columnIndex == 0 })
    }

    @Test
    fun `genuine overlapping events position side by side and separate all day tasks`() {
        val allDayTask = TaskWithSubtasks(
            task = TaskEntity(id = 50L, title = "Submit Report", dueDateEpochDay = 20000L, dueMinuteOfDay = null, priority = TaskPriority.HIGH),
            subtasks = emptyList(),
        )
        val timedTask = TaskWithSubtasks(
            task = TaskEntity(id = 51L, title = "Review Notes", dueDateEpochDay = 20000L, dueMinuteOfDay = 615, estimatedMinutes = 45),
            subtasks = emptyList(),
        )
        val exam = ExamEntity(
            id = 9L,
            courseId = 2L,
            title = "Quiz 1",
            examType = ExamType.QUIZ,
            dateEpochDay = 20000L,
            startMinuteOfDay = 630,
            durationMinutes = 40,
            weightPercent = 15f,
        )

        val schedule = buildCalendarDaySchedule(
            dateEpochDay = 20000L,
            dayClasses = listOf(
                cs301 to ClassSlotEntity(id = 1L, courseId = 1L, dayOfWeek = 3, startMinuteOfDay = 600, endMinuteOfDay = 675),
            ),
            dayExams = listOf(math240 to exam),
            dayTasks = listOf(allDayTask, timedTask),
            attendanceBySlotId = emptyMap(),
            courseMap = mapOf(1L to cs301, 2L to math240),
        )

        assertTrue(schedule.hasScheduleConflict)
        assertEquals(1, schedule.allDayTasks.size)
        assertEquals(3, schedule.timedBlocks.size)
        val positioned = layoutTimelineBlocks(schedule.timedBlocks)
        assertTrue(positioned.all { it.totalColumns == 3 })
        assertEquals(setOf(0, 1, 2), positioned.map { it.columnIndex }.toSet())
    }

    @Test
    fun `snapMinuteToQuarterHour snaps and clamps safely within day bounds`() {
        assertEquals(570, snapMinuteToQuarterHour(568, 60))
        assertEquals(585, snapMinuteToQuarterHour(580, 60))
        assertEquals(0, snapMinuteToQuarterHour(-30, 60))
        assertEquals(23 * 60, snapMinuteToQuarterHour(23 * 60 + 45, 60))
    }
}
