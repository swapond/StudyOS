package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CourseEntity
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.notifications.ScholarNotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FocusTimerState(
    val mode: FocusMode = FocusMode.POMODORO,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val isBreakPhase: Boolean = false,
    val selectedCourseId: Long? = null,
    val selectedTaskId: Long? = null,
    val sessionStartedMillis: Long = 0L,
    val lastCompletedMessage: String? = null,
)

data class FocusUiState(
    val timer: FocusTimerState = FocusTimerState(),
    val courses: List<CourseEntity> = emptyList(),
    val pendingTasks: List<TaskWithSubtasks> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val pomodoroMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val deepWorkMinutes: Int = 50,
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val timerState = MutableStateFlow(FocusTimerState())
    private var tickerJob: Job? = null

    val uiState: StateFlow<FocusUiState> = combine(
        timerState,
        repository.activeCourses,
        repository.tasksWithSubtasks,
        repository.focusSessions,
        prefsRepo.preferencesFlow,
    ) { timer, courses, tasks, sessions, prefs ->
        val todayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todayMins = sessions.filter { it.completedAtMillis >= todayStart }.sumOf { it.durationMinutes }

        FocusUiState(
            timer = timer,
            courses = courses,
            pendingTasks = tasks.filter { it.task.status != TaskStatus.DONE },
            recentSessions = sessions.take(10),
            todayFocusMinutes = todayMins,
            pomodoroMinutes = prefs.pomodoroFocusMinutes,
            breakMinutes = prefs.pomodoroBreakMinutes,
            deepWorkMinutes = prefs.deepWorkMinutes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState(),
    )

    fun setContextSelection(courseId: Long?, taskId: Long?) {
        timerState.update {
            it.copy(selectedCourseId = courseId, selectedTaskId = taskId)
        }
    }

    fun selectMode(mode: FocusMode, durationMinutes: Int) {
        tickerJob?.cancel()
        val totalSec = durationMinutes.coerceIn(1, 180) * 60
        timerState.update {
            it.copy(
                mode = mode,
                totalSeconds = totalSec,
                remainingSeconds = totalSec,
                isRunning = false,
                isBreakPhase = false,
                lastCompletedMessage = null,
            )
        }
    }

    fun toggleStartPause() {
        val current = timerState.value
        if (current.isRunning) {
            tickerJob?.cancel()
            timerState.update { it.copy(isRunning = false) }
        } else {
            val startMillis = if (current.sessionStartedMillis == 0L) System.currentTimeMillis() else current.sessionStartedMillis
            timerState.update {
                it.copy(isRunning = true, sessionStartedMillis = startMillis, lastCompletedMessage = null)
            }
            tickerJob?.cancel()
            tickerJob = viewModelScope.launch {
                while (true) {
                    delay(1_000L)
                    val s = timerState.value
                    if (!s.isRunning) break
                    if (s.remainingSeconds <= 1) {
                        onTimerFinished()
                        break
                    } else {
                        timerState.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                    }
                }
            }
        }
    }

    fun resetTimer() {
        tickerJob?.cancel()
        timerState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = it.totalSeconds,
                sessionStartedMillis = 0L,
            )
        }
    }

    fun finishAndLogNow() {
        val s = timerState.value
        val elapsedMinutes = ((s.totalSeconds - s.remainingSeconds) / 60).coerceAtLeast(1)
        tickerJob?.cancel()
        viewModelScope.launch {
            if (!s.isBreakPhase) {
                repository.logFocusSession(
                    courseId = s.selectedCourseId,
                    taskId = s.selectedTaskId,
                    durationMinutes = elapsedMinutes,
                    mode = s.mode,
                    startedAtMillis = if (s.sessionStartedMillis > 0L) s.sessionStartedMillis else System.currentTimeMillis() - elapsedMinutes * 60_000L,
                )
            }
            timerState.update {
                it.copy(
                    isRunning = false,
                    remainingSeconds = it.totalSeconds,
                    sessionStartedMillis = 0L,
                    lastCompletedMessage = "Logged ${elapsedMinutes}m study session",
                )
            }
        }
    }

    private fun onTimerFinished() {
        val s = timerState.value
        val loggedMinutes = (s.totalSeconds / 60).coerceAtLeast(1)
        viewModelScope.launch {
            if (!s.isBreakPhase) {
                repository.logFocusSession(
                    courseId = s.selectedCourseId,
                    taskId = s.selectedTaskId,
                    durationMinutes = loggedMinutes,
                    mode = s.mode,
                    startedAtMillis = if (s.sessionStartedMillis > 0L) s.sessionStartedMillis else System.currentTimeMillis() - loggedMinutes * 60_000L,
                )
                ScholarNotificationHelper.showNotification(
                    context = appContext,
                    channelId = ScholarNotificationHelper.CHANNEL_FOCUS,
                    notificationId = 7001,
                    title = "Focus session complete",
                    body = "Great work! Logged $loggedMinutes minutes in Scholar OS.",
                )
                val breakSec = uiState.value.breakMinutes * 60
                timerState.update {
                    it.copy(
                        isRunning = false,
                        isBreakPhase = true,
                        totalSeconds = breakSec,
                        remainingSeconds = breakSec,
                        sessionStartedMillis = 0L,
                        lastCompletedMessage = "Session complete (+${loggedMinutes}m). Ready for a ${uiState.value.breakMinutes}m break.",
                    )
                }
            } else {
                val focusSec = uiState.value.pomodoroMinutes * 60
                timerState.update {
                    it.copy(
                        isRunning = false,
                        isBreakPhase = false,
                        totalSeconds = focusSec,
                        remainingSeconds = focusSec,
                        sessionStartedMillis = 0L,
                        lastCompletedMessage = "Break complete. Ready for next block.",
                    )
                }
            }
        }
    }
}
