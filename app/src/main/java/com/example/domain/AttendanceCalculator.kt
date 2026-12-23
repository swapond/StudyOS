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
    val minimumPercent: Int = AttendanceCalculator.DEFAULT_MINIMUM_PERCENT,
    val safeSkipsRemaining: Int,
    val safeSkipsBeforeMinimum: Int = 0,
    val classesNeededToRecover: Int,
    val classesNeededForEligibility: Int = 0,
    val health: AttendanceHealth,
    val guidanceText: String,
    val predictedIfAttendNext: Float = 100f,
    val predictedIfMissNext: Float = 0f,
    val unmarkedCount: Int = 0,
)

object AttendanceCalculator {
    const val DEFAULT_MINIMUM_PERCENT = 60
    const val DEFAULT_SAFETY_TARGET_PERCENT = 75
    private const val EPSILON = 1e-9

    /**
     * Present and Excused count as attended; Absent counts as missed; Cancelled is excluded from total.
     *
     * Threshold classification uses unrounded Double precision:
     * - Below [minimumPercent] -> CRITICAL (red, ineligible)
     * - At/above [minimumPercent] and below [targetPercent] -> CAUTION (amber, eligible but below safety target)
     * - At/above [targetPercent] -> SAFE (green)
     *
     * Epsilon guards eliminate IEEE 754 off-by-one bugs (e.g. (0.8 * 10 - 7) / (1 - 0.8) = 5.000000000000001).
     */
    fun calculate(
        records: List<AttendanceRecordEntity>,
        targetPercent: Int = DEFAULT_SAFETY_TARGET_PERCENT,
        minimumPercent: Int = DEFAULT_MINIMUM_PERCENT,
        unmarkedCount: Int = 0,
    ): AttendanceSummary {
        val target = targetPercent.coerceIn(30, 99)
        val minimum = minimumPercent.coerceIn(30, target)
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
                minimumPercent = minimum,
                safeSkipsRemaining = 0,
                safeSkipsBeforeMinimum = 0,
                classesNeededToRecover = 0,
                classesNeededForEligibility = 0,
                health = AttendanceHealth.NO_DATA,
                guidanceText = "No classes logged yet · Target $target%",
                predictedIfAttendNext = 100f,
                predictedIfMissNext = 0f,
                unmarkedCount = unmarkedCount.coerceAtLeast(0),
            )
        }

        val pctDouble = (attended.toDouble() * 100.0) / countedTotal.toDouble()
        val targetRatio = target.toDouble() / 100.0
        val minRatio = minimum.toDouble() / 100.0

        // Max consecutive absences k such that attended / (countedTotal + k) >= ratio
        val safeSkipsTarget = floor(((attended - targetRatio * countedTotal) / targetRatio) + EPSILON)
            .toInt()
            .coerceAtLeast(0)

        val safeSkipsMinimum = floor(((attended - minRatio * countedTotal) / minRatio) + EPSILON)
            .toInt()
            .coerceAtLeast(0)

        // Min consecutive presents n such that (attended + n) / (countedTotal + n) >= ratio
        val neededForTarget = if (pctDouble + EPSILON < target.toDouble()) {
            ceil(((targetRatio * countedTotal - attended) / (1.0 - targetRatio)) - EPSILON)
                .toInt()
                .coerceAtLeast(1)
        } else {
            0
        }

        val neededForMin = if (pctDouble + EPSILON < minimum.toDouble()) {
            ceil(((minRatio * countedTotal - attended) / (1.0 - minRatio)) - EPSILON)
                .toInt()
                .coerceAtLeast(1)
        } else {
            0
        }

        val health = when {
            pctDouble + EPSILON < minimum.toDouble() -> AttendanceHealth.CRITICAL
            pctDouble + EPSILON < target.toDouble() -> AttendanceHealth.CAUTION
            else -> AttendanceHealth.SAFE
        }

        val guidance = when (health) {
            AttendanceHealth.CRITICAL -> {
                val eligText = "Attend next $neededForMin ${pluralClass(neededForMin)} for $minimum% eligibility"
                if (target > minimum && neededForTarget > neededForMin) {
                    "$eligText · $neededForTarget for $target%"
                } else {
                    eligText
                }
            }
            AttendanceHealth.CAUTION -> {
                "Attend next $neededForTarget ${pluralClass(neededForTarget)} to reach $target% target"
            }
            AttendanceHealth.SAFE -> {
                if (safeSkipsTarget > 0) {
                    "Safe to miss $safeSkipsTarget more ${pluralClass(safeSkipsTarget)}"
                } else {
                    "On target ($target%) · Keep attending to stay safe"
                }
            }
            AttendanceHealth.NO_DATA -> "No classes logged yet · Target $target%"
        }

        val ifAttendNext = (((attended + 1).toDouble() * 100.0) / (countedTotal + 1).toDouble()).toFloat()
        val ifMissNext = ((attended.toDouble() * 100.0) / (countedTotal + 1).toDouble()).toFloat()

        return AttendanceSummary(
            presentCount = present,
            absentCount = absent,
            excusedCount = excused,
            cancelledCount = cancelled,
            countedTotal = countedTotal,
            currentPercent = pctDouble.toFloat(),
            targetPercent = target,
            minimumPercent = minimum,
            safeSkipsRemaining = safeSkipsTarget,
            safeSkipsBeforeMinimum = safeSkipsMinimum,
            classesNeededToRecover = neededForTarget,
            classesNeededForEligibility = neededForMin,
            health = health,
            guidanceText = guidance,
            predictedIfAttendNext = ifAttendNext,
            predictedIfMissNext = ifMissNext,
            unmarkedCount = unmarkedCount.coerceAtLeast(0),
        )
    }

    private fun pluralClass(count: Int): String = if (count == 1) "class" else "classes"
}
