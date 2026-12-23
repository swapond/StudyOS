package com.example.domain

import com.example.data.local.ExamEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import java.time.LocalDate

data class ExamReadiness(
    val examId: Long,
    val readinessPercent: Int,
    val syllabusProgressPercent: Int,
    val revisionTasksDone: Int,
    val revisionTasksTotal: Int,
    val focusedMinutesLogged: Int,
    val daysRemaining: Long,
)

object ExamReadinessCalculator {

    /**
     * Resolves the syllabus topics linked to [exam].
     * When the exam specifies selected topic IDs that match the course syllabus,
     * only those topics are used; otherwise all [courseTopics] are used.
     */
    fun resolveScopedTopics(
        exam: ExamEntity,
        courseTopics: List<SyllabusTopicEntity>,
    ): List<SyllabusTopicEntity> {
        val selectedIds = exam.selectedTopicIds()
        if (selectedIds.isEmpty()) return courseTopics
        val matched = courseTopics.filter { it.id in selectedIds }
        return matched.ifEmpty { courseTopics }
    }

    /**
     * Splits custom exam-specific topics stored in [syllabusScope] (newline- or comma-separated).
     */
    fun parseCustomTopics(syllabusScope: String): List<String> = syllabusScope
        .split('\n', ',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    fun calculate(
        exam: ExamEntity,
        courseTopics: List<SyllabusTopicEntity>,
        allTasks: List<TaskEntity>,
        focusSessions: List<FocusSessionEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): ExamReadiness {
        val daysRemaining = exam.dateEpochDay - todayEpochDay
        val scopedTopics = resolveScopedTopics(exam, courseTopics)

        val syllabusScore = if (scopedTopics.isEmpty()) {
            0.5f
        } else {
            scopedTopics.map { it.masteryLevel.weight }.average().toFloat()
        }

        val linkedTasks = allTasks.filter {
            it.examId == exam.id || (it.courseId == exam.courseId && it.taskType == TaskType.EXAM_REVISION)
        }
        val doneTasks = linkedTasks.count { it.status == TaskStatus.DONE }
        val taskScore = if (linkedTasks.isEmpty()) 0.4f else doneTasks.toFloat() / linkedTasks.size.toFloat()

        val focusMinutes = focusSessions
            .filter { it.courseId == exam.courseId }
            .sumOf { it.durationMinutes }
        val focusScore = (focusMinutes / 180f).coerceIn(0f, 1f) // 3+ hours logged -> full focus contribution

        val blended = ((syllabusScore * 0.50f) + (taskScore * 0.30f) + (focusScore * 0.20f)) * 100f
        return ExamReadiness(
            examId = exam.id,
            readinessPercent = blended.toInt().coerceIn(0, 100),
            syllabusProgressPercent = (syllabusScore * 100f).toInt().coerceIn(0, 100),
            revisionTasksDone = doneTasks,
            revisionTasksTotal = linkedTasks.size,
            focusedMinutesLogged = focusMinutes,
            daysRemaining = daysRemaining,
        )
    }

    /**
     * Generates balanced revision tasks across days remaining before [exam].
     * Uses selected linked syllabus topics (falling back to all course topics when none selected)
     * and includes any custom exam-specific topics specified in [exam.syllabusScope].
     */
    fun generateStudyPlanTasks(
        exam: ExamEntity,
        courseCode: String,
        courseTopics: List<SyllabusTopicEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): List<TaskEntity> {
        val selectedIds = exam.selectedTopicIds()
        val hasExplicitSelection = selectedIds.isNotEmpty()
        val scopedTopics = resolveScopedTopics(exam, courseTopics)
        val unmasteredTopics = scopedTopics
            .filter { it.masteryLevel != MasteryLevel.MASTERED }
            .sortedBy { it.masteryLevel.weight }

        val customTopics = if (hasExplicitSelection || courseTopics.isEmpty()) {
            val existingTitlesLower = scopedTopics.map { it.title.trim().lowercase() }.toSet()
            parseCustomTopics(exam.syllabusScope).filter { it.lowercase() !in existingTitlesLower }
        } else {
            emptyList()
        }

        val totalItems = unmasteredTopics.size + customTopics.size
        val daysAvailable = (exam.dateEpochDay - todayEpochDay).coerceAtLeast(1L)

        if (totalItems == 0) {
            val reviewDay = (exam.dateEpochDay - 1).coerceAtLeast(todayEpochDay)
            return listOf(
                TaskEntity(
                    title = "$courseCode · Timed Mock Practice (${exam.title})",
                    notes = "Full timed review for ${exam.title}.",
                    courseId = exam.courseId,
                    examId = exam.id,
                    dueDateEpochDay = reviewDay,
                    dueMinuteOfDay = 18 * 60,
                    priority = TaskPriority.HIGH,
                    isImportant = true,
                    isUrgent = daysAvailable <= 3,
                    taskType = TaskType.EXAM_REVISION,
                    estimatedMinutes = 60,
                ),
            )
        }

        val generated = mutableListOf<TaskEntity>()
        val spreadDays = (daysAvailable - 1).coerceAtLeast(1L)
        var index = 0

        unmasteredTopics.forEach { topic ->
            val offset = if (totalItems == 1) 0L else (index * spreadDays) / totalItems
            val dueDay = (todayEpochDay + offset).coerceAtMost(exam.dateEpochDay - 1).coerceAtLeast(todayEpochDay)
            generated += TaskEntity(
                title = "$courseCode · Revise: ${topic.title}",
                notes = "Auto-planned for ${exam.title} (${topic.moduleName})",
                courseId = exam.courseId,
                examId = exam.id,
                syllabusTopicId = topic.id,
                dueDateEpochDay = dueDay,
                dueMinuteOfDay = 18 * 60 + ((index % 3) * 60),
                priority = when (topic.masteryLevel) {
                    MasteryLevel.NOT_STARTED, MasteryLevel.NEEDS_REVIEW -> TaskPriority.HIGH
                    MasteryLevel.LEARNING, MasteryLevel.FAMILIAR -> TaskPriority.MEDIUM
                    MasteryLevel.MASTERED -> TaskPriority.LOW
                },
                isImportant = true,
                isUrgent = daysAvailable <= 4,
                taskType = TaskType.EXAM_REVISION,
                estimatedMinutes = topic.estimatedMinutes.coerceIn(25, 90),
            )
            index++
        }

        customTopics.forEach { customTitle ->
            val offset = if (totalItems == 1) 0L else (index * spreadDays) / totalItems
            val dueDay = (todayEpochDay + offset).coerceAtMost(exam.dateEpochDay - 1).coerceAtLeast(todayEpochDay)
            generated += TaskEntity(
                title = "$courseCode · Revise: $customTitle",
                notes = "Custom exam topic for ${exam.title}",
                courseId = exam.courseId,
                examId = exam.id,
                dueDateEpochDay = dueDay,
                dueMinuteOfDay = 18 * 60 + ((index % 3) * 60),
                priority = TaskPriority.MEDIUM,
                isImportant = true,
                isUrgent = daysAvailable <= 4,
                taskType = TaskType.EXAM_REVISION,
                estimatedMinutes = 45,
            )
            index++
        }

        return generated
    }
}
