package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.SemesterEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceSummary
import com.example.domain.CourseAlertInput
import com.example.domain.CriticalAlert
import com.example.domain.CriticalAlertEvaluator
import com.example.domain.GradeCalculator
import com.example.notifications.ReminderScheduler
import com.example.widget.ScholarWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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

data class TodayClassItem(
    val course: CourseEntity,
    val slot: ClassSlotEntity,
    val todayStatus: AttendanceStatus?,
    val attendanceSummary: AttendanceSummary,
    val markedAtMillis: Long? = null,
)

fun sortTodayClasses(items: List<TodayClassItem>): List<TodayClassItem> =
    items.sortedWith(
        compareBy<TodayClassItem>(
            { it.todayStatus == AttendanceStatus.PRESENT || it.todayStatus == AttendanceStatus.ABSENT },
            {
                if (it.todayStatus == AttendanceStatus.PRESENT || it.todayStatus == AttendanceStatus.ABSENT) {
                    it.markedAtMillis ?: Long.MAX_VALUE
                } else {
                    0L
                }
            },
            { it.slot.startMinuteOfDay },
            { it.slot.id },
        ),
    )

data class TaskDashboardState(
    val activeSemester: SemesterEntity? = null,
    val courses: List<CourseEntity> = emptyList(),
    val coursesById: Map<Long, CourseEntity> = emptyMap(),
    val allTasks: List<TaskWithSubtasks> = emptyList(),
    val overdueTasks: List<TaskWithSubtasks> = emptyList(),
    val todayTasks: List<TaskWithSubtasks> = emptyList(),
    val completedTodayTasks: List<TaskWithSubtasks> = emptyList(),
    val todayClasses: List<TodayClassItem> = emptyList(),
    val upcomingExamsCount: Int = 0,
    val criticalAlerts: List<CriticalAlert> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val lastCompletedTask: TaskEntity? = null,
    val isLoading: Boolean = true,
)

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _lastCompleted = MutableStateFlow<TaskEntity?>(null)

    private val baseDataFlow = combine(
        repository.activeSemester,
        repository.activeCourses,
        repository.classSlots,
        repository.attendanceRecords,
        repository.tasksWithSubtasks,
    ) { semester, courses, slots, attendance, tasks ->
        Quintuple(semester, courses, slots, attendance, tasks)
    }

    val uiState: StateFlow<TaskDashboardState> = combine(
        baseDataFlow,
        repository.exams,
        repository.assessments,
        prefsRepo.preferencesFlow,
        _lastCompleted,
    ) { base, exams, assessments, prefs, lastDone ->
        val (semester, courses, slots, attendance, tasks) = base
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val todayDow = today.dayOfWeek.value
        val courseMap = courses.associateBy { it.id }

        val overdue = tasks.filter {
            it.task.status != TaskStatus.DONE &&
                it.task.dueDateEpochDay != null &&
                it.task.dueDateEpochDay < todayEpoch
        }
        val dueToday = tasks.filter {
            it.task.status != TaskStatus.DONE &&
                it.task.dueDateEpochDay == todayEpoch
        }
        val completedToday = tasks.filter {
            it.task.status == TaskStatus.DONE &&
                (it.task.dueDateEpochDay == todayEpoch ||
                    (it.task.completedAtMillis ?: 0L) >= today.atStartOfDay().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
        }

        val attendanceByCourse = attendance.groupBy { it.courseId }
        val todayClasses = sortTodayClasses(
            slots
                .filter { it.dayOfWeek == todayDow && courseMap.containsKey(it.courseId) }
                .map { slot ->
                    val course = courseMap.getValue(slot.courseId)
                    val courseAttendance = attendanceByCourse[course.id].orEmpty()
                    val todayRecord = courseAttendance.firstOrNull {
                        it.dateEpochDay == todayEpoch && (it.slotId == null || it.slotId == slot.id)
                    }
                    TodayClassItem(
                        course = course,
                        slot = slot,
                        todayStatus = todayRecord?.status,
                        attendanceSummary = AttendanceCalculator.calculate(
                            records = courseAttendance,
                            targetPercent = course.attendanceTargetPercent,
                            minimumPercent = course.attendanceMinimumPercent.coerceIn(30, course.attendanceTargetPercent),
                        ),
                        markedAtMillis = todayRecord?.updatedAtMillis,
                    )
                },
        )

        val upcomingExams = exams.count { it.dateEpochDay in todayEpoch..(todayEpoch + 7) }

        val assessByCourse = assessments.groupBy { it.courseId }
        val criticalAlerts = CriticalAlertEvaluator.evaluate(
            courses.map { course ->
                val courseAtt = attendanceByCourse[course.id].orEmpty()
                CourseAlertInput(
                    course = course,
                    attendance = AttendanceCalculator.calculate(
                        records = courseAtt,
                        targetPercent = course.attendanceTargetPercent,
                        minimumPercent = course.attendanceMinimumPercent.coerceIn(30, course.attendanceTargetPercent),
                    ),
                    gradeSummary = GradeCalculator.calculateCourseGrade(course.id, assessByCourse[course.id].orEmpty()),
                )
            },
        )

        TaskDashboardState(
            activeSemester = semester,
            courses = courses,
            coursesById = courseMap,
            allTasks = tasks,
            overdueTasks = overdue,
            todayTasks = dueToday,
            completedTodayTasks = completedToday,
            todayClasses = todayClasses,
            upcomingExamsCount = upcomingExams,
            criticalAlerts = criticalAlerts,
            preferences = prefs,
            lastCompletedTask = lastDone,
            isLoading = false,
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TaskDashboardState(),
        )

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val wasPending = task.status != TaskStatus.DONE
            val updated = repository.toggleTaskCompletion(task)
            if (wasPending) {
                _lastCompleted.value = task
                reminderScheduler.cancelTaskReminder(task.id)
            } else {
                _lastCompleted.value = null
                if (updated.reminderMinutesBefore != null) {
                    reminderScheduler.scheduleTaskReminder(updated)
                }
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun undoLastCompletion() {
        val prev = _lastCompleted.value ?: return
        viewModelScope.launch {
            repository.saveTask(prev.copy(status = TaskStatus.TODO, completedAtMillis = null))
            _lastCompleted.value = null
            if (prev.reminderMinutesBefore != null) {
                reminderScheduler.scheduleTaskReminder(prev)
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun clearUndoBanner() {
        _lastCompleted.value = null
    }

    fun saveTask(
        existingId: Long = 0L,
        title: String,
        notes: String = "",
        courseId: Long? = null,
        examId: Long? = null,
        dueDateEpochDay: Long? = null,
        dueMinuteOfDay: Int? = null,
        priority: TaskPriority = TaskPriority.NONE,
        status: TaskStatus = TaskStatus.TODO,
        isImportant: Boolean = priority == TaskPriority.HIGH || priority == TaskPriority.MEDIUM,
        isUrgent: Boolean = priority == TaskPriority.HIGH,
        taskType: TaskType = TaskType.GENERAL,
        reminderMinutesBefore: Int? = null,
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        estimatedMinutes: Int = 30,
        subtasks: List<String>? = null,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val entity = TaskEntity(
                id = existingId,
                title = title.trim(),
                notes = notes.trim(),
                courseId = courseId,
                examId = examId,
                dueDateEpochDay = dueDateEpochDay,
                dueMinuteOfDay = dueMinuteOfDay,
                priority = priority,
                status = status,
                isImportant = isImportant,
                isUrgent = isUrgent,
                taskType = taskType,
                reminderMinutesBefore = reminderMinutesBefore,
                recurrence = recurrence,
                estimatedMinutes = estimatedMinutes,
                completedAtMillis = if (status == TaskStatus.DONE) System.currentTimeMillis() else null,
            )
            val savedId = repository.saveTask(entity, subtasks)
            val withId = entity.copy(id = savedId)
            if (withId.status != TaskStatus.DONE && withId.reminderMinutesBefore != null) {
                reminderScheduler.scheduleTaskReminder(withId)
            } else {
                reminderScheduler.cancelTaskReminder(savedId)
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun updateTaskStatus(task: TaskEntity, status: TaskStatus) {
        viewModelScope.launch {
            val updated = task.copy(
                status = status,
                completedAtMillis = if (status == TaskStatus.DONE) System.currentTimeMillis() else null,
            )
            repository.updateTaskStatus(task, status)
            if (status == TaskStatus.DONE) {
                reminderScheduler.cancelTaskReminder(task.id)
            } else if (updated.reminderMinutesBefore != null) {
                reminderScheduler.scheduleTaskReminder(updated)
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun updateTaskEisenhower(task: TaskEntity, important: Boolean, urgent: Boolean) {
        viewModelScope.launch {
            repository.updateTaskEisenhower(task, important, urgent)
        }
    }

    fun snoozeTaskToDate(task: TaskEntity, newEpochDay: Long) {
        viewModelScope.launch {
            repository.snoozeTaskToDate(task, newEpochDay)
            val updated = task.copy(dueDateEpochDay = newEpochDay)
            if (updated.status != TaskStatus.DONE && updated.reminderMinutesBefore != null) {
                reminderScheduler.scheduleTaskReminder(updated)
            } else {
                reminderScheduler.cancelTaskReminder(task.id)
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelTaskReminder(taskId)
            repository.deleteTask(taskId)
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun bulkSetTasksCompleted(taskIds: Set<Long>, markDone: Boolean) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val targets = uiState.value.allTasks.map { it.task }.filter { it.id in taskIds }
            if (targets.isEmpty()) return@launch
            val updated = repository.completeTasks(targets, markDone)
            updated.forEach { task ->
                if (markDone) {
                    reminderScheduler.cancelTaskReminder(task.id)
                } else if (task.reminderMinutesBefore != null) {
                    reminderScheduler.scheduleTaskReminder(task)
                }
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun bulkRescheduleTasks(taskIds: Set<Long>, newEpochDay: Long?) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val targets = uiState.value.allTasks.map { it.task }.filter { it.id in taskIds }
            if (targets.isEmpty()) return@launch
            val updated = repository.rescheduleTasks(targets, newEpochDay)
            updated.forEach { task ->
                if (task.status != TaskStatus.DONE && task.reminderMinutesBefore != null && task.dueDateEpochDay != null) {
                    reminderScheduler.scheduleTaskReminder(task)
                } else {
                    reminderScheduler.cancelTaskReminder(task.id)
                }
            }
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun bulkUpdateTasksPriority(taskIds: Set<Long>, priority: TaskPriority) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val targets = uiState.value.allTasks.map { it.task }.filter { it.id in taskIds }
            if (targets.isEmpty()) return@launch
            repository.updateTasksPriority(targets, priority)
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun bulkAssignTasksCourse(taskIds: Set<Long>, courseId: Long?) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val targets = uiState.value.allTasks.map { it.task }.filter { it.id in taskIds }
            if (targets.isEmpty()) return@launch
            repository.assignTasksCourse(targets, courseId)
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun bulkDeleteTasks(taskIds: Set<Long>) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            taskIds.forEach { reminderScheduler.cancelTaskReminder(it) }
            repository.deleteTasks(taskIds)
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch { repository.toggleSubtask(subtask) }
    }

    fun addSubtask(taskId: Long, title: String, sortOrder: Int) {
        viewModelScope.launch { repository.addSubtask(taskId, title, sortOrder) }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch { repository.deleteSubtask(subtaskId) }
    }

    fun logTodayAttendance(courseId: Long, slotId: Long, status: AttendanceStatus) {
        viewModelScope.launch {
            repository.logAttendance(
                courseId = courseId,
                dateEpochDay = LocalDate.now().toEpochDay(),
                slotId = slotId,
                status = status,
            )
            reminderScheduler.maybeNotifyCriticalAttendance(courseId)
        }
    }

    fun loadSampleSemester() {
        viewModelScope.launch {
            repository.loadSampleSemester()
            prefsRepo.markWelcomeDismissed()
            reminderScheduler.rescheduleAll()
            ScholarWidgetUpdater.requestUpdate(appContext)
        }
    }

    fun rescheduleReminders() {
        viewModelScope.launch {
            reminderScheduler.rescheduleAll()
        }
    }

    fun dismissWelcomeBanner() {
        viewModelScope.launch { prefsRepo.markWelcomeDismissed() }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)
