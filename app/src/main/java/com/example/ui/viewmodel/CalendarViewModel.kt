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
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalendarViewMode(val label: String) {
    DAY("Day"),
    THREE_DAY("3-Day"),
    WEEK("Week"),
    MONTH("Month"),
}

data class CalendarDayData(
    val date: LocalDate,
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
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: ScholarRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val viewMode = MutableStateFlow(CalendarViewMode.DAY)

    val uiState: StateFlow<CalendarUiState> = combine(
        selectedDate,
        viewMode,
        repository.activeCourses,
        repository.classSlots,
        repository.exams,
        repository.tasksWithSubtasks,
        repository.attendanceRecords,
    ) { arr ->
        val date = arr[0] as LocalDate
        val mode = arr[1] as CalendarViewMode
        @Suppress("UNCHECKED_CAST")
        val courses = arr[2] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val slots = arr[3] as List<ClassSlotEntity>
        @Suppress("UNCHECKED_CAST")
        val exams = arr[4] as List<ExamEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[5] as List<TaskWithSubtasks>
        @Suppress("UNCHECKED_CAST")
        val attendance = arr[6] as List<AttendanceRecordEntity>

        val courseMap = courses.associateBy { it.id }

        val datesToShow = when (mode) {
            CalendarViewMode.DAY -> listOf(date)
            CalendarViewMode.THREE_DAY -> listOf(date, date.plusDays(1), date.plusDays(2))
            CalendarViewMode.WEEK -> {
                val startOfWeek = date.minusDays((date.dayOfWeek.value - 1).toLong())
                (0L..6L).map { startOfWeek.plusDays(it) }
            }
            CalendarViewMode.MONTH -> listOf(date)
        }

        val dayList = datesToShow.map { d ->
            buildDayData(d, courseMap, slots, exams, tasks, attendance)
        }

        val monthStart = date.withDayOfMonth(1)
        val monthEnd = date.withDayOfMonth(date.lengthOfMonth())
        val monthCounts = mutableMapOf<Long, Int>()
        var cursor = monthStart
        while (!cursor.isAfter(monthEnd)) {
            val epoch = cursor.toEpochDay()
            val dow = cursor.dayOfWeek.value
            val count = slots.count { it.dayOfWeek == dow && courseMap.containsKey(it.courseId) } +
                exams.count { it.dateEpochDay == epoch } +
                tasks.count { it.task.dueDateEpochDay == epoch && it.task.status != TaskStatus.DONE }
            if (count > 0) monthCounts[epoch] = count
            cursor = cursor.plusDays(1)
        }

        CalendarUiState(
            selectedDate = date,
            viewMode = mode,
            coursesById = courseMap,
            dayDataList = dayList,
            monthEventCounts = monthCounts,
        )
    }.stateIn(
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

    private fun buildDayData(
        date: LocalDate,
        courseMap: Map<Long, CourseEntity>,
        slots: List<ClassSlotEntity>,
        exams: List<ExamEntity>,
        tasks: List<TaskWithSubtasks>,
        attendance: List<AttendanceRecordEntity>,
    ): CalendarDayData {
        val dow = date.dayOfWeek.value
        val epoch = date.toEpochDay()

        val dayClasses = slots
            .filter { it.dayOfWeek == dow && courseMap.containsKey(it.courseId) }
            .sortedBy { it.startMinuteOfDay }
            .map { courseMap.getValue(it.courseId) to it }

        var conflict = false
        for (i in 0 until dayClasses.size - 1) {
            if (dayClasses[i].second.endMinuteOfDay > dayClasses[i + 1].second.startMinuteOfDay) {
                conflict = true
                break
            }
        }

        val dayExams = exams
            .filter { it.dateEpochDay == epoch }
            .sortedBy { it.startMinuteOfDay }
            .map { courseMap[it.courseId] to it }

        val dayTasks = tasks.filter { it.task.dueDateEpochDay == epoch }

        val attMap = attendance
            .filter { it.dateEpochDay == epoch && it.slotId != null }
            .associate { (it.slotId ?: -1L) to it.status }

        return CalendarDayData(
            date = date,
            classes = dayClasses,
            exams = dayExams,
            tasks = dayTasks,
            attendanceBySlotKey = attMap,
            hasScheduleConflict = conflict,
        )
    }
}
