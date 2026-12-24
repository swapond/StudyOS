package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.FocusMode
import com.example.data.local.ScholarDao
import com.example.data.local.TaskStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.widget.ScholarWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var dao: ScholarDao
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var repository: ScholarRepository
    @Inject lateinit var prefsRepo: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TASK_REMINDER -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Task Reminder"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Scheduled task in Scholar OS"
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 2001)
                ScholarNotificationHelper.showNotification(
                    context = context,
                    channelId = ScholarNotificationHelper.CHANNEL_REMINDERS,
                    notificationId = notifId,
                    title = title,
                    body = body,
                    taskIdForDoneAction = taskId.takeIf { it > 0L },
                    target = taskId.takeIf { it > 0L }?.let { NotificationTarget.Task(it) },
                )
            }
            ACTION_EXAM_REMINDER -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Upcoming Exam"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Check exam readiness in Scholar OS"
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 3001)
                ScholarNotificationHelper.showNotification(
                    context = context,
                    channelId = ScholarNotificationHelper.CHANNEL_REMINDERS,
                    notificationId = notifId,
                    title = title,
                    body = body,
                    target = intent.getLongExtra(EXTRA_EXAM_ID, -1L)
                        .takeIf { it > 0L }
                        ?.let { NotificationTarget.Exam(it) },
                )
            }
            ACTION_MARK_TASK_DONE -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
                if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
                if (taskId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            val task = dao.getTaskById(taskId)
                            if (task != null && task.status != TaskStatus.DONE) {
                                dao.updateTask(
                                    task.copy(
                                        status = TaskStatus.DONE,
                                        completedAtMillis = System.currentTimeMillis(),
                                    ),
                                )
                                ScholarWidgetUpdater.requestUpdate(context)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ACTION_FOCUS_COMPLETION -> {
                val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE)
                val eventKey = intent.getStringExtra(EXTRA_EVENT_KEY)
                    ?: "focus_${notificationId}_${intent.getLongExtra(EXTRA_TARGET_END_MILLIS, 0L)}"
                if (scheduler.shouldDeliverOnce(eventKey)) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK_PHASE, false)
                            if (!isBreak) {
                                val mode = intent.getStringExtra(EXTRA_FOCUS_MODE)
                                    ?.let { runCatching { FocusMode.valueOf(it) }.getOrNull() }
                                    ?: FocusMode.POMODORO
                                repository.logFocusSession(
                                    courseId = intent.getLongExtra(EXTRA_COURSE_ID, -1L).takeIf { it > 0L },
                                    taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it > 0L },
                                    durationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25),
                                    mode = mode,
                                    startedAtMillis = intent.getLongExtra(EXTRA_STARTED_AT_MILLIS, System.currentTimeMillis()),
                                    completedAtMillis = System.currentTimeMillis(),
                                    syllabusTopicId = intent.getLongExtra(EXTRA_TOPIC_ID, -1L).takeIf { it > 0L },
                                )
                            }
                            if (prefsRepo.preferencesFlow.first().focusAlertsEnabled) {
                                ScholarNotificationHelper.showNotification(
                                    context = context,
                                    channelId = ScholarNotificationHelper.CHANNEL_FOCUS,
                                    notificationId = notificationId,
                                    title = if (isBreak) "Break complete" else "Focus session complete",
                                    body = if (isBreak) "Ready for your next block" else "Your focus session is complete",
                                    target = NotificationTarget.Focus,
                                    priority = androidx.core.app.NotificationCompat.PRIORITY_HIGH,
                                    category = androidx.core.app.NotificationCompat.CATEGORY_ALARM,
                                )
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val tasks = dao.observeAllTasksWithSubtasks().first()
                        tasks.filter { it.task.status != TaskStatus.DONE && it.task.reminderMinutesBefore != null }
                            .forEach { scheduler.scheduleTaskReminder(it.task) }
                        dao.observeAllExams().first().forEach { scheduler.scheduleExamReminder(it) }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.scholaros.app.ACTION_TASK_REMINDER"
        const val ACTION_EXAM_REMINDER = "com.scholaros.app.ACTION_EXAM_REMINDER"
        const val ACTION_MARK_TASK_DONE = "com.scholaros.app.ACTION_MARK_TASK_DONE"
        const val ACTION_FOCUS_COMPLETION = "com.scholaros.app.ACTION_FOCUS_COMPLETION"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_EXAM_ID = "extra_exam_id"
        const val EXTRA_EVENT_KEY = "extra_event_key"
        const val EXTRA_TARGET_END_MILLIS = "extra_target_end_millis"
        const val EXTRA_IS_BREAK_PHASE = "extra_is_break_phase"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_STARTED_AT_MILLIS = "extra_started_at_millis"
        const val EXTRA_COURSE_ID = "extra_course_id"
        const val EXTRA_TOPIC_ID = "extra_topic_id"
        const val EXTRA_FOCUS_MODE = "extra_focus_mode"
    }
}
