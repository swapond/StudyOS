package com.example.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
private val fullDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

fun formatEpochDayRelative(epochDay: Long, today: LocalDate = LocalDate.now()): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return when (epochDay - today.toEpochDay()) {
        0L -> "Today"
        1L -> "Tomorrow"
        -1L -> "Yesterday"
        in 2L..6L -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        else -> date.format(shortDateFormatter)
    }
}

fun formatEpochDayFull(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(fullDateFormatter)

fun formatMinuteOfDay(minuteOfDay: Int): String {
    val clamped = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    val hour24 = clamped / 60
    val min = clamped % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, min, amPm)
}

fun formatTimeRange(startMin: Int, endMin: Int): String =
    "${formatMinuteOfDay(startMin)} – ${formatMinuteOfDay(endMin)}"

fun dayOfWeekShort(dayOfWeekInt: Int): String =
    DayOfWeek.of(dayOfWeekInt.coerceIn(1, 7)).getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun dayOfWeekFull(dayOfWeekInt: Int): String =
    DayOfWeek.of(dayOfWeekInt.coerceIn(1, 7)).getDisplayName(TextStyle.FULL, Locale.getDefault())
