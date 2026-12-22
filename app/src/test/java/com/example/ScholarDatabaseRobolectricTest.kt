package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AttendanceStatus
import com.example.data.local.CourseEntity
import com.example.data.local.ScholarDatabase
import com.example.data.local.SemesterEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.repository.SampleSemesterSeeder
import com.example.data.repository.ScholarRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScholarDatabaseRobolectricTest {

    private lateinit var db: ScholarDatabase
    private lateinit var repository: ScholarRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ScholarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.scholarDao()
        repository = ScholarRepository(dao, SampleSemesterSeeder(dao))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `sample semester seeder populates courses, tasks, syllabus, and exams`() = runTest {
        repository.loadSampleSemester()
        val courses = repository.activeCourses.first()
        val tasks = repository.tasksWithSubtasks.first()
        val exams = repository.exams.first()
        val syllabus = repository.syllabusTopics.first()

        assertEquals(4, courses.size)
        assertTrue(tasks.size >= 6)
        assertEquals(3, exams.size)
        assertTrue(syllabus.size >= 8)
    }

    @Test
    fun `task completion and attendance logging persist across flows`() = runTest {
        val semId = repository.saveSemester(
            SemesterEntity(name = "Fall", startDateEpochDay = 100L, endDateEpochDay = 200L),
        )
        val courseId = repository.saveCourseWithSlots(
            CourseEntity(semesterId = semId, code = "CS 200", name = "Systems"),
            emptyList(),
        )
        val taskId = repository.saveTask(
            TaskEntity(title = "Finish Assignment 1", courseId = courseId, priority = TaskPriority.HIGH),
            listOf("Draft outline", "Verify tests"),
        )

        val saved = repository.tasksWithSubtasks.first().first { it.task.id == taskId }
        assertEquals(2, saved.subtasks.size)

        repository.toggleTaskCompletion(saved.task)
        val afterToggle = repository.tasksWithSubtasks.first().first { it.task.id == taskId }
        assertEquals(TaskStatus.DONE, afterToggle.task.status)

        repository.logAttendance(courseId, LocalDate.now().toEpochDay(), null, AttendanceStatus.PRESENT)
        val records = repository.observeCourseAttendance(courseId).first()
        assertEquals(1, records.size)
        assertEquals(AttendanceStatus.PRESENT, records.first().status)
    }
}
