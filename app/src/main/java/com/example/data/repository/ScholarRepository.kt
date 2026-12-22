package com.example.data.repository

import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.RecurrenceRule
import com.example.data.local.ScholarDao
import com.example.data.local.SemesterEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class ScholarRepository @Inject constructor(
    private val dao: ScholarDao,
    private val seeder: SampleSemesterSeeder,
) {
    val semesters: Flow<List<SemesterEntity>> = dao.observeSemesters()
    val activeSemester: Flow<SemesterEntity?> = dao.observeActiveSemester()
    val activeCourses: Flow<List<CourseEntity>> = dao.observeAllActiveCourses()
    val allCourses: Flow<List<CourseEntity>> = dao.observeAllCourses()
    val classSlots: Flow<List<ClassSlotEntity>> = dao.observeAllClassSlots()
    val attendanceRecords: Flow<List<AttendanceRecordEntity>> = dao.observeAllAttendance()
    val tasksWithSubtasks: Flow<List<TaskWithSubtasks>> = dao.observeAllTasksWithSubtasks()
    val syllabusTopics: Flow<List<SyllabusTopicEntity>> = dao.observeAllSyllabusTopics()
    val exams: Flow<List<ExamEntity>> = dao.observeAllExams()
    val assessments: Flow<List<AssessmentItemEntity>> = dao.observeAllAssessments()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeAllFocusSessions()

    fun observeCourse(courseId: Long): Flow<CourseEntity?> = dao.observeCourseById(courseId)
    fun observeCourseSlots(courseId: Long): Flow<List<ClassSlotEntity>> = dao.observeSlotsForCourse(courseId)
    fun observeCourseAttendance(courseId: Long): Flow<List<AttendanceRecordEntity>> = dao.observeAttendanceForCourse(courseId)
    fun observeCourseTasks(courseId: Long): Flow<List<TaskWithSubtasks>> = dao.observeCourseTasksWithSubtasks(courseId)
    fun observeCourseSyllabus(courseId: Long): Flow<List<SyllabusTopicEntity>> = dao.observeSyllabusForCourse(courseId)
    fun observeCourseExams(courseId: Long): Flow<List<ExamEntity>> = dao.observeExamsForCourse(courseId)
    fun observeCourseAssessments(courseId: Long): Flow<List<AssessmentItemEntity>> = dao.observeAssessmentsForCourse(courseId)

    // Semester actions
    suspend fun saveSemester(semester: SemesterEntity): Long = dao.insertSemester(semester)
    suspend fun setActiveSemester(semesterId: Long) = dao.setActiveSemester(semesterId)
    suspend fun deleteSemester(semesterId: Long) = dao.deleteSemester(semesterId)

    // Course & Class Slot actions
    suspend fun saveCourseWithSlots(course: CourseEntity, slots: List<ClassSlotEntity>): Long {
        val courseId = dao.insertCourse(course)
        if (course.id > 0L) {
            dao.deleteSlotsForCourse(courseId)
        }
        if (slots.isNotEmpty()) {
            dao.insertClassSlots(slots.map { it.copy(id = 0, courseId = courseId) })
        }
        return courseId
    }

    suspend fun deleteCourse(courseId: Long) = dao.deleteCourse(courseId)

    // Attendance actions
    suspend fun logAttendance(
        courseId: Long,
        dateEpochDay: Long,
        slotId: Long?,
        status: AttendanceStatus,
        note: String = "",
    ) {
        val existing = dao.findAttendanceRecord(courseId, dateEpochDay, slotId)
        dao.insertAttendance(
            AttendanceRecordEntity(
                id = existing?.id ?: 0L,
                courseId = courseId,
                dateEpochDay = dateEpochDay,
                slotId = slotId,
                status = status,
                note = note,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteAttendance(recordId: Long) = dao.deleteAttendance(recordId)

    // Task actions
    suspend fun saveTask(task: TaskEntity, subtaskTitles: List<String>? = null): Long {
        val taskId = dao.insertTask(task)
        if (subtaskTitles != null) {
            if (task.id > 0L) dao.deleteSubtasksForTask(taskId)
            val cleaned = subtaskTitles.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleaned.isNotEmpty()) {
                dao.insertSubtasks(
                    cleaned.mapIndexed { idx, title ->
                        SubtaskEntity(taskId = taskId, title = title, sortOrder = idx)
                    },
                )
            }
        }
        return taskId
    }

    suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity {
        val now = System.currentTimeMillis()
        val isNowDone = task.status != TaskStatus.DONE
        val updated = task.copy(
            status = if (isNowDone) TaskStatus.DONE else TaskStatus.TODO,
            completedAtMillis = if (isNowDone) now else null,
        )
        dao.updateTask(updated)

        // Generate next recurrence occurrence when completing a recurring task
        if (isNowDone && task.recurrence != RecurrenceRule.NONE && task.dueDateEpochDay != null) {
            val deltaDays = when (task.recurrence) {
                RecurrenceRule.DAILY -> 1L
                RecurrenceRule.WEEKLY -> 7L
                RecurrenceRule.BIWEEKLY -> 14L
                RecurrenceRule.NONE -> 0L
            }
            if (deltaDays > 0L) {
                dao.insertTask(
                    task.copy(
                        id = 0,
                        status = TaskStatus.TODO,
                        dueDateEpochDay = task.dueDateEpochDay + deltaDays,
                        completedAtMillis = null,
                        createdAtMillis = now,
                    ),
                )
            }
        }
        return updated
    }

    suspend fun updateTaskStatus(task: TaskEntity, newStatus: TaskStatus) {
        val updated = task.copy(
            status = newStatus,
            completedAtMillis = if (newStatus == TaskStatus.DONE) System.currentTimeMillis() else null,
        )
        dao.updateTask(updated)
    }

    suspend fun updateTaskEisenhower(task: TaskEntity, important: Boolean, urgent: Boolean) {
        dao.updateTask(task.copy(isImportant = important, isUrgent = urgent))
    }

    suspend fun snoozeTaskToDate(task: TaskEntity, newEpochDay: Long) {
        dao.updateTask(task.copy(dueDateEpochDay = newEpochDay))
    }

    suspend fun deleteTask(taskId: Long) = dao.deleteTask(taskId)

    suspend fun addSubtask(taskId: Long, title: String, sortOrder: Int) {
        if (title.isBlank()) return
        dao.insertSubtask(SubtaskEntity(taskId = taskId, title = title.trim(), sortOrder = sortOrder))
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        dao.updateSubtask(subtask.copy(isCompleted = !subtask.isCompleted))
    }

    suspend fun deleteSubtask(subtaskId: Long) = dao.deleteSubtask(subtaskId)

    // Syllabus actions
    suspend fun saveSyllabusTopic(topic: SyllabusTopicEntity): Long = dao.insertSyllabusTopic(topic)

    suspend fun cycleTopicMastery(topic: SyllabusTopicEntity) {
        val next = when (topic.masteryLevel) {
            MasteryLevel.NOT_STARTED -> MasteryLevel.NEEDS_REVIEW
            MasteryLevel.NEEDS_REVIEW -> MasteryLevel.FAMILIAR
            MasteryLevel.FAMILIAR -> MasteryLevel.MASTERED
            MasteryLevel.MASTERED -> MasteryLevel.NOT_STARTED
        }
        dao.updateSyllabusTopic(
            topic.copy(
                masteryLevel = next,
                isCompleted = next == MasteryLevel.MASTERED || next == MasteryLevel.FAMILIAR,
            ),
        )
    }

    suspend fun toggleTopicCompleted(topic: SyllabusTopicEntity) {
        val nextDone = !topic.isCompleted
        dao.updateSyllabusTopic(
            topic.copy(
                isCompleted = nextDone,
                masteryLevel = if (nextDone) MasteryLevel.MASTERED else MasteryLevel.NEEDS_REVIEW,
            ),
        )
    }

    suspend fun deleteSyllabusTopic(id: Long) = dao.deleteSyllabusTopic(id)

    // Exams & Assessments
    suspend fun saveExam(exam: ExamEntity): Long = dao.insertExam(exam)
    suspend fun deleteExam(id: Long) = dao.deleteExam(id)
    suspend fun saveAssessment(item: AssessmentItemEntity): Long = dao.insertAssessment(item)
    suspend fun deleteAssessment(id: Long) = dao.deleteAssessment(id)

    // Focus sessions
    suspend fun logFocusSession(
        courseId: Long?,
        taskId: Long?,
        durationMinutes: Int,
        mode: FocusMode,
        startedAtMillis: Long,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        return dao.insertFocusSession(
            FocusSessionEntity(
                courseId = courseId,
                taskId = taskId,
                durationMinutes = durationMinutes.coerceAtLeast(1),
                mode = mode,
                startedAtMillis = startedAtMillis,
                completedAtMillis = completedAtMillis,
            ),
        )
    }

    // Sample data & Backup
    suspend fun loadSampleSemester() = seeder.loadSampleSemester()

    suspend fun clearAllData() = dao.clearAllData()

    suspend fun exportBackupJson(): String {
        val payload = ScholarBackupPayload(
            semesters = dao.getAllSemestersSnapshot(),
            courses = dao.getAllCoursesSnapshot(),
            classSlots = dao.getAllClassSlotsSnapshot(),
            attendance = dao.getAllAttendanceSnapshot(),
            tasks = dao.getAllTasksSnapshot(),
            subtasks = dao.getAllSubtasksSnapshot(),
            syllabusTopics = dao.getAllSyllabusSnapshot(),
            exams = dao.getAllExamsSnapshot(),
            assessments = dao.getAllAssessmentsSnapshot(),
            focusSessions = dao.getAllFocusSessionsSnapshot(),
        )
        return BackupSerializer.encode(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Unit> {
        return BackupSerializer.decode(rawJson).map { payload ->
            dao.restoreSnapshot(
                semesters = payload.semesters,
                courses = payload.courses,
                classSlots = payload.classSlots,
                attendance = payload.attendance,
                tasks = payload.tasks,
                subtasks = payload.subtasks,
                syllabusTopics = payload.syllabusTopics,
                exams = payload.exams,
                assessments = payload.assessments,
                focusSessions = payload.focusSessions,
            )
        }
    }

    suspend fun insertGeneratedStudyTasks(tasks: List<TaskEntity>) {
        if (tasks.isNotEmpty()) dao.insertTasks(tasks)
    }
}
