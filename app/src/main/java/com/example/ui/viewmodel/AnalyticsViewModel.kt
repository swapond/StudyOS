package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.CourseEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.GradingScale
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceSummary
import com.example.domain.CourseGradeSummary
import com.example.domain.GradeCalculator
import com.example.domain.SemesterGpaSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class DailyFocusBar(
    val dayLabel: String,
    val minutes: Int,
)

data class CourseAnalyticsRow(
    val course: CourseEntity,
    val attendance: AttendanceSummary,
    val gradeSummary: CourseGradeSummary,
    val focusMinutes: Int,
)

data class AnalyticsUiState(
    val totalFocusMinutesWeek: Int = 0,
    val dailyFocusBars: List<DailyFocusBar> = emptyList(),
    val tasksCompletedCount: Int = 0,
    val tasksPendingCount: Int = 0,
    val gradingScale: GradingScale = GradingScale.GPA_4_0,
    val semesterGpa: SemesterGpaSummary = SemesterGpaSummary(0f, 0f, 0f, 0f, "0.00"),
    val courseRows: List<CourseAnalyticsRow> = emptyList(),
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    repository: ScholarRepository,
    prefsRepo: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repository.activeCourses,
        repository.attendanceRecords,
        repository.tasksWithSubtasks,
        repository.assessments,
        repository.focusSessions,
        prefsRepo.preferencesFlow,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val courses = arr[0] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val attendance = arr[1] as List<AttendanceRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[2] as List<TaskWithSubtasks>
        @Suppress("UNCHECKED_CAST")
        val assessments = arr[3] as List<AssessmentItemEntity>
        @Suppress("UNCHECKED_CAST")
        val sessions = arr[4] as List<FocusSessionEntity>
        val prefs = arr[5] as com.example.data.preferences.UserPreferences

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val dailyBars = (6L downTo 0L).map { offset ->
            val d = today.minusDays(offset)
            val mins = sessions.filter {
                Instant.ofEpochMilli(it.completedAtMillis).atZone(zone).toLocalDate() == d
            }.sumOf { it.durationMinutes }
            DailyFocusBar(
                dayLabel = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                minutes = mins,
            )
        }

        val assessByCourse = assessments.groupBy { it.courseId }
        val attByCourse = attendance.groupBy { it.courseId }
        val focusByCourse = sessions.groupBy { it.courseId }

        val courseRows = courses.map { c ->
            CourseAnalyticsRow(
                course = c,
                attendance = AttendanceCalculator.calculate(
                    records = attByCourse[c.id].orEmpty(),
                    targetPercent = c.attendanceTargetPercent,
                    minimumPercent = c.attendanceMinimumPercent.coerceIn(30, c.attendanceTargetPercent),
                ),
                gradeSummary = GradeCalculator.calculateCourseGrade(c.id, assessByCourse[c.id].orEmpty()),
                focusMinutes = focusByCourse[c.id].orEmpty().sumOf { it.durationMinutes },
            )
        }

        AnalyticsUiState(
            totalFocusMinutesWeek = dailyBars.sumOf { it.minutes },
            dailyFocusBars = dailyBars,
            tasksCompletedCount = tasks.count { it.task.status == TaskStatus.DONE },
            tasksPendingCount = tasks.count { it.task.status != TaskStatus.DONE },
            gradingScale = prefs.gradingScale,
            semesterGpa = GradeCalculator.calculateSemesterGpa(courses, assessByCourse, prefs.gradingScale),
            courseRows = courseRows,
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnalyticsUiState(),
        )
}
