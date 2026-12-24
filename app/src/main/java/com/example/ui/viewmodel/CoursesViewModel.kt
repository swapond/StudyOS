package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SemesterEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.data.preferences.GradingScale
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceSummary
import com.example.domain.CourseAlertInput
import com.example.domain.CourseGradeSummary
import com.example.domain.CourseStudyIntelligence
import com.example.domain.CriticalAlert
import com.example.domain.CriticalAlertEvaluator
import com.example.domain.GradeCalculator
import com.example.domain.deduplicateExactClassSlots
import com.example.domain.findNextClassLabel
import com.example.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CourseOverviewCardModel(
    val course: CourseEntity,
    val slots: List<ClassSlotEntity>,
    val nextClassLabel: String?,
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
    val allCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>> = emptyList(),
    val defaultMinimumAttendance: Int = 60,
    val defaultAttendanceTarget: Int = 75,
    val criticalAlerts: List<CriticalAlert> = emptyList(),
)

data class CourseDetailUiState(
    val course: CourseEntity? = null,
    val slots: List<ClassSlotEntity> = emptyList(),
    val otherCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>> = emptyList(),
    val attendanceRecords: List<AttendanceRecordEntity> = emptyList(),
    val attendanceSummary: AttendanceSummary? = null,
    val syllabusTopics: List<SyllabusTopicEntity> = emptyList(),
    val tasks: List<TaskWithSubtasks> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val assessments: List<AssessmentItemEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val totalFocusMinutes: Int = 0,
    val recommendedNextTopic: SyllabusTopicEntity? = null,
    val gradeSummary: CourseGradeSummary? = null,
    val gradingScale: GradingScale = GradingScale.GPA_4_0,
    val defaultMinimumAttendance: Int = 60,
    val defaultAttendanceTarget: Int = 75,
)

@HiltViewModel
class CoursesViewModel @Inject constructor(
    private val repository: ScholarRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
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
        val uniqueSlots = deduplicateExactClassSlots(slots)
        val slotsByCourse = uniqueSlots.groupBy { it.courseId }
        val courseById = courses.associateBy { it.id }
        val attByCourse = attendance.groupBy { it.courseId }
        val tasksByCourse = tasks.groupBy { it.task.courseId }
        val syllabusByCourse = syllabus.groupBy { it.courseId }
        val assessByCourse = assessments.groupBy { it.courseId }
        val now = LocalDateTime.now()

        val semesterCourses = if (activeSem != null) {
            courses.filter { it.semesterId == activeSem.id }.ifEmpty { courses }
        } else {
            courses
        }

        val models = semesterCourses.map { course ->
            val cSlots = slotsByCourse[course.id].orEmpty()
            val cAtt = attByCourse[course.id].orEmpty()
            val cTasks = tasksByCourse[course.id].orEmpty()
            val cSyl = syllabusByCourse[course.id].orEmpty()
            val cAssess = assessByCourse[course.id].orEmpty()
            CourseOverviewCardModel(
                course = course,
                slots = cSlots,
                nextClassLabel = findNextClassLabel(cSlots, now),
                attendance = AttendanceCalculator.calculate(
                    records = cAtt,
                    targetPercent = course.attendanceTargetPercent,
                    minimumPercent = course.attendanceMinimumPercent.coerceIn(30, course.attendanceTargetPercent),
                ),
                pendingTasksCount = cTasks.count { it.task.status != TaskStatus.DONE },
                syllabusDoneCount = cSyl.count { it.isCompleted },
                syllabusTotalCount = cSyl.size,
                gradeSummary = GradeCalculator.calculateCourseGrade(course.id, cAssess),
            )
        }

        val allPairs = uniqueSlots.mapNotNull { slot ->
            val owner = courseById[slot.courseId] ?: return@mapNotNull null
            owner to slot
        }

        val criticalAlerts = CriticalAlertEvaluator.evaluate(
            models.map {
                CourseAlertInput(
                    course = it.course,
                    attendance = it.attendance,
                    gradeSummary = it.gradeSummary,
                )
            },
        )

        CoursesUiState(
            semesters = semesters,
            activeSemester = activeSem,
            courses = models,
            allCourseSlots = allPairs,
            defaultMinimumAttendance = prefs.defaultMinimumAttendance,
            defaultAttendanceTarget = prefs.defaultAttendanceTarget,
            criticalAlerts = criticalAlerts,
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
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
        repository.activeCourses,
        repository.classSlots,
        repository.observeCourseFocusSessions(courseId),
        repository.semesters,
        prefsRepo.preferencesFlow,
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
        @Suppress("UNCHECKED_CAST")
        val allCourses = arr[7] as List<CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val allSlots = arr[8] as List<ClassSlotEntity>
        @Suppress("UNCHECKED_CAST")
        val focusSessions = arr[9] as List<FocusSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val semesters = arr[10] as List<SemesterEntity>
        val prefs = arr[11] as com.example.data.preferences.UserPreferences

        val uniqueCourseSlots = deduplicateExactClassSlots(slots)
        val courseMap = allCourses.associateBy { it.id }
        val otherSlots = deduplicateExactClassSlots(allSlots)
            .filter { it.courseId != courseId }
            .mapNotNull { s -> courseMap[s.courseId]?.let { it to s } }

        val todayEpoch = LocalDate.now().toEpochDay()
        val courseSemesterStart = course?.let { c ->
            semesters.firstOrNull { it.id == c.semesterId }?.startDateEpochDay
        }
        val unmarkedCount = CourseStudyIntelligence.estimateUnmarkedOccurrences(
            startEpochDay = courseSemesterStart,
            todayEpochDay = todayEpoch,
            slots = uniqueCourseSlots,
            records = attendance,
        )

        CourseDetailUiState(
            course = course,
            slots = uniqueCourseSlots,
            otherCourseSlots = otherSlots,
            attendanceRecords = attendance,
            attendanceSummary = course?.let {
                AttendanceCalculator.calculate(
                    records = attendance,
                    targetPercent = it.attendanceTargetPercent,
                    minimumPercent = it.attendanceMinimumPercent.coerceIn(30, it.attendanceTargetPercent),
                    unmarkedCount = unmarkedCount,
                )
            },
            syllabusTopics = syllabus,
            tasks = tasks,
            exams = exams,
            assessments = assessments,
            focusSessions = focusSessions,
            totalFocusMinutes = focusSessions.sumOf { it.durationMinutes },
            recommendedNextTopic = CourseStudyIntelligence.recommendNextTopic(syllabus, exams, todayEpoch),
            gradeSummary = course?.let { GradeCalculator.calculateCourseGrade(it.id, assessments) },
            gradingScale = prefs.gradingScale,
            defaultMinimumAttendance = prefs.defaultMinimumAttendance,
            defaultAttendanceTarget = prefs.defaultAttendanceTarget,
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    fun setActiveSemester(semesterId: Long) {
        viewModelScope.launch { repository.setActiveSemester(semesterId) }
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
        existing: CourseEntity? = null,
        code: String,
        name: String,
        credits: Float,
        colorKey: String,
        attendanceMinimumPercent: Int,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) {
        if (code.isBlank() || name.isBlank()) return
        val minPct = attendanceMinimumPercent.coerceIn(30, 95)
        val targetPct = attendanceTargetPercent.coerceIn(minPct, 99)
        viewModelScope.launch {
            var semId = existing?.semesterId ?: repository.activeSemester.first()?.id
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
            val entity = (existing ?: CourseEntity(semesterId = semId, code = "", name = "")).copy(
                semesterId = semId,
                code = code.trim().uppercase(),
                name = name.trim(),
                credits = credits.coerceIn(0.5f, 12f),
                colorKey = colorKey,
                attendanceMinimumPercent = minPct,
                attendanceTargetPercent = targetPct,
            )
            val previousSlotIds = existing?.id?.takeIf { it > 0L }?.let { courseId ->
                repository.observeCourseSlots(courseId).first().map { it.id }.toSet()
            }.orEmpty()
            val keptSlotIds = slots.mapNotNull { it.id.takeIf { id -> id > 0L } }.toSet()
            val removedSlotIds = previousSlotIds - keptSlotIds
            if (removedSlotIds.isNotEmpty()) {
                reminderScheduler.cancelRemovedSlotReminders(removedSlotIds)
            }
            repository.saveCourseWithSlots(entity, slots)
            reminderScheduler.rescheduleAll()
        }
    }

    fun deleteCourse(courseId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelCourseReminders(courseId)
            repository.deleteCourse(courseId)
            reminderScheduler.rescheduleAll()
        }
    }

    fun logAttendance(
        courseId: Long,
        status: AttendanceStatus,
        dateEpochDay: Long = LocalDate.now().toEpochDay(),
        slotId: Long? = null,
        note: String = "",
    ) {
        viewModelScope.launch {
            repository.logAttendance(courseId, dateEpochDay, slotId, status, note)
            reminderScheduler.maybeNotifyCriticalAttendance(courseId)
        }
    }

    fun updateAttendanceRecord(record: AttendanceRecordEntity) {
        viewModelScope.launch {
            repository.restoreAttendanceRecord(record)
            reminderScheduler.maybeNotifyCriticalAttendance(record.courseId)
        }
    }

    fun bulkRecordAttendance(
        courseId: Long,
        occurrences: List<Pair<Long, Long?>>,
        status: AttendanceStatus,
        overwriteExisting: Boolean = false,
    ) {
        viewModelScope.launch {
            occurrences.groupBy { it.second }.forEach { (slotId, items) ->
                repository.logAttendanceBulk(
                    courseId = courseId,
                    dateEpochDays = items.map { it.first },
                    slotId = slotId,
                    status = status,
                    overwriteExisting = overwriteExisting,
                )
            }
            reminderScheduler.maybeNotifyCriticalAttendance(courseId)
        }
    }

    fun restoreAttendanceRecord(record: AttendanceRecordEntity) {
        viewModelScope.launch {
            repository.restoreAttendanceRecord(record)
            reminderScheduler.maybeNotifyCriticalAttendance(record.courseId)
        }
    }

    fun deleteAttendance(recordId: Long) {
        viewModelScope.launch {
            repository.deleteAttendance(recordId)
        }
    }

    fun addSyllabusTopic(
        courseId: Long,
        moduleName: String,
        title: String,
        estimatedMinutes: Int,
        sortOrder: Int,
        nextRevisionEpochDay: Long? = null,
        linkedExamId: Long? = null,
        notes: String = "",
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveSyllabusTopic(
                SyllabusTopicEntity(
                    courseId = courseId,
                    moduleName = moduleName.trim().ifBlank { "General Module" },
                    title = title.trim(),
                    sortOrder = sortOrder,
                    estimatedMinutes = estimatedMinutes.coerceIn(10, 360),
                    nextRevisionEpochDay = nextRevisionEpochDay,
                    linkedExamId = linkedExamId,
                    notes = notes.trim(),
                ),
            )
        }
    }

    fun saveSyllabusTopic(topic: SyllabusTopicEntity) {
        if (topic.title.isBlank()) return
        viewModelScope.launch {
            repository.saveSyllabusTopic(
                topic.copy(
                    moduleName = topic.moduleName.trim().ifBlank { "General Module" },
                    title = topic.title.trim(),
                    estimatedMinutes = topic.estimatedMinutes.coerceIn(10, 360),
                ),
            )
        }
    }

    fun bulkAddSyllabusTopics(
        courseId: Long,
        moduleName: String,
        rawText: String,
        defaultMinutes: Int,
        startOrder: Int,
    ) {
        val titles = CourseStudyIntelligence.parseBulkTopicLines(rawText)
        if (titles.isEmpty()) return
        val cleanModule = moduleName.trim().ifBlank { "General Module" }
        val safeMins = defaultMinutes.coerceIn(10, 360)
        viewModelScope.launch {
            repository.bulkSaveSyllabusTopics(
                titles.mapIndexed { idx, t ->
                    SyllabusTopicEntity(
                        courseId = courseId,
                        moduleName = cleanModule,
                        title = t,
                        sortOrder = startOrder + idx,
                        estimatedMinutes = safeMins,
                    )
                },
            )
        }
    }

    fun setTopicMastery(topic: SyllabusTopicEntity, mastery: MasteryLevel) {
        viewModelScope.launch { repository.setTopicMastery(topic, mastery) }
    }

    fun cycleTopicMastery(topic: SyllabusTopicEntity) {
        viewModelScope.launch { repository.cycleTopicMastery(topic) }
    }

    fun toggleTopicCompleted(topic: SyllabusTopicEntity) {
        viewModelScope.launch { repository.toggleTopicCompleted(topic) }
    }

    fun moveTopicWithinModule(moduleTopics: List<SyllabusTopicEntity>, fromIndex: Int, delta: Int) {
        val toIndex = fromIndex + delta
        if (fromIndex !in moduleTopics.indices || toIndex !in moduleTopics.indices) return
        val reordered = moduleTopics.toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)
        val sortedOrders = moduleTopics.map { it.sortOrder }.sorted()
        val updated = reordered.mapIndexed { idx, t ->
            t.copy(sortOrder = sortedOrders.getOrElse(idx) { idx })
        }
        viewModelScope.launch { repository.updateSyllabusTopicsOrder(updated) }
    }

    fun deleteSyllabusTopic(topicId: Long) {
        viewModelScope.launch { repository.deleteSyllabusTopic(topicId) }
    }

    fun scheduleStudyTaskForTopic(
        course: CourseEntity,
        topic: SyllabusTopicEntity,
        dueDateEpochDay: Long = LocalDate.now().plusDays(1).toEpochDay(),
    ) {
        viewModelScope.launch {
            repository.saveSyllabusTopic(topic.copy(nextRevisionEpochDay = dueDateEpochDay))
            repository.saveTask(
                TaskEntity(
                    title = "Revise: ${topic.title}",
                    notes = "Syllabus module: ${topic.moduleName}",
                    courseId = course.id,
                    examId = topic.linkedExamId,
                    syllabusTopicId = topic.id,
                    dueDateEpochDay = dueDateEpochDay,
                    priority = when (topic.masteryLevel) {
                        MasteryLevel.NOT_STARTED, MasteryLevel.NEEDS_REVIEW -> TaskPriority.HIGH
                        MasteryLevel.LEARNING, MasteryLevel.FAMILIAR -> TaskPriority.MEDIUM
                        MasteryLevel.MASTERED -> TaskPriority.LOW
                    },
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

    fun linkExamToGrade(courseId: Long, exam: ExamEntity) {
        viewModelScope.launch {
            repository.linkExamToAssessment(courseId, exam)
        }
    }

    fun deleteAssessment(id: Long) {
        viewModelScope.launch { repository.deleteAssessment(id) }
    }
}
