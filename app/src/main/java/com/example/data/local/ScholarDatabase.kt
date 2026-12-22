package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class ScholarTypeConverters {
    @TypeConverter fun fromSessionType(v: SessionType): String = v.name
    @TypeConverter fun toSessionType(v: String): SessionType = runCatching { SessionType.valueOf(v) }.getOrDefault(SessionType.LECTURE)

    @TypeConverter fun fromAttendanceStatus(v: AttendanceStatus): String = v.name
    @TypeConverter fun toAttendanceStatus(v: String): AttendanceStatus = runCatching { AttendanceStatus.valueOf(v) }.getOrDefault(AttendanceStatus.PRESENT)

    @TypeConverter fun fromTaskPriority(v: TaskPriority): String = v.name
    @TypeConverter fun toTaskPriority(v: String): TaskPriority = runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.NONE)

    @TypeConverter fun fromTaskStatus(v: TaskStatus): String = v.name
    @TypeConverter fun toTaskStatus(v: String): TaskStatus = runCatching { TaskStatus.valueOf(v) }.getOrDefault(TaskStatus.TODO)

    @TypeConverter fun fromTaskType(v: TaskType): String = v.name
    @TypeConverter fun toTaskType(v: String): TaskType = runCatching { TaskType.valueOf(v) }.getOrDefault(TaskType.GENERAL)

    @TypeConverter fun fromRecurrenceRule(v: RecurrenceRule): String = v.name
    @TypeConverter fun toRecurrenceRule(v: String): RecurrenceRule = runCatching { RecurrenceRule.valueOf(v) }.getOrDefault(RecurrenceRule.NONE)

    @TypeConverter fun fromMasteryLevel(v: MasteryLevel): String = v.name
    @TypeConverter fun toMasteryLevel(v: String): MasteryLevel = runCatching { MasteryLevel.valueOf(v) }.getOrDefault(MasteryLevel.NOT_STARTED)

    @TypeConverter fun fromExamType(v: ExamType): String = v.name
    @TypeConverter fun toExamType(v: String): ExamType = runCatching { ExamType.valueOf(v) }.getOrDefault(ExamType.MIDTERM)

    @TypeConverter fun fromAssessmentCategory(v: AssessmentCategory): String = v.name
    @TypeConverter fun toAssessmentCategory(v: String): AssessmentCategory = runCatching { AssessmentCategory.valueOf(v) }.getOrDefault(AssessmentCategory.ASSIGNMENT)

    @TypeConverter fun fromFocusMode(v: FocusMode): String = v.name
    @TypeConverter fun toFocusMode(v: String): FocusMode = runCatching { FocusMode.valueOf(v) }.getOrDefault(FocusMode.POMODORO)
}

@Database(
    entities = [
        SemesterEntity::class,
        CourseEntity::class,
        ClassSlotEntity::class,
        AttendanceRecordEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        SyllabusTopicEntity::class,
        ExamEntity::class,
        AssessmentItemEntity::class,
        FocusSessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(ScholarTypeConverters::class)
abstract class ScholarDatabase : RoomDatabase() {
    abstract fun scholarDao(): ScholarDao
}
