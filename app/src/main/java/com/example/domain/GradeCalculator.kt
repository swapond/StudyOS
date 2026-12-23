package com.example.domain

import com.example.data.local.AssessmentItemEntity
import com.example.data.local.CourseEntity
import com.example.data.preferences.GradingScale

enum class TargetScoreStatus {
    ACHIEVABLE,
    ALREADY_SECURED,
    IMPOSSIBLE,
    NO_REMAINING_WEIGHT,
    INVALID_WEIGHTS,
}

data class TargetScoreEvaluation(
    val status: TargetScoreStatus,
    val requiredPercent: Float?,
    val remainingWeightPercent: Float,
    val isIncompleteScope: Boolean,
)

data class CourseGradeSummary(
    val courseId: Long,
    val gradedWeightPercent: Float,
    val totalDefinedWeightPercent: Float,
    val currentAveragePercent: Float?,
    val letterGrade: String,
    val gpa4Point: Float?,
    val cgpa10Point: Float?,
    val pendingWeightPercent: Float = (totalDefinedWeightPercent - gradedWeightPercent).coerceAtLeast(0f),
    val unconfiguredWeightPercent: Float = (100f - totalDefinedWeightPercent).coerceAtLeast(0f),
    val isWeightComplete: Boolean = kotlin.math.abs(totalDefinedWeightPercent - 100f) <= 0.1f,
    val isWeightOverLimit: Boolean = totalDefinedWeightPercent > 100.1f,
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

    /**
     * Structured target evaluation that distinguishes achievable, secured, impossible (>100%),
     * and incomplete weight scopes without treating ungraded items as zero.
     */
    fun evaluateTargetScore(
        assessments: List<AssessmentItemEntity>,
        targetCoursePercent: Float,
    ): TargetScoreEvaluation {
        val totalDefined = assessments.sumOf { it.weightPercent.toDouble() }.toFloat()
        val graded = assessments.filter { it.earnedScore != null && it.maxScore > 0f && it.weightPercent > 0f }
        val gradedWeight = graded.sumOf { it.weightPercent.toDouble() }.toFloat()
        val isOverLimit = totalDefined > 100.1f
        if (isOverLimit) {
            return TargetScoreEvaluation(
                status = TargetScoreStatus.INVALID_WEIGHTS,
                requiredPercent = null,
                remainingWeightPercent = 0f,
                isIncompleteScope = true,
            )
        }
        val isIncomplete = kotlin.math.abs(totalDefined - 100f) > 0.1f
        val remainingWeight = (100f - gradedWeight).coerceAtLeast(0f)

        if (remainingWeight <= 0.05f) {
            return TargetScoreEvaluation(
                status = TargetScoreStatus.NO_REMAINING_WEIGHT,
                requiredPercent = null,
                remainingWeightPercent = 0f,
                isIncompleteScope = isIncomplete,
            )
        }

        val required = requiredScoreForTarget(assessments, targetCoursePercent, remainingWeight)
            ?: return TargetScoreEvaluation(
                status = TargetScoreStatus.NO_REMAINING_WEIGHT,
                requiredPercent = null,
                remainingWeightPercent = remainingWeight,
                isIncompleteScope = isIncomplete,
            )

        val status = when {
            required > 100f + 0.01f -> TargetScoreStatus.IMPOSSIBLE
            required <= 0f -> TargetScoreStatus.ALREADY_SECURED
            else -> TargetScoreStatus.ACHIEVABLE
        }
        return TargetScoreEvaluation(
            status = status,
            requiredPercent = required,
            remainingWeightPercent = remainingWeight,
            isIncompleteScope = isIncomplete,
        )
    }

    /**
     * Maps an [com.example.data.local.ExamType] to the corresponding [com.example.data.local.AssessmentCategory].
     */
    fun categoryForExam(exam: com.example.data.local.ExamEntity): com.example.data.local.AssessmentCategory = when (exam.examType) {
        com.example.data.local.ExamType.CLASS_TEST -> com.example.data.local.AssessmentCategory.QUIZ
        com.example.data.local.ExamType.QUIZ -> com.example.data.local.AssessmentCategory.QUIZ
        com.example.data.local.ExamType.MIDTERM -> com.example.data.local.AssessmentCategory.MIDTERM
        com.example.data.local.ExamType.FINAL -> com.example.data.local.AssessmentCategory.FINAL
        com.example.data.local.ExamType.PRACTICAL -> com.example.data.local.AssessmentCategory.LAB
        com.example.data.local.ExamType.VIVA -> com.example.data.local.AssessmentCategory.PROJECT
    }

    /**
     * True if [exam] already has a linked assessment or clearly matches an existing unlinked assessment
     * by category, weight, and overlapping title (prevents duplicate Midterm/Final entries).
     */
    fun isAssessmentMatchingExam(item: AssessmentItemEntity, exam: com.example.data.local.ExamEntity): Boolean {
        if (item.examId == exam.id) return true
        if (item.examId != null) return false
        val sameCategory = item.category == categoryForExam(exam)
        val sameWeight = kotlin.math.abs(item.weightPercent - exam.weightPercent) <= 0.1f
        val a = item.title.trim().lowercase()
        val b = exam.title.trim().lowercase()
        val titleOverlap = a.isNotEmpty() && b.isNotEmpty() && (a == b || b.contains(a) || a.contains(b))
        return sameCategory && sameWeight && titleOverlap
    }

    fun isExamAlreadyRepresented(exam: com.example.data.local.ExamEntity, assessments: List<AssessmentItemEntity>): Boolean {
        return assessments.any { isAssessmentMatchingExam(it, exam) }
    }

    /**
     * Identifies likely duplicate assessments (same linked examId, or an unlinked assessment duplicating
     * a linked exam assessment with identical category, weight, and overlapping title).
     */
    fun findLikelyDuplicateAssessmentIds(assessments: List<AssessmentItemEntity>): Set<Long> {
        val duplicates = mutableSetOf<Long>()
        val byExam = assessments.filter { it.examId != null }.groupBy { it.examId }
        byExam.values.forEach { group ->
            if (group.size > 1) {
                val keep = group.firstOrNull { it.earnedScore != null } ?: group.first()
                group.filter { it.id != keep.id }.forEach { duplicates.add(it.id) }
            }
        }
        val linked = assessments.filter { it.examId != null }
        val unlinked = assessments.filter { it.examId == null }
        for (u in unlinked) {
            val uTitle = u.title.trim().lowercase()
            val matchesLinked = linked.any { l ->
                val lTitle = l.title.trim().lowercase()
                l.category == u.category &&
                    kotlin.math.abs(l.weightPercent - u.weightPercent) <= 0.1f &&
                    uTitle.isNotEmpty() && lTitle.isNotEmpty() &&
                    (lTitle == uTitle || lTitle.contains(uTitle) || uTitle.contains(lTitle))
            }
            if (matchesLinked && u.earnedScore == null) {
                duplicates.add(u.id)
            }
        }
        return duplicates
    }

    fun formatGradeOnScale(pct: Float?, scale: GradingScale): String {
        if (pct == null) return "—"
        return when (scale) {
            GradingScale.GPA_4_0 -> String.format("%.2f GPA (%s)", percentToGpa4(pct), percentToLetter(pct))
            GradingScale.CGPA_10_0 -> String.format("%.2f/10 (%s)", percentToCgpa10(pct), percentToLetter(pct))
            GradingScale.PERCENTAGE -> String.format("%.1f%% (%s)", pct, percentToLetter(pct))
        }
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
