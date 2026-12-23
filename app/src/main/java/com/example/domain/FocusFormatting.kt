package com.example.domain

import com.example.data.local.FocusSessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class FocusHistoryGroup(
    val date: LocalDate,
    val headerLabel: String,
    val totalMinutes: Int,
    val sessions: List<FocusSessionEntity>,
)

/**
 * Formats a minute total into compact hours and minutes (e.g., "1h 15m", "2h", "45m", "0m").
 */
fun formatFocusDuration(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val hours = safe / 60
    val minutes = safe % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}

/**
 * Formats seconds as tabular mm:ss (or h:mm:ss for durations >= 1 hour).
 */
fun formatTimerCountdown(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

/**
 * Computes remaining progress fraction in [0f, 1f].
 * - Initial state (remaining == total): 1f (full blue arc).
 * - Completed state (remaining == 0): 0f (empty track).
 */
fun computeRemainingProgress(remainingSeconds: Int, totalSeconds: Int): Float {
    if (totalSeconds <= 0) return 0f
    return (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

/**
 * Groups focus sessions by local date (most recent date first) with daily totals.
 */
fun groupFocusSessionsByDate(
    sessions: List<FocusSessionEntity>,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<FocusHistoryGroup> {
    if (sessions.isEmpty()) return emptyList()
    val formatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val yearFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    return sessions
        .sortedByDescending { it.completedAtMillis }
        .groupBy { session ->
            Instant.ofEpochMilli(session.completedAtMillis).atZone(zoneId).toLocalDate()
        }
        .entries
        .sortedByDescending { it.key }
        .map { (date, items) ->
            val label = when {
                date == today -> "Today"
                date == today.minusDays(1) -> "Yesterday"
                date.year == today.year -> date.format(formatter)
                else -> date.format(yearFormatter)
            }
            FocusHistoryGroup(
                date = date,
                headerLabel = label,
                totalMinutes = items.sumOf { it.durationMinutes },
                sessions = items,
            )
        }
}
