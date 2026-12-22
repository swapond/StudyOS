package com.example.domain

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import kotlin.math.ceil
import kotlin.math.floor

enum class AttendanceHealth {
    SAFE,
    CAUTION,
    CRITICAL,
    NO_DATA,
}

data class AttendanceSummary(
    val presentCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val cancelledCount: Int,
    val countedTotal: Int,
    val currentPercent: Float,
    val targetPercent: Int,
    val safeSkipsRemaining: Int,
    val classesNeededToRecover: Int,
    val health: AttendanceHealth,
    val guidanceText: String,
)

object AttendanceCalculator {
    /**
     * Present and Excused count as attended; Absent counts as missed; Cancelled is excluded from total.
     */
    fun calculate(records: List<AttendanceRecordEntity>, targetPercent: Int): AttendanceSummary {
        val target = targetPercent.coerceIn(50, 99)
        var present = 0
        var absent = 0
        var excused = 0
        var cancelled = 0

        for (r in records) {
            when (r.status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.EXCUSED -> excused++
                AttendanceStatus.CANCELLED -> cancelled++
            }
        }

        val attended = present + excused
        val countedTotal = attended + absent

        if (countedTotal == 0) {
            return AttendanceSummary(
                presentCount = 0,
                absentCount = 0,
                excusedCount = 0,
                cancelledCount = cancelled,
                countedTotal = 0,
                currentPercent = 100f,
                targetPercent = target,
                safeSkipsRemaining = 0,
                classesNeededToRecover = 0,
                health = AttendanceHealth.NO_DATA,
                guidanceText = "No classes logged yet · Target $target%",
            )
        }

        val pct = (attended.toFloat() / countedTotal.toFloat()) * 100f
        val targetRatio = target / 100.0

        // Max consecutive absences k such that attended / (countedTotal + k) >= targetRatio
        // => k <= (attended - targetRatio * countedTotal) / targetRatio
        val rawSafeSkips = floor((attended - targetRatio * countedTotal) / targetRatio).toInt()
        val safeSkips = rawSafeSkips.coerceAtLeast(0)

        // Min consecutive presents n such that (attended + n) / (countedTotal + n) >= targetRatio
        // => n >= (targetRatio * countedTotal - attended) / (1 - targetRatio)
        val rawRecovery = if (pct < target) {
            ceil((targetRatio * countedTotal - attended) / (1.0 - targetRatio)).toInt().coerceAtLeast(1)
        } else {
            0
        }

        val health = when {
            pct < target -> AttendanceHealth.CRITICAL
            pct < target + 5f -> AttendanceHealth.CAUTION
            else -> AttendanceHealth.SAFE
        }

        val guidance = when {
            rawRecovery > 0 -> "Attend next $rawRecovery ${if (rawRecovery == 1) "class" else "classes"} to reach $target%"
            safeSkips > 0 -> "Safe to miss $safeSkips more ${if (safeSkips == 1) "class" else "classes"}"
            else -> "On the boundary · Attend next class to build margin"
        }

        return AttendanceSummary(
            presentCount = present,
            absentCount = absent,
            excusedCount = excused,
            cancelledCount = cancelled,
            countedTotal = countedTotal,
            currentPercent = pct,
            targetPercent = target,
            safeSkipsRemaining = safeSkips,
            classesNeededToRecover = rawRecovery,
            health = health,
            guidanceText = guidance,
        )
    }
}
