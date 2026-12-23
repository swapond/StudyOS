package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.data.repository.ScholarRepository
import com.example.domain.CalendarDaySchedule
import com.example.domain.buildCalendarDaySchedule
import com.example.domain.deduplicateExactClassSlots
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalendarViewMode(val label: String) {
    DAY("Day"),
    THREE_DAY("3-Day"),
    WEEK("Week"),
    MONTH("Month"),
    AGENDA("Agenda"),
}

data class CalendarDayData(
    val date: LocalDate,
    val schedule: CalendarDaySchedule,
    val classes: List<Pair<CourseEntity, ClassSlotEntity>>,
    val exams: List<Pair<CourseEntity?, ExamEntity>>,
    val tasks: List<TaskWithSubtasks>,
    val attendanceBySlotKey: Map<Long, AttendanceStatus>,
    val hasScheduleConflict: Boolean,
)

data class CalendarUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val coursesById: Map<Long, CourseEntity> = emptyMap(),
    val dayDataList: List<CalendarDayData> = emptyList(),
    val monthEventCounts: Map<Long, Int> = emptyMap(),
    val monthDayColorKeys: Map<Long, List<String>> = emptyMap(),
    val unscheduledTasks: List<TaskWithSubtasks> = emptyList(),
    val selectedDateAttendanceBySlot: Map<Long, AttendanceStatus> = emptyMap(),
)

private data class IndexedCalendarSource(
    val courseMap: Map<Long, CourseEntity>,
    val slotsByDow: Map<Int, List<Pair<CourseEntity, ClassSlotEntity>>>,
    val examsByEpoch: Map<Long, List<Pair<CourseEntity?, ExamEntity>>>,
    val tasksByEpoch: Map<Long, List<TaskWithSubtasks>>,
    val unscheduledTasks: List<TaskWithSubtasks>,
    val attendanceByEpochAndSlot: Map<Long, Map<Long, AttendanceStatus>>,
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: ScholarRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val viewMode = MutableStateFlow(CalendarViewMode.DAY)

    /**
     * Caches deduplicated, indexed schedule structures across the data streams so changing
     * selected date or switching views never re-scans or regenerates all recurring entries.
     */
    private val indexedSource = combine(
        repository.activeCourses,
        repository.classSlots,
        repository.exams,
        repository.tasksWithSubtasks,
        repository.attendanceRecords,
    ) { courses, rawSlots, exams, tasks, attendance ->
        val courseMap = courses.associateBy { it.id }

        // Deduplicate accidental exact duplicate slot rows while preserving legitimate overlaps
        val uniqueSlots = deduplicateExactClassSlots(rawSlots)
        val slotsByDow = uniqueSlots
            .filter { it.dayOfWeek in 1..7 && courseMap.containsKey(it.courseId) }
            .groupBy { it.dayOfWeek }
            .mapValues { (_, dowSlots) ->
                dowSlots
                    .sortedWith(compareBy<ClassSlotEntity> { it.startMinuteOfDay }.thenBy { it.id })
                    .map { courseMap.getValue(it.courseId) to it }
            }

        val examsByEpoch = exams
            .groupBy { it.dateEpochDay }
            .mapValues { (_, list) ->
                list.sortedBy { it.startMinuteOfDay }.map { courseMap[it.courseId] to it }
            }

        val tasksByEpoch = HashMap<Long, MutableList<TaskWithSubtasks>>()
        val unscheduled = ArrayList<TaskWithSubtasks>()
        for (item in tasks) {
            val due = item.task.dueDateEpochDay
            if (due == null) {
                if (item.task.status != TaskStatus.DONE) {
                    unscheduled.add(item)
                }
            } else {
                tasksByEpoch.getOrPut(due) { ArrayList() }.add(item)
            }
        }
        val sortedUnscheduled = unscheduled.sortedWith(
            compareByDescending<TaskWithSubtasks> { it.task.priority.rank }
                .thenBy { it.task.title },
        )

        val attendanceByEpochAndSlot = HashMap<Long, HashMap<Long, AttendanceStatus>>()
        for (rec in attendance) {
            val slotId = rec.slotId ?: continue
            val dayMap = attendanceByEpochAndSlot.getOrPut(rec.dateEpochDay) { HashMap() }
            dayMap[slotId] = rec.status
        }

        IndexedCalendarSource(
            courseMap = courseMap,
            slotsByDow = slotsByDow,
            examsByEpoch = examsByEpoch,
            tasksByEpoch = tasksByEpoch,
            unscheduledTasks = sortedUnscheduled,
            attendanceByEpochAndSlot = attendanceByEpochAndSlot,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<CalendarUiState> = combine(
        selectedDate,
        viewMode,
        indexedSource,
    ) { date, mode, source ->
        val datesToShow = when (mode) {
            CalendarViewMode.DAY -> listOf(date)
            CalendarViewMode.THREE_DAY -> listOf(date, date.plusDays(1), date.plusDays(2))
            CalendarViewMode.WEEK -> {
                val startOfWeek = date.minusDays((date.dayOfWeek.value - 1).toLong())
                (0L..6L).map { startOfWeek.plusDays(it) }
            }
            CalendarViewMode.MONTH -> listOf(date)
            CalendarViewMode.AGENDA -> (0L..6L).map { date.plusDays(it) }
        }

        val dayList = datesToShow.map { d ->
            buildDayData(d, source)
        }

        val monthStart = date.withDayOfMonth(1)
        val monthEnd = date.withDayOfMonth(date.lengthOfMonth())
        val monthCounts = HashMap<Long, Int>(32)
        val monthColors = HashMap<Long, List<String>>(32)

        // Include small buffer so leading/trailing days visible in Month grid get dots cleanly
        var cursor = monthStart.minusDays((monthStart.dayOfWeek.value - 1).toLong())
        val gridEnd = monthEnd.plusDays((7 - monthEnd.dayOfWeek.value).toLong())
        while (!cursor.isAfter(gridEnd)) {
            val epoch = cursor.toEpochDay()
            val dow = cursor.dayOfWeek.value
            val dowSlots = source.slotsByDow[dow].orEmpty()
            val dayExams = source.examsByEpoch[epoch].orEmpty()
            val dayPendingTasks = source.tasksByEpoch[epoch].orEmpty().filter { it.task.status != TaskStatus.DONE }

            val total = dowSlots.size + dayExams.size + dayPendingTasks.size
            if (total > 0) {
                monthCounts[epoch] = total
                val colors = LinkedHashSet<String>(4)
                dayExams.forEach { (course, _) ->
                    if (colors.size < 3) colors.add(course?.colorKey ?: "amber")
                }
                dowSlots.forEach { (course, _) ->
                    if (colors.size < 3) colors.add(course.colorKey)
                }
                dayPendingTasks.forEach { item ->
                    if (colors.size < 3) {
                        val courseColor = item.task.courseId?.let { source.courseMap[it]?.colorKey }
                        colors.add(courseColor ?: "slate")
                    }
                }
                monthColors[epoch] = colors.toList()
            }
            cursor = cursor.plusDays(1)
        }

        CalendarUiState(
            selectedDate = date,
            viewMode = mode,
            coursesById = source.courseMap,
            dayDataList = dayList,
            monthEventCounts = monthCounts,
            monthDayColorKeys = monthColors,
            unscheduledTasks = source.unscheduledTasks,
            selectedDateAttendanceBySlot = source.attendanceByEpochAndSlot[date.toEpochDay()].orEmpty(),
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState(),
        )

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun shiftDate(days: Long) {
        selectedDate.value = selectedDate.value.plusDays(days)
    }

    fun shiftMonth(months: Long) {
        selectedDate.value = selectedDate.value.plusMonths(months)
    }

    fun setViewMode(mode: CalendarViewMode) {
        viewMode.value = mode
    }

    fun logAttendance(courseId: Long, dateEpochDay: Long, slotId: Long, status: AttendanceStatus) {
        viewModelScope.launch {
            repository.logAttendance(courseId, dateEpochDay, slotId, status)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    fun rescheduleTask(task: TaskEntity, newEpochDay: Long?, newMinuteOfDay: Int?) {
        viewModelScope.launch {
            repository.saveTask(
                task.copy(
                    dueDateEpochDay = newEpochDay,
                    dueMinuteOfDay = newMinuteOfDay,
                ),
            )
        }
    }

    fun rescheduleClassSlot(slot: ClassSlotEntity, newStartMinute: Int) {
        val duration = (slot.endMinuteOfDay - slot.startMinuteOfDay).coerceAtLeast(15)
        val clampedStart = newStartMinute.coerceIn(0, 24 * 60 - duration)
        viewModelScope.launch {
            repository.updateClassSlot(
                slot.copy(
                    startMinuteOfDay = clampedStart,
                    endMinuteOfDay = clampedStart + duration,
                ),
            )
        }
    }

    private fun buildDayData(
        date: LocalDate,
        source: IndexedCalendarSource,
    ): CalendarDayData {
        val dow = date.dayOfWeek.value
        val epoch = date.toEpochDay()
        val dayClasses = source.slotsByDow[dow].orEmpty()
        val dayExams = source.examsByEpoch[epoch].orEmpty()
        val dayTasks = source.tasksByEpoch[epoch].orEmpty()
        val attMap = source.attendanceByEpochAndSlot[epoch].orEmpty()

        val schedule = buildCalendarDaySchedule(
            dateEpochDay = epoch,
            dayClasses = dayClasses,
            dayExams = dayExams,
            dayTasks = dayTasks,
            attendanceBySlotId = attMap,
            courseMap = source.courseMap,
        )

        return CalendarDayData(
            date = date,
            schedule = schedule,
            classes = dayClasses,
            exams = dayExams,
            tasks = dayTasks,
            attendanceBySlotKey = attMap,
            hasScheduleConflict = schedule.hasScheduleConflict,
        )
    }
}
