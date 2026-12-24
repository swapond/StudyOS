package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.FocusMode
import com.example.data.local.ScholarDao
import com.example.data.local.ExamEntity
import com.example.data.local.TaskEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceAlertLevel
import com.example.domain.CriticalAlertEvaluator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ScholarDao,
    private val prefsRepo: UserPreferencesRepository,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    suspend fun scheduleTaskReminder(task: TaskEntity) {
        if (!prefsRepo.preferencesFlow.first().remindersEnabled) {
            cancelTaskReminder(task.id)
            return
        }
        val dueDay = task.dueDateEpochDay ?: return
        val remindBefore = task.reminderMinutesBefore ?: return
        val dueMin = task.dueMinuteOfDay ?: (9 * 60)

        val triggerMillis = LocalDate.ofEpochDay(dueDay)
            .atTime(LocalTime.of(dueMin / 60, dueMin % 60))
            .minusMinutes(remindBefore.toLong())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        if (triggerMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TASK_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, task.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, task.title)
            putExtra(ReminderReceiver.EXTRA_BODY, "Task due soon in Scholar OS")
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, taskRequestCode(task.id))
        }
        scheduleExactOrFallback(taskRequestCode(task.id), triggerMillis, intent)
    }

    fun cancelTaskReminder(taskId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TASK_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            taskRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
            pi.cancel()
        }
    }

    suspend fun scheduleExamReminder(exam: ExamEntity) {
        cancelExamReminder(exam.id)
        if (!prefsRepo.preferencesFlow.first().remindersEnabled) return
        val minutesBefore = exam.reminderMinutesBefore
        if (minutesBefore == null) {
            return
        }
        val offsets = NotificationPolicy.examReminderOffsets(exam)
        offsets.forEachIndexed { index, offset ->
            val triggerMillis = LocalDate.ofEpochDay(exam.dateEpochDay)
                .atTime(LocalTime.of(exam.startMinuteOfDay / 60, exam.startMinuteOfDay % 60))
                .minusMinutes(offset.toLong())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            if (triggerMillis > System.currentTimeMillis()) {
                val requestCodes = NotificationPolicy.allExamRequestCodes(exam.id)
                val reqCode = requestCodes[index]
                val label = when {
                    offset >= 1440 -> "${offset / 1440}d"
                    offset >= 60 -> "${offset / 60}h"
                    else -> "${offset}m"
                }
                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ReminderReceiver.ACTION_EXAM_REMINDER
                    putExtra(ReminderReceiver.EXTRA_EXAM_ID, exam.id)
                    putExtra(ReminderReceiver.EXTRA_TITLE, "Upcoming ${exam.examType.label}: ${exam.title}")
                    putExtra(ReminderReceiver.EXTRA_BODY, "Starts in $label · Review your syllabus")
                    putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
                }
                scheduleExactOrFallback(reqCode, triggerMillis, intent)
            }
        }
    }

    fun cancelExamReminder(examId: Long) {
        val legacyRequestCode = 50_000 + examId.toInt()
        (NotificationPolicy.allExamRequestCodes(examId) + legacyRequestCode).forEach { requestCode ->
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_EXAM_REMINDER
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager?.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    suspend fun scheduleExamReminders(exam: ExamEntity) = scheduleExamReminder(exam)

    fun cancelExamReminders(examId: Long) = cancelExamReminder(examId)

    suspend fun rescheduleAll() {
        val tasks = dao.observeAllTasksWithSubtasks().first().map { it.task }
        val exams = dao.observeAllExams().first()
        tasks.forEach { cancelTaskReminder(it.id) }
        exams.forEach { cancelExamReminder(it.id) }
        if (prefsRepo.preferencesFlow.first().remindersEnabled) {
            tasks.filter { it.status != com.example.data.local.TaskStatus.DONE }.forEach { scheduleTaskReminder(it) }
            exams.forEach { scheduleExamReminder(it) }
        }
    }

    suspend fun cancelAllFromSnapshot() {
        dao.observeAllTasksWithSubtasks().first().forEach { cancelTaskReminder(it.task.id) }
        dao.observeAllExams().first().forEach { cancelExamReminder(it.id) }
    }

    suspend fun maybeNotifyCriticalAttendance(courseId: Long) {
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.criticalAttendanceAlertsEnabled) return
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        if (NotificationPolicy.isInQuietHours(prefs, now, zoneId)) return
        val course = dao.observeCourseById(courseId).first() ?: return
        val summary = AttendanceCalculator.calculate(
            records = dao.observeAttendanceForCourse(courseId).first(),
            targetPercent = course.attendanceTargetPercent,
            minimumPercent = course.attendanceMinimumPercent.coerceIn(30, course.attendanceTargetPercent),
        )
        val alertLevel = CriticalAlertEvaluator.attendanceAlertLevel(summary)
        if (alertLevel == AttendanceAlertLevel.NONE) return
        val eventKey = "critical_attendance_${course.id}_${alertLevel}_${summary.currentPercent.toInt()}"
        val state = context.getSharedPreferences(FOCUS_DELIVERY_PREFS, Context.MODE_PRIVATE)
        val deliveredKey = "delivered_$eventKey"
        if (state.getBoolean(deliveredKey, false)) return
        state.edit().putBoolean(deliveredKey, true).apply()
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_REMINDERS,
            notificationId = NotificationPolicy.criticalAttendanceNotificationId(course.id),
            title = if (alertLevel == AttendanceAlertLevel.CRITICAL) {
                "${course.code} below ${summary.minimumPercent}% minimum"
            } else {
                "${course.code} near ${summary.minimumPercent}% minimum"
            },
            body = "${summary.currentPercent.toInt()}% attendance",
            target = NotificationTarget.Course(course.id),
            priority = androidx.core.app.NotificationCompat.PRIORITY_HIGH,
            category = androidx.core.app.NotificationCompat.CATEGORY_STATUS,
        )
    }

    fun scheduleFocusCompletion(
        targetEndMillis: Long,
        isBreakPhase: Boolean,
        durationMinutes: Int,
        startedAtMillis: Long,
        courseId: Long?,
        taskId: Long?,
        topicId: Long?,
        mode: FocusMode = FocusMode.POMODORO,
    ) {
        val notificationId = if (isBreakPhase) {
            NotificationPolicy.NOTIF_ID_BREAK_COMPLETE
        } else {
            NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FOCUS_COMPLETION
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(ReminderReceiver.EXTRA_EVENT_KEY, focusEventKey(notificationId, targetEndMillis))
            putExtra(ReminderReceiver.EXTRA_TARGET_END_MILLIS, targetEndMillis)
            putExtra(ReminderReceiver.EXTRA_IS_BREAK_PHASE, isBreakPhase)
            putExtra(ReminderReceiver.EXTRA_DURATION_MINUTES, durationMinutes.coerceAtLeast(1))
            putExtra(ReminderReceiver.EXTRA_STARTED_AT_MILLIS, startedAtMillis)
            putExtra(ReminderReceiver.EXTRA_COURSE_ID, courseId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_TOPIC_ID, topicId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_FOCUS_MODE, mode.name)
        }
        scheduleExactOrFallback(notificationId, targetEndMillis, intent)
    }

    fun cancelAllFocusAlarms() {
        listOf(NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE, NotificationPolicy.NOTIF_ID_BREAK_COMPLETE).forEach { id ->
            val action = Intent(context, ReminderReceiver::class.java).apply {
                this.action = ReminderReceiver.ACTION_FOCUS_COMPLETION
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                action,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager?.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun wasDelivered(eventKey: String): Boolean =
        context.getSharedPreferences(FOCUS_DELIVERY_PREFS, Context.MODE_PRIVATE)
            .getString(LAST_FOCUS_EVENT_KEY, null) == eventKey

    @Synchronized
    fun shouldDeliverOnce(eventKey: String): Boolean {
        if (wasDelivered(eventKey)) return false
        context.getSharedPreferences(FOCUS_DELIVERY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(LAST_FOCUS_EVENT_KEY, eventKey)
            .apply()
        return true
    }

    private fun scheduleExactOrFallback(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val manager = alarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun taskRequestCode(taskId: Long): Int = (1000 + (taskId % 40_000)).toInt()

    private fun focusEventKey(notificationId: Int, targetEndMillis: Long) = "focus_${notificationId}_$targetEndMillis"

    private companion object {
        const val FOCUS_DELIVERY_PREFS = "focus_notification_delivery"
        const val LAST_FOCUS_EVENT_KEY = "last_focus_event_key"
    }
}
