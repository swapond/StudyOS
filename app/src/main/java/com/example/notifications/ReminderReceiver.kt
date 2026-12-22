package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.ScholarDao
import com.example.data.local.TaskStatus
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
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
