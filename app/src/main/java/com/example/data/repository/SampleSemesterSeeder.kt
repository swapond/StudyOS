package com.example.data.repository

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
import com.example.data.local.ScholarDao
import com.example.data.local.SemesterEntity
import com.example.data.local.SessionType
import com.example.data.local.SubtaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SampleSemesterSeeder @Inject constructor(
    private val dao: ScholarDao,
) {
    suspend fun loadSampleSemester() {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val nowMillis = System.currentTimeMillis()

        dao.clearAllData()

        val semesterId = dao.insertSemester(
            SemesterEntity(
                name = "Spring Semester",
                startDateEpochDay = today.minusWeeks(6).toEpochDay(),
                endDateEpochDay = today.plusWeeks(10).toEpochDay(),
                isActive = true,
            ),
        )

        val cs301 = dao.insertCourse(
            CourseEntity(
                semesterId = semesterId,
                code = "CS 301",
                name = "Algorithms & Data Structures",
                instructor = "Dr. Elena Vance",
                room = "Gates Hall 204",
                credits = 4.0f,
                colorKey = "indigo",
                attendanceTargetPercent = 75,
                targetGradePoint = 3.8f,
            ),
        )
        val math240 = dao.insertCourse(
            CourseEntity(
                semesterId = semesterId,
                code = "MATH 240",
                name = "Linear Algebra & Probability",
                instructor = "Prof. Marcus Thorne",
                room = "Euler Center 112",
                credits = 3.0f,
                colorKey = "teal",
                attendanceTargetPercent = 75,
                targetGradePoint = 3.6f,
            ),
        )
        val cs320 = dao.insertCourse(
            CourseEntity(
                semesterId = semesterId,
                code = "CS 320",
                name = "Operating Systems",
                instructor = "Dr. Kenji Sato",
                room = "Systems Lab B14",
                credits = 4.0f,
                colorKey = "amber",
                attendanceTargetPercent = 75,
                targetGradePoint = 3.7f,
            ),
        )
        val eng210 = dao.insertCourse(
            CourseEntity(
                semesterId = semesterId,
                code = "HUM 210",
                name = "Technical Writing & Ethics",
                instructor = "Prof. Clara Lin",
                room = "Humanities 308",
                credits = 2.0f,
                colorKey = "emerald",
                attendanceTargetPercent = 75,
                targetGradePoint = 4.0f,
            ),
        )

        // Ensure today's day of week also has classes so Today strip is immediately informative
        val todayDow = today.dayOfWeek.value
        val altDow1 = ((todayDow % 7) + 1)
        val altDow2 = (((todayDow + 1) % 7) + 1)

        dao.insertClassSlots(
            listOf(
                ClassSlotEntity(courseId = cs301, dayOfWeek = todayDow, startMinuteOfDay = 9 * 60 + 30, endMinuteOfDay = 10 * 60 + 45, sessionType = SessionType.LECTURE),
                ClassSlotEntity(courseId = cs301, dayOfWeek = altDow2, startMinuteOfDay = 9 * 60 + 30, endMinuteOfDay = 10 * 60 + 45, sessionType = SessionType.LECTURE),
                ClassSlotEntity(courseId = math240, dayOfWeek = todayDow, startMinuteOfDay = 11 * 60 + 15, endMinuteOfDay = 12 * 60 + 30, sessionType = SessionType.LECTURE),
                ClassSlotEntity(courseId = math240, dayOfWeek = altDow1, startMinuteOfDay = 11 * 60 + 15, endMinuteOfDay = 12 * 60 + 30, sessionType = SessionType.TUTORIAL),
                ClassSlotEntity(courseId = cs320, dayOfWeek = todayDow, startMinuteOfDay = 14 * 60, endMinuteOfDay = 15 * 60 + 30, sessionType = SessionType.LAB),
                ClassSlotEntity(courseId = cs320, dayOfWeek = altDow2, startMinuteOfDay = 13 * 60 + 30, endMinuteOfDay = 15 * 60, sessionType = SessionType.LECTURE),
                ClassSlotEntity(courseId = eng210, dayOfWeek = altDow1, startMinuteOfDay = 15 * 60 + 30, endMinuteOfDay = 16 * 60 + 45, sessionType = SessionType.SEMINAR),
            ),
        )

        // Attendance history: CS301 healthy (86%), MATH240 borderline (75%), CS320 at risk (70% vs 80% target), HUM210 100%
        val attendanceRecords = buildList {
            for (i in 1..12) {
                add(
                    AttendanceRecordEntity(
                        courseId = cs301,
                        dateEpochDay = todayEpoch - (i * 2L),
                        status = if (i == 4 || i == 9) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT,
                    ),
                )
            }
            for (i in 1..8) {
                add(
                    AttendanceRecordEntity(
                        courseId = math240,
                        dateEpochDay = todayEpoch - (i * 3L),
                        status = if (i == 2 || i == 6) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT,
                    ),
                )
            }
            for (i in 1..10) {
                add(
                    AttendanceRecordEntity(
                        courseId = cs320,
                        dateEpochDay = todayEpoch - (i * 2L) - 1,
                        status = if (i <= 3) AttendanceStatus.ABSENT else AttendanceStatus.PRESENT,
                    ),
                )
            }
            for (i in 1..6) {
                add(
                    AttendanceRecordEntity(
                        courseId = eng210,
                        dateEpochDay = todayEpoch - (i * 4L),
                        status = AttendanceStatus.PRESENT,
                    ),
                )
            }
        }
        dao.insertAttendanceList(attendanceRecords)

        // Syllabus topics
        dao.insertSyllabusTopics(
            listOf(
                SyllabusTopicEntity(courseId = cs301, moduleName = "Module 1 · Complexity & Recurrences", title = "Asymptotic Bounds & Master Theorem", sortOrder = 1, isCompleted = true, masteryLevel = MasteryLevel.MASTERED, estimatedMinutes = 45),
                SyllabusTopicEntity(courseId = cs301, moduleName = "Module 2 · Graph Algorithms", title = "Topological Sort & Strongly Connected Components", sortOrder = 2, isCompleted = true, masteryLevel = MasteryLevel.FAMILIAR, estimatedMinutes = 60),
                SyllabusTopicEntity(courseId = cs301, moduleName = "Module 2 · Graph Algorithms", title = "Dijkstra, Bellman-Ford & Floyd-Warshall", sortOrder = 3, isCompleted = false, masteryLevel = MasteryLevel.NEEDS_REVIEW, estimatedMinutes = 75),
                SyllabusTopicEntity(courseId = cs301, moduleName = "Module 3 · Dynamic Programming", title = "Memoization, DAG DP & Knapsack Variants", sortOrder = 4, isCompleted = false, masteryLevel = MasteryLevel.NOT_STARTED, estimatedMinutes = 90),
                SyllabusTopicEntity(courseId = math240, moduleName = "Unit 1 · Vector Spaces", title = "Eigenvalues, Diagonalization & SVD", sortOrder = 1, isCompleted = true, masteryLevel = MasteryLevel.FAMILIAR, estimatedMinutes = 60),
                SyllabusTopicEntity(courseId = math240, moduleName = "Unit 2 · Probability", title = "Bayes Theorem & Conditional Expectation", sortOrder = 2, isCompleted = false, masteryLevel = MasteryLevel.NEEDS_REVIEW, estimatedMinutes = 50),
                SyllabusTopicEntity(courseId = cs320, moduleName = "Kernel Architecture", title = "Process Scheduling & Context Switching", sortOrder = 1, isCompleted = true, masteryLevel = MasteryLevel.MASTERED, estimatedMinutes = 45),
                SyllabusTopicEntity(courseId = cs320, moduleName = "Concurrency", title = "Mutexes, Semaphores & Deadlock Avoidance", sortOrder = 2, isCompleted = false, masteryLevel = MasteryLevel.NEEDS_REVIEW, estimatedMinutes = 70),
                SyllabusTopicEntity(courseId = cs320, moduleName = "Memory Management", title = "Paging, TLB & Page Replacement Policies", sortOrder = 3, isCompleted = false, masteryLevel = MasteryLevel.NOT_STARTED, estimatedMinutes = 65),
                SyllabusTopicEntity(courseId = eng210, moduleName = "Technical Documentation", title = "RFC Structure & Empirical Argumentation", sortOrder = 1, isCompleted = true, masteryLevel = MasteryLevel.MASTERED, estimatedMinutes = 30),
            ),
        )

        // Exams
        val cs301MidtermId = dao.insertExam(
            ExamEntity(
                courseId = cs301,
                title = "Algorithms Midterm II",
                examType = ExamType.MIDTERM,
                dateEpochDay = todayEpoch + 6,
                startMinuteOfDay = 10 * 60,
                durationMinutes = 120,
                location = "Main Auditorium A",
                weightPercent = 30f,
                maxScore = 100f,
                syllabusScope = "Graph Algorithms & Dynamic Programming",
            ),
        )
        val cs320PracticalId = dao.insertExam(
            ExamEntity(
                courseId = cs320,
                title = "OS Concurrency Practical",
                examType = ExamType.PRACTICAL,
                dateEpochDay = todayEpoch + 11,
                startMinuteOfDay = 14 * 60,
                durationMinutes = 90,
                location = "Systems Lab B14",
                weightPercent = 20f,
                maxScore = 100f,
                syllabusScope = "POSIX Threads, Mutexes & Reader-Writer Locks",
            ),
        )
        dao.insertExam(
            ExamEntity(
                courseId = math240,
                title = "Linear Algebra Quiz 3",
                examType = ExamType.QUIZ,
                dateEpochDay = todayEpoch + 3,
                startMinuteOfDay = 11 * 60 + 15,
                durationMinutes = 40,
                location = "Euler Center 112",
                weightPercent = 15f,
                maxScore = 50f,
                syllabusScope = "Eigenvalues & Orthogonal Projections",
            ),
        )

        // Assessments for GPA calculator
        dao.insertAssessments(
            listOf(
                AssessmentItemEntity(courseId = cs301, title = "Problem Set 1–3", category = AssessmentCategory.ASSIGNMENT, weightPercent = 20f, maxScore = 100f, earnedScore = 92f, isCompleted = true),
                AssessmentItemEntity(courseId = cs301, title = "Midterm I", category = AssessmentCategory.MIDTERM, weightPercent = 25f, maxScore = 100f, earnedScore = 88f, isCompleted = true),
                AssessmentItemEntity(courseId = cs301, title = "Midterm II", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = null, isCompleted = false, examId = cs301MidtermId),
                AssessmentItemEntity(courseId = math240, title = "Homework Sets", category = AssessmentCategory.ASSIGNMENT, weightPercent = 25f, maxScore = 100f, earnedScore = 86f, isCompleted = true),
                AssessmentItemEntity(courseId = math240, title = "Midterm Exam", category = AssessmentCategory.MIDTERM, weightPercent = 35f, maxScore = 100f, earnedScore = 81f, isCompleted = true),
                AssessmentItemEntity(courseId = cs320, title = "Shell & Scheduler Lab", category = AssessmentCategory.LAB, weightPercent = 30f, maxScore = 100f, earnedScore = 90f, isCompleted = true),
                AssessmentItemEntity(courseId = cs320, title = "Midterm Exam", category = AssessmentCategory.MIDTERM, weightPercent = 30f, maxScore = 100f, earnedScore = 84f, isCompleted = true),
                AssessmentItemEntity(courseId = eng210, title = "Policy Brief Draft", category = AssessmentCategory.PROJECT, weightPercent = 40f, maxScore = 100f, earnedScore = 95f, isCompleted = true),
            ),
        )

        // Tasks & Subtasks
        val task1Id = dao.insertTask(
            TaskEntity(
                title = "Implement Dijkstra & Bellman-Ford Lab",
                notes = "Benchmark runtime on sparse vs dense adjacency lists.",
                courseId = cs301,
                examId = cs301MidtermId,
                dueDateEpochDay = todayEpoch,
                dueMinuteOfDay = 18 * 60,
                priority = TaskPriority.HIGH,
                status = TaskStatus.IN_PROGRESS,
                isImportant = true,
                isUrgent = true,
                taskType = TaskType.LAB,
                reminderMinutesBefore = 60,
                estimatedMinutes = 90,
            ),
        )
        dao.insertSubtasks(
            listOf(
                SubtaskEntity(taskId = task1Id, title = "Write priority-queue min-heap comparator", isCompleted = true, sortOrder = 0),
                SubtaskEntity(taskId = task1Id, title = "Handle negative-cycle detection in Bellman-Ford", isCompleted = false, sortOrder = 1),
                SubtaskEntity(taskId = task1Id, title = "Export CSV timing table for report", isCompleted = false, sortOrder = 2),
            ),
        )

        dao.insertTask(
            TaskEntity(
                title = "Review Eigenvalue Diagonalization Proofs",
                courseId = math240,
                dueDateEpochDay = todayEpoch,
                dueMinuteOfDay = 20 * 60,
                priority = TaskPriority.MEDIUM,
                status = TaskStatus.TODO,
                isImportant = true,
                isUrgent = true,
                taskType = TaskType.EXAM_REVISION,
                estimatedMinutes = 45,
            ),
        )
        dao.insertTask(
            TaskEntity(
                title = "Debug Reader-Writer Semaphore Deadlock",
                courseId = cs320,
                examId = cs320PracticalId,
                dueDateEpochDay = todayEpoch - 1, // Overdue example
                dueMinuteOfDay = 17 * 60,
                priority = TaskPriority.HIGH,
                status = TaskStatus.TODO,
                isImportant = true,
                isUrgent = true,
                taskType = TaskType.ASSIGNMENT,
                estimatedMinutes = 60,
            ),
        )
        dao.insertTask(
            TaskEntity(
                title = "Outline Ethics Case Study Section 2",
                courseId = eng210,
                dueDateEpochDay = todayEpoch + 1,
                dueMinuteOfDay = 16 * 60,
                priority = TaskPriority.LOW,
                status = TaskStatus.TODO,
                isImportant = true,
                isUrgent = false,
                taskType = TaskType.ASSIGNMENT,
                estimatedMinutes = 40,
            ),
        )
        dao.insertTask(
            TaskEntity(
                title = "Read Chapter 15: Dynamic Programming",
                courseId = cs301,
                examId = cs301MidtermId,
                dueDateEpochDay = todayEpoch + 2,
                priority = TaskPriority.MEDIUM,
                status = TaskStatus.TODO,
                isImportant = true,
                isUrgent = false,
                taskType = TaskType.READING,
                estimatedMinutes = 50,
            ),
        )
        dao.insertTask(
            TaskEntity(
                title = "Submit Scholarship Renewal Form",
                dueDateEpochDay = todayEpoch + 4,
                priority = TaskPriority.LOW,
                status = TaskStatus.TODO,
                isImportant = false,
                isUrgent = true,
                taskType = TaskType.GENERAL,
                estimatedMinutes = 15,
            ),
        )
        dao.insertTask(
            TaskEntity(
                title = "Complete Asymptotic Bounds Worksheet",
                courseId = cs301,
                dueDateEpochDay = todayEpoch - 2,
                priority = TaskPriority.MEDIUM,
                status = TaskStatus.DONE,
                isImportant = true,
                isUrgent = false,
                taskType = TaskType.ASSIGNMENT,
                estimatedMinutes = 45,
                completedAtMillis = nowMillis - 86_400_000L,
            ),
        )

        // Focus sessions across the last 6 days for rich analytics
        val zone = ZoneId.systemDefault()
        val sessions = listOf(
            Triple(0L, cs301, 50),
            Triple(0L, math240, 25),
            Triple(1L, cs320, 50),
            Triple(1L, cs301, 25),
            Triple(2L, cs301, 75),
            Triple(3L, math240, 50),
            Triple(4L, eng210, 25),
            Triple(5L, cs320, 50),
        ).map { (daysAgo, courseId, mins) ->
            val end = today.minusDays(daysAgo).atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
            FocusSessionEntity(
                courseId = courseId,
                durationMinutes = mins,
                mode = if (mins >= 50) FocusMode.DEEP_WORK else FocusMode.POMODORO,
                startedAtMillis = end - mins * 60_000L,
                completedAtMillis = end,
            )
        }
        dao.insertFocusSessions(sessions)
    }
}
