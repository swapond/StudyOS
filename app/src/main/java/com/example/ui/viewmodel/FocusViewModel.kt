package com.example.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CourseEntity
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.domain.FocusHistoryGroup
import com.example.domain.groupFocusSessionsByDate
import com.example.notifications.NotificationPolicy
import com.example.notifications.NotificationTarget
import com.example.notifications.ReminderScheduler
import com.example.notifications.ScholarNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class FocusTickState(
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreakPhase: Boolean = false,
    val isCompleted: Boolean = false,
    val hasLoggedCurrentSession: Boolean = false,
) {
    val elapsedSeconds: Int
        get() = (totalSeconds - remainingSeconds).coerceAtLeast(0)

    val isPaused: Boolean
        get() = !isRunning && !isCompleted && elapsedSeconds > 0

    val canLogSession: Boolean
        get() = !isBreakPhase && !isRunning && elapsedSeconds > 0 && !hasLoggedCurrentSession

    val needsResetConfirmation: Boolean
        get() = !isCompleted && (isRunning || elapsedSeconds > 0)
}

@Immutable
data class FocusTimerState(
    val mode: FocusMode = FocusMode.POMODORO,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreakPhase: Boolean = false,
    val isCompleted: Boolean = false,
    val isCustomDuration: Boolean = false,
    val customMinutes: Int = 15,
    val selectedCourseId: Long? = null,
    val selectedTaskId: Long? = null,
    val selectedTopicId: Long? = null,
    val sessionStartedMillis: Long = 0L,
    val targetEndEpochMillis: Long = 0L,
    val hasLoggedCurrentSession: Boolean = false,
    val lastCompletedMessage: String? = null,
)

@Immutable
data class FocusUiState(
    val timer: FocusTimerState = FocusTimerState(),
    val courses: List<CourseEntity> = emptyList(),
    val pendingTasks: List<TaskWithSubtasks> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val allSessions: List<FocusSessionEntity> = emptyList(),
    val groupedHistory: List<FocusHistoryGroup> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val pomodoroMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val deepWorkMinutes: Int = 50,
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private companion object {
        const val KEY_MODE = "focus_mode"
        const val KEY_TOTAL_SEC = "focus_total_sec"
        const val KEY_REMAINING_SEC = "focus_remaining_sec"
        const val KEY_IS_RUNNING = "focus_is_running"
        const val KEY_IS_BREAK = "focus_is_break"
        const val KEY_IS_COMPLETED = "focus_is_completed"
        const val KEY_IS_CUSTOM_DURATION = "focus_is_custom_duration"
        const val KEY_CUSTOM_MINUTES = "focus_custom_minutes"
        const val KEY_COURSE_ID = "focus_course_id"
        const val KEY_TASK_ID = "focus_task_id"
        const val KEY_TOPIC_ID = "focus_topic_id"
        const val KEY_STARTED_MILLIS = "focus_started_millis"
        const val KEY_TARGET_END_MILLIS = "focus_target_end_millis"
        const val KEY_HAS_LOGGED = "focus_has_logged"
        const val SPRINT_DEFAULT_MINUTES = 15
    }

    private val isLoggingInFlight = AtomicBoolean(false)
    private var tickerJob: Job? = null

    private val initialMode = savedStateHandle.get<String>(KEY_MODE)
        ?.let { runCatching { FocusMode.valueOf(it) }.getOrNull() }
        ?: FocusMode.POMODORO
    private val initialTotalSec = savedStateHandle.get<Int>(KEY_TOTAL_SEC) ?: (25 * 60)
    private val initialRemainingSec = savedStateHandle.get<Int>(KEY_REMAINING_SEC) ?: initialTotalSec
    private val initialCourseId = savedStateHandle.get<Long>(KEY_COURSE_ID)?.takeIf { it > 0L }
    private val initialTaskId = savedStateHandle.get<Long>(KEY_TASK_ID)?.takeIf { it > 0L }

    private val metaState = MutableStateFlow(
        FocusTimerState(
            mode = initialMode,
            totalSeconds = initialTotalSec,
            isRunning = savedStateHandle.get<Boolean>(KEY_IS_RUNNING) ?: false,
            isBreakPhase = savedStateHandle.get<Boolean>(KEY_IS_BREAK) ?: false,
            isCompleted = savedStateHandle.get<Boolean>(KEY_IS_COMPLETED) ?: false,
            isCustomDuration = savedStateHandle.get<Boolean>(KEY_IS_CUSTOM_DURATION) ?: false,
            customMinutes = savedStateHandle.get<Int>(KEY_CUSTOM_MINUTES) ?: SPRINT_DEFAULT_MINUTES,
            selectedCourseId = initialCourseId,
            selectedTaskId = initialTaskId,
            sessionStartedMillis = savedStateHandle.get<Long>(KEY_STARTED_MILLIS) ?: 0L,
            targetEndEpochMillis = savedStateHandle.get<Long>(KEY_TARGET_END_MILLIS) ?: 0L,
            hasLoggedCurrentSession = savedStateHandle.get<Boolean>(KEY_HAS_LOGGED) ?: false,
        ),
    )

    private val _tickState = MutableStateFlow(
        FocusTickState(
            totalSeconds = initialTotalSec,
            remainingSeconds = initialRemainingSec.coerceIn(0, initialTotalSec),
            isRunning = savedStateHandle.get<Boolean>(KEY_IS_RUNNING) ?: false,
            isBreakPhase = savedStateHandle.get<Boolean>(KEY_IS_BREAK) ?: false,
            isCompleted = savedStateHandle.get<Boolean>(KEY_IS_COMPLETED) ?: false,
            hasLoggedCurrentSession = savedStateHandle.get<Boolean>(KEY_HAS_LOGGED) ?: false,
        ),
    )

    /** High-frequency timer tick stream — collect ONLY inside leaf timer/control composables. */
    val tickState: StateFlow<FocusTickState> = _tickState.asStateFlow()

    private data class FocusStaticData(
        val courses: List<CourseEntity>,
        val pendingTasks: List<TaskWithSubtasks>,
        val recentSessions: List<FocusSessionEntity>,
        val allSessions: List<FocusSessionEntity>,
        val groupedHistory: List<FocusHistoryGroup>,
        val todayFocusMinutes: Int,
        val pomodoroMinutes: Int,
        val breakMinutes: Int,
        val deepWorkMinutes: Int,
    )

    private val staticDataFlow = combine(
        repository.activeCourses,
        repository.tasksWithSubtasks,
        repository.focusSessions,
        prefsRepo.preferencesFlow,
    ) { courses, tasks, sessions, prefs ->
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val todayMins = sessions.filter { it.completedAtMillis >= todayStart }.sumOf { it.durationMinutes }

        FocusStaticData(
            courses = courses,
            pendingTasks = tasks.filter { it.task.status != TaskStatus.DONE },
            recentSessions = sessions.take(3),
            allSessions = sessions,
            groupedHistory = groupFocusSessionsByDate(sessions, today = today, zoneId = zone),
            todayFocusMinutes = todayMins,
            pomodoroMinutes = prefs.pomodoroFocusMinutes,
            breakMinutes = prefs.pomodoroBreakMinutes,
            deepWorkMinutes = prefs.deepWorkMinutes,
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /** Low-frequency screen state — does NOT emit on 1-second timer ticks. */
    val uiState: StateFlow<FocusUiState> = combine(
        metaState,
        staticDataFlow,
    ) { timer, data ->
        FocusUiState(
            timer = timer,
            courses = data.courses,
            pendingTasks = data.pendingTasks,
            recentSessions = data.recentSessions,
            allSessions = data.allSessions,
            groupedHistory = data.groupedHistory,
            todayFocusMinutes = data.todayFocusMinutes,
            pomodoroMinutes = data.pomodoroMinutes,
            breakMinutes = data.breakMinutes,
            deepWorkMinutes = data.deepWorkMinutes,
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState(),
    )

    init {
        if (metaState.value.isRunning && metaState.value.targetEndEpochMillis > 0L) {
            syncTimerWithClock()
        }
    }

    private fun persistState(meta: FocusTimerState, remainingSeconds: Int) {
        savedStateHandle[KEY_MODE] = meta.mode.name
        savedStateHandle[KEY_TOTAL_SEC] = meta.totalSeconds
        savedStateHandle[KEY_REMAINING_SEC] = remainingSeconds
        savedStateHandle[KEY_IS_RUNNING] = meta.isRunning
        savedStateHandle[KEY_IS_BREAK] = meta.isBreakPhase
        savedStateHandle[KEY_IS_COMPLETED] = meta.isCompleted
        savedStateHandle[KEY_IS_CUSTOM_DURATION] = meta.isCustomDuration
        savedStateHandle[KEY_CUSTOM_MINUTES] = meta.customMinutes
        savedStateHandle[KEY_COURSE_ID] = meta.selectedCourseId ?: -1L
        savedStateHandle[KEY_TASK_ID] = meta.selectedTaskId ?: -1L
        savedStateHandle[KEY_STARTED_MILLIS] = meta.sessionStartedMillis
        savedStateHandle[KEY_TARGET_END_MILLIS] = meta.targetEndEpochMillis
        savedStateHandle[KEY_HAS_LOGGED] = meta.hasLoggedCurrentSession
    }

    private fun applyState(meta: FocusTimerState, remainingSeconds: Int) {
        val clampedRemaining = remainingSeconds.coerceIn(0, meta.totalSeconds.coerceAtLeast(0))
        metaState.value = meta
        _tickState.value = FocusTickState(
            totalSeconds = meta.totalSeconds,
            remainingSeconds = clampedRemaining,
            isRunning = meta.isRunning,
            isBreakPhase = meta.isBreakPhase,
            isCompleted = meta.isCompleted,
            hasLoggedCurrentSession = meta.hasLoggedCurrentSession,
        )
        persistState(meta, clampedRemaining)
    }

    /** Re-syncs the timer against wall-clock end timestamp after backgrounding or navigating back. */
    fun syncTimerWithClock() {
        val meta = metaState.value
        if (!meta.isRunning || meta.targetEndEpochMillis <= 0L) return

        val remainingMs = meta.targetEndEpochMillis - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            tickerJob?.cancel()
            reminderScheduler.cancelAllFocusAlarms()
            onTimerFinished()
        } else {
            val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceIn(1, meta.totalSeconds)
            if (_tickState.value.remainingSeconds != remainingSec) {
                _tickState.update { it.copy(remainingSeconds = remainingSec) }
                savedStateHandle[KEY_REMAINING_SEC] = remainingSec
            }
            if (tickerJob?.isActive != true) {
                startTickerLoop()
            }
        }
    }

    fun setContextSelection(courseId: Long?, taskId: Long?, topicId: Long? = null) {
        val currentMeta = metaState.value
        val validTaskId = if (courseId != null && taskId != null) {
            val taskCourseId = uiState.value.pendingTasks.firstOrNull { it.task.id == taskId }?.task?.courseId
            if (taskCourseId != null && taskCourseId != courseId) null else taskId
        } else {
            taskId
        }
        val next = currentMeta.copy(
            selectedCourseId = courseId,
            selectedTaskId = validTaskId,
            selectedTopicId = topicId,
        )
        metaState.value = next
        savedStateHandle[KEY_COURSE_ID] = courseId ?: -1L
        savedStateHandle[KEY_TASK_ID] = validTaskId ?: -1L
        savedStateHandle[KEY_TOPIC_ID] = topicId ?: -1L
    }

    fun selectMode(mode: FocusMode, durationMinutes: Int, isCustomDuration: Boolean = false) {
        tickerJob?.cancel()
        reminderScheduler.cancelAllFocusAlarms()
        val safeMinutes = durationMinutes.coerceIn(1, 180)
        val totalSec = safeMinutes * 60
        val current = metaState.value
        val next = current.copy(
            mode = mode,
            totalSeconds = totalSec,
            isRunning = false,
            isBreakPhase = false,
            isCompleted = false,
            isCustomDuration = isCustomDuration,
            customMinutes = if (mode == FocusMode.CUSTOM) safeMinutes else current.customMinutes,
            sessionStartedMillis = 0L,
            targetEndEpochMillis = 0L,
            hasLoggedCurrentSession = false,
            lastCompletedMessage = null,
        )
        applyState(next, totalSec)
    }

    fun selectCustomDuration(minutes: Int) {
        selectMode(
            mode = FocusMode.CUSTOM,
            durationMinutes = minutes.coerceIn(5, 180),
            isCustomDuration = true,
        )
    }

    fun toggleStartPause() {
        val meta = metaState.value
        val tick = _tickState.value
        val now = System.currentTimeMillis()

        if (meta.isRunning) {
            tickerJob?.cancel()
            reminderScheduler.cancelAllFocusAlarms()
            val remainingMs = (meta.targetEndEpochMillis - now).coerceAtLeast(0L)
            val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceIn(0, meta.totalSeconds)
            if (remainingSec == 0) {
                onTimerFinished()
            } else {
                val next = meta.copy(
                    isRunning = false,
                    targetEndEpochMillis = 0L,
                )
                applyState(next, remainingSec)
            }
        } else {
            val startingRemaining = if (meta.isCompleted || tick.remainingSeconds <= 0) {
                meta.totalSeconds
            } else {
                tick.remainingSeconds
            }
            val startedMillis = if (meta.isCompleted || meta.sessionStartedMillis == 0L) now else meta.sessionStartedMillis
            val targetEndMillis = now + startingRemaining * 1_000L
            val next = meta.copy(
                isRunning = true,
                isCompleted = false,
                sessionStartedMillis = startedMillis,
                targetEndEpochMillis = targetEndMillis,
                hasLoggedCurrentSession = if (meta.isCompleted) false else meta.hasLoggedCurrentSession,
                lastCompletedMessage = null,
            )
            applyState(next, startingRemaining)
            reminderScheduler.scheduleFocusCompletion(
                targetEndMillis = targetEndMillis,
                isBreakPhase = next.isBreakPhase,
                durationMinutes = (next.totalSeconds / 60).coerceAtLeast(1),
                startedAtMillis = startedMillis,
                courseId = next.selectedCourseId,
                taskId = next.selectedTaskId,
                topicId = next.selectedTopicId,
            )
            startTickerLoop()
        }
    }

    private fun startTickerLoop() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val meta = metaState.value
                if (!meta.isRunning) break
                val remainingMs = meta.targetEndEpochMillis - System.currentTimeMillis()
                if (remainingMs <= 0L) {
                    onTimerFinished()
                    break
                } else {
                    val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceIn(1, meta.totalSeconds)
                    if (_tickState.value.remainingSeconds != remainingSec) {
                        _tickState.update { it.copy(remainingSeconds = remainingSec) }
                        savedStateHandle[KEY_REMAINING_SEC] = remainingSec
                    }
                }
            }
        }
    }

    fun resetTimer() {
        tickerJob?.cancel()
        reminderScheduler.cancelAllFocusAlarms()
        val meta = metaState.value
        val next = meta.copy(
            isRunning = false,
            isCompleted = false,
            sessionStartedMillis = 0L,
            targetEndEpochMillis = 0L,
            hasLoggedCurrentSession = false,
            lastCompletedMessage = null,
        )
        applyState(next, meta.totalSeconds)
    }

    fun startBreakPhase() {
        tickerJob?.cancel()
        reminderScheduler.cancelAllFocusAlarms()
        val breakSec = uiState.value.breakMinutes.coerceIn(1, 60) * 60
        val now = System.currentTimeMillis()
        val targetEndMillis = now + breakSec * 1_000L
        val next = metaState.value.copy(
            totalSeconds = breakSec,
            isRunning = true,
            isBreakPhase = true,
            isCompleted = false,
            sessionStartedMillis = now,
            targetEndEpochMillis = targetEndMillis,
            hasLoggedCurrentSession = false,
            lastCompletedMessage = null,
        )
        applyState(next, breakSec)
        reminderScheduler.scheduleFocusCompletion(
            targetEndMillis = targetEndMillis,
            isBreakPhase = true,
            durationMinutes = (breakSec / 60).coerceAtLeast(1),
            startedAtMillis = now,
            courseId = null,
            taskId = null,
            topicId = null,
        )
        startTickerLoop()
    }

    fun skipBreakToFocus() {
        tickerJob?.cancel()
        reminderScheduler.cancelAllFocusAlarms()
        val current = metaState.value
        val focusMinutes = when (current.mode) {
            FocusMode.POMODORO -> uiState.value.pomodoroMinutes
            FocusMode.DEEP_WORK -> uiState.value.deepWorkMinutes
            FocusMode.CUSTOM -> current.customMinutes
        }.coerceIn(1, 180)
        val totalSec = focusMinutes * 60
        val next = current.copy(
            totalSeconds = totalSec,
            isRunning = false,
            isBreakPhase = false,
            isCompleted = false,
            sessionStartedMillis = 0L,
            targetEndEpochMillis = 0L,
            hasLoggedCurrentSession = false,
            lastCompletedMessage = null,
        )
        applyState(next, totalSec)
    }

    fun finishAndLogNow() {
        val meta = metaState.value
        val tick = _tickState.value
        if (meta.isBreakPhase || tick.elapsedSeconds <= 0 || meta.hasLoggedCurrentSession) return
        if (!isLoggingInFlight.compareAndSet(false, true)) return

        val elapsedMinutes = ((tick.elapsedSeconds + 30) / 60).coerceAtLeast(1)
        val startedAt = if (meta.sessionStartedMillis > 0L) {
            meta.sessionStartedMillis
        } else {
            System.currentTimeMillis() - tick.elapsedSeconds * 1_000L
        }
        tickerJob?.cancel()

        // Optimistically lock state so rapid double-taps cannot log a duplicate
        val lockedMeta = meta.copy(
            isRunning = false,
            targetEndEpochMillis = 0L,
            hasLoggedCurrentSession = true,
        )
        applyState(lockedMeta, tick.remainingSeconds)

        viewModelScope.launch {
            try {
                repository.logFocusSession(
                    courseId = meta.selectedCourseId,
                    taskId = meta.selectedTaskId,
                    durationMinutes = elapsedMinutes,
                    mode = meta.mode,
                    startedAtMillis = startedAt,
                    completedAtMillis = System.currentTimeMillis(),
                    syllabusTopicId = meta.selectedTopicId,
                )
                val readyMeta = lockedMeta.copy(
                    isCompleted = false,
                    sessionStartedMillis = 0L,
                    hasLoggedCurrentSession = false,
                    lastCompletedMessage = "Ended · Saved ${elapsedMinutes}m focus session",
                )
                applyState(readyMeta, meta.totalSeconds)
            } finally {
                isLoggingInFlight.set(false)
            }
        }
    }

    private fun onTimerFinished() {
        val meta = metaState.value
        if (meta.hasLoggedCurrentSession && !meta.isBreakPhase) {
            applyState(meta.copy(isRunning = false, isCompleted = true, targetEndEpochMillis = 0L), 0)
            return
        }

        val loggedMinutes = (meta.totalSeconds / 60).coerceAtLeast(1)
        val startedAt = if (meta.sessionStartedMillis > 0L) {
            meta.sessionStartedMillis
        } else {
            System.currentTimeMillis() - meta.totalSeconds * 1_000L
        }

        val targetEnd = meta.targetEndEpochMillis
        reminderScheduler.cancelAllFocusAlarms()

        if (meta.isBreakPhase) {
            val eventKey = "focus_${NotificationPolicy.NOTIF_ID_BREAK_COMPLETE}_$targetEnd"
            viewModelScope.launch {
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.focusAlertsEnabled && reminderScheduler.shouldDeliverOnce(eventKey)) {
                    ScholarNotificationHelper.showNotification(
                        context = appContext,
                        channelId = ScholarNotificationHelper.CHANNEL_FOCUS,
                        notificationId = NotificationPolicy.NOTIF_ID_BREAK_COMPLETE,
                        title = "Break complete",
                        body = "Ready for your next block",
                        target = NotificationTarget.Focus,
                        priority = androidx.core.app.NotificationCompat.PRIORITY_HIGH,
                        category = androidx.core.app.NotificationCompat.CATEGORY_ALARM,
                    )
                }
            }
            applyState(
                meta.copy(
                    isRunning = false,
                    isCompleted = true,
                    sessionStartedMillis = 0L,
                    targetEndEpochMillis = 0L,
                    hasLoggedCurrentSession = true,
                    lastCompletedMessage = "Break complete. Ready for next block.",
                ),
                0,
            )
            return
        }

        if (!isLoggingInFlight.compareAndSet(false, true)) return

        val completedMeta = meta.copy(
            isRunning = false,
            isCompleted = true,
            targetEndEpochMillis = 0L,
            hasLoggedCurrentSession = true,
            lastCompletedMessage = "Session complete · Logged ${loggedMinutes}m",
        )
        applyState(completedMeta, 0)

        val eventKey = "focus_${NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE}_$targetEnd"
        viewModelScope.launch {
            try {
                // Skip inserting if the background AlarmManager receiver already persisted this session
                if (reminderScheduler.wasDelivered(eventKey).not()) {
                    repository.logFocusSession(
                        courseId = meta.selectedCourseId,
                        taskId = meta.selectedTaskId,
                        durationMinutes = loggedMinutes,
                        mode = meta.mode,
                        startedAtMillis = startedAt,
                        completedAtMillis = System.currentTimeMillis(),
                        syllabusTopicId = meta.selectedTopicId,
                    )
                }
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.focusAlertsEnabled && reminderScheduler.shouldDeliverOnce(eventKey)) {
                    ScholarNotificationHelper.showNotification(
                        context = appContext,
                        channelId = ScholarNotificationHelper.CHANNEL_FOCUS,
                        notificationId = NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE,
                        title = "Focus session complete",
                        body = "Logged ${loggedMinutes}m",
                        target = NotificationTarget.Focus,
                        priority = androidx.core.app.NotificationCompat.PRIORITY_HIGH,
                        category = androidx.core.app.NotificationCompat.CATEGORY_ALARM,
                    )
                }
            } finally {
                isLoggingInFlight.set(false)
            }
        }
    }

    fun updateFocusSession(session: FocusSessionEntity) {
        viewModelScope.launch {
            repository.updateFocusSession(session)
        }
    }

    fun deleteFocusSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteFocusSession(sessionId)
        }
    }

    fun clearCompletionMessage() {
        if (metaState.value.lastCompletedMessage != null) {
            metaState.update { it.copy(lastCompletedMessage = null) }
        }
    }
}
