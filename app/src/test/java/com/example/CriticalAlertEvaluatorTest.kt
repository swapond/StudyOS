package com.example

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.CourseEntity
import com.example.domain.AlertSeverity
import com.example.domain.AttendanceAlertLevel
import com.example.domain.AttendanceCalculator
import com.example.domain.CourseAlertInput
import com.example.domain.CourseGradeSummary
import com.example.domain.CriticalAlertEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CriticalAlertEvaluatorTest {

    private fun attendance(present: Int, absent: Int, target: Int = 75, min: Int = 60) =
        AttendanceCalculator.calculate(
            records = (1..present).map {
                AttendanceRecordEntity(courseId = 1L, dateEpochDay = it.toLong(), status = AttendanceStatus.PRESENT)
            } + (present + 1..present + absent).map {
                AttendanceRecordEntity(courseId = 1L, dateEpochDay = it.toLong(), status = AttendanceStatus.ABSENT)
            },
            targetPercent = target,
            minimumPercent = min,
        )

    private fun course(id: Long, code: String, min: Int = 60, target: Int = 75) = CourseEntity(
        id = id,
        semesterId = 1L,
        code = code,
        name = "Course $code",
        attendanceMinimumPercent = min,
        attendanceTargetPercent = target,
    )

    @Test
    fun `safe and below-target-but-above-minimum attendance produce no alert`() {
        // 83% (5/6) with 60% min, 75% target -> NONE
        val safeSummary = attendance(present = 5, absent = 1, target = 75, min = 60)
        assertEquals(AttendanceAlertLevel.NONE, CriticalAlertEvaluator.attendanceAlertLevel(safeSummary))

        // 70% (7/10) with 60% min, 75% target -> next absence is 7/11 = 63.6% >= 60% -> NONE
        val seventySummary = attendance(present = 7, absent = 3, target = 75, min = 60)
        assertEquals(AttendanceAlertLevel.NONE, CriticalAlertEvaluator.attendanceAlertLevel(seventySummary))

        val alerts = CriticalAlertEvaluator.evaluate(
            listOf(
                CourseAlertInput(course(1L, "CS 301"), safeSummary),
                CourseAlertInput(course(2L, "CS 320"), seventySummary),
            ),
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun `next absence dropping below minimum produces imminent amber alert`() {
        // 6/10 = 60% >= 60% min, next miss = 6/11 = 54.5% < 60% -> IMMINENT
        val borderlineSummary = attendance(present = 6, absent = 4, target = 75, min = 60)
        assertEquals(AttendanceAlertLevel.IMMINENT, CriticalAlertEvaluator.attendanceAlertLevel(borderlineSummary))

        val alerts = CriticalAlertEvaluator.evaluate(
            listOf(CourseAlertInput(course(2L, "CS 320"), borderlineSummary)),
        )
        assertEquals(1, alerts.size)
        assertEquals(AlertSeverity.IMMINENT, alerts[0].severity)
        assertEquals(CriticalAlertEvaluator.TAB_ATTENDANCE, alerts[0].initialTab)
        assertEquals(2L, alerts[0].courseId)
    }

    @Test
    fun `below minimum produces critical red alert and resolves automatically when fixed`() {
        // 5/10 = 50% < 60% min -> CRITICAL
        val lowSummary = attendance(present = 5, absent = 5, target = 75, min = 60)
        assertEquals(AttendanceAlertLevel.CRITICAL, CriticalAlertEvaluator.attendanceAlertLevel(lowSummary))

        val initialAlerts = CriticalAlertEvaluator.evaluate(
            listOf(CourseAlertInput(course(2L, "CS 320"), lowSummary)),
        )
        assertEquals(1, initialAlerts.size)
        assertEquals(AlertSeverity.CRITICAL, initialAlerts[0].severity)

        // Attend 5 more classes -> 10/15 = 66.7%, next miss = 10/16 = 62.5% >= 60% -> resolved!
        val recoveredSummary = attendance(present = 10, absent = 5, target = 75, min = 60)
        val resolvedAlerts = CriticalAlertEvaluator.evaluate(
            listOf(CourseAlertInput(course(2L, "CS 320"), recoveredSummary)),
        )
        assertTrue(resolvedAlerts.isEmpty())
    }

    @Test
    fun `custom minimum threshold is respected`() {
        // 7/10 = 70% with custom 75% minimum -> CRITICAL (red)
        val summary = attendance(present = 7, absent = 3, target = 85, min = 75)
        assertEquals(AttendanceAlertLevel.CRITICAL, CriticalAlertEvaluator.attendanceAlertLevel(summary))
    }

    @Test
    fun `invalid assessment weights over 100 produce critical alert targeting Grades tab and deduplicate`() {
        val safeSummary = attendance(present = 9, absent = 1, target = 75, min = 60)
        val overWeightGrade = CourseGradeSummary(
            courseId = 1L,
            gradedWeightPercent = 45f,
            totalDefinedWeightPercent = 105f,
            currentAveragePercent = 89.8f,
            letterGrade = "B+",
            gpa4Point = 3.3f,
            cgpa10Point = 8.9f,
        )
        val input = CourseAlertInput(course(1L, "CS 301"), safeSummary, overWeightGrade)
        // Passing the same course twice must not produce duplicate alerts
        val alerts = CriticalAlertEvaluator.evaluate(listOf(input, input))
        assertEquals(1, alerts.size)
        assertEquals(AlertSeverity.CRITICAL, alerts[0].severity)
        assertEquals(CriticalAlertEvaluator.TAB_GRADES, alerts[0].initialTab)
        assertTrue(alerts[0].title.contains("100%"))
    }
}
