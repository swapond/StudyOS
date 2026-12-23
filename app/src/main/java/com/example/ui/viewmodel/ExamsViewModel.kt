package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.FocusSessionEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.data.repository.ScholarRepository
import com.example.domain.CriticalAlert
import com.example.domain.CriticalAlertEvaluator
import com.example.domain.ExamReadiness
import com.example.domain.ExamReadinessCalculator
import com.example.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExamCardModel(
    val exam: ExamEntity,
    val course: CourseEntity?,
    val readiness: ExamReadiness,
    val courseTopics: List<SyllabusTopicEntity>,
    val examTasks: List<TaskEntity> = emptyList(),
)

data class ExamsUiState(
    val courses: List<CourseEntity> = emptyList(),
    val topicsByCourse: Map<Long, List<SyllabusTopicEntity>> = emptyMap(),
    val upcomingExams: List<ExamCardModel> = emptyList(),
    val pastExams: List<ExamCardModel> = emptyList(),
    val criticalAlerts: List<CriticalAlert> = emptyList(),
)

@HiltViewModel
class ExamsViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    val uiState: StateFlow<ExamsUiState> = combine(
        repository.activeCourses,
        repository.exams,
        repository.syllabusTopics,
        repository.tasksWithSubtasks,
        repository.focusSessions,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val courses = arr[0] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val exams = arr[1] as List<ExamEntity>
        @Suppress("UNCHECKED_CAST")
        val topics = arr[2] as List<SyllabusTopicEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[3] as List<TaskWithSubtasks>
        @Suppress("UNCHECKED_CAST")
        val sessions = arr[4] as List<FocusSessionEntity>

        val courseMap = courses.associateBy { it.id }
        val topicsByCourse = topics.groupBy { it.courseId }
        val rawTasks = tasks.map { it.task }
        val todayEpoch = LocalDate.now().toEpochDay()

        val models = exams.map { exam ->
            val cTopics = topicsByCourse[exam.courseId].orEmpty()
            val linkedTasks = rawTasks.filter {
                it.examId == exam.id || (it.courseId == exam.courseId && it.taskType == TaskType.EXAM_REVISION && it.examId == null)
            }
            ExamCardModel(
                exam = exam,
                course = courseMap[exam.courseId],
                readiness = ExamReadinessCalculator.calculate(exam, cTopics, rawTasks, sessions, todayEpoch),
                courseTopics = ExamReadinessCalculator.resolveScopedTopics(exam, cTopics),
                examTasks = linkedTasks.sortedBy { it.dueDateEpochDay ?: Long.MAX_VALUE },
            )
        }

        val upcoming = models
            .filter { it.readiness.daysRemaining >= 0 }
            .sortedWith(compareBy<ExamCardModel> { it.exam.dateEpochDay }.thenBy { it.exam.startMinuteOfDay })
        val past = models
            .filter { it.readiness.daysRemaining < 0 }
            .sortedWith(compareByDescending<ExamCardModel> { it.exam.dateEpochDay }.thenByDescending { it.exam.startMinuteOfDay })

        ExamsUiState(
            courses = courses,
            topicsByCourse = topicsByCourse,
            upcomingExams = upcoming,
            pastExams = past,
            criticalAlerts = CriticalAlertEvaluator.evaluateExamAlerts(upcoming.map { it.exam }),
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ExamsUiState(),
        )

    fun saveExam(exam: ExamEntity) {
        if (exam.title.isBlank()) return
        viewModelScope.launch {
            val cleaned = exam.copy(title = exam.title.trim(), syllabusScope = exam.syllabusScope.trim())
            val id = repository.saveExam(cleaned)
            reminderScheduler.scheduleExamReminders(cleaned.copy(id = id))
        }
    }

    fun deleteExam(examId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelExamReminders(examId)
            repository.deleteExam(examId)
        }
    }

    fun previewStudyPlan(model: ExamCardModel): List<TaskEntity> {
        return ExamReadinessCalculator.generateStudyPlanTasks(
            exam = model.exam,
            courseCode = model.course?.code ?: "EXAM",
            courseTopics = model.courseTopics,
        )
    }

    fun commitStudyPlan(tasks: List<TaskEntity>) {
        viewModelScope.launch {
            repository.insertGeneratedStudyTasks(tasks)
        }
    }
}
