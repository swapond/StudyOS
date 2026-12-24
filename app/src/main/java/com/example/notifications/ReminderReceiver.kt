package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.ScholarDao
import com.example.data.local.TaskStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.formatMinuteOfDay
import com.example.widget.ScholarWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var dao: ScholarDao
    @Inject lateinit var prefsRepo: UserPreferencesRepository
    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAction(context.applicationContext, intent, action)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAction(context: Context, intent: Intent, action: String) {
        when (action) {
            ACTION_TASK_REMINDER -> handleTaskReminder(context, intent)
            ACTION_EXAM_REMINDER -> handleExamReminder(context, intent)
            ACTION_CLASS_REMINDER -> handleClassReminder(context, intent)
            ACTION_ATTENDANCE_REMINDER -> handleAttendanceReminder(context, intent)
            ACTION_FOCUS_COMPLETE -> handleFocusComplete(context, intent)
            ACTION_MARK_TASK_DONE -> handleMarkTaskDone(context, intent)
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                scheduler.rescheduleAll()
            }
        }
    }

    private suspend fun handleTaskReminder(context: Context, intent: Intent) {
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.remindersEnabled) return

        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return
        val task = dao.getTaskById(taskId) ?: return
        if (task.status == TaskStatus.DONE || task.reminderMinutesBefore == null) return

        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NotificationPolicy.taskRequestCode(taskId))
        val now = System.currentTimeMillis()
        if (NotificationPolicy.isInQuietHours(prefs, now)) {
            val deferred = NotificationPolicy.deferOutOfQuietHours(prefs, now)
            if (deferred > now) {
                scheduler.deferAlarm(notifId, deferred, Intent(intent).setClass(context, ReminderReceiver::class.java))
            }
            return
        }

        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY) ?: "task_${taskId}_${task.dueDateEpochDay}"
        if (!scheduler.shouldDeliverOnce(eventKey)) return

        val body = task.dueMinuteOfDay?.let { "Due at ${formatMinuteOfDay(it)}" }
            ?: intent.getStringExtra(EXTRA_BODY)
            ?: "Due soon"
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_REMINDERS,
            notificationId = notifId,
            title = task.title,
            body = body,
            target = NotificationTarget.Task(task.id),
            taskIdForDoneAction = task.id,
            priority = NotificationCompat.PRIORITY_HIGH,
            category = NotificationCompat.CATEGORY_REMINDER,
        )
    }

    private suspend fun handleExamReminder(context: Context, intent: Intent) {
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.remindersEnabled) return

        val examId = intent.getLongExtra(EXTRA_EXAM_ID, -1L)
        if (examId <= 0L) return
        val exam = dao.getExamById(examId) ?: return
        if (exam.reminderMinutesBefore == null) return

        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NotificationPolicy.examRequestCode(examId, 0))
        val now = System.currentTimeMillis()
        if (NotificationPolicy.isInQuietHours(prefs, now)) {
            val deferred = NotificationPolicy.deferOutOfQuietHours(prefs, now)
            if (deferred > now) {
                scheduler.deferAlarm(notifId, deferred, Intent(intent).setClass(context, ReminderReceiver::class.java))
            }
            return
        }

        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY) ?: "exam_${examId}_$notifId"
        if (!scheduler.shouldDeliverOnce(eventKey)) return

        val body = intent.getStringExtra(EXTRA_BODY)
            ?: "${exam.examType.label} · ${formatMinuteOfDay(exam.startMinuteOfDay)}"
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_REMINDERS,
            notificationId = notifId,
            title = exam.title,
            body = body,
            target = NotificationTarget.Exam(exam.id),
            priority = NotificationCompat.PRIORITY_HIGH,
            category = NotificationCompat.CATEGORY_REMINDER,
        )
    }

    private suspend fun handleClassReminder(context: Context, intent: Intent) {
        val slotId = intent.getLongExtra(EXTRA_SLOT_ID, -1L)
        val courseId = intent.getLongExtra(EXTRA_COURSE_ID, -1L)
        if (slotId <= 0L || courseId <= 0L) return

        val slot = dao.getClassSlotById(slotId) ?: return
        val course = dao.getCourseById(courseId) ?: return
        if (course.isArchived) return

        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.classRemindersEnabled) return

        // Re-arm for next week regardless of quiet hours
        scheduler.scheduleClassReminder(slot, course)

        if (NotificationPolicy.isInQuietHours(prefs, System.currentTimeMillis())) return

        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY) ?: "class_${slotId}_${LocalDate.now().toEpochDay()}"
        if (!scheduler.shouldDeliverOnce(eventKey)) return

        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NotificationPolicy.classRequestCode(slotId))
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_CLASSES,
            notificationId = notifId,
            title = "${course.code} ${slot.sessionType.label}",
            body = "Starts at ${formatMinuteOfDay(slot.startMinuteOfDay)}",
            target = NotificationTarget.Course(course.id),
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_EVENT,
        )
    }

    private suspend fun handleAttendanceReminder(context: Context, intent: Intent) {
        val slotId = intent.getLongExtra(EXTRA_SLOT_ID, -1L)
        val courseId = intent.getLongExtra(EXTRA_COURSE_ID, -1L)
        if (slotId <= 0L || courseId <= 0L) return

        val slot = dao.getClassSlotById(slotId) ?: return
        val course = dao.getCourseById(courseId) ?: return
        if (course.isArchived) return

        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.attendanceRemindersEnabled) return

        // Re-arm for next week regardless of whether today is already logged
        scheduler.scheduleAttendancePrompt(slot, course)

        if (NotificationPolicy.isInQuietHours(prefs, System.currentTimeMillis())) return

        // Skip prompting if attendance was already logged today for this slot or course
        val todayEpoch = LocalDate.now().toEpochDay()
        val loggedForSlot = dao.findAttendanceRecord(course.id, todayEpoch, slot.id)
        val loggedGeneral = dao.findAttendanceRecord(course.id, todayEpoch, null)
        if (loggedForSlot != null || loggedGeneral != null) return

        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY) ?: "attendance_${slotId}_$todayEpoch"
        if (!scheduler.shouldDeliverOnce(eventKey)) return

        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NotificationPolicy.attendanceRequestCode(slotId))
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_ATTENDANCE,
            notificationId = notifId,
            title = "Log attendance · ${course.code}",
            body = "Mark today's ${slot.sessionType.label.lowercase()}",
            target = NotificationTarget.Course(course.id),
            priority = NotificationCompat.PRIORITY_DEFAULT,
            category = NotificationCompat.CATEGORY_REMINDER,
        )
    }

    private suspend fun handleFocusComplete(context: Context, intent: Intent) {
        val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK, false)
        val durationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25).coerceAtLeast(1)
        val startedAtMillis = intent.getLongExtra(EXTRA_STARTED_AT_MILLIS, 0L)
        val courseId = intent.getLongExtra(EXTRA_COURSE_ID, -1L).takeIf { it > 0L }
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it > 0L }
        val topicId = intent.getLongExtra(EXTRA_TOPIC_ID, -1L).takeIf { it > 0L }
        val notifId = intent.getIntExtra(
            EXTRA_NOTIFICATION_ID,
            if (isBreak) NotificationPolicy.NOTIF_ID_BREAK_COMPLETE else NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE,
        )
        val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY) ?: "focus_${notifId}_$startedAtMillis"

        if (!isBreak && startedAtMillis > 0L) {
            val existing = dao.findFocusSessionByStart(startedAtMillis)
            if (existing == null) {
                val now = System.currentTimeMillis()
                dao.insertFocusSession(
                    FocusSessionEntity(
                        courseId = courseId,
                        taskId = taskId,
                        durationMinutes = durationMinutes,
                        mode = FocusMode.POMODORO,
                        startedAtMillis = startedAtMillis,
                        completedAtMillis = now,
                        syllabusTopicId = topicId,
                    ),
                )
            }
        }

        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.focusAlertsEnabled) return
        if (!scheduler.shouldDeliverOnce(eventKey)) return

        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_FOCUS,
            notificationId = notifId,
            title = if (isBreak) "Break complete" else "Focus session complete",
            body = if (isBreak) "Ready for your next block" else "Logged ${durationMinutes}m",
            target = NotificationTarget.Focus,
            priority = NotificationCompat.PRIORITY_HIGH,
            category = NotificationCompat.CATEGORY_ALARM,
        )
    }

    private suspend fun handleMarkTaskDone(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notifId > 0) ScholarNotificationHelper.cancelNotification(context, notifId)
        if (taskId <= 0L) return

        val task = dao.getTaskById(taskId)
        if (task != null && task.status != TaskStatus.DONE) {
            dao.updateTask(
                task.copy(
                    status = TaskStatus.DONE,
                    completedAtMillis = System.currentTimeMillis(),
                ),
            )
            scheduler.cancelTaskReminder(taskId)
            ScholarWidgetUpdater.requestUpdate(context)
        }
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.scholaros.app.ACTION_TASK_REMINDER"
        const val ACTION_EXAM_REMINDER = "com.scholaros.app.ACTION_EXAM_REMINDER"
        const val ACTION_CLASS_REMINDER = "com.scholaros.app.ACTION_CLASS_REMINDER"
        const val ACTION_ATTENDANCE_REMINDER = "com.scholaros.app.ACTION_ATTENDANCE_REMINDER"
        const val ACTION_FOCUS_COMPLETE = "com.scholaros.app.ACTION_FOCUS_COMPLETE"
        const val ACTION_MARK_TASK_DONE = "com.scholaros.app.ACTION_MARK_TASK_DONE"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_COURSE_ID = "extra_course_id"
        const val EXTRA_SLOT_ID = "extra_slot_id"
        const val EXTRA_TOPIC_ID = "extra_topic_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_EVENT_KEY = "extra_event_key"
        const val EXTRA_IS_BREAK = "extra_is_break"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_STARTED_AT_MILLIS = "extra_started_at_millis"
    }
}
