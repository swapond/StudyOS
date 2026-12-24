package com.example.notifications

import com.example.data.local.ExamEntity
import com.example.data.preferences.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure, deterministic scheduling and quiet-hours policy helpers for local notifications.
 */
object NotificationPolicy {

    const val NOTIF_ID_FOCUS_COMPLETE = 9_101
    const val NOTIF_ID_BREAK_COMPLETE = 9_102
    const val NOTIF_ID_DAILY_DIGEST = 9_001

    private const val TASK_BASE = 10_000
    private const val TASK_DONE_BASE = 50_000
    private const val EXAM_BASE = 100_000
    private const val EXAM_SLOTS_PER_EXAM = 8
    private const val CLASS_BASE = 200_000
    private const val ATTENDANCE_BASE = 250_000
    private const val CRITICAL_ATTENDANCE_BASE = 300_000

    const val CLASS_REMINDER_LEAD_MINUTES = 15
    const val ATTENDANCE_PROMPT_DELAY_MINUTES = 10

    val DEFAULT_EXAM_OFFSETS_MINUTES: List<Int> = listOf(
        3 * 24 * 60, // 3 days before (4320m)
        24 * 60,     // 1 day before (1440m)
        60,          // 1 hour before (60m)
    )

    fun taskRequestCode(taskId: Long): Int =
        TASK_BASE + ((taskId and 0x7FFF_FFFFL) % 35_000L).toInt()

    fun taskDoneRequestCode(taskId: Long): Int =
        TASK_DONE_BASE + ((taskId and 0x7FFF_FFFFL) % 35_000L).toInt()

    fun examRequestCode(examId: Long, slotIndex: Int): Int {
        val bucket = ((examId and 0x7FFF_FFFFL) % 10_000L).toInt()
        val safeSlot = slotIndex.coerceIn(0, EXAM_SLOTS_PER_EXAM - 1)
        return EXAM_BASE + bucket * EXAM_SLOTS_PER_EXAM + safeSlot
    }

    fun allExamRequestCodes(examId: Long): List<Int> =
        (0 until EXAM_SLOTS_PER_EXAM).map { slot -> examRequestCode(examId, slot) }

    fun classRequestCode(slotId: Long): Int =
        CLASS_BASE + ((slotId and 0x7FFF_FFFFL) % 40_000L).toInt()

    fun attendanceRequestCode(slotId: Long): Int =
        ATTENDANCE_BASE + ((slotId and 0x7FFF_FFFFL) % 40_000L).toInt()

    fun criticalAttendanceNotificationId(courseId: Long): Int =
        CRITICAL_ATTENDANCE_BASE + ((courseId and 0x7FFF_FFFFL) % 40_000L).toInt()

    /**
     * Returns all exam reminder offsets in descending order (earliest reminder first).
     * When [ExamEntity.reminderMinutesBefore] is null, exam reminders are disabled for that exam.
     * Otherwise includes 3 days, 1 day, and 1 hour plus any custom configured offset.
     */
    fun examReminderOffsets(exam: ExamEntity): List<Int> {
        val configured = exam.reminderMinutesBefore ?: return emptyList()
        val offsets = LinkedHashSet<Int>(DEFAULT_EXAM_OFFSETS_MINUTES.size + 1)
        offsets.addAll(DEFAULT_EXAM_OFFSETS_MINUTES)
        if (configured > 0) {
            offsets.add(configured)
        }
        return offsets.sortedDescending().take(EXAM_SLOTS_PER_EXAM)
    }

    fun formatLeadLabel(minutesBefore: Int): String = when {
        minutesBefore >= 1440 && minutesBefore % 1440 == 0 -> {
            val days = minutesBefore / 1440
            if (days == 1) "1 day" else "$days days"
        }
        minutesBefore >= 60 && minutesBefore % 60 == 0 -> {
            val hours = minutesBefore / 60
            if (hours == 1) "1 hour" else "$hours hours"
        }
        minutesBefore >= 60 -> {
            val hours = minutesBefore / 60
            val mins = minutesBefore % 60
            "${hours}h ${mins}m"
        }
        else -> "$minutesBefore min"
    }

    fun isInQuietHours(
        prefs: UserPreferences,
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val start = prefs.quietHoursStartMinutes.coerceIn(0, 1439)
        val end = prefs.quietHoursEndMinutes.coerceIn(0, 1439)
        if (start == end) return false
        val localTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime()
        val nowMinute = localTime.hour * 60 + localTime.minute
        return if (start < end) {
            nowMinute in start until end
        } else {
            nowMinute >= start || nowMinute < end
        }
    }

    /**
     * If [epochMillis] falls inside configured quiet hours, returns the timestamp when quiet hours end.
     * Otherwise returns [epochMillis] unchanged.
     */
    fun deferOutOfQuietHours(
        prefs: UserPreferences,
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        if (!isInQuietHours(prefs, epochMillis, zoneId)) return epochMillis
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        val start = prefs.quietHoursStartMinutes.coerceIn(0, 1439)
        val end = prefs.quietHoursEndMinutes.coerceIn(0, 1439)
        val endTime = LocalTime.of(end / 60, end % 60)
        val nowMin = zdt.hour * 60 + zdt.minute

        val targetDate = if (start > end && nowMin >= start) {
            zdt.toLocalDate().plusDays(1)
        } else {
            zdt.toLocalDate()
        }
        return ZonedDateTime.of(targetDate, endTime, zoneId).toInstant().toEpochMilli()
    }

    /**
     * Computes the next future occurrence (strictly after [nowMillis]) for a weekly class slot
     * shifted by [offsetMinutes] (negative for before start, positive for after end).
     */
    fun nextWeeklyOccurrenceMillis(
        dayOfWeek: Int,
        minuteOfDay: Int,
        nowMillis: Long,
        offsetMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val safeDow = dayOfWeek.coerceIn(1, 7)
        val clampedMinute = minuteOfDay.coerceIn(0, 1439)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val todayDow = nowZdt.dayOfWeek.value
        var dayDiff = (safeDow - todayDow + 7) % 7
        var baseDate: LocalDate = nowZdt.toLocalDate().plusDays(dayDiff.toLong())
        var candidate = ZonedDateTime.of(
            baseDate,
            LocalTime.of(clampedMinute / 60, clampedMinute % 60),
            zoneId,
        ).plusMinutes(offsetMinutes.toLong())

        if (!candidate.toInstant().toEpochMilli().let { it > nowMillis }) {
            candidate = candidate.plusWeeks(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun formatDigestBody(classesToday: Int, tasksDueToday: Int, upcomingExams: Int): String {
        val parts = mutableListOf<String>()
        if (classesToday > 0) {
            parts.add(if (classesToday == 1) "1 class" else "$classesToday classes")
        }
        if (tasksDueToday > 0) {
            parts.add(if (tasksDueToday == 1) "1 task due" else "$tasksDueToday tasks due")
        }
        if (upcomingExams > 0) {
            parts.add(if (upcomingExams == 1) "1 exam soon" else "$upcomingExams exams soon")
        }
        return parts.joinToString(" · ")
    }
}
