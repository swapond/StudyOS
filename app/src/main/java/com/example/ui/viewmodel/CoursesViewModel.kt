package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.SemesterEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceSummary
import com.example.domain.CourseGradeSummary
import com.example.domain.GradeCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CourseOverviewCardModel(
    val course: CourseEntity,
    val slots: List<ClassSlotEntity>,
    val attendance: AttendanceSummary,
    val pendingTasksCount: Int,
    val syllabusDoneCount: Int,
    val syllabusTotalCount: Int,
    val gradeSummary: CourseGradeSummary,
)

data class CoursesUiState(
    val semesters: List<SemesterEntity> = emptyList(),
    val activeSemester: SemesterEntity? = null,
    val courses: List<CourseOverviewCardModel> = emptyList(),
    val defaultAttendanceTarget: Int = 75,
)

data class CourseDetailUiState(
    val course: CourseEntity? = null,
    val slots: List<ClassSlotEntity> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val attendanceSummary: AttendanceSummary? = null,
    val syllabusTopics: List<SyllabusTopicEntity> = emptyList(),
    val tasks: List<TaskWithSubtasks> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val assessments: List<AssessmentItemEntity> = emptyList(),
    val gradeSummary: CourseGradeSummary? = null,
)

@HiltViewModel
class CoursesViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<CoursesUiState> = combine(
        repository.semesters,
        repository.activeCourses,
        repository.classSlots,
        repository.attendanceRecords,
        repository.tasksWithSubtasks,
        repository.syllabusTopics,
        repository.assessments,
        prefsRepo.preferencesFlow,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val semesters = arr[0] as List<SemesterEntity>
        @Suppress("UNCHECKED_CAST")
        val courses = arr[1] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val slots = arr[2] as List<ClassSlotEntity>
        @Suppress("UNCHECKED_CAST")
        val attendance = arr[3] as List<AttendanceRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[4] as List<TaskWithSubtasks>
        @Suppress("UNCHECKED_CAST")
        val syllabus = arr[5] as List<SyllabusTopicEntity>
        @Suppress("UNCHECKED_CAST")
        val assessments = arr[6] as List<AssessmentItemEntity>
        val prefs = arr[7] as com.example.data.preferences.UserPreferences

        val activeSem = semesters.firstOrNull { it.isActive } ?: semesters.firstOrNull()
        val slotsByCourse = slots.groupBy { it.courseId }
        val attByCourse = attendance.groupBy { it.courseId }
        val tasksByCourse = tasks.groupBy { it.task.courseId }
        val syllabusByCourse = syllabus.groupBy { it.courseId }
        val assessByCourse = assessments.groupBy { it.courseId }

        val models = courses.map { course ->
            val cAtt = attByCourse[course.id].orEmpty()
            val cTasks = tasksByCourse[course.id].orEmpty()
            val cSyl = syllabusByCourse[course.id].orEmpty()
            val cAssess = assessByCourse[course.id].orEmpty()
            CourseOverviewCardModel(
                course = course,
                slots = slotsByCourse[course.id].orEmpty(),
                attendance = AttendanceCalculator.calculate(cAtt, course.attendanceTargetPercent),
                pendingTasksCount = cTasks.count { it.task.status != TaskStatus.DONE },
                syllabusDoneCount = cSyl.count { it.isCompleted },
                syllabusTotalCount = cSyl.size,
                gradeSummary = GradeCalculator.calculateCourseGrade(course.id, cAssess),
            )
        }

        CoursesUiState(
            semesters = semesters,
            activeSemester = activeSem,
            courses = models,
            defaultAttendanceTarget = prefs.defaultAttendanceTarget,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoursesUiState(),
    )

    fun observeCourseDetail(courseId: Long): Flow<CourseDetailUiState> = combine(
        repository.observeCourse(courseId),
        repository.observeCourseSlots(courseId),
        repository.observeCourseAttendance(courseId),
        repository.observeCourseSyllabus(courseId),
        repository.observeCourseTasks(courseId),
        repository.observeCourseExams(courseId),
        repository.observeCourseAssessments(courseId),
    ) { arr ->
        val course = arr[0] as CourseEntity?
        @Suppress("UNCHECKED_CAST")
        val slots = arr[1] as List<ClassSlotEntity>
        @Suppress("UNCHECKED_CAST")
        val attendance = arr[2] as List<AttendanceRecordEntity>
        @Suppress("UNCHECKED_CAST")
        val syllabus = arr[3] as List<SyllabusTopicEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[4] as List<TaskWithSubtasks>
        @Suppress("UNCHECKED_CAST")
        val exams = arr[5] as List<ExamEntity>
        @Suppress("UNCHECKED_CAST")
        val assessments = arr[6] as List<AssessmentItemEntity>

        CourseDetailUiState(
            course = course,
            slots = slots,
            attendanceRecords = attendance,
            attendanceSummary = course?.let { AttendanceCalculator.calculate(attendance, it.attendanceTargetPercent) },
            syllabusTopics = syllabus,
            tasks = tasks,
            exams = exams,
            assessments = assessments,
            gradeSummary = course?.let { GradeCalculator.calculateCourseGrade(it.id, assessments) },
        )
    }

    fun createSemester(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val today = LocalDate.now()
            val id = repository.saveSemester(
                SemesterEntity(
                    name = name.trim(),
                    startDateEpochDay = today.toEpochDay(),
                    endDateEpochDay = today.plusWeeks(16).toEpochDay(),
                    isActive = true,
                ),
            )
            repository.setActiveSemester(id)
        }
    }

    fun saveCourse(
        existingId: Long = 0L,
        code: String,
        name: String,
        instructor: String,
        room: String,
        credits: Float,
        colorKey: String,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) {
        if (code.isBlank() || name.isBlank()) return
        viewModelScope.launch {
            var semId = repository.activeSemester.first()?.id
            if (semId == null) {
                val today = LocalDate.now()
                semId = repository.saveSemester(
                    SemesterEntity(
                        name = "Current Semester",
                        startDateEpochDay = today.toEpochDay(),
                        endDateEpochDay = today.plusWeeks(16).toEpochDay(),
                        isActive = true,
                    ),
                )
            }
            repository.saveCourseWithSlots(
                CourseEntity(
                    id = existingId,
                    semesterId = semId,
                    code = code.trim().uppercase(),
                    name = name.trim(),
                    instructor = instructor.trim(),
                    room = room.trim(),
                    credits = credits.coerceIn(0.5f, 12f),
                    colorKey = colorKey,
                    attendanceTargetPercent = attendanceTargetPercent.coerceIn(50, 95),
                ),
                slots,
            )
        }
    }

    fun deleteCourse(courseId: Long) {
        viewModelScope.launch { repository.deleteCourse(courseId) }
    }

    fun logAttendance(courseId: Long, status: AttendanceStatus, dateEpochDay: Long = LocalDate.now().toEpochDay(), note: String = "") {
        viewModelScope.launch {
            repository.logAttendance(courseId, dateEpochDay, null, status, note)
        }
    }

    fun deleteAttendance(recordId: Long) {
        viewModelScope.launch { repository.deleteAttendance(recordId) }
    }

    fun addSyllabusTopic(courseId: Long, moduleName: String, title: String, estimatedMinutes: Int, sortOrder: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveSyllabusTopic(
                SyllabusTopicEntity(
                    courseId = courseId,
                    moduleName = moduleName.trim().ifBlank { "General Module" },
                    title = title.trim(),
                    sortOrder = sortOrder,
                    estimatedMinutes = estimatedMinutes.coerceIn(15, 240),
                ),
            )
        }
    }

    fun cycleTopicMastery(topic: SyllabusTopicEntity) {
        viewModelScope.launch { repository.cycleTopicMastery(topic) }
    }

    fun toggleTopicCompleted(topic: SyllabusTopicEntity) {
        viewModelScope.launch { repository.toggleTopicCompleted(topic) }
    }

    fun deleteSyllabusTopic(topicId: Long) {
        viewModelScope.launch { repository.deleteSyllabusTopic(topicId) }
    }

    fun scheduleStudyTaskForTopic(course: CourseEntity, topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            repository.saveTask(
                TaskEntity(
                    title = "${course.code} · Study: ${topic.title}",
                    notes = "Syllabus module: ${topic.moduleName}",
                    courseId = course.id,
                    syllabusTopicId = topic.id,
                    dueDateEpochDay = LocalDate.now().plusDays(1).toEpochDay(),
                    priority = TaskPriority.MEDIUM,
                    isImportant = true,
                    taskType = TaskType.EXAM_REVISION,
                    estimatedMinutes = topic.estimatedMinutes,
                ),
            )
        }
    }

    fun saveAssessment(item: AssessmentItemEntity) {
        if (item.title.isBlank()) return
        viewModelScope.launch { repository.saveAssessment(item) }
    }

    fun deleteAssessment(id: Long) {
        viewModelScope.launch { repository.deleteAssessment(id) }
    }
}
