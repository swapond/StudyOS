package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ScholarDao
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.AttendanceCalculator
import com.example.domain.AttendanceHealth
import com.example.domain.formatMinuteOfDay
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ScholarDao,
    private val prefsRepo: UserPreferencesRepository,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    private val dedupePrefs by lazy {
        context.getSharedPreferences(PREFS_DEDUPE, Context.MODE_PRIVATE)
    }

    // ---- Deduplication ----

    @Synchronized
    fun shouldDeliverOnce(eventKey: String, ttlMillis: Long = DEFAULT_DEDUPE_TTL_MS): Boolean {
        val now = System.currentTimeMillis()
        pruneExpiredKeys(now, ttlMillis)
        val previous = dedupePrefs.getLong(eventKey, 0L)
        if (previous > 0L && (now - previous) < ttlMillis) {
            return false
        }
        dedupePrefs.edit().putLong(eventKey, now).apply()
        return true
    }

    @Synchronized
    fun wasDelivered(eventKey: String, ttlMillis: Long = DEFAULT_DEDUPE_TTL_MS): Boolean {
        val previous = dedupePrefs.getLong(eventKey, 0L)
        return previous > 0L && (System.currentTimeMillis() - previous) < ttlMillis
    }

    private fun pruneExpiredKeys(now: Long, ttlMillis: Long) {
        val all = dedupePrefs.all
        if (all.size < 80) return
        val editor = dedupePrefs.edit()
        var removed = 0
        for ((key, value) in all) {
            val ts = value as? Long ?: 0L
            if (now - ts >= ttlMillis) {
                editor.remove(key)
                removed++
            }
        }
        if (removed > 0) editor.apply()
    }

    // ---- Task reminders ----

    fun scheduleTaskReminder(task: TaskEntity) {
        cancelTaskReminder(task.id)
        if (task.status == TaskStatus.DONE) return
        val dueDay = task.dueDateEpochDay ?: return
        val remindBefore = task.reminderMinutesBefore ?: return
        val dueMin = task.dueMinuteOfDay ?: (9 * 60)

        val triggerMillis = LocalDate.ofEpochDay(dueDay)
            .atTime(LocalTime.of((dueMin / 60).coerceIn(0, 23), (dueMin % 60).coerceIn(0, 59)))
            .minusMinutes(remindBefore.toLong())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        if (triggerMillis <= System.currentTimeMillis()) return

        val reqCode = NotificationPolicy.taskRequestCode(task.id)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TASK_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, task.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, task.title)
            putExtra(ReminderReceiver.EXTRA_BODY, "Due at ${formatMinuteOfDay(dueMin)}")
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
            putExtra(ReminderReceiver.EXTRA_EVENT_KEY, "task_${task.id}_$triggerMillis")
        }
        scheduleExactOrFallback(reqCode, triggerMillis, intent)
    }

    fun cancelTaskReminder(taskId: Long) {
        val reqCode = NotificationPolicy.taskRequestCode(taskId)
        cancelPendingAlarm(reqCode, ReminderReceiver.ACTION_TASK_REMINDER)
        ScholarNotificationHelper.cancelNotification(context, reqCode)
    }

    // ---- Exam reminders (3 days, 1 day, 1 hour + optional custom offset) ----

    fun scheduleExamReminders(exam: ExamEntity) {
        cancelExamReminders(exam.id)
        val offsets = NotificationPolicy.examReminderOffsets(exam)
        if (offsets.isEmpty()) return

        val examStart = LocalDate.ofEpochDay(exam.dateEpochDay)
            .atTime(
                LocalTime.of(
                    (exam.startMinuteOfDay / 60).coerceIn(0, 23),
                    (exam.startMinuteOfDay % 60).coerceIn(0, 59),
                ),
            )
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()

        offsets.forEachIndexed { slotIndex, minutesBefore ->
            val triggerMillis = examStart
                .minusMinutes(minutesBefore.toLong())
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            if (triggerMillis <= now) return@forEachIndexed

            val reqCode = NotificationPolicy.examRequestCode(exam.id, slotIndex)
            val leadLabel = NotificationPolicy.formatLeadLabel(minutesBefore)
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_EXAM_REMINDER
                putExtra(ReminderReceiver.EXTRA_EXAM_ID, exam.id)
                putExtra(ReminderReceiver.EXTRA_TITLE, exam.title)
                putExtra(
                    ReminderReceiver.EXTRA_BODY,
                    "${exam.examType.label} in $leadLabel · ${formatMinuteOfDay(exam.startMinuteOfDay)}",
                )
                putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
                putExtra(ReminderReceiver.EXTRA_EVENT_KEY, "exam_${exam.id}_${minutesBefore}_$triggerMillis")
            }
            scheduleExactOrFallback(reqCode, triggerMillis, intent)
        }
    }

    fun cancelExamReminders(examId: Long) {
        NotificationPolicy.allExamRequestCodes(examId).forEach { reqCode ->
            cancelPendingAlarm(reqCode, ReminderReceiver.ACTION_EXAM_REMINDER)
            ScholarNotificationHelper.cancelNotification(context, reqCode)
        }
    }

    // ---- Class reminders & post-class attendance prompts ----

    fun scheduleClassReminder(slot: ClassSlotEntity, course: CourseEntity) {
        val now = System.currentTimeMillis()
        val triggerMillis = NotificationPolicy.nextWeeklyOccurrenceMillis(
            dayOfWeek = slot.dayOfWeek,
            minuteOfDay = slot.startMinuteOfDay,
            nowMillis = now,
            offsetMinutes = -NotificationPolicy.CLASS_REMINDER_LEAD_MINUTES,
        )
        val reqCode = NotificationPolicy.classRequestCode(slot.id)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_CLASS_REMINDER
            putExtra(ReminderReceiver.EXTRA_SLOT_ID, slot.id)
            putExtra(ReminderReceiver.EXTRA_COURSE_ID, course.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, "${course.code} ${slot.sessionType.label}")
            putExtra(
                ReminderReceiver.EXTRA_BODY,
                "Starts at ${formatMinuteOfDay(slot.startMinuteOfDay)}",
            )
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
            putExtra(ReminderReceiver.EXTRA_EVENT_KEY, "class_${slot.id}_$triggerMillis")
        }
        scheduleExactOrFallback(reqCode, triggerMillis, intent)
    }

    fun scheduleAttendancePrompt(slot: ClassSlotEntity, course: CourseEntity) {
        val now = System.currentTimeMillis()
        val triggerMillis = NotificationPolicy.nextWeeklyOccurrenceMillis(
            dayOfWeek = slot.dayOfWeek,
            minuteOfDay = slot.endMinuteOfDay,
            nowMillis = now,
            offsetMinutes = NotificationPolicy.ATTENDANCE_PROMPT_DELAY_MINUTES,
        )
        val reqCode = NotificationPolicy.attendanceRequestCode(slot.id)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_ATTENDANCE_REMINDER
            putExtra(ReminderReceiver.EXTRA_SLOT_ID, slot.id)
            putExtra(ReminderReceiver.EXTRA_COURSE_ID, course.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, "Log attendance · ${course.code}")
            putExtra(
                ReminderReceiver.EXTRA_BODY,
                "Mark today's ${slot.sessionType.label.lowercase()}",
            )
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, reqCode)
            putExtra(ReminderReceiver.EXTRA_EVENT_KEY, "attendance_${slot.id}_$triggerMillis")
        }
        scheduleExactOrFallback(reqCode, triggerMillis, intent)
    }

    fun cancelSlotReminders(slotId: Long) {
        val classCode = NotificationPolicy.classRequestCode(slotId)
        cancelPendingAlarm(classCode, ReminderReceiver.ACTION_CLASS_REMINDER)
        ScholarNotificationHelper.cancelNotification(context, classCode)

        val attendanceCode = NotificationPolicy.attendanceRequestCode(slotId)
        cancelPendingAlarm(attendanceCode, ReminderReceiver.ACTION_ATTENDANCE_REMINDER)
        ScholarNotificationHelper.cancelNotification(context, attendanceCode)
    }

    fun cancelRemovedSlotReminders(slotIds: Iterable<Long>) {
        slotIds.forEach { cancelSlotReminders(it) }
    }

    suspend fun cancelCourseReminders(courseId: Long) {
        dao.getSlotsForCourseSnapshot(courseId).forEach { slot ->
            cancelSlotReminders(slot.id)
        }
        dao.getExamsForCourseSnapshot(courseId).forEach { exam ->
            cancelExamReminders(exam.id)
        }
        ScholarNotificationHelper.cancelNotification(
            context,
            NotificationPolicy.criticalAttendanceNotificationId(courseId),
        )
    }

    // ---- Focus timer background completion alarms ----

    fun scheduleFocusCompletion(
        targetEndMillis: Long,
        isBreakPhase: Boolean,
        durationMinutes: Int,
        startedAtMillis: Long,
        courseId: Long?,
        taskId: Long?,
        topicId: Long?,
    ) {
        cancelAllFocusAlarms()
        if (targetEndMillis <= System.currentTimeMillis()) return

        val notifId = if (isBreakPhase) {
            NotificationPolicy.NOTIF_ID_BREAK_COMPLETE
        } else {
            NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FOCUS_COMPLETE
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, notifId)
            putExtra(ReminderReceiver.EXTRA_IS_BREAK, isBreakPhase)
            putExtra(ReminderReceiver.EXTRA_DURATION_MINUTES, durationMinutes.coerceAtLeast(1))
            putExtra(ReminderReceiver.EXTRA_STARTED_AT_MILLIS, startedAtMillis)
            putExtra(ReminderReceiver.EXTRA_COURSE_ID, courseId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_TOPIC_ID, topicId ?: -1L)
            putExtra(ReminderReceiver.EXTRA_EVENT_KEY, "focus_${notifId}_$targetEndMillis")
        }
        scheduleExactOrFallback(notifId, targetEndMillis, intent)
    }

    fun cancelAllFocusAlarms() {
        cancelPendingAlarm(NotificationPolicy.NOTIF_ID_FOCUS_COMPLETE, ReminderReceiver.ACTION_FOCUS_COMPLETE)
        cancelPendingAlarm(NotificationPolicy.NOTIF_ID_BREAK_COMPLETE, ReminderReceiver.ACTION_FOCUS_COMPLETE)
    }

    // ---- Critical attendance warning (strictly below configured minimum) ----

    suspend fun maybeNotifyCriticalAttendance(courseId: Long) {
        val notifId = NotificationPolicy.criticalAttendanceNotificationId(courseId)
        val course = dao.getCourseById(courseId)
        if (course == null || course.isArchived) {
            ScholarNotificationHelper.cancelNotification(context, notifId)
            return
        }

        val records = dao.getAttendanceForCourseSnapshot(courseId)
        val summary = AttendanceCalculator.calculate(
            records = records,
            targetPercent = course.attendanceTargetPercent,
            minimumPercent = course.attendanceMinimumPercent.coerceIn(30, course.attendanceTargetPercent),
        )

        if (summary.countedTotal == 0 || summary.health != AttendanceHealth.CRITICAL) {
            ScholarNotificationHelper.cancelNotification(context, notifId)
            return
        }

        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.criticalAttendanceAlertsEnabled) return
        if (NotificationPolicy.isInQuietHours(prefs, System.currentTimeMillis())) return

        val todayEpoch = LocalDate.now().toEpochDay()
        val pctRounded = summary.currentPercent.roundToInt()
        val dedupeKey = "critical_att_${courseId}_${todayEpoch}_$pctRounded"
        if (!shouldDeliverOnce(dedupeKey, ttlMillis = 12 * 60 * 60 * 1000L)) return

        val recoverHint = if (summary.classesNeededForEligibility > 0) {
            " · Attend next ${summary.classesNeededForEligibility}"
        } else {
            ""
        }
        ScholarNotificationHelper.showNotification(
            context = context,
            channelId = ScholarNotificationHelper.CHANNEL_CRITICAL_ALERTS,
            notificationId = notifId,
            title = "${course.code} attendance critical",
            body = "$pctRounded% (min ${summary.minimumPercent}%)$recoverHint",
            target = NotificationTarget.Course(course.id),
            priority = NotificationCompat.PRIORITY_HIGH,
            category = NotificationCompat.CATEGORY_ALARM,
        )
    }

    // ---- Full resync & snapshot cancellation ----

    suspend fun rescheduleAll() {
        val prefs = prefsRepo.preferencesFlow.first()
        val tasks = dao.getAllTasksSnapshot()
        val exams = dao.getAllExamsSnapshot()
        val courses = dao.getAllCoursesSnapshot()
        val slots = dao.getAllClassSlotsSnapshot()
        val activeCourseMap = courses.filterNot { it.isArchived }.associateBy { it.id }

        tasks.forEach { task ->
            if (prefs.remindersEnabled && task.status != TaskStatus.DONE && task.reminderMinutesBefore != null) {
                scheduleTaskReminder(task)
            } else {
                cancelTaskReminder(task.id)
            }
        }

        exams.forEach { exam ->
            if (prefs.remindersEnabled && exam.reminderMinutesBefore != null) {
                scheduleExamReminders(exam)
            } else {
                cancelExamReminders(exam.id)
            }
        }

        slots.forEach { slot ->
            val course = activeCourseMap[slot.courseId]
            if (course == null) {
                cancelSlotReminders(slot.id)
            } else {
                if (prefs.classRemindersEnabled) {
                    scheduleClassReminder(slot, course)
                } else {
                    val code = NotificationPolicy.classRequestCode(slot.id)
                    cancelPendingAlarm(code, ReminderReceiver.ACTION_CLASS_REMINDER)
                    ScholarNotificationHelper.cancelNotification(context, code)
                }
                if (prefs.attendanceRemindersEnabled) {
                    scheduleAttendancePrompt(slot, course)
                } else {
                    val code = NotificationPolicy.attendanceRequestCode(slot.id)
                    cancelPendingAlarm(code, ReminderReceiver.ACTION_ATTENDANCE_REMINDER)
                    ScholarNotificationHelper.cancelNotification(context, code)
                }
            }
        }

        if (prefs.dailyDigestEnabled) {
            DailyDigestWorker.schedule(
                context = context,
                hour = prefs.dailyDigestHour,
                minute = prefs.dailyDigestMinute,
                keepExisting = true,
            )
        } else {
            DailyDigestWorker.cancel(context)
        }
    }

    suspend fun cancelAllFromSnapshot() {
        dao.getAllTasksSnapshot().forEach { cancelTaskReminder(it.id) }
        dao.getAllExamsSnapshot().forEach { cancelExamReminders(it.id) }
        dao.getAllClassSlotsSnapshot().forEach { cancelSlotReminders(it.id) }
        dao.getAllCoursesSnapshot().forEach { course ->
            ScholarNotificationHelper.cancelNotification(
                context,
                NotificationPolicy.criticalAttendanceNotificationId(course.id),
            )
        }
        cancelAllFocusAlarms()
    }

    fun deferAlarm(requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        scheduleExactOrFallback(requestCode, triggerAtMillis, intent)
    }

    private fun cancelPendingAlarm(requestCode: Int, action: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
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

    companion object {
        private const val PREFS_DEDUPE = "scholar_notification_dedupe"
        private const val DEFAULT_DEDUPE_TTL_MS = 24L * 60L * 60L * 1000L
    }
}
