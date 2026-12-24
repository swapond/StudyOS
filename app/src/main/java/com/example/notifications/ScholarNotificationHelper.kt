package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ScholarNotificationHelper {
    const val CHANNEL_REMINDERS = "scholar_reminders"
    const val CHANNEL_FOCUS = "scholar_focus"
    const val CHANNEL_DIGEST = "scholar_digest"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Task & Exam Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Scheduled task deadlines and upcoming exam alerts"
        }
        val focus = NotificationChannel(
            CHANNEL_FOCUS,
            "Focus Timer",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Pomodoro and deep work session completion alerts"
        }
        val digest = NotificationChannel(
            CHANNEL_DIGEST,
            "Daily Academic Briefing",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Morning summary of today's classes, tasks, and exams"
        }
        manager.createNotificationChannels(listOf(reminders, focus, digest))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        taskIdForDoneAction: Long? = null,
        target: NotificationTarget? = null,
        priority: Int? = null,
        category: String? = null,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            target?.applyTo(this)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
        if (priority != null) builder.setPriority(priority)
        if (category != null) builder.setCategory(category)

        if (taskIdForDoneAction != null && taskIdForDoneAction > 0L) {
            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_MARK_TASK_DONE
                putExtra(ReminderReceiver.EXTRA_TASK_ID, taskIdForDoneAction)
                putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                (taskIdForDoneAction.toInt() + 10_000),
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Mark Done", donePending)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(android.app.AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
