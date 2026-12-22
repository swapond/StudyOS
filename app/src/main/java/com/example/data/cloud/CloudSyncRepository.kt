package com.example.data.cloud

import android.content.Context
import android.os.Build
import com.example.R
import com.example.data.local.ScholarDao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class CloudWorkspaceSnapshot(
    val profile: CloudUserProfile? = null,
    val semesterCount: Int = 0,
    val courseCount: Int = 0,
    val taskCount: Int = 0,
    val examCount: Int = 0,
    val focusSessionCount: Int = 0,
) {
    val totalObservedCount: Int
        get() = semesterCount + courseCount + taskCount + examCount + focusSessionCount
}

data class CloudSyncSummary(
    val semesters: Int,
    val courses: Int,
    val classSlots: Int,
    val attendanceRecords: Int,
    val tasks: Int,
    val subtasks: Int,
    val syllabusTopics: Int,
    val exams: Int,
    val assessments: Int,
    val focusSessions: Int,
) {
    val totalRecords: Int
        get() = semesters + courses + classSlots + attendanceRecords + tasks +
            subtasks + syllabusTopics + exams + assessments + focusSessions
}

@Singleton
class CloudSyncRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val dao: ScholarDao,
) {
    constructor(context: Context, dao: ScholarDao) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
        auth = FirebaseAuth.getInstance(),
        dao = dao,
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDocRef(userId: String) = db.collection("users").document(userId)

    fun observeCloudWorkspace(userId: String): Flow<CloudWorkspaceSnapshot> {
        if (userId.isBlank()) return emptyFlow()
        val userRef = userDocRef(userId)

        val profileFlow = userRef.snapshots()
            .map { snap ->
                snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, userRef.path, userId)
                throw error
            }

        val semestersFlow = observeSubcollectionCount(userId, "semesters")
        val coursesFlow = observeSubcollectionCount(userId, "courses")
        val tasksFlow = observeSubcollectionCount(userId, "tasks")
        val examsFlow = observeSubcollectionCount(userId, "exams")
        val focusFlow = observeSubcollectionCount(userId, "focus_sessions")

        return combine(
            profileFlow,
            semestersFlow,
            coursesFlow,
            tasksFlow,
            examsFlow,
            focusFlow,
        ) { flows ->
            CloudWorkspaceSnapshot(
                profile = flows[0] as CloudUserProfile?,
                semesterCount = flows[1] as Int,
                courseCount = flows[2] as Int,
                taskCount = flows[3] as Int,
                examCount = flows[4] as Int,
                focusSessionCount = flows[5] as Int,
            )
        }
    }

    private fun observeSubcollectionCount(userId: String, collectionName: String): Flow<Int> {
        val colRef = userDocRef(userId).collection(collectionName)
        return colRef.snapshots()
            .map { it.size() }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, colRef.path, userId)
                throw error
            }
    }

    private fun logIfFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        autoSyncEnabled: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val ref = userDocRef(uid)
            val snapshot = ref.get().await()
            val safeName = displayName.trim().ifEmpty { "Student" }.take(100)
            val safeDevice = (Build.MODEL ?: "Android").trim().ifEmpty { "Android" }.take(100)
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "deviceName" to safeDevice,
                    "autoSyncEnabled" to autoSyncEnabled,
                    "syncedRecordCount" to 0L,
                    "schemaVersion" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to safeName,
                    "deviceName" to safeDevice,
                    "autoSyncEnabled" to autoSyncEnabled,
                    "syncedRecordCount" to (snapshot.getLong("syncedRecordCount") ?: 0L),
                    "schemaVersion" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setAutoSyncEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val ref = userDocRef(uid)
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val safeName = (auth.currentUser?.displayName ?: "Student").trim().ifEmpty { "Student" }.take(100)
                val safeDevice = (Build.MODEL ?: "Android").trim().ifEmpty { "Android" }.take(100)
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "deviceName" to safeDevice,
                        "autoSyncEnabled" to enabled,
                        "syncedRecordCount" to 0L,
                        "schemaVersion" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "autoSyncEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pushLocalWorkspaceToCloud(
        userId: String,
        displayName: String,
        autoSyncEnabled: Boolean,
    ): Result<CloudSyncSummary> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

            val semesters = dao.getAllSemestersSnapshot()
            val courses = dao.getAllCoursesSnapshot()
            val classSlots = dao.getAllClassSlotsSnapshot()
            val attendance = dao.getAllAttendanceSnapshot()
            val tasks = dao.getAllTasksSnapshot()
            val subtasks = dao.getAllSubtasksSnapshot()
            val syllabus = dao.getAllSyllabusSnapshot()
            val exams = dao.getAllExamsSnapshot()
            val assessments = dao.getAllAssessmentsSnapshot()
            val focusSessions = dao.getAllFocusSessionsSnapshot()

            val summary = CloudSyncSummary(
                semesters = semesters.size,
                courses = courses.size,
                classSlots = classSlots.size,
                attendanceRecords = attendance.size,
                tasks = tasks.size,
                subtasks = subtasks.size,
                syllabusTopics = syllabus.size,
                exams = exams.size,
                assessments = assessments.size,
                focusSessions = focusSessions.size,
            )

            val operations = mutableListOf<(WriteBatch) -> Unit>()

            suspend fun queueSync(
                collectionName: String,
                items: List<Triple<String, Map<String, Any>, Map<String, Any>>>,
            ) {
                currentPath = "users/$uid/$collectionName"
                val colRef = userDocRef(uid).collection(collectionName)
                val existingIds = colRef.get().await().documents.map { it.id }.toSet()
                val desiredIds = items.map { it.first }.toSet()

                for ((docId, createMap, updateMap) in items) {
                    val docRef = colRef.document(docId)
                    if (docId in existingIds) {
                        operations.add { batch -> batch.update(docRef, updateMap) }
                    } else {
                        operations.add { batch -> batch.set(docRef, createMap) }
                    }
                }
                for (staleId in existingIds - desiredIds) {
                    val staleRef = colRef.document(staleId)
                    operations.add { batch -> batch.delete(staleRef) }
                }
            }

            queueSync("semesters", semesters.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("courses", courses.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("class_slots", classSlots.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("attendance_records", attendance.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("tasks", tasks.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("subtasks", subtasks.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("syllabus_topics", syllabus.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("exams", exams.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("assessments", assessments.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })
            queueSync("focus_sessions", focusSessions.map { Triple(it.id.toString(), it.toCreateMap(), it.toUpdateMap()) })

            currentPath = "users/$uid"
            val profileRef = userDocRef(uid)
            val profileSnapshot = profileRef.get().await()
            val safeName = displayName.trim().ifEmpty { "Student" }.take(100)
            val safeDevice = (Build.MODEL ?: "Android").trim().ifEmpty { "Android" }.take(100)
            if (!profileSnapshot.exists()) {
                operations.add { batch ->
                    batch.set(
                        profileRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "deviceName" to safeDevice,
                            "autoSyncEnabled" to autoSyncEnabled,
                            "syncedRecordCount" to summary.totalRecords.toLong(),
                            "schemaVersion" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            } else {
                operations.add { batch ->
                    batch.update(
                        profileRef,
                        mapOf(
                            "displayName" to safeName,
                            "deviceName" to safeDevice,
                            "autoSyncEnabled" to autoSyncEnabled,
                            "syncedRecordCount" to summary.totalRecords.toLong(),
                            "schemaVersion" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }

            // Firestore limits batches to 500 writes; commit in chunks of 400
            operations.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().await()
            }

            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun pullCloudWorkspaceToLocal(userId: String): Result<CloudSyncSummary> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user read." }

            suspend fun <T> fetchList(collection: String, clazz: Class<T>): List<T> {
                currentPath = "users/$uid/$collection"
                val snapshot = userDocRef(uid).collection(collection).get().await()
                return snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

            val semesters = fetchList("semesters", CloudSemester::class.java).map { it.toEntity() }
            val courses = fetchList("courses", CloudCourse::class.java).map { it.toEntity() }
            val classSlots = fetchList("class_slots", CloudClassSlot::class.java).map { it.toEntity() }
            val attendance = fetchList("attendance_records", CloudAttendanceRecord::class.java).map { it.toEntity() }
            val tasks = fetchList("tasks", CloudTask::class.java).map { it.toEntity() }
            val subtasks = fetchList("subtasks", CloudSubtask::class.java).map { it.toEntity() }
            val syllabus = fetchList("syllabus_topics", CloudSyllabusTopic::class.java).map { it.toEntity() }
            val exams = fetchList("exams", CloudExam::class.java).map { it.toEntity() }
            val assessments = fetchList("assessments", CloudAssessment::class.java).map { it.toEntity() }
            val focusSessions = fetchList("focus_sessions", CloudFocusSession::class.java).map { it.toEntity() }

            dao.restoreSnapshot(
                semesters = semesters,
                courses = courses,
                classSlots = classSlots,
                attendance = attendance,
                tasks = tasks,
                subtasks = subtasks,
                syllabusTopics = syllabus,
                exams = exams,
                assessments = assessments,
                focusSessions = focusSessions,
            )

            Result.success(
                CloudSyncSummary(
                    semesters = semesters.size,
                    courses = courses.size,
                    classSlots = classSlots.size,
                    attendanceRecords = attendance.size,
                    tasks = tasks.size,
                    subtasks = subtasks.size,
                    syllabusTopics = syllabus.size,
                    exams = exams.size,
                    assessments = assessments.size,
                    focusSessions = focusSessions.size,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }
}
