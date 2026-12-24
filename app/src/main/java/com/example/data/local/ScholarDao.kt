package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScholarDao {

    // Semesters
    @Query("SELECT * FROM semesters ORDER BY isActive DESC, startDateEpochDay DESC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    fun observeActiveSemester(): Flow<SemesterEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemester(semester: SemesterEntity): Long

    @Update
    suspend fun updateSemester(semester: SemesterEntity)

    @Query("UPDATE semesters SET isActive = CASE WHEN id = :semesterId THEN 1 ELSE 0 END")
    suspend fun setActiveSemester(semesterId: Long)

    @Query("DELETE FROM semesters WHERE id = :id")
    suspend fun deleteSemester(id: Long)

    // Courses
    @Query("SELECT * FROM courses WHERE isArchived = 0 ORDER BY code ASC")
    fun observeAllActiveCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY code ASC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    fun observeCourseById(courseId: Long): Flow<CourseEntity?>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    suspend fun getCourseById(courseId: Long): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity): Long

    @Update
    suspend fun updateCourse(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourse(id: Long)

    // Class Slots
    @Query("SELECT * FROM class_slots ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
    fun observeAllClassSlots(): Flow<List<ClassSlotEntity>>

    @Query("SELECT * FROM class_slots WHERE courseId = :courseId ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
    fun observeSlotsForCourse(courseId: Long): Flow<List<ClassSlotEntity>>

    @Query("SELECT * FROM class_slots WHERE courseId = :courseId ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
    suspend fun getSlotsForCourseSnapshot(courseId: Long): List<ClassSlotEntity>

    @Query("SELECT * FROM class_slots WHERE id = :slotId LIMIT 1")
    suspend fun getClassSlotById(slotId: Long): ClassSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassSlot(slot: ClassSlotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClassSlots(slots: List<ClassSlotEntity>)

    @Query("DELETE FROM class_slots WHERE id = :id")
    suspend fun deleteClassSlot(id: Long)

    @Query("DELETE FROM class_slots WHERE courseId = :courseId")
    suspend fun deleteSlotsForCourse(courseId: Long)

    // Attendance
    @Query("SELECT * FROM attendance_records ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    fun observeAllAttendance(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE courseId = :courseId ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    fun observeAttendanceForCourse(courseId: Long): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE courseId = :courseId ORDER BY dateEpochDay DESC, updatedAtMillis DESC")
    suspend fun getAttendanceForCourseSnapshot(courseId: Long): List<AttendanceRecordEntity>

    @Query(
        """
        SELECT * FROM attendance_records
        WHERE courseId = :courseId
          AND dateEpochDay = :dateEpochDay
          AND ((:slotId IS NULL AND slotId IS NULL) OR slotId = :slotId)
        LIMIT 1
        """,
    )
    suspend fun findAttendanceRecord(courseId: Long, dateEpochDay: Long, slotId: Long?): AttendanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(record: AttendanceRecordEntity): Long

    @Query("DELETE FROM attendance_records WHERE id = :id")
    suspend fun deleteAttendance(id: Long)

    // Tasks & Subtasks
    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        ORDER BY
            CASE WHEN status = 'DONE' THEN 1 ELSE 0 END ASC,
            CASE WHEN dueDateEpochDay IS NULL THEN 1 ELSE 0 END ASC,
            dueDateEpochDay ASC,
            CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 WHEN 'LOW' THEN 1 ELSE 0 END DESC,
            createdAtMillis DESC
        """,
    )
    fun observeAllTasksWithSubtasks(): Flow<List<TaskWithSubtasks>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE courseId = :courseId
        ORDER BY
            CASE WHEN status = 'DONE' THEN 1 ELSE 0 END ASC,
            CASE WHEN dueDateEpochDay IS NULL THEN 1 ELSE 0 END ASC,
            dueDateEpochDay ASC,
            CASE priority WHEN 'HIGH' THEN 3 WHEN 'MEDIUM' THEN 2 WHEN 'LOW' THEN 1 ELSE 0 END DESC,
            createdAtMillis DESC
        """,
    )
    fun observeCourseTasksWithSubtasks(courseId: Long): Flow<List<TaskWithSubtasks>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtask(subtask: SubtaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun updateSubtask(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId")
    suspend fun deleteSubtask(subtaskId: Long)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubtasksForTask(taskId: Long)

    // Syllabus Topics
    @Query("SELECT * FROM syllabus_topics ORDER BY courseId ASC, sortOrder ASC, id ASC")
    fun observeAllSyllabusTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics WHERE courseId = :courseId ORDER BY sortOrder ASC, id ASC")
    fun observeSyllabusForCourse(courseId: Long): Flow<List<SyllabusTopicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyllabusTopic(topic: SyllabusTopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyllabusTopics(topics: List<SyllabusTopicEntity>)

    @Update
    suspend fun updateSyllabusTopic(topic: SyllabusTopicEntity)

    @Query("SELECT * FROM syllabus_topics WHERE id = :id LIMIT 1")
    suspend fun getSyllabusTopicById(id: Long): SyllabusTopicEntity?

    @Query("DELETE FROM syllabus_topics WHERE id = :id")
    suspend fun deleteSyllabusTopic(id: Long)

    // Exams
    @Query("SELECT * FROM exams ORDER BY dateEpochDay ASC, startMinuteOfDay ASC")
    fun observeAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE courseId = :courseId ORDER BY dateEpochDay ASC, startMinuteOfDay ASC")
    fun observeExamsForCourse(courseId: Long): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE courseId = :courseId")
    suspend fun getExamsForCourseSnapshot(courseId: Long): List<ExamEntity>

    @Query("SELECT * FROM exams WHERE id = :examId LIMIT 1")
    suspend fun getExamById(examId: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExam(id: Long)

    // Assessments
    @Query("SELECT * FROM assessments ORDER BY courseId ASC, id ASC")
    fun observeAllAssessments(): Flow<List<AssessmentItemEntity>>

    @Query("SELECT * FROM assessments WHERE courseId = :courseId ORDER BY id ASC")
    fun observeAssessmentsForCourse(courseId: Long): Flow<List<AssessmentItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessment(item: AssessmentItemEntity): Long

    @Update
    suspend fun updateAssessment(item: AssessmentItemEntity)

    @Query("DELETE FROM assessments WHERE id = :id")
    suspend fun deleteAssessment(id: Long)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeAllFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE courseId = :courseId ORDER BY completedAtMillis DESC")
    fun observeFocusSessionsForCourse(courseId: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE startedAtMillis = :startedAtMillis LIMIT 1")
    suspend fun findFocusSessionByStart(startedAtMillis: Long): FocusSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteFocusSession(id: Long)

    // Snapshot & Bulk Restore
    @Query("SELECT * FROM semesters")
    suspend fun getAllSemestersSnapshot(): List<SemesterEntity>

    @Query("SELECT * FROM courses")
    suspend fun getAllCoursesSnapshot(): List<CourseEntity>

    @Query("SELECT * FROM class_slots")
    suspend fun getAllClassSlotsSnapshot(): List<ClassSlotEntity>

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceSnapshot(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM subtasks")
    suspend fun getAllSubtasksSnapshot(): List<SubtaskEntity>

    @Query("SELECT * FROM syllabus_topics")
    suspend fun getAllSyllabusSnapshot(): List<SyllabusTopicEntity>

    @Query("SELECT * FROM exams")
    suspend fun getAllExamsSnapshot(): List<ExamEntity>

    @Query("SELECT * FROM assessments")
    suspend fun getAllAssessmentsSnapshot(): List<AssessmentItemEntity>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllFocusSessionsSnapshot(): List<FocusSessionEntity>

    @Query("DELETE FROM focus_sessions")
    suspend fun clearFocusSessions()

    @Query("DELETE FROM subtasks")
    suspend fun clearSubtasks()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM assessments")
    suspend fun clearAssessments()

    @Query("DELETE FROM exams")
    suspend fun clearExams()

    @Query("DELETE FROM syllabus_topics")
    suspend fun clearSyllabusTopics()

    @Query("DELETE FROM attendance_records")
    suspend fun clearAttendance()

    @Query("DELETE FROM class_slots")
    suspend fun clearClassSlots()

    @Query("DELETE FROM courses")
    suspend fun clearCourses()

    @Query("DELETE FROM semesters")
    suspend fun clearSemesters()

    @Transaction
    suspend fun clearAllData() {
        clearFocusSessions()
        clearSubtasks()
        clearTasks()
        clearAssessments()
        clearExams()
        clearSyllabusTopics()
        clearAttendance()
        clearClassSlots()
        clearCourses()
        clearSemesters()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesters(items: List<SemesterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(items: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceList(items: List<AttendanceRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(items: List<ExamEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssessments(items: List<AssessmentItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSessions(items: List<FocusSessionEntity>)

    @Transaction
    suspend fun restoreSnapshot(
        semesters: List<SemesterEntity>,
        courses: List<CourseEntity>,
        classSlots: List<ClassSlotEntity>,
        attendance: List<AttendanceRecordEntity>,
        tasks: List<TaskEntity>,
        subtasks: List<SubtaskEntity>,
        syllabusTopics: List<SyllabusTopicEntity>,
        exams: List<ExamEntity>,
        assessments: List<AssessmentItemEntity>,
        focusSessions: List<FocusSessionEntity>,
    ) {
        clearAllData()
        insertSemesters(semesters)
        insertCourses(courses)
        insertClassSlots(classSlots)
        insertAttendanceList(attendance)
        insertTasks(tasks)
        insertSubtasks(subtasks)
        insertSyllabusTopics(syllabusTopics)
        insertExams(exams)
        insertAssessments(assessments)
        insertFocusSessions(focusSessions)
    }
}
