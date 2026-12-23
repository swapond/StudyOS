package com.example.notifications

import android.content.Context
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
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = prefsRepo.preferencesFlow.first()
        ScholarWidgetUpdater.requestUpdate(applicationContext)

        if (!prefs.dailyDigestEnabled) return Result.success()

        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val todayDow = today.dayOfWeek.value

        val slotsToday = dao.observeAllClassSlots().first().count { it.dayOfWeek == todayDow }
        val tasksDueToday = dao.observeAllTasksWithSubtasks().first().count {
            it.task.status != TaskStatus.DONE && it.task.dueDateEpochDay != null && it.task.dueDateEpochDay <= todayEpoch
        }
        val upcomingExams = dao.observeAllExams().first().count {
            it.dateEpochDay in todayEpoch..(todayEpoch + 3)
        }

        if (slotsToday > 0 || tasksDueToday > 0 || upcomingExams > 0) {
            val summary = buildString {
                append("$slotsToday classes")
                append(" · $tasksDueToday tasks due")
                if (upcomingExams > 0) append(" · $upcomingExams exam${if (upcomingExams > 1) "s" else ""} soon")
            }
            ScholarNotificationHelper.showNotification(
                context = applicationContext,
                channelId = ScholarNotificationHelper.CHANNEL_DIGEST,
                notificationId = 9001,
                title = "Today in Scholar OS",
                body = summary,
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
