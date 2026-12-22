package com.example.domain

import com.example.data.local.AssessmentItemEntity
import com.example.data.local.CourseEntity
import com.example.data.preferences.GradingScale

data class CourseGradeSummary(
    val courseId: Long,
    val gradedWeightPercent: Float,
    val totalDefinedWeightPercent: Float,
    val currentAveragePercent: Float?,
    val letterGrade: String,
    val gpa4Point: Float?,
    val cgpa10Point: Float?,
)

data class SemesterGpaSummary(
    val totalCredits: Float,
    val gpa4Point: Float,
    val cgpa10Point: Float,
    val averagePercent: Float,
    val formattedPrimary: String,
)

object GradeCalculator {

    fun calculateCourseGrade(
        courseId: Long,
        assessments: List<AssessmentItemEntity>,
    ): CourseGradeSummary {
        val totalWeight = assessments.sumOf { it.weightPercent.toDouble() }.toFloat()
        val graded = assessments.filter { it.earnedScore != null && it.maxScore > 0f && it.weightPercent > 0f }

        if (graded.isEmpty()) {
            return CourseGradeSummary(
                courseId = courseId,
                gradedWeightPercent = 0f,
                totalDefinedWeightPercent = totalWeight,
                currentAveragePercent = null,
                letterGrade = "—",
                gpa4Point = null,
                cgpa10Point = null,
            )
        }

        var weightedSum = 0.0
        var gradedWeight = 0.0
        for (item in graded) {
            val scorePct = ((item.earnedScore ?: 0f) / item.maxScore) * 100.0
            weightedSum += scorePct * item.weightPercent
            gradedWeight += item.weightPercent
        }

        val currentPct = if (gradedWeight > 0.0) (weightedSum / gradedWeight).toFloat() else 0f
        return CourseGradeSummary(
            courseId = courseId,
            gradedWeightPercent = gradedWeight.toFloat(),
            totalDefinedWeightPercent = totalWeight,
            currentAveragePercent = currentPct,
            letterGrade = percentToLetter(currentPct),
            gpa4Point = percentToGpa4(currentPct),
            cgpa10Point = percentToCgpa10(currentPct),
        )
    }

    fun calculateSemesterGpa(
        courses: List<CourseEntity>,
        assessmentsByCourse: Map<Long, List<AssessmentItemEntity>>,
        scale: GradingScale,
    ): SemesterGpaSummary {
        var creditsWithGrades = 0.0
        var sum4 = 0.0
        var sum10 = 0.0
        var sumPct = 0.0

        for (course in courses) {
            val grade = calculateCourseGrade(course.id, assessmentsByCourse[course.id].orEmpty())
            val pct = grade.currentAveragePercent ?: continue
            val credits = course.credits.coerceAtLeast(0.5f).toDouble()
            creditsWithGrades += credits
            sum4 += (grade.gpa4Point ?: 0f) * credits
            sum10 += (grade.cgpa10Point ?: 0f) * credits
            sumPct += pct * credits
        }

        if (creditsWithGrades <= 0.0) {
            val emptyLabel = when (scale) {
                GradingScale.GPA_4_0 -> "0.00"
                GradingScale.CGPA_10_0 -> "0.00"
                GradingScale.PERCENTAGE -> "0.0%"
            }
            return SemesterGpaSummary(0f, 0f, 0f, 0f, emptyLabel)
        }

        val gpa4 = (sum4 / creditsWithGrades).toFloat()
        val cgpa10 = (sum10 / creditsWithGrades).toFloat()
        val avgPct = (sumPct / creditsWithGrades).toFloat()

        val formatted = when (scale) {
            GradingScale.GPA_4_0 -> String.format("%.2f", gpa4)
            GradingScale.CGPA_10_0 -> String.format("%.2f", cgpa10)
            GradingScale.PERCENTAGE -> String.format("%.1f%%", avgPct)
        }

        return SemesterGpaSummary(
            totalCredits = creditsWithGrades.toFloat(),
            gpa4Point = gpa4,
            cgpa10Point = cgpa10,
            averagePercent = avgPct,
            formattedPrimary = formatted,
        )
    }

    /**
     * Calculates what percentage is required on remaining [remainingWeightPercent] to achieve [targetCoursePercent].
     */
    fun requiredScoreForTarget(
        assessments: List<AssessmentItemEntity>,
        targetCoursePercent: Float,
        remainingWeightPercent: Float,
    ): Float? {
        if (remainingWeightPercent <= 0f) return null
        val graded = assessments.filter { it.earnedScore != null && it.maxScore > 0f && it.weightPercent > 0f }
        var earnedContribution = 0.0
        var gradedWeight = 0.0
        for (item in graded) {
            val scorePct = ((item.earnedScore ?: 0f) / item.maxScore) * 100.0
            earnedContribution += scorePct * item.weightPercent
            gradedWeight += item.weightPercent
        }
        val totalScope = gradedWeight + remainingWeightPercent
        val neededTotalPoints = targetCoursePercent * totalScope
        return ((neededTotalPoints - earnedContribution) / remainingWeightPercent).toFloat()
    }

    fun percentToLetter(pct: Float): String = when {
        pct >= 93f -> "A"
        pct >= 90f -> "A-"
        pct >= 87f -> "B+"
        pct >= 83f -> "B"
        pct >= 80f -> "B-"
        pct >= 77f -> "C+"
        pct >= 73f -> "C"
        pct >= 70f -> "C-"
        pct >= 67f -> "D+"
        pct >= 60f -> "D"
        else -> "F"
    }

    fun percentToGpa4(pct: Float): Float = when {
        pct >= 93f -> 4.0f
        pct >= 90f -> 3.7f
        pct >= 87f -> 3.3f
        pct >= 83f -> 3.0f
        pct >= 80f -> 2.7f
        pct >= 77f -> 2.3f
        pct >= 73f -> 2.0f
        pct >= 70f -> 1.7f
        pct >= 67f -> 1.3f
        pct >= 60f -> 1.0f
        else -> 0.0f
    }

    fun percentToCgpa10(pct: Float): Float = (pct / 10f).coerceIn(0f, 10f)
}
