package com.example.domain

import com.example.data.local.CourseEntity
import kotlin.math.abs

enum class AlertSeverity {
    CRITICAL, // Existing critical condition -> red
    IMMINENT, // Imminent critical risk -> amber
}

enum class AttendanceAlertLevel {
    NONE,
    IMMINENT,
    CRITICAL,
}

data class CriticalAlert(
    val id: String,
    val severity: AlertSeverity,
    val title: String,
    val detail: String,
    val courseId: Long? = null,
    val initialTab: Int = 0,
    val examId: Long? = null,
)

data class CourseAlertInput(
    val course: CourseEntity,
    val attendance: AttendanceSummary,
    val gradeSummary: CourseGradeSummary? = null,
)

object CriticalAlertEvaluator {
    private const val EPSILON = 1e-9

    const val TAB_ATTENDANCE = 0
    const val TAB_GRADES = 3

    /**
     * Attendance alerts trigger ONLY for genuinely critical eligibility risks:
     * - CRITICAL (red): already strictly below the configured minimum (default 60%).
     * - IMMINENT (amber): currently at/above minimum, but missing the very next class
     *   would drop attendance strictly below the configured minimum.
     * - NONE: safe, including when below the 75% safety target as long as the next
     *   absence stays at/above the configured minimum.
     */
    fun attendanceAlertLevel(summary: AttendanceSummary): AttendanceAlertLevel {
        if (summary.countedTotal <= 0) return AttendanceAlertLevel.NONE

        val attended = (summary.presentCount + summary.excusedCount).toDouble()
        val total = summary.countedTotal.toDouble()
        val minPct = summary.minimumPercent.toDouble()

        val currentPct = (attended * 100.0) / total
        if (currentPct + EPSILON < minPct) {
            return AttendanceAlertLevel.CRITICAL
        }

        val nextMissPct = (attended * 100.0) / (total + 1.0)
        if (nextMissPct + EPSILON < minPct) {
            return AttendanceAlertLevel.IMMINENT
        }

        return AttendanceAlertLevel.NONE
    }

    /**
     * Produces a deduplicated, severity-sorted list of genuinely critical alerts.
     * Purely derived from current state so resolved issues disappear automatically.
     */
    fun evaluate(inputs: List<CourseAlertInput>): List<CriticalAlert> {
        val alertsById = linkedMapOf<String, CriticalAlert>()

        for (input in inputs) {
            val course = input.course
            val att = input.attendance

            when (attendanceAlertLevel(att)) {
                AttendanceAlertLevel.CRITICAL -> {
                    val id = "attendance_course_${course.id}"
                    alertsById[id] = CriticalAlert(
                        id = id,
                        severity = AlertSeverity.CRITICAL,
                        title = "${course.code} below ${att.minimumPercent}% minimum",
                        detail = "${att.currentPercent.toInt()}% attendance",
                        courseId = course.id,
                        initialTab = TAB_ATTENDANCE,
                    )
                }
                AttendanceAlertLevel.IMMINENT -> {
                    val id = "attendance_course_${course.id}"
                    alertsById[id] = CriticalAlert(
                        id = id,
                        severity = AlertSeverity.IMMINENT,
                        title = "${course.code} near ${att.minimumPercent}% minimum",
                        detail = "Next absence drops to ${att.predictedIfMissNext.toInt()}%",
                        courseId = course.id,
                        initialTab = TAB_ATTENDANCE,
                    )
                }
                AttendanceAlertLevel.NONE -> Unit
            }

            val grade = input.gradeSummary
            if (grade != null && grade.isWeightOverLimit) {
                val id = "weights_over_course_${course.id}"
                alertsById[id] = CriticalAlert(
                    id = id,
                    severity = AlertSeverity.CRITICAL,
                    title = "${course.code} weights exceed 100%",
                    detail = "${formatCompactWeight(grade.totalDefinedWeightPercent)}% configured",
                    courseId = course.id,
                    initialTab = TAB_GRADES,
                )
            }
        }

        return alertsById.values.sortedWith(
            compareBy<CriticalAlert> { it.severity.ordinal }
                .thenBy { it.title },
        )
    }

    private fun formatCompactWeight(value: Float): String {
        return if (abs(value - value.toInt()) < 0.05f) {
            value.toInt().toString()
        } else {
            String.format("%.1f", value)
        }
    }

    /**
     * Evaluates genuinely critical exam scheduling issues only.
     * Deliberately does NOT treat low readiness scores or ordinary countdowns as alerts.
     */
    fun evaluateExamAlerts(upcomingExams: List<com.example.data.local.ExamEntity>): List<CriticalAlert> {
        if (upcomingExams.size < 2) return emptyList()
        val alertsById = linkedMapOf<String, CriticalAlert>()
        val byDate = upcomingExams.groupBy { it.dateEpochDay }
        for ((_, dayExams) in byDate) {
            if (dayExams.size < 2) continue
            val sorted = dayExams.sortedBy { it.startMinuteOfDay }
            for (i in 0 until sorted.size) {
                val a = sorted[i]
                val aEnd = a.startMinuteOfDay + a.durationMinutes.coerceAtLeast(15)
                for (j in i + 1 until sorted.size) {
                    val b = sorted[j]
                    if (b.startMinuteOfDay < aEnd) {
                        val minId = minOf(a.id, b.id)
                        val maxId = maxOf(a.id, b.id)
                        val id = "exam_conflict_${minId}_$maxId"
                        alertsById[id] = CriticalAlert(
                            id = id,
                            severity = AlertSeverity.CRITICAL,
                            title = "Schedule conflict: ${a.title} & ${b.title}",
                            detail = "${formatEpochDayFull(a.dateEpochDay)} · Overlapping times",
                            courseId = a.courseId,
                            initialTab = 0,
                            examId = a.id,
                        )
                    }
                }
            }
        }
        return alertsById.values.toList()
    }
}
