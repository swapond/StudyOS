package com.example.data.cloud

import androidx.annotation.Keep
import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.RecurrenceRule
import com.example.data.local.SemesterEntity
import com.example.data.local.SessionType
import com.example.data.local.SubtaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val deviceName: String? = null,
    val autoSyncEnabled: Boolean = false,
    val syncedRecordCount: Long = 0L,
    val schemaVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSemester(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val name: String = "",
    val startDateEpochDay: Long = 0L,
    val endDateEpochDay: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): SemesterEntity = SemesterEntity(
        id = localId,
        name = name.ifBlank { "Semester" },
        startDateEpochDay = startDateEpochDay,
        endDateEpochDay = endDateEpochDay.coerceAtLeast(startDateEpochDay),
        isActive = active,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudCourse(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val semesterId: Long = 0L,
    val code: String = "",
    val name: String = "",
    val instructor: String = "",
    val room: String = "",
    val credits: Double = 3.0,
    val colorKey: String = "indigo",
    val attendanceTargetPercent: Long = 75L,
    val targetGradePoint: Double = 3.7,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): CourseEntity = CourseEntity(
        id = localId,
        semesterId = semesterId,
        code = code.ifBlank { "COURSE" },
        name = name.ifBlank { "Untitled Course" },
        instructor = instructor,
        room = room,
        credits = credits.toFloat().coerceIn(0f, 30f),
        colorKey = colorKey.ifBlank { "indigo" },
        attendanceTargetPercent = attendanceTargetPercent.toInt().coerceIn(0, 100),
        targetGradePoint = targetGradePoint.toFloat().coerceIn(0f, 10f),
        isArchived = archived,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudClassSlot(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long = 0L,
    val dayOfWeek: Long = 1L,
    val startMinuteOfDay: Long = 540L,
    val endMinuteOfDay: Long = 600L,
    val sessionType: String = SessionType.LECTURE.name,
    val locationOverride: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): ClassSlotEntity = ClassSlotEntity(
        id = localId,
        courseId = courseId,
        dayOfWeek = dayOfWeek.toInt().coerceIn(1, 7),
        startMinuteOfDay = startMinuteOfDay.toInt().coerceIn(0, 1439),
        endMinuteOfDay = endMinuteOfDay.toInt().coerceIn(1, 1440),
        sessionType = enumValues<SessionType>().firstOrNull { it.name == sessionType } ?: SessionType.LECTURE,
        locationOverride = locationOverride,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAttendanceRecord(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long = 0L,
    val dateEpochDay: Long = 0L,
    val slotId: Long? = null,
    val status: String = AttendanceStatus.PRESENT.name,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): AttendanceRecordEntity = AttendanceRecordEntity(
        id = localId,
        courseId = courseId,
        dateEpochDay = dateEpochDay,
        slotId = slotId,
        status = enumValues<AttendanceStatus>().firstOrNull { it.name == status } ?: AttendanceStatus.PRESENT,
        note = note,
        updatedAtMillis = updatedAtMillis,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudTask(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val notes: String = "",
    val courseId: Long? = null,
    val examId: Long? = null,
    val syllabusTopicId: Long? = null,
    val dueDateEpochDay: Long? = null,
    val dueMinuteOfDay: Long? = null,
    val priority: String = TaskPriority.NONE.name,
    val status: String = TaskStatus.TODO.name,
    val important: Boolean = false,
    val urgent: Boolean = false,
    val taskType: String = TaskType.GENERAL.name,
    val reminderMinutesBefore: Long? = null,
    val recurrence: String = RecurrenceRule.NONE.name,
    val estimatedMinutes: Long = 30L,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): TaskEntity = TaskEntity(
        id = localId,
        title = title.ifBlank { "Task" },
        notes = notes,
        courseId = courseId,
        examId = examId,
        syllabusTopicId = syllabusTopicId,
        dueDateEpochDay = dueDateEpochDay,
        dueMinuteOfDay = dueMinuteOfDay?.toInt()?.coerceIn(0, 1439),
        priority = enumValues<TaskPriority>().firstOrNull { it.name == priority } ?: TaskPriority.NONE,
        status = enumValues<TaskStatus>().firstOrNull { it.name == status } ?: TaskStatus.TODO,
        isImportant = important,
        isUrgent = urgent,
        taskType = enumValues<TaskType>().firstOrNull { it.name == taskType } ?: TaskType.GENERAL,
        reminderMinutesBefore = reminderMinutesBefore?.toInt()?.coerceAtLeast(0),
        recurrence = enumValues<RecurrenceRule>().firstOrNull { it.name == recurrence } ?: RecurrenceRule.NONE,
        estimatedMinutes = estimatedMinutes.toInt().coerceIn(0, 1440),
        completedAtMillis = completedAtMillis,
        createdAtMillis = createdAtMillis,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSubtask(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val taskId: Long = 0L,
    val title: String = "",
    val completed: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): SubtaskEntity = SubtaskEntity(
        id = localId,
        taskId = taskId,
        title = title.ifBlank { "Subtask" },
        isCompleted = completed,
        sortOrder = sortOrder.toInt().coerceAtLeast(0),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudSyllabusTopic(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long = 0L,
    val moduleName: String = "",
    val title: String = "",
    val sortOrder: Long = 0L,
    val completed: Boolean = false,
    val masteryLevel: String = MasteryLevel.NOT_STARTED.name,
    val estimatedMinutes: Long = 45L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): SyllabusTopicEntity = SyllabusTopicEntity(
        id = localId,
        courseId = courseId,
        moduleName = moduleName,
        title = title.ifBlank { "Topic" },
        sortOrder = sortOrder.toInt().coerceAtLeast(0),
        isCompleted = completed,
        masteryLevel = enumValues<MasteryLevel>().firstOrNull { it.name == masteryLevel } ?: MasteryLevel.NOT_STARTED,
        estimatedMinutes = estimatedMinutes.toInt().coerceIn(0, 1440),
        notes = notes,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudExam(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long = 0L,
    val title: String = "",
    val examType: String = ExamType.MIDTERM.name,
    val dateEpochDay: Long = 0L,
    val startMinuteOfDay: Long = 540L,
    val durationMinutes: Long = 120L,
    val location: String = "",
    val weightPercent: Double = 0.0,
    val maxScore: Double = 100.0,
    val earnedScore: Double? = null,
    val syllabusScope: String = "",
    val reminderMinutesBefore: Long? = 1440L,
    val selectedTopicIdsCsv: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): ExamEntity = ExamEntity(
        id = localId,
        courseId = courseId,
        title = title.ifBlank { "Exam" },
        examType = enumValues<ExamType>().firstOrNull { it.name == examType } ?: ExamType.MIDTERM,
        dateEpochDay = dateEpochDay,
        startMinuteOfDay = startMinuteOfDay.toInt().coerceIn(0, 1439),
        durationMinutes = durationMinutes.toInt().coerceIn(1, 1440),
        location = location,
        weightPercent = weightPercent.toFloat().coerceIn(0f, 100f),
        maxScore = maxScore.toFloat().coerceIn(1f, 10000f),
        earnedScore = earnedScore?.toFloat()?.coerceIn(0f, 10000f),
        syllabusScope = syllabusScope,
        reminderMinutesBefore = reminderMinutesBefore?.toInt(),
        selectedTopicIdsCsv = selectedTopicIdsCsv,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAssessment(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long = 0L,
    val title: String = "",
    val category: String = AssessmentCategory.ASSIGNMENT.name,
    val weightPercent: Double = 10.0,
    val maxScore: Double = 100.0,
    val earnedScore: Double? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): AssessmentItemEntity = AssessmentItemEntity(
        id = localId,
        courseId = courseId,
        title = title.ifBlank { "Assessment" },
        category = enumValues<AssessmentCategory>().firstOrNull { it.name == category } ?: AssessmentCategory.ASSIGNMENT,
        weightPercent = weightPercent.toFloat().coerceIn(0f, 100f),
        maxScore = maxScore.toFloat().coerceIn(1f, 10000f),
        earnedScore = earnedScore?.toFloat()?.coerceIn(0f, 10000f),
        isCompleted = completed,
    )
}

@Keep
@IgnoreExtraProperties
data class CloudFocusSession(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val courseId: Long? = null,
    val taskId: Long? = null,
    val durationMinutes: Long = 25L,
    val mode: String = FocusMode.POMODORO.name,
    val startedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): FocusSessionEntity = FocusSessionEntity(
        id = localId,
        courseId = courseId,
        taskId = taskId,
        durationMinutes = durationMinutes.toInt().coerceIn(1, 1440),
        mode = enumValues<FocusMode>().firstOrNull { it.name == mode } ?: FocusMode.POMODORO,
        startedAtMillis = startedAtMillis.coerceAtLeast(0L),
        completedAtMillis = completedAtMillis.coerceAtLeast(startedAtMillis.coerceAtLeast(0L)),
    )
}

// --- MAP SERIALIZERS (1:1 WITH firestore.rules) ---

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.toFirestoreCreateMap(): Map<String, Any> =
    (this + mapOf(
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )).filterValues { it != null } as Map<String, Any>

private fun Map<String, Any?>.toFirestoreUpdateMap(): Map<String, Any> =
    mapValues { (_, v) -> v ?: FieldValue.delete() } + ("updatedAt" to FieldValue.serverTimestamp())

private fun SemesterEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "name" to name.trim().ifEmpty { "Semester" }.take(120),
    "startDateEpochDay" to startDateEpochDay,
    "endDateEpochDay" to endDateEpochDay.coerceAtLeast(startDateEpochDay),
    "active" to isActive,
)

private fun CourseEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "semesterId" to semesterId.coerceAtLeast(0L),
    "code" to code.trim().ifEmpty { "COURSE" }.take(30),
    "name" to name.trim().ifEmpty { "Untitled Course" }.take(160),
    "instructor" to instructor.take(120),
    "room" to room.take(80),
    "credits" to credits.toDouble().coerceIn(0.0, 30.0),
    "colorKey" to colorKey.trim().ifEmpty { "indigo" }.take(40),
    "attendanceTargetPercent" to attendanceTargetPercent.toLong().coerceIn(0L, 100L),
    "targetGradePoint" to targetGradePoint.toDouble().coerceIn(0.0, 10.0),
    "archived" to isArchived,
)

private fun ClassSlotEntity.toFieldMap(): Map<String, Any?> {
    val start = startMinuteOfDay.coerceIn(0, 1439)
    val end = endMinuteOfDay.coerceIn(start + 1, 1440)
    return mapOf(
        "localId" to id.coerceAtLeast(0L),
        "courseId" to courseId.coerceAtLeast(0L),
        "dayOfWeek" to dayOfWeek.toLong().coerceIn(1L, 7L),
        "startMinuteOfDay" to start.toLong(),
        "endMinuteOfDay" to end.toLong(),
        "sessionType" to sessionType.name,
        "locationOverride" to locationOverride.take(120),
    )
}

private fun AttendanceRecordEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "courseId" to courseId.coerceAtLeast(0L),
    "dateEpochDay" to dateEpochDay,
    "slotId" to slotId?.coerceAtLeast(0L),
    "status" to status.name,
    "note" to note.take(500),
    "updatedAtMillis" to updatedAtMillis.coerceAtLeast(0L),
)

private fun TaskEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "title" to title.trim().ifEmpty { "Task" }.take(240),
    "notes" to notes.take(4000),
    "courseId" to courseId?.coerceAtLeast(0L),
    "examId" to examId?.coerceAtLeast(0L),
    "syllabusTopicId" to syllabusTopicId?.coerceAtLeast(0L),
    "dueDateEpochDay" to dueDateEpochDay,
    "dueMinuteOfDay" to dueMinuteOfDay?.toLong()?.coerceIn(0L, 1439L),
    "priority" to priority.name,
    "status" to status.name,
    "important" to isImportant,
    "urgent" to isUrgent,
    "taskType" to taskType.name,
    "reminderMinutesBefore" to reminderMinutesBefore?.toLong()?.coerceAtLeast(0L),
    "recurrence" to recurrence.name,
    "estimatedMinutes" to estimatedMinutes.toLong().coerceIn(0L, 1440L),
    "completedAtMillis" to completedAtMillis?.coerceAtLeast(0L),
    "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
)

private fun SubtaskEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "taskId" to taskId.coerceAtLeast(0L),
    "title" to title.trim().ifEmpty { "Subtask" }.take(240),
    "completed" to isCompleted,
    "sortOrder" to sortOrder.toLong().coerceAtLeast(0L),
)

private fun SyllabusTopicEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "courseId" to courseId.coerceAtLeast(0L),
    "moduleName" to moduleName.take(160),
    "title" to title.trim().ifEmpty { "Topic" }.take(240),
    "sortOrder" to sortOrder.toLong().coerceAtLeast(0L),
    "completed" to isCompleted,
    "masteryLevel" to masteryLevel.name,
    "estimatedMinutes" to estimatedMinutes.toLong().coerceIn(0L, 1440L),
    "notes" to notes.take(2000),
)

private fun ExamEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "courseId" to courseId.coerceAtLeast(0L),
    "title" to title.trim().ifEmpty { "Exam" }.take(200),
    "examType" to examType.name,
    "dateEpochDay" to dateEpochDay,
    "startMinuteOfDay" to startMinuteOfDay.toLong().coerceIn(0L, 1439L),
    "durationMinutes" to durationMinutes.toLong().coerceIn(1L, 1440L),
    "location" to location.take(120),
    "weightPercent" to weightPercent.toDouble().coerceIn(0.0, 100.0),
    "maxScore" to maxScore.toDouble().coerceIn(1.0, 10000.0),
    "earnedScore" to earnedScore?.toDouble()?.coerceIn(0.0, 10000.0),
    "syllabusScope" to syllabusScope.take(2000),
)

private fun AssessmentItemEntity.toFieldMap(): Map<String, Any?> = mapOf(
    "localId" to id.coerceAtLeast(0L),
    "courseId" to courseId.coerceAtLeast(0L),
    "title" to title.trim().ifEmpty { "Assessment" }.take(200),
    "category" to category.name,
    "weightPercent" to weightPercent.toDouble().coerceIn(0.0, 100.0),
    "maxScore" to maxScore.toDouble().coerceIn(1.0, 10000.0),
    "earnedScore" to earnedScore?.toDouble()?.coerceIn(0.0, 10000.0),
    "completed" to isCompleted,
)

private fun FocusSessionEntity.toFieldMap(): Map<String, Any?> {
    val started = startedAtMillis.coerceAtLeast(0L)
    val completed = completedAtMillis.coerceAtLeast(started)
    return mapOf(
        "localId" to id.coerceAtLeast(0L),
        "courseId" to courseId?.coerceAtLeast(0L),
        "taskId" to taskId?.coerceAtLeast(0L),
        "durationMinutes" to durationMinutes.toLong().coerceIn(1L, 1440L),
        "mode" to mode.name,
        "startedAtMillis" to started,
        "completedAtMillis" to completed,
    )
}

fun SemesterEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun SemesterEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun CourseEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun CourseEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun ClassSlotEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun ClassSlotEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun AttendanceRecordEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun AttendanceRecordEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun TaskEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun TaskEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun SubtaskEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun SubtaskEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun SyllabusTopicEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun SyllabusTopicEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun ExamEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun ExamEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun AssessmentItemEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun AssessmentItemEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()

fun FocusSessionEntity.toCreateMap() = toFieldMap().toFirestoreCreateMap()
fun FocusSessionEntity.toUpdateMap() = toFieldMap().toFirestoreUpdateMap()
