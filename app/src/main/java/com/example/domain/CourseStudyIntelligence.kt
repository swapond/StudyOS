package com.example.domain

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.ExamEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class SyllabusModuleGroup(
    val moduleName: String,
    val topics: List<SyllabusTopicEntity>,
    val coveredCount: Int,
    val totalCount: Int,
    val coveragePercent: Int,
    val masteryPercent: Int,
    val estimatedMinutesTotal: Int,
    val actualMinutesTotal: Int,
    val weakOrOverdueCount: Int,
)

data class GroupedCourseTasks(
    val overdue: List<TaskWithSubtasks>,
    val today: List<TaskWithSubtasks>,
    val upcoming: List<TaskWithSubtasks>,
    val unscheduled: List<TaskWithSubtasks>,
    val completed: List<TaskWithSubtasks>,
) {
    val activeCount: Int
        get() = overdue.size + today.size + upcoming.size + unscheduled.size
}

data class AttendanceMonthGroup(
    val yearMonth: YearMonth,
    val label: String,
    val records: List<AttendanceRecordEntity>,
)

object CourseStudyIntelligence {

    private val MONTH_HEADER_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy")
    private val BULLET_PREFIX_REGEX = Regex("^(\\s*[-*•]+\\s+|\\s*\\d+[.)]\\s+)")

    fun calculateOverallCoveragePercent(topics: List<SyllabusTopicEntity>): Int {
        if (topics.isEmpty()) return 0
        return ((topics.count { it.isCompleted } * 100f) / topics.size).toInt().coerceIn(0, 100)
    }

    fun calculateOverallMasteryPercent(topics: List<SyllabusTopicEntity>): Int {
        if (topics.isEmpty()) return 0
        val avg = topics.map { it.masteryLevel.weight }.average().toFloat()
        return (avg * 100f).toInt().coerceIn(0, 100)
    }

    fun isOverdueRevision(topic: SyllabusTopicEntity, todayEpochDay: Long): Boolean {
        val nextRev = topic.nextRevisionEpochDay ?: return false
        return nextRev < todayEpochDay && topic.masteryLevel != MasteryLevel.MASTERED
    }

    fun isWeakTopic(topic: SyllabusTopicEntity, todayEpochDay: Long): Boolean {
        if (isOverdueRevision(topic, todayEpochDay)) return true
        return topic.masteryLevel == MasteryLevel.NEEDS_REVIEW
    }

    fun groupSyllabusByModule(
        topics: List<SyllabusTopicEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): List<SyllabusModuleGroup> {
        if (topics.isEmpty()) return emptyList()
        val ordered = topics.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val byModule = LinkedHashMap<String, MutableList<SyllabusTopicEntity>>()
        for (topic in ordered) {
            val key = topic.moduleName.trim().ifBlank { "General Module" }
            byModule.getOrPut(key) { mutableListOf() }.add(topic)
        }
        return byModule.entries.map { (module, items) ->
            val covered = items.count { it.isCompleted }
            val coveragePct = ((covered * 100f) / items.size).toInt().coerceIn(0, 100)
            val masteryPct = (items.map { it.masteryLevel.weight }.average() * 100.0).toInt().coerceIn(0, 100)
            val weakOrOverdue = items.count { isWeakTopic(it, todayEpochDay) }
            SyllabusModuleGroup(
                moduleName = module,
                topics = items,
                coveredCount = covered,
                totalCount = items.size,
                coveragePercent = coveragePct,
                masteryPercent = masteryPct,
                estimatedMinutesTotal = items.sumOf { it.estimatedMinutes },
                actualMinutesTotal = items.sumOf { it.actualMinutesStudied },
                weakOrOverdueCount = weakOrOverdue,
            )
        }
    }

    /**
     * Picks the single highest-priority topic to study next using overdue revisions,
     * linked upcoming exam proximity/weight, and current mastery status.
     */
    fun recommendNextTopic(
        topics: List<SyllabusTopicEntity>,
        exams: List<ExamEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): SyllabusTopicEntity? {
        val candidates = topics.filter { it.masteryLevel != MasteryLevel.MASTERED }
        if (candidates.isEmpty()) return null
        val examById = exams.associateBy { it.id }

        return candidates.maxByOrNull { topic ->
            var score = when (topic.masteryLevel) {
                MasteryLevel.NEEDS_REVIEW -> 65
                MasteryLevel.LEARNING -> 58
                MasteryLevel.NOT_STARTED -> 52
                MasteryLevel.FAMILIAR -> 30
                MasteryLevel.MASTERED -> 0
            }
            if (isOverdueRevision(topic, todayEpochDay)) score += 40
            else if (topic.nextRevisionEpochDay == todayEpochDay) score += 25

            val linkedExam = topic.linkedExamId?.let { examById[it] }
                ?: exams.filter { it.dateEpochDay >= todayEpochDay }.minByOrNull { it.dateEpochDay }
            if (linkedExam != null && linkedExam.dateEpochDay >= todayEpochDay) {
                val daysAway = (linkedExam.dateEpochDay - todayEpochDay).coerceAtLeast(0)
                if (daysAway <= 3) score += 35
                else if (daysAway <= 7) score += 20
                else if (daysAway <= 14) score += 10
                if (topic.linkedExamId == linkedExam.id) score += 15
            }
            score
        }
    }

    fun parseBulkTopicLines(rawText: String): List<String> {
        return rawText.lineSequence()
            .map { it.replace(BULLET_PREFIX_REGEX, "").trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    fun groupCourseTasks(
        tasks: List<TaskWithSubtasks>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): GroupedCourseTasks {
        val overdue = mutableListOf<TaskWithSubtasks>()
        val today = mutableListOf<TaskWithSubtasks>()
        val upcoming = mutableListOf<TaskWithSubtasks>()
        val unscheduled = mutableListOf<TaskWithSubtasks>()
        val completed = mutableListOf<TaskWithSubtasks>()

        for (item in tasks) {
            val t = item.task
            when {
                t.status == TaskStatus.DONE -> completed.add(item)
                t.dueDateEpochDay == null -> unscheduled.add(item)
                t.dueDateEpochDay < todayEpochDay -> overdue.add(item)
                t.dueDateEpochDay == todayEpochDay -> today.add(item)
                else -> upcoming.add(item)
            }
        }
        return GroupedCourseTasks(
            overdue = overdue.sortedWith(compareBy({ it.task.dueDateEpochDay }, { -(it.task.priority.rank) })),
            today = today.sortedWith(compareBy({ it.task.dueMinuteOfDay ?: Int.MAX_VALUE }, { -(it.task.priority.rank) })),
            upcoming = upcoming.sortedWith(compareBy({ it.task.dueDateEpochDay }, { -(it.task.priority.rank) })),
            unscheduled = unscheduled.sortedByDescending { it.task.priority.rank },
            completed = completed.sortedByDescending { it.task.completedAtMillis ?: 0L },
        )
    }

    fun groupAttendanceByMonth(
        records: List<AttendanceRecordEntity>,
        statusFilter: AttendanceStatus? = null,
    ): List<AttendanceMonthGroup> {
        val filtered = if (statusFilter == null) records else records.filter { it.status == statusFilter }
        if (filtered.isEmpty()) return emptyList()
        return filtered
            .sortedWith(compareByDescending<AttendanceRecordEntity> { it.dateEpochDay }.thenByDescending { it.updatedAtMillis })
            .groupBy { rec -> YearMonth.from(LocalDate.ofEpochDay(rec.dateEpochDay)) }
            .entries
            .sortedByDescending { it.key }
            .map { (ym, recs) ->
                AttendanceMonthGroup(
                    yearMonth = ym,
                    label = ym.format(MONTH_HEADER_FORMATTER),
                    records = recs,
                )
            }
    }

    /**
     * Estimates how many scheduled class occurrences from [startEpochDay]..[todayEpochDay]
     * have no recorded attendance entry yet.
     */
    fun estimateUnmarkedOccurrences(
        startEpochDay: Long?,
        todayEpochDay: Long,
        slots: List<ClassSlotEntity>,
        records: List<AttendanceRecordEntity>,
    ): Int {
        if (slots.isEmpty() || startEpochDay == null || startEpochDay > todayEpochDay) return 0
        // Cap lookback window to 180 days for bounded O(n) runtime
        val effectiveStart = maxOf(startEpochDay, todayEpochDay - 180L)
        val recordedDaysWithSlot = records.map { it.dateEpochDay to it.slotId }.toSet()
        val recordedAnyDay = records.map { it.dateEpochDay }.toSet()
        val slotsByDow = slots.groupBy { it.dayOfWeek }

        var unmarked = 0
        var day = effectiveStart
        while (day <= todayEpochDay) {
            val dow = LocalDate.ofEpochDay(day).dayOfWeek.value
            val daySlots = slotsByDow[dow].orEmpty()
            for (slot in daySlots) {
                val hasExact = (day to slot.id) in recordedDaysWithSlot
                val hasCourseLevel = (day to null) in recordedDaysWithSlot
                if (!hasExact && !hasCourseLevel && !(daySlots.size == 1 && day in recordedAnyDay)) {
                    unmarked++
                }
            }
            day++
        }
        return unmarked
    }

    /**
     * Returns recent class occurrence dates (most recent first) matching the course's weekly slots
     * for quick bulk historical attendance entry.
     */
    fun recentClassOccurrenceDates(
        slots: List<ClassSlotEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        lookbackDays: Int = 28,
    ): List<Pair<Long, ClassSlotEntity?>> {
        val result = mutableListOf<Pair<Long, ClassSlotEntity?>>()
        if (slots.isEmpty()) {
            for (offset in 0L until minOf(lookbackDays, 14).toLong()) {
                result.add((todayEpochDay - offset) to null)
            }
            return result
        }
        val slotsByDow = slots.groupBy { it.dayOfWeek }
        for (offset in 0L until lookbackDays.toLong()) {
            val day = todayEpochDay - offset
            val dow = LocalDate.ofEpochDay(day).dayOfWeek.value
            slotsByDow[dow].orEmpty().forEach { slot ->
                result.add(day to slot)
            }
        }
        return result
    }
}
