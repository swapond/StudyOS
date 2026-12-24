package com.example.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.ScholarDao
import com.example.data.local.TaskStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.widget.ScholarWidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

@HiltWorker
class DailyDigestWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val dao: ScholarDao,
    private val prefsRepo: UserPreferencesRepository,
    private val scheduler: ReminderScheduler,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = prefsRepo.preferencesFlow.first()
        ScholarWidgetUpdater.requestUpdate(applicationContext)

        if (!prefs.dailyDigestEnabled) return Result.success()
        if (!ScholarNotificationHelper.hasNotificationPermission(applicationContext)) return Result.success()
        if (NotificationPolicy.isInQuietHours(prefs, System.currentTimeMillis())) return Result.success()

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val todayDow = today.dayOfWeek.value

        val slotsToday = dao.getAllClassSlotsSnapshot().count { it.dayOfWeek == todayDow }
        val tasksDueToday = dao.getAllTasksSnapshot().count {
            it.status != TaskStatus.DONE && it.dueDateEpochDay != null && it.dueDateEpochDay <= todayEpoch
        }
        val upcomingExams = dao.getAllExamsSnapshot().count {
            it.dateEpochDay in todayEpoch..(todayEpoch + 3)
        }

        val summary = NotificationPolicy.formatDigestBody(slotsToday, tasksDueToday, upcomingExams)
        if (summary.isNotBlank() && scheduler.shouldDeliverOnce("digest_$todayEpoch")) {
            ScholarNotificationHelper.showNotification(
                context = applicationContext,
                channelId = ScholarNotificationHelper.CHANNEL_DIGEST,
                notificationId = NotificationPolicy.NOTIF_ID_DAILY_DIGEST,
                title = "Today in Scholar OS",
                body = summary,
                target = NotificationTarget.Today,
                priority = NotificationCompat.PRIORITY_DEFAULT,
                category = NotificationCompat.CATEGORY_REMINDER,
            )
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "scholar_daily_digest"

        fun schedule(
            context: Context,
            hour: Int = 8,
            minute: Int = 0,
            keepExisting: Boolean = false,
        ) {
            val now = LocalDateTime.now()
            var nextRun = now.withHour(hour.coerceIn(0, 23)).withMinute(minute.coerceIn(0, 59)).withSecond(0)
            if (!nextRun.isAfter(now)) nextRun = nextRun.plusDays(1)
            val initialDelay = Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)

            val request = PeriodicWorkRequestBuilder<DailyDigestWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelay, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                if (keepExisting) ExistingPeriodicWorkPolicy.KEEP else ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }
    }
}
