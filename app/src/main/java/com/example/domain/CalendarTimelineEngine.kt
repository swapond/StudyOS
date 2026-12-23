package com.example.domain

import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks

enum class CalendarEventKind {
    CLASS,
    EXAM,
    TASK,
}

/**
 * Unified, immutable representation of any timed item placed on a daily/weekly timeline grid.
 * Uses deterministic, stable [key] strings to prevent Compose flicker and duplicate identity bugs.
 */
data class CalendarTimedBlock(
    val key: String,
    val kind: CalendarEventKind,
    val title: String,
    val code: String,
    val subtitle: String,
    val location: String,
    val colorKey: String,
    val dateEpochDay: Long,
    val startMinute: Int,
    val endMinute: Int,
    val courseId: Long? = null,
    val slot: ClassSlotEntity? = null,
    val exam: ExamEntity? = null,
    val taskItem: TaskWithSubtasks? = null,
    val attendanceStatus: AttendanceStatus? = null,
    val isCompleted: Boolean = false,
    val priority: TaskPriority = TaskPriority.NONE,
    val examWeightPercent: Float? = null,
    val hasConflict: Boolean = false,
) {
    val durationMinutes: Int
        get() = (endMinute - startMinute).coerceAtLeast(15)

    val isDraggableTask: Boolean
        get() = kind == CalendarEventKind.TASK && taskItem != null
}

/**
 * Positioned block after cluster-based side-by-side overlap layout.
 */
data class PositionedCalendarBlock(
    val block: CalendarTimedBlock,
    val columnIndex: Int,
    val totalColumns: Int,
)

/**
 * Complete deduplicated, sorted, and categorized schedule for a single calendar date.
 */
data class CalendarDaySchedule(
    val dateEpochDay: Long,
    val allDayTasks: List<TaskWithSubtasks>,
    val timedBlocks: List<CalendarTimedBlock>,
    val positionedBlocks: List<PositionedCalendarBlock>,
    val classes: List<Pair<CourseEntity, ClassSlotEntity>>,
    val exams: List<Pair<CourseEntity?, ExamEntity>>,
    val hasScheduleConflict: Boolean,
)

/**
 * Removes accidental exact duplicate class slot rows (for example, legacy seeded duplicates
 * sharing the exact same course, weekday, time window, session type, and room override).
 * Legitimate overlapping classes (different course, type, room, or time bounds) are preserved.
 */
fun deduplicateExactClassSlots(slots: List<ClassSlotEntity>): List<ClassSlotEntity> {
    if (slots.size <= 1) return slots
    val seen = HashSet<String>(slots.size)
    val result = ArrayList<ClassSlotEntity>(slots.size)
    for (slot in slots) {
        val signature = buildString {
            append(slot.courseId).append('|')
            append(slot.dayOfWeek).append('|')
            append(slot.startMinuteOfDay).append('|')
            append(slot.endMinuteOfDay).append('|')
            append(slot.sessionType.name).append('|')
            append(slot.locationOverride.trim().lowercase())
        }
        if (seen.add(signature)) {
            result.add(slot)
        }
    }
    return result
}

/**
 * Checks whether two blocks have a genuine time intersection using half-open intervals
 * [start, end) and distinct event keys. Back-to-back events (10:00-11:00 and 11:00-12:00)
 * do NOT count as overlapping.
 */
fun blocksOverlap(a: CalendarTimedBlock, b: CalendarTimedBlock): Boolean {
    if (a.key == b.key) return false
    return a.startMinute < b.endMinute && b.startMinute < a.endMinute
}

/**
 * Marks blocks participating in any genuine overlap (distinct keys, non-zero intersection)
 * and returns the set of conflicting block keys.
 */
fun findConflictingBlockKeys(blocks: List<CalendarTimedBlock>): Set<String> {
    if (blocks.size < 2) return emptySet()
    val sorted = blocks.sortedWith(compareBy<CalendarTimedBlock> { it.startMinute }.thenByDescending { it.endMinute })
    val conflicts = HashSet<String>()
    for (i in sorted.indices) {
        val a = sorted[i]
        for (j in i + 1 until sorted.size) {
            val b = sorted[j]
            if (b.startMinute >= a.endMinute) break
            if (blocksOverlap(a, b)) {
                conflicts.add(a.key)
                conflicts.add(b.key)
            }
        }
    }
    return conflicts
}

/**
 * Computes side-by-side column indices for overlapping blocks using connected interval clusters
 * so non-overlapping events always span the full available column width.
 */
fun layoutTimelineBlocks(blocks: List<CalendarTimedBlock>): List<PositionedCalendarBlock> {
    if (blocks.isEmpty()) return emptyList()
    val sorted = blocks.sortedWith(
        compareBy<CalendarTimedBlock> { it.startMinute }
            .thenByDescending { it.durationMinutes }
            .thenBy { it.key },
    )

    val positioned = ArrayList<PositionedCalendarBlock>(sorted.size)
    var clusterStart = 0
    while (clusterStart < sorted.size) {
        var clusterEndIdx = clusterStart
        var clusterMaxEnd = sorted[clusterStart].endMinute

        while (clusterEndIdx + 1 < sorted.size && sorted[clusterEndIdx + 1].startMinute < clusterMaxEnd) {
            clusterEndIdx++
            if (sorted[clusterEndIdx].endMinute > clusterMaxEnd) {
                clusterMaxEnd = sorted[clusterEndIdx].endMinute
            }
        }

        val cluster = sorted.subList(clusterStart, clusterEndIdx + 1)
        val columnEndMinutes = ArrayList<Int>()
        val assignedCols = IntArray(cluster.size)

        for (i in cluster.indices) {
            val block = cluster[i]
            var col = -1
            for (c in columnEndMinutes.indices) {
                if (columnEndMinutes[c] <= block.startMinute) {
                    col = c
                    break
                }
            }
            if (col == -1) {
                col = columnEndMinutes.size
                columnEndMinutes.add(block.endMinute)
            } else {
                columnEndMinutes[col] = block.endMinute
            }
            assignedCols[i] = col
        }

        val totalCols = columnEndMinutes.size.coerceAtLeast(1)
        for (i in cluster.indices) {
            positioned.add(
                PositionedCalendarBlock(
                    block = cluster[i],
                    columnIndex = assignedCols[i],
                    totalColumns = totalCols,
                ),
            )
        }

        clusterStart = clusterEndIdx + 1
    }

    return positioned
}

/**
 * Snaps a minute-of-day value to the nearest 15-minute increment and clamps it within [0, 1440 - duration].
 */
fun snapMinuteToQuarterHour(rawMinute: Int, durationMinutes: Int): Int {
    val safeDuration = durationMinutes.coerceIn(15, 24 * 60)
    val maxStart = (24 * 60 - safeDuration).coerceAtLeast(0)
    val snapped = ((rawMinute + 7) / 15) * 15
    return snapped.coerceIn(0, maxStart)
}

/**
 * Builds a complete, sorted, overlap-annotated [CalendarDaySchedule] for a single date.
 */
fun buildCalendarDaySchedule(
    dateEpochDay: Long,
    dayClasses: List<Pair<CourseEntity, ClassSlotEntity>>,
    dayExams: List<Pair<CourseEntity?, ExamEntity>>,
    dayTasks: List<TaskWithSubtasks>,
    attendanceBySlotId: Map<Long, AttendanceStatus>,
    courseMap: Map<Long, CourseEntity>,
): CalendarDaySchedule {
    val allDayTasks = ArrayList<TaskWithSubtasks>()
    val timedBlocks = ArrayList<CalendarTimedBlock>(dayClasses.size + dayExams.size + dayTasks.size)

    dayClasses.forEach { (course, slot) ->
        timedBlocks.add(
            CalendarTimedBlock(
                key = "class_${slot.id}_$dateEpochDay",
                kind = CalendarEventKind.CLASS,
                title = course.name,
                code = course.code,
                subtitle = slot.sessionType.label,
                location = "",
                colorKey = course.colorKey,
                dateEpochDay = dateEpochDay,
                startMinute = slot.startMinuteOfDay.coerceIn(0, 23 * 60 + 45),
                endMinute = slot.endMinuteOfDay.coerceAtLeast(slot.startMinuteOfDay + 15).coerceAtMost(24 * 60),
                courseId = course.id,
                slot = slot,
                attendanceStatus = attendanceBySlotId[slot.id],
            ),
        )
    }

    dayExams.forEach { (course, exam) ->
        val start = exam.startMinuteOfDay.coerceIn(0, 23 * 60 + 45)
        val end = (start + exam.durationMinutes.coerceAtLeast(15)).coerceAtMost(24 * 60)
        timedBlocks.add(
            CalendarTimedBlock(
                key = "exam_${exam.id}_$dateEpochDay",
                kind = CalendarEventKind.EXAM,
                title = exam.title,
                code = course?.code ?: "EXAM",
                subtitle = exam.examType.label,
                location = exam.location,
                colorKey = course?.colorKey ?: "amber",
                dateEpochDay = dateEpochDay,
                startMinute = start,
                endMinute = end,
                courseId = course?.id,
                exam = exam,
                examWeightPercent = exam.weightPercent,
            ),
        )
    }

    dayTasks.forEach { item ->
        val task = item.task
        val dueMinute = task.dueMinuteOfDay
        if (dueMinute == null) {
            allDayTasks.add(item)
        } else {
            val course = task.courseId?.let { courseMap[it] }
            val dur = task.estimatedMinutes.coerceIn(15, 180)
            val start = dueMinute.coerceIn(0, 23 * 60 + 45)
            val end = (start + dur).coerceAtMost(24 * 60)
            timedBlocks.add(
                CalendarTimedBlock(
                    key = "task_${task.id}",
                    kind = CalendarEventKind.TASK,
                    title = task.title,
                    code = course?.code ?: task.taskType.label,
                    subtitle = task.taskType.label,
                    location = "",
                    colorKey = course?.colorKey ?: priorityFallbackColorKey(task.priority),
                    dateEpochDay = dateEpochDay,
                    startMinute = start,
                    endMinute = end,
                    courseId = task.courseId,
                    taskItem = item,
                    isCompleted = task.status == TaskStatus.DONE,
                    priority = task.priority,
                ),
            )
        }
    }

    val sortedAllDay = allDayTasks.sortedWith(
        compareBy<TaskWithSubtasks> { it.task.status == TaskStatus.DONE }
            .thenByDescending { it.task.priority.rank }
            .thenBy { it.task.title },
    )

    val sortedBlocks = timedBlocks.sortedWith(
        compareBy<CalendarTimedBlock> { it.startMinute }
            .thenBy { it.kind.ordinal }
            .thenBy { it.title },
    )

    val conflictKeys = findConflictingBlockKeys(sortedBlocks)
    // Only flag schedule conflict when real classes/exams overlap with each other
    val classExamBlocks = sortedBlocks.filter { it.kind == CalendarEventKind.CLASS || it.kind == CalendarEventKind.EXAM }
    val academicConflicts = findConflictingBlockKeys(classExamBlocks)

    val annotated = if (conflictKeys.isEmpty()) {
        sortedBlocks
    } else {
        sortedBlocks.map { block ->
            if (block.key in conflictKeys) block.copy(hasConflict = true) else block
        }
    }

    val positioned = layoutTimelineBlocks(annotated)

    return CalendarDaySchedule(
        dateEpochDay = dateEpochDay,
        allDayTasks = sortedAllDay,
        timedBlocks = annotated,
        positionedBlocks = positioned,
        classes = dayClasses,
        exams = dayExams,
        hasScheduleConflict = academicConflicts.isNotEmpty(),
    )
}

private fun priorityFallbackColorKey(priority: TaskPriority): String = when (priority) {
    TaskPriority.HIGH -> "coral"
    TaskPriority.MEDIUM -> "amber"
    TaskPriority.LOW -> "indigo"
    TaskPriority.NONE -> "slate"
}
