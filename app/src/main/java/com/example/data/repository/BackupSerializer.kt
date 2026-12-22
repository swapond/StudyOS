package com.example.data.repository

import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.SemesterEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ScholarBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val semesters: List<SemesterEntity> = emptyList(),
    val courses: List<CourseEntity> = emptyList(),
    val classSlots: List<ClassSlotEntity> = emptyList(),
    val attendance: List<AttendanceRecordEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasks: List<SubtaskEntity> = emptyList(),
    val syllabusTopics: List<SyllabusTopicEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val assessments: List<AssessmentItemEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: ScholarBackupPayload): String = json.encodeToString(payload)

    fun decode(raw: String): Result<ScholarBackupPayload> = runCatching {
        json.decodeFromString<ScholarBackupPayload>(raw)
    }
}
