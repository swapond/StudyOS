package com.example

import android.content.Intent
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.preferences.UserPreferences
import com.example.notifications.NotificationPolicy
import com.example.notifications.NotificationTarget
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationSystemTest {

    @Test
    fun `exam reminder offsets include 3 days, 1 day, and 1 hour plus custom offset`() {
        val standardExam = ExamEntity(
            id = 1L,
            courseId = 1L,
            title = "Midterm",
            examType = ExamType.MIDTERM,
            dateEpochDay = LocalDate.now().plusDays(7).toEpochDay(),
            startMinuteOfDay = 9 * 60,
            reminderMinutesBefore = 1440,
        )
        assertEquals(listOf(4320, 1440, 60), NotificationPolicy.examReminderOffsets(standardExam))

        val customExam = standardExam.copy(reminderMinutesBefore = 180)
        assertEquals(listOf(4320, 1440, 180, 60), NotificationPolicy.examReminderOffsets(customExam))

        val disabledExam = standardExam.copy(reminderMinutesBefore = null)
        assertTrue(NotificationPolicy.examReminderOffsets(disabledExam).isEmpty())
    }

    @Test
    fun `request codes remain disjoint across all notification categories`() {
        val task = NotificationPolicy.taskRequestCode(1L)
        val taskDone = NotificationPolicy.taskDoneRequestCode(1L)
        val exams = NotificationPolicy.allExamRequestCodes(1L).toSet()
        val classReq = NotificationPolicy.classRequestCode(1L)
        val attendanceReq = NotificationPolicy.attendanceRequestCode(1L)
        val criticalReq = NotificationPolicy.criticalAttendanceNotificationId(1L)

        val all = mutableListOf(
            task,
            taskDone,
            classReq,
            attendanceReq,
            criticalReq,
            NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE,
            NotificationPolicy.NOTIF_ID_BREAK_COMPLETE,
            NotificationPolicy.NOTIF_ID_DAILY_DIGEST,
        )
        all.addAll(exams)

        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun `quiet hours handles overnight and daytime windows and defers to exit`() {
        val zone = ZoneId.of("UTC")
        val overnight = UserPreferences(
            quietHoursEnabled = true,
            quietHoursStartMinutes = 22 * 60,
            quietHoursEndMinutes = 7 * 60,
        )
        val lateNight = ZonedDateTime.of(2026, 5, 10, 23, 30, 0, 0, zone).toInstant().toEpochMilli()
        val earlyMorning = ZonedDateTime.of(2026, 5, 11, 6, 15, 0, 0, zone).toInstant().toEpochMilli()
        val noon = ZonedDateTime.of(2026, 5, 11, 12, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertTrue(NotificationPolicy.isInQuietHours(overnight, lateNight, zone))
        assertTrue(NotificationPolicy.isInQuietHours(overnight, earlyMorning, zone))
        assertFalse(NotificationPolicy.isInQuietHours(overnight, noon, zone))

        val deferredFromNight = Instant.ofEpochMilli(
            NotificationPolicy.deferOutOfQuietHours(overnight, lateNight, zone),
        ).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 5, 11, 7, 0), deferredFromNight)

        val deferredFromMorning = Instant.ofEpochMilli(
            NotificationPolicy.deferOutOfQuietHours(overnight, earlyMorning, zone),
        ).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(2026, 5, 11, 7, 0), deferredFromMorning)

        assertEquals(noon, NotificationPolicy.deferOutOfQuietHours(overnight, noon, zone))

        val daytime = UserPreferences(
            quietHoursEnabled = true,
            quietHoursStartMinutes = 13 * 60,
            quietHoursEndMinutes = 15 * 60,
        )
        assertTrue(NotificationPolicy.isInQuietHours(daytime, ZonedDateTime.of(2026, 5, 11, 13, 45, 0, 0, zone).toInstant().toEpochMilli(), zone))
        assertFalse(NotificationPolicy.isInQuietHours(daytime, ZonedDateTime.of(2026, 5, 11, 15, 0, 0, 0, zone).toInstant().toEpochMilli(), zone))
    }

    @Test
    fun `weekly class occurrence wraps to next week once passed`() {
        val zone = ZoneId.of("UTC")
        // Monday May 11, 2026 09:00 UTC
        val now = ZonedDateTime.of(2026, 5, 11, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        // Same day 10:00 with -15m lead => 09:45 today
        val upcoming = Instant.ofEpochMilli(
            NotificationPolicy.nextWeeklyOccurrenceMillis(
                dayOfWeek = 1,
                minuteOfDay = 10 * 60,
                nowMillis = now,
                offsetMinutes = -15,
                zoneId = zone,
            ),
        ).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(LocalDate.of(2026, 5, 11), LocalTime.of(9, 45)), upcoming)

        // Same day 08:30 with -15m lead => already passed, wraps to next Monday
        val nextWeek = Instant.ofEpochMilli(
            NotificationPolicy.nextWeeklyOccurrenceMillis(
                dayOfWeek = 1,
                minuteOfDay = 8 * 60 + 30,
                nowMillis = now,
                offsetMinutes = -15,
                zoneId = zone,
            ),
        ).atZone(zone).toLocalDateTime()
        assertEquals(LocalDateTime.of(LocalDate.of(2026, 5, 18), LocalTime.of(8, 15)), nextWeek)
    }

    @Test
    fun `morning briefing copy uses concise singular and plural labels`() {
        assertEquals("1 class · 1 task due · 1 exam soon", NotificationPolicy.formatDigestBody(1, 1, 1))
        assertEquals("3 classes · 2 tasks due", NotificationPolicy.formatDigestBody(3, 2, 0))
        assertEquals("", NotificationPolicy.formatDigestBody(0, 0, 0))
    }

    @Test
    fun `notification target intent extras round trip accurately`() {
        val taskIntent = Intent().apply {
            putExtra(NotificationTarget.EXTRA_NAV_TARGET, "task")
            putExtra(NotificationTarget.EXTRA_TARGET_ID, 42L)
        }
        assertEquals(NotificationTarget.Task(42L), NotificationTarget.fromIntent(taskIntent))

        val examIntent = Intent().apply {
            putExtra(NotificationTarget.EXTRA_NAV_TARGET, "exam")
            putExtra(NotificationTarget.EXTRA_TARGET_ID, 7L)
        }
        assertEquals(NotificationTarget.Exam(7L), NotificationTarget.fromIntent(examIntent))

        val courseIntent = Intent().apply {
            putExtra(NotificationTarget.EXTRA_NAV_TARGET, "course")
            putExtra(NotificationTarget.EXTRA_TARGET_ID, 9L)
        }
        assertEquals(NotificationTarget.Course(9L), NotificationTarget.fromIntent(courseIntent))

        val focusIntent = Intent().apply {
            putExtra(NotificationTarget.EXTRA_NAV_TARGET, "focus")
        }
        assertEquals(NotificationTarget.Focus, NotificationTarget.fromIntent(focusIntent))

        assertNull(NotificationTarget.fromIntent(Intent()))
    }

    @Test
    fun `notification helper creates all channels and delivers monochromatic notification with deep link when granted`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(context)
        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        val posted = com.example.notifications.ScholarNotificationHelper.showNotification(
            context = context,
            channelId = com.example.notifications.ScholarNotificationHelper.CHANNEL_REMINDERS,
            notificationId = NotificationPolicy.examRequestCode(5L, 0),
            title = "Algorithms Midterm",
            body = "Midterm in 1 day · 10:00 AM",
            target = NotificationTarget.Exam(5L),
        )
        assertTrue(posted)

        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        val shadowNm = org.robolectric.Shadows.shadowOf(nm)
        assertEquals(6, nm.notificationChannels.size)
        assertEquals(1, shadowNm.allNotifications.size)

        val postedNotification = shadowNm.getNotification(NotificationPolicy.examRequestCode(5L, 0))
        assertEquals(R.drawable.ic_stat_scholar, postedNotification.smallIcon.resId)
        assertEquals("Algorithms Midterm", postedNotification.extras.getString(android.app.Notification.EXTRA_TITLE))
        assertEquals("Midterm in 1 day · 10:00 AM", postedNotification.extras.getString(android.app.Notification.EXTRA_TEXT))

        val savedIntent = org.robolectric.Shadows.shadowOf(postedNotification.contentIntent).savedIntent
        assertEquals(NotificationTarget.Exam(5L), NotificationTarget.fromIntent(savedIntent))
    }

    @Test
    fun `notification helper fails gracefully without posting when permission is denied`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowApp = org.robolectric.Shadows.shadowOf(context)
        shadowApp.denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        val posted = com.example.notifications.ScholarNotificationHelper.showNotification(
            context = context,
            channelId = com.example.notifications.ScholarNotificationHelper.CHANNEL_REMINDERS,
            notificationId = 12345,
            title = "Blocked",
            body = "Should not post",
        )
        assertFalse(posted)

        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        val shadowNm = org.robolectric.Shadows.shadowOf(nm)
        assertTrue(shadowNm.allNotifications.isEmpty())
    }
}
