package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ExamEntity
import com.example.data.local.TaskEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleTaskReminder(task: TaskEntity) {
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

    fun scheduleExamReminder(exam: ExamEntity) {
        val minutesBefore = exam.reminderMinutesBefore
        if (minutesBefore == null) {
            cancelExamReminder(exam.id)
            return
        }
        val triggerMillis = LocalDate.ofEpochDay(exam.dateEpochDay)
            .atTime(LocalTime.of(exam.startMinuteOfDay / 60, exam.startMinuteOfDay % 60))
            .minusMinutes(minutesBefore.toLong())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        if (triggerMillis <= System.currentTimeMillis()) return

        val reqCode = 50_000 + exam.id.toInt()
        val label = when {
            minutesBefore >= 1440 -> "${minutesBefore / 1440}d"
            minutesBefore >= 60 -> "${minutesBefore / 60}h"
            else -> "${minutesBefore}m"
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_EXAM_REMINDER
            putExtra(ReminderReceiver.EXTRA_TITLE, "Upcoming ${exam.examType.label}: ${exam.title}")
            putExtra(ReminderReceiver.EXTRA_BODY, "Starts in $label · Review your syllabus")
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
        }
        scheduleExactOrFallback(reqCode, triggerMillis, intent)
    }

    fun cancelExamReminder(examId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_EXAM_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            50_000 + examId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
            pi.cancel()
        }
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
}
