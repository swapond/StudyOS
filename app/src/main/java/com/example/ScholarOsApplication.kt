package com.example

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.data.preferences.UserPreferencesRepository
import com.example.notifications.DailyDigestWorker
import com.example.notifications.ReminderScheduler
import com.example.notifications.ScholarNotificationHelper
import com.google.firebase.FirebaseApp
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class ScholarOsApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var prefsRepository: UserPreferencesRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        ScholarNotificationHelper.ensureChannels(this)
        // Sync digest worker and scheduled alarms off the main thread so Frame 1 is never delayed
        appScope.launch {
            runCatching {
                val prefs = prefsRepository.preferencesFlow.first()
                if (prefs.dailyDigestEnabled) {
                    DailyDigestWorker.schedule(
                        context = applicationContext,
                        hour = prefs.dailyDigestHour,
                        minute = prefs.dailyDigestMinute,
                        keepExisting = true,
                    )
                } else {
                    DailyDigestWorker.cancel(applicationContext)
                }
                reminderScheduler.rescheduleAll()
            }
        }
    }
}
