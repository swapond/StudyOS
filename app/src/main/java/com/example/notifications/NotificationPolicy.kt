package com.example.notifications

import com.example.data.local.ExamEntity
import com.example.data.preferences.UserPreferences
import java.time.Instant
import java.time.ZoneId

object NotificationPolicy {
    const val NOTIF_ID_FOCUS_COMPLETE = 99_001
    const val NOTIF_ID_BREAK_COMPLETE = 99_002
    const val NOTIF_ID_DAILY_DIGEST = 99_003

    fun examReminderOffsets(exam: ExamEntity): List<Int> {
        val customOffset = exam.reminderMinutesBefore ?: return emptyList()
        return listOf(4_320, 1_440, customOffset, 60).distinct()
    }

    fun taskRequestCode(id: Long): Int = 1_000 + (id.coerceAtLeast(0L) % 40_000).toInt()

    fun taskDoneRequestCode(id: Long): Int = 41_000 + (id.coerceAtLeast(0L) % 4_000).toInt()

    fun allExamRequestCodes(id: Long): List<Int> {
        val base = 100_000 + (id.coerceAtLeast(0L) % 5_000).toInt() * 4
        return (0..3).map { -base - it }
    }

    fun classRequestCode(id: Long): Int = 70_000 + (id.coerceAtLeast(0L) % 10_000).toInt()

    fun attendanceRequestCode(id: Long): Int = 80_000 + (id.coerceAtLeast(0L) % 10_000).toInt()

    fun criticalAttendanceNotificationId(id: Long): Int = 90_000 + (id.coerceAtLeast(0L) % 9_000).toInt()

    fun isInQuietHours(prefs: UserPreferences, nowMillis: Long, zoneId: ZoneId): Boolean {
        if (!prefs.quietHoursEnabled) return false
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val minute = now.hour * 60 + now.minute
        val start = prefs.quietHoursStartMinutes.coerceIn(0, 1_439)
        val end = prefs.quietHoursEndMinutes.coerceIn(0, 1_439)
        return when {
            start == end -> false
            start < end -> minute in start until end
            else -> minute >= start || minute < end
        }
    }

    fun deferOutOfQuietHours(prefs: UserPreferences, nowMillis: Long, zoneId: ZoneId): Long {
        if (!isInQuietHours(prefs, nowMillis, zoneId)) return nowMillis
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val minute = now.hour * 60 + now.minute
        val start = prefs.quietHoursStartMinutes.coerceIn(0, 1_439)
        val end = prefs.quietHoursEndMinutes.coerceIn(0, 1_439)
        val endDate = if (start > end && minute >= start) now.toLocalDate().plusDays(1) else now.toLocalDate()
        return endDate.atStartOfDay(zoneId).plusMinutes(end.toLong()).toInstant().toEpochMilli()
    }

    fun nextWeeklyOccurrenceMillis(
        dayOfWeek: Int,
        minuteOfDay: Int,
        nowMillis: Long,
        offsetMinutes: Int,
        zoneId: ZoneId,
    ): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val targetDay = dayOfWeek.coerceIn(1, 7)
        val date = now.toLocalDate().plusDays(((targetDay - now.dayOfWeek.value + 7) % 7).toLong())
        var target = date.atStartOfDay(zoneId)
            .plusMinutes(minuteOfDay.coerceIn(0, 1_439).toLong() + offsetMinutes)
        if (!target.isAfter(now)) target = target.plusWeeks(1)
        return target.toInstant().toEpochMilli()
    }

    fun formatDigestBody(classCount: Int, taskCount: Int, examCount: Int): String = buildList {
        if (classCount > 0) add("$classCount ${if (classCount == 1) "class" else "classes"}")
        if (taskCount > 0) add("$taskCount task${if (taskCount == 1) "" else "s"} due")
        if (examCount > 0) add("$examCount exam${if (examCount == 1) "" else "s"} soon")
    }.joinToString(" · ")
}
