package com.example

import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.domain.computeRemainingProgress
import com.example.domain.formatFocusDuration
import com.example.domain.formatTimerCountdown
import com.example.domain.groupFocusSessionsByDate
import com.example.ui.viewmodel.FocusTickState
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusFormattingTest {

    @Test
    fun `formatFocusDuration renders hours and minutes cleanly`() {
        assertEquals("0m", formatFocusDuration(0))
        assertEquals("45m", formatFocusDuration(45))
        assertEquals("1h", formatFocusDuration(60))
        assertEquals("1h 15m", formatFocusDuration(75))
        assertEquals("2h 5m", formatFocusDuration(125))
    }

    @Test
    fun `formatTimerCountdown supports mm ss and h mm ss`() {
        assertEquals("25:00", formatTimerCountdown(25 * 60))
        assertEquals("00:00", formatTimerCountdown(0))
        assertEquals("04:09", formatTimerCountdown(249))
        assertEquals("1:05:00", formatTimerCountdown(65 * 60))
    }

    @Test
    fun `computeRemainingProgress handles initial active and completed states`() {
        assertEquals(1f, computeRemainingProgress(1500, 1500), 0.0001f)
        assertEquals(0.5f, computeRemainingProgress(750, 1500), 0.0001f)
        assertEquals(0f, computeRemainingProgress(0, 1500), 0.0001f)
        assertEquals(0f, computeRemainingProgress(10, 0), 0.0001f)
    }

    @Test
    fun `groupFocusSessionsByDate groups Today Yesterday and older dates with totals`() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 23)
        val todayMorning = today.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val todayAfternoon = today.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        val yesterdayEvening = today.minusDays(1).atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
        val older = today.minusDays(3).atTime(16, 0).atZone(zone).toInstant().toEpochMilli()

        val sessions = listOf(
            FocusSessionEntity(id = 1, durationMinutes = 25, mode = FocusMode.POMODORO, startedAtMillis = todayMorning, completedAtMillis = todayMorning),
            FocusSessionEntity(id = 2, durationMinutes = 50, mode = FocusMode.DEEP_WORK, startedAtMillis = todayAfternoon, completedAtMillis = todayAfternoon),
            FocusSessionEntity(id = 3, durationMinutes = 30, mode = FocusMode.CUSTOM, startedAtMillis = yesterdayEvening, completedAtMillis = yesterdayEvening),
            FocusSessionEntity(id = 4, durationMinutes = 40, mode = FocusMode.POMODORO, startedAtMillis = older, completedAtMillis = older),
        )

        val groups = groupFocusSessionsByDate(sessions, today = today, zoneId = zone)
        assertEquals(3, groups.size)
        assertEquals("Today", groups[0].headerLabel)
        assertEquals(75, groups[0].totalMinutes)
        assertEquals(2, groups[0].sessions.size)
        assertEquals("Yesterday", groups[1].headerLabel)
        assertEquals(30, groups[1].totalMinutes)
        assertEquals("Sun, Dec 20", groups[2].headerLabel)
        assertEquals(40, groups[2].totalMinutes)
    }

    @Test
    fun `FocusTickState prevents duplicate logging and accidental resets`() {
        val initial = FocusTickState(totalSeconds = 1500, remainingSeconds = 1500, isRunning = false)
        assertFalse(initial.isPaused)
        assertFalse(initial.canLogSession)
        assertFalse(initial.needsResetConfirmation)

        val running = initial.copy(remainingSeconds = 1400, isRunning = true)
        assertFalse(running.isPaused)
        assertFalse(running.canLogSession)
        assertTrue(running.needsResetConfirmation)

        val paused = running.copy(isRunning = false)
        assertTrue(paused.isPaused)
        assertTrue(paused.canLogSession)
        assertTrue(paused.needsResetConfirmation)

        val alreadyLogged = paused.copy(hasLoggedCurrentSession = true)
        assertFalse(alreadyLogged.canLogSession)

        val completed = FocusTickState(totalSeconds = 1500, remainingSeconds = 0, isCompleted = true, hasLoggedCurrentSession = true)
        assertFalse(completed.isPaused)
        assertFalse(completed.canLogSession)
        assertFalse(completed.needsResetConfirmation)
    }
}
