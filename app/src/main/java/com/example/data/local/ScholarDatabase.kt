package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 4,
    exportSchema = false,
)
@TypeConverters(ScholarTypeConverters::class)
abstract class ScholarDatabase : RoomDatabase() {
    abstract fun scholarDao(): ScholarDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE courses ADD COLUMN attendanceMinimumPercent INTEGER NOT NULL DEFAULT 60",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE syllabus_topics ADD COLUMN lastStudiedEpochDay INTEGER")
                db.execSQL("ALTER TABLE syllabus_topics ADD COLUMN nextRevisionEpochDay INTEGER")
                db.execSQL("ALTER TABLE syllabus_topics ADD COLUMN actualMinutesStudied INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE syllabus_topics ADD COLUMN linkedExamId INTEGER")
                db.execSQL("ALTER TABLE assessments ADD COLUMN examId INTEGER")
                db.execSQL("ALTER TABLE focus_sessions ADD COLUMN syllabusTopicId INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exams ADD COLUMN reminderMinutesBefore INTEGER DEFAULT 1440")
                db.execSQL("ALTER TABLE exams ADD COLUMN selectedTopicIdsCsv TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
