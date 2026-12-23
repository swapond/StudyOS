package com.example

import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskType
import com.example.data.preferences.GradingScale
import com.example.data.repository.BackupSerializer
import com.example.data.repository.ScholarBackupPayload
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceHealth
import com.example.domain.ExamReadinessCalculator
import com.example.domain.GradeCalculator
import com.example.domain.QuickAddParser
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScholarDomainTest {

    @Test
    fun `attendance calculator computes safe skips and recovery classes accurately`() {
        // 8 present, 2 absent -> 80% vs 75% target
        // Max skips k: 8 / (10 + k) >= 0.75 => 8 >= 7.5 + 0.75k => k = 0
        val records80 = (1..8).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (9..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val sum80 = AttendanceCalculator.calculate(records80, targetPercent = 75)
        assertEquals(80f, sum80.currentPercent, 0.1f)
        assertEquals(0, sum80.safeSkipsRemaining)
        assertEquals(AttendanceHealth.SAFE, sum80.health)

        // 10 present, 1 absent -> 10/11 = 90.9%, safe skips = floor((10 - 0.75*11)/0.75) = 2
        val recordsHigh = (1..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + AttendanceRecordEntity(courseId = 1, dateEpochDay = 11L, status = AttendanceStatus.ABSENT)
        val sumHigh = AttendanceCalculator.calculate(recordsHigh, targetPercent = 75)
        assertEquals(2, sumHigh.safeSkipsRemaining)

        // 6 present, 4 absent -> 60% vs 60% minimum / 75% safety target -> CAUTION (eligible), needs 6 classes for 75%
        val records60 = (1..6).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (7..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val sum60 = AttendanceCalculator.calculate(records60, targetPercent = 75, minimumPercent = 60)
        assertEquals(AttendanceHealth.CAUTION, sum60.health)
        assertEquals(0, sum60.classesNeededForEligibility)
        assertEquals(6, sum60.classesNeededToRecover)

        // 5 present, 5 absent -> 50% < 60% minimum -> CRITICAL (ineligible)
        val records50 = (1..5).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (6..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val sum50 = AttendanceCalculator.calculate(records50, targetPercent = 75, minimumPercent = 60)
        assertEquals(AttendanceHealth.CRITICAL, sum50.health)
        assertEquals(3, sum50.classesNeededForEligibility) // (5+3)/(10+3) = 8/13 = 61.5%
        assertEquals(10, sum50.classesNeededToRecover)     // (5+10)/(10+10) = 15/20 = 75%

        // Exact boundary 75% (6/8) -> SAFE green, 0 skips, 0 recovery
        val records75 = (1..6).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (7..8).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val sum75 = AttendanceCalculator.calculate(records75, targetPercent = 75, minimumPercent = 60)
        assertEquals(AttendanceHealth.SAFE, sum75.health)
        assertEquals(0, sum75.safeSkipsRemaining)
        assertEquals(0, sum75.classesNeededToRecover)

        // IEEE 754 precision guard: 7/10 = 70% vs 80% target -> EXACTLY 5 classes (7+5)/(10+5) = 12/15 = 80%
        val records70 = (1..7).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
        } + (8..10).map {
            AttendanceRecordEntity(courseId = 1, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
        }
        val sum70vs80 = AttendanceCalculator.calculate(records70, targetPercent = 80, minimumPercent = 60)
        assertEquals(AttendanceHealth.CAUTION, sum70vs80.health)
        assertEquals(5, sum70vs80.classesNeededToRecover)
        assertEquals(1, sum70vs80.safeSkipsBeforeMinimum)
    }

    @Test
    fun `grade calculator computes weighted averages and target requirement`() {
        val assessments = listOf(
            AssessmentItemEntity(courseId = 1, title = "HW", category = AssessmentCategory.ASSIGNMENT, weightPercent = 30f, maxScore = 100f, earnedScore = 90f),
            AssessmentItemEntity(courseId = 1, title = "Midterm", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = 80f),
        )
        val grade = GradeCalculator.calculateCourseGrade(1L, assessments)
        assertEquals(85f, grade.currentAveragePercent ?: 0f, 0.1f)
        assertEquals("B", grade.letterGrade)

        val neededFor90 = GradeCalculator.requiredScoreForTarget(assessments, targetCoursePercent = 90f, remainingWeightPercent = 40f)
        // Total needed: 90 * 100 = 9000; earned = 90*30 + 80*30 = 5100; remaining = 3900 / 40 = 97.5
        assertEquals(97.5f, neededFor90 ?: 0f, 0.1f)

        val courses = listOf(CourseEntity(id = 1, semesterId = 1, code = "CS301", name = "Algorithms", credits = 4f))
        val gpa = GradeCalculator.calculateSemesterGpa(courses, mapOf(1L to assessments), GradingScale.GPA_4_0)
        assertEquals(3.0f, gpa.gpa4Point, 0.01f)
    }

    @Test
    fun `quick add parser extracts course, tomorrow, time, priority, and category`() {
        val courses = listOf(
            CourseEntity(id = 7, semesterId = 1, code = "CS 301", name = "Algorithms"),
        )
        val baseDate = LocalDate.of(2026, 3, 10)
        val parsed = QuickAddParser.parse(
            input = "CS301 Graph Dijkstra Lab tomorrow 5:30pm !high #lab",
            courses = courses,
            today = baseDate,
        )
        assertEquals(7L, parsed.matchedCourse?.id)
        assertEquals(baseDate.plusDays(1).toEpochDay(), parsed.dueDateEpochDay)
        assertEquals(17 * 60 + 30, parsed.dueMinuteOfDay)
        assertEquals(TaskPriority.HIGH, parsed.priority)
        assertEquals(TaskType.LAB, parsed.taskType)
        assertEquals("Graph Dijkstra Lab", parsed.cleanedTitle)
    }

    @Test
    fun `exam readiness and study plan generator handle unmastered topics`() {
        val today = LocalDate.of(2026, 4, 1)
        val exam = ExamEntity(
            id = 3,
            courseId = 1,
            title = "Midterm II",
            examType = ExamType.MIDTERM,
            dateEpochDay = today.plusDays(5).toEpochDay(),
        )
        val topics = listOf(
            SyllabusTopicEntity(id = 1, courseId = 1, moduleName = "Graphs", title = "Dijkstra", masteryLevel = MasteryLevel.NOT_STARTED),
            SyllabusTopicEntity(id = 2, courseId = 1, moduleName = "DP", title = "Knapsack", masteryLevel = MasteryLevel.NEEDS_REVIEW),
            SyllabusTopicEntity(id = 3, courseId = 1, moduleName = "Basics", title = "Big-O", masteryLevel = MasteryLevel.MASTERED),
        )
        val plan = ExamReadinessCalculator.generateStudyPlanTasks(exam, "CS 301", topics, today.toEpochDay())
        assertEquals(2, plan.size)
        assertTrue(plan.all { it.taskType == TaskType.EXAM_REVISION && it.examId == 3L })
    }

    @Test
    fun `backup serializer roundtrips payload cleanly`() {
        val payload = ScholarBackupPayload(
            courses = listOf(CourseEntity(id = 1, semesterId = 1, code = "CS 101", name = "Intro CS")),
        )
        val encoded = BackupSerializer.encode(payload)
        val decoded = BackupSerializer.decode(encoded).getOrNull()
        assertNotNull(decoded)
        assertEquals("CS 101", decoded?.courses?.firstOrNull()?.code)
    }
}
