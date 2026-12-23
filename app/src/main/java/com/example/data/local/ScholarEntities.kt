package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

@Serializable
enum class SessionType(val label: String) {
    LECTURE("Lecture"),
    LAB("Lab"),
    TUTORIAL("Tutorial"),
    SEMINAR("Seminar"),
}

@Serializable
enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    CANCELLED("Cancelled"),
    EXCUSED("Excused"),
}

@Serializable
enum class TaskPriority(val label: String, val rank: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1),
    NONE("None", 0),
}

@Serializable
enum class TaskStatus(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    DONE("Done"),
}

@Serializable
enum class TaskType(val label: String) {
    GENERAL("General"),
    ASSIGNMENT("Assignment"),
    LAB("Lab"),
    READING("Reading"),
    EXAM_REVISION("Exam Revision"),
    LECTURE_PREP("Lecture Prep"),
}

@Serializable
enum class RecurrenceRule(val label: String) {
    NONE("None"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    BIWEEKLY("Biweekly"),
}

@Serializable
enum class MasteryLevel(
    val label: String,
    val description: String,
    val suggestedAction: String,
    val weight: Float,
) {
    NOT_STARTED(
        label = "Not Started",
        description = "Topic has not been studied",
        suggestedAction = "Start Learning",
        weight = 0f,
    ),
    LEARNING(
        label = "Learning",
        description = "Currently studying the topic",
        suggestedAction = "Continue Studying",
        weight = 0.25f,
    ),
    FAMILIAR(
        label = "Familiar",
        description = "Understood but requires practice",
        suggestedAction = "Practice",
        weight = 0.70f,
    ),
    NEEDS_REVIEW(
        label = "Needs Review",
        description = "Previously studied but requires revision",
        suggestedAction = "Schedule Revision",
        weight = 0.40f,
    ),
    MASTERED(
        label = "Mastered",
        description = "Can explain and apply independently",
        suggestedAction = "Review",
        weight = 1.0f,
    ),
}

@Serializable
enum class ExamType(val label: String) {
    CLASS_TEST("Class Test (CT)"),
    QUIZ("Quiz"),
    MIDTERM("Midterm"),
    FINAL("Final"),
    PRACTICAL("Practical"),
    VIVA("Viva"),
}

@Serializable
enum class AssessmentCategory(val label: String) {
    ASSIGNMENT("Assignment"),
    QUIZ("Quiz"),
    MIDTERM("Midterm"),
    FINAL("Final"),
    LAB("Lab"),
    PROJECT("Project"),
}

@Serializable
enum class FocusMode(val label: String) {
    POMODORO("Pomodoro"),
    DEEP_WORK("Deep Work"),
    CUSTOM("Custom"),
}

@Serializable
@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long,
    val isActive: Boolean = true,
)

@Serializable
@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("semesterId")],
)
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long,
    val code: String,
    val name: String,
    val instructor: String = "",
    val room: String = "",
    val credits: Float = 3.0f,
    val colorKey: String = "indigo",
    val attendanceMinimumPercent: Int = 60,
    val attendanceTargetPercent: Int = 75,
    val targetGradePoint: Float = 3.7f,
    val isArchived: Boolean = false,
)

@Serializable
@Entity(
    tableName = "class_slots",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId")],
)
data class ClassSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dayOfWeek: Int, // 1 (Mon) .. 7 (Sun)
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val sessionType: SessionType = SessionType.LECTURE,
    val locationOverride: String = "",
)

@Serializable
@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId"), Index("dateEpochDay")],
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val dateEpochDay: Long,
    val slotId: Long? = null,
    val status: AttendanceStatus,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("courseId"), Index("examId"), Index("dueDateEpochDay")],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val courseId: Long? = null,
    val examId: Long? = null,
    val syllabusTopicId: Long? = null,
    val dueDateEpochDay: Long? = null,
    val dueMinuteOfDay: Int? = null,
    val priority: TaskPriority = TaskPriority.NONE,
    val status: TaskStatus = TaskStatus.TODO,
    val isImportant: Boolean = false,
    val isUrgent: Boolean = false,
    val taskType: TaskType = TaskType.GENERAL,
    val reminderMinutesBefore: Int? = null,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val estimatedMinutes: Int = 30,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taskId")],
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
)

data class TaskWithSubtasks(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId",
    )
    val subtasks: List<SubtaskEntity>,
)

@Serializable
@Entity(
    tableName = "syllabus_topics",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId")],
)
data class SyllabusTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val moduleName: String,
    val title: String,
    val sortOrder: Int = 0,
    val isCompleted: Boolean = false,
    val masteryLevel: MasteryLevel = MasteryLevel.NOT_STARTED,
    val estimatedMinutes: Int = 45,
    val notes: String = "",
    val lastStudiedEpochDay: Long? = null,
    val nextRevisionEpochDay: Long? = null,
    val actualMinutesStudied: Int = 0,
    val linkedExamId: Long? = null,
)

@Serializable
@Entity(
    tableName = "exams",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId"), Index("dateEpochDay")],
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val title: String,
    val examType: ExamType = ExamType.MIDTERM,
    val dateEpochDay: Long,
    val startMinuteOfDay: Int = 9 * 60,
    val durationMinutes: Int = 120,
    val location: String = "",
    val weightPercent: Float = 0f,
    val maxScore: Float = 100f,
    val earnedScore: Float? = null,
    val syllabusScope: String = "",
    val reminderMinutesBefore: Int? = 1440,
    val selectedTopicIdsCsv: String = "",
) {
    fun selectedTopicIds(): Set<Long> = selectedTopicIdsCsv
        .split(",")
        .mapNotNull { it.trim().toLongOrNull() }
        .toSet()
}

@Serializable
@Entity(
    tableName = "assessments",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId")],
)
data class AssessmentItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val title: String,
    val category: AssessmentCategory = AssessmentCategory.ASSIGNMENT,
    val weightPercent: Float,
    val maxScore: Float = 100f,
    val earnedScore: Float? = null,
    val isCompleted: Boolean = false,
    val examId: Long? = null,
)

@Serializable
@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("courseId"), Index("taskId"), Index("completedAtMillis")],
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long? = null,
    val taskId: Long? = null,
    val durationMinutes: Int,
    val mode: FocusMode = FocusMode.POMODORO,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val syllabusTopicId: Long? = null,
)
