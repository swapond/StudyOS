package com.example

import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.domain.AttendanceCalculator
import com.example.domain.CourseStudyIntelligence
import com.example.domain.GradeCalculator
import com.example.domain.TargetScoreStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseStudyIntelligenceTest {

    @Test
    fun `attendance calculator computes next class predictions and unmarked count`() {
        val records = (1..7).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (8..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val summary = AttendanceCalculator.calculate(
            records = records,
            targetPercent = 75,
            minimumPercent = 60,
            unmarkedCount = 3,
        )
        assertEquals(70.0f, summary.currentPercent, 0.01f)
        assertEquals(8f / 11f * 100f, summary.predictedIfAttendNext, 0.1f)
        assertEquals(7f / 11f * 100f, summary.predictedIfMissNext, 0.1f)
        assertEquals(3, summary.unmarkedCount)
        assertEquals(0, summary.classesNeededForEligibility)
        assertEquals(2, summary.classesNeededToRecover) // (7+2)/(10+2) = 9/12 = 75%
    }

    @Test
    fun `grade target evaluation handles achievable, secured, impossible, and ungraded items`() {
        // Achievable: 60% graded at 85% avg -> need 85% on remaining 40% for 85%
        val base = listOf(
            AssessmentItemEntity(courseId = 1, title = "HW", category = AssessmentCategory.ASSIGNMENT, weightPercent = 30f, maxScore = 100f, earnedScore = 90f),
            AssessmentItemEntity(courseId = 1, title = "Midterm", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = 80f),
            AssessmentItemEntity(courseId = 1, title = "Final", category = AssessmentCategory.FINAL, weightPercent = 40f, maxScore = 100f, earnedScore = null),
        )
        val summary = GradeCalculator.calculateCourseGrade(1L, base)
        assertEquals(85f, summary.currentAveragePercent ?: 0f, 0.01f)
        assertEquals(60f, summary.gradedWeightPercent, 0.01f)
        assertEquals(40f, summary.pendingWeightPercent, 0.01f)
        assertEquals(0f, summary.unconfiguredWeightPercent, 0.01f)
        assertTrue(summary.isWeightComplete)

        val achievable = GradeCalculator.evaluateTargetScore(base, 90f)
        assertEquals(TargetScoreStatus.ACHIEVABLE, achievable.status)
        assertEquals(97.5f, achievable.requiredPercent ?: 0f, 0.1f)

        val secured = GradeCalculator.evaluateTargetScore(base, 50f)
        assertEquals(TargetScoreStatus.ALREADY_SECURED, secured.status)
        assertTrue((secured.requiredPercent ?: 0f) <= 0f)

        val impossible = GradeCalculator.evaluateTargetScore(base, 95f)
        assertEquals(TargetScoreStatus.IMPOSSIBLE, impossible.status)
        assertTrue((impossible.requiredPercent ?: 0f) > 100f)

        // Incomplete weight scope
        val incomplete = base.take(2)
        val incompleteSummary = GradeCalculator.calculateCourseGrade(1L, incomplete)
        assertFalse(incompleteSummary.isWeightComplete)
        assertEquals(40f, incompleteSummary.unconfiguredWeightPercent, 0.01f)
        val incEval = GradeCalculator.evaluateTargetScore(incomplete, 85f)
        assertTrue(incEval.isIncompleteScope)

        // No remaining weight
        val full = listOf(
            AssessmentItemEntity(courseId = 1, title = "All", weightPercent = 100f, maxScore = 100f, earnedScore = 88f),
        )
        val noRem = GradeCalculator.evaluateTargetScore(full, 90f)
        assertEquals(TargetScoreStatus.NO_REMAINING_WEIGHT, noRem.status)
        assertNull(noRem.requiredPercent)

        // Over-100% weights return INVALID_WEIGHTS and never compute misleading target scores
        val overLimit = listOf(
            AssessmentItemEntity(id = 1, courseId = 1, title = "Problem Set 1-3", category = AssessmentCategory.ASSIGNMENT, weightPercent = 20f, maxScore = 100f, earnedScore = 92f),
            AssessmentItemEntity(id = 2, courseId = 1, title = "Midterm I", category = AssessmentCategory.MIDTERM, weightPercent = 25f, maxScore = 100f, earnedScore = 88f),
            AssessmentItemEntity(id = 3, courseId = 1, title = "Midterm II", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = null, examId = null),
            AssessmentItemEntity(id = 4, courseId = 1, title = "Algorithms Midterm II", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = null, examId = 99L),
        )
        val overSummary = GradeCalculator.calculateCourseGrade(1L, overLimit)
        assertTrue(overSummary.isWeightOverLimit)
        val overEval = GradeCalculator.evaluateTargetScore(overLimit, 90f)
        assertEquals(TargetScoreStatus.INVALID_WEIGHTS, overEval.status)
        assertNull(overEval.requiredPercent)

        // Duplicate detection flags the unlinked Midterm II alongside linked Algorithms Midterm II
        val duplicates = GradeCalculator.findLikelyDuplicateAssessmentIds(overLimit)
        assertEquals(setOf(3L), duplicates)

        val exam = ExamEntity(id = 99L, courseId = 1L, title = "Algorithms Midterm II", examType = ExamType.MIDTERM, dateEpochDay = 100L, weightPercent = 30f)
        assertTrue(GradeCalculator.isExamAlreadyRepresented(exam, overLimit.take(3)))
    }

    @Test
    fun `syllabus grouping keeps coverage strictly separate from mastery and detects overdue weak topics`() {
        val today = LocalDate.of(2026, 4, 10).toEpochDay()
        val topics = listOf(
            SyllabusTopicEntity(
                id = 1,
                courseId = 1,
                moduleName = "Module A",
                title = "Covered Not Mastered",
                isCompleted = true,
                masteryLevel = MasteryLevel.NOT_STARTED,
                estimatedMinutes = 40,
                actualMinutesStudied = 25,
                sortOrder = 1,
            ),
            SyllabusTopicEntity(
                id = 2,
                courseId = 1,
                moduleName = "Module A",
                title = "Overdue Revision",
                isCompleted = false,
                masteryLevel = MasteryLevel.NEEDS_REVIEW,
                nextRevisionEpochDay = today - 2,
                estimatedMinutes = 60,
                sortOrder = 2,
            ),
            SyllabusTopicEntity(
                id = 3,
                courseId = 1,
                moduleName = "Module B",
                title = "Mastered Topic",
                isCompleted = false,
                masteryLevel = MasteryLevel.MASTERED,
                nextRevisionEpochDay = today - 5,
                sortOrder = 3,
            ),
        )

        val groups = CourseStudyIntelligence.groupSyllabusByModule(topics, today)
        assertEquals(2, groups.size)
        val modA = groups[0]
        assertEquals("Module A", modA.moduleName)
        assertEquals(50, modA.coveragePercent) // 1 of 2 checked
        assertEquals(20, modA.masteryPercent)  // (0.0 + 0.40) / 2 = 0.20 -> 20%
        assertEquals(1, modA.weakOrOverdueCount)
        assertEquals(100, modA.estimatedMinutesTotal)
        assertEquals(25, modA.actualMinutesTotal)

        assertTrue(CourseStudyIntelligence.isOverdueRevision(topics[1], today))
        assertFalse(CourseStudyIntelligence.isOverdueRevision(topics[2], today)) // mastered never overdue

        val upcomingExam = ExamEntity(
            id = 9,
            courseId = 1,
            title = "Quiz 2",
            examType = ExamType.QUIZ,
            dateEpochDay = today + 2,
        )
        val rec = CourseStudyIntelligence.recommendNextTopic(topics, listOf(upcomingExam), today)
        assertNotNull(rec)
        assertEquals(2L, rec?.id)
    }

    @Test
    fun `bulk topic parser strips bullets and ignores blank lines`() {
        val raw = """
            - Paging & TLB
            * Page Replacement Policies
            1. Thrashing
            
              2) Working Set Model  
        """.trimIndent()
        val parsed = CourseStudyIntelligence.parseBulkTopicLines(raw)
        assertEquals(
            listOf("Paging & TLB", "Page Replacement Policies", "Thrashing", "Working Set Model"),
            parsed,
        )
    }

    @Test
    fun `groupCourseTasks buckets overdue, today, upcoming, unscheduled, and completed`() {
        val today = LocalDate.of(2026, 4, 10).toEpochDay()
        val items = listOf(
            TaskWithSubtasks(TaskEntity(id = 1, title = "Past", dueDateEpochDay = today - 1), emptyList()),
            TaskWithSubtasks(TaskEntity(id = 2, title = "Now", dueDateEpochDay = today), emptyList()),
            TaskWithSubtasks(TaskEntity(id = 3, title = "Later", dueDateEpochDay = today + 3), emptyList()),
            TaskWithSubtasks(TaskEntity(id = 4, title = "Anytime", dueDateEpochDay = null), emptyList()),
            TaskWithSubtasks(TaskEntity(id = 5, title = "Done", dueDateEpochDay = today - 2, status = TaskStatus.DONE), emptyList()),
        )
        val grouped = CourseStudyIntelligence.groupCourseTasks(items, today)
        assertEquals(listOf(1L), grouped.overdue.map { it.task.id })
        assertEquals(listOf(2L), grouped.today.map { it.task.id })
        assertEquals(listOf(3L), grouped.upcoming.map { it.task.id })
        assertEquals(listOf(4L), grouped.unscheduled.map { it.task.id })
        assertEquals(listOf(5L), grouped.completed.map { it.task.id })
        assertEquals(4, grouped.activeCount)
    }

    @Test
    fun `groupAttendanceByMonth sorts descending and filters by status`() {
        val dec10 = LocalDate.of(2026, 12, 10).toEpochDay()
        val dec15 = LocalDate.of(2026, 12, 15).toEpochDay()
        val nov20 = LocalDate.of(2026, 11, 20).toEpochDay()
        val records = listOf(
            AttendanceRecordEntity(id = 1, courseId = 1, dateEpochDay = dec10, status = AttendanceStatus.PRESENT),
            AttendanceRecordEntity(id = 2, courseId = 1, dateEpochDay = dec15, status = AttendanceStatus.ABSENT),
            AttendanceRecordEntity(id = 3, courseId = 1, dateEpochDay = nov20, status = AttendanceStatus.PRESENT),
        )
        val allGroups = CourseStudyIntelligence.groupAttendanceByMonth(records, statusFilter = null)
        assertEquals(2, allGroups.size)
        assertEquals("December 2026", allGroups[0].label)
        assertEquals(listOf(2L, 1L), allGroups[0].records.map { it.id })
        assertEquals("November 2026", allGroups[1].label)

        val absOnly = CourseStudyIntelligence.groupAttendanceByMonth(records, statusFilter = AttendanceStatus.ABSENT)
        assertEquals(1, absOnly.size)
        assertEquals(1, absOnly[0].records.size)
    }

    @Test
    fun `estimateUnmarkedOccurrences counts missing scheduled classes accurately`() {
        val monday = LocalDate.of(2026, 4, 6) // Monday = dayOfWeek 1
        val friday = monday.plusDays(4)       // Friday
        val slots = listOf(
            ClassSlotEntity(id = 10, courseId = 1, dayOfWeek = 1, startMinuteOfDay = 600, endMinuteOfDay = 660),
            ClassSlotEntity(id = 11, courseId = 1, dayOfWeek = 3, startMinuteOfDay = 600, endMinuteOfDay = 660),
            ClassSlotEntity(id = 12, courseId = 1, dayOfWeek = 5, startMinuteOfDay = 600, endMinuteOfDay = 660),
        )
        val records = listOf(
            AttendanceRecordEntity(courseId = 1, dateEpochDay = monday.toEpochDay(), slotId = 10, status = AttendanceStatus.PRESENT),
        )
        val unmarked = CourseStudyIntelligence.estimateUnmarkedOccurrences(
            startEpochDay = monday.toEpochDay(),
            todayEpochDay = friday.toEpochDay(),
            slots = slots,
            records = records,
        )
        assertEquals(2, unmarked)
    }
}
