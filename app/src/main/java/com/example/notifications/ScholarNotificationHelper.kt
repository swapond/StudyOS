package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

sealed interface NotificationTarget {
    data object Today : NotificationTarget
    data object Focus : NotificationTarget
    data class Task(val taskId: Long) : NotificationTarget
    data class Exam(val examId: Long) : NotificationTarget
    data class Course(val courseId: Long) : NotificationTarget

    fun writeToIntent(intent: Intent) {
        when (this) {
            Today -> intent.putExtra(EXTRA_NAV_TARGET, TARGET_TODAY)
            Focus -> intent.putExtra(EXTRA_NAV_TARGET, TARGET_FOCUS)
            is Task -> {
                intent.putExtra(EXTRA_NAV_TARGET, TARGET_TASK)
                intent.putExtra(EXTRA_TARGET_ID, taskId)
            }
            is Exam -> {
                intent.putExtra(EXTRA_NAV_TARGET, TARGET_EXAM)
                intent.putExtra(EXTRA_TARGET_ID, examId)
            }
            is Course -> {
                intent.putExtra(EXTRA_NAV_TARGET, TARGET_COURSE)
                intent.putExtra(EXTRA_TARGET_ID, courseId)
            }
        }
    }

    companion object {
        const val EXTRA_NAV_TARGET = "extra_nav_target"
        const val EXTRA_TARGET_ID = "extra_target_id"

        private const val TARGET_TODAY = "today"
        private const val TARGET_FOCUS = "focus"
        private const val TARGET_TASK = "task"
        private const val TARGET_EXAM = "exam"
        private const val TARGET_COURSE = "course"

        fun fromIntent(intent: Intent?): NotificationTarget? {
            if (intent == null) return null
            val target = intent.getStringExtra(EXTRA_NAV_TARGET) ?: return null
            val id = intent.getLongExtra(EXTRA_TARGET_ID, -1L)
            return when (target) {
                TARGET_TODAY -> Today
                TARGET_FOCUS -> Focus
                TARGET_TASK -> id.takeIf { it > 0L }?.let { Task(it) }
                TARGET_EXAM -> id.takeIf { it > 0L }?.let { Exam(it) }
                TARGET_COURSE -> id.takeIf { it > 0L }?.let { Course(it) }
                else -> null
            }
        }
    }
}

object ScholarNotificationHelper {
    const val CHANNEL_REMINDERS = "scholar_reminders"
    const val CHANNEL_CLASSES = "scholar_classes"
    const val CHANNEL_ATTENDANCE = "scholar_attendance"
    const val CHANNEL_CRITICAL_ALERTS = "scholar_critical_alerts"
    const val CHANNEL_FOCUS = "scholar_focus"
    const val CHANNEL_DIGEST = "scholar_digest"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Task & Exam Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Scheduled task deadlines and upcoming exam alerts"
            },
            NotificationChannel(
                CHANNEL_CLASSES,
                "Class Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Upcoming class session reminders"
            },
            NotificationChannel(
                CHANNEL_ATTENDANCE,
                "Attendance Prompts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Post-class prompts to log attendance"
            },
            NotificationChannel(
                CHANNEL_CRITICAL_ALERTS,
                "Critical Attendance Warnings",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when course attendance falls below the configured minimum"
            },
            NotificationChannel(
                CHANNEL_FOCUS,
                "Focus Timer",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Focus and break completion alerts"
            },
            NotificationChannel(
                CHANNEL_DIGEST,
                "Morning Academic Briefing",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Daily morning summary of classes, tasks, and exams"
            },
        )
        manager.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(AlarmManager::class.java)
            manager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        target: NotificationTarget = NotificationTarget.Today,
        taskIdForDoneAction: Long? = null,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT,
        category: String = NotificationCompat.CATEGORY_REMINDER,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            target.writeToIntent(this)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_scholar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(priority)
            .setCategory(category)

        if (taskIdForDoneAction != null && taskIdForDoneAction > 0L) {
            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_MARK_TASK_DONE
                putExtra(ReminderReceiver.EXTRA_TASK_ID, taskIdForDoneAction)
                putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                NotificationPolicy.taskDoneRequestCode(taskIdForDoneAction),
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Mark Done", donePending)
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}
