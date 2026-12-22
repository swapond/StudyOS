package com.example.ui.screens.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusMode
import com.example.ui.components.ScholarCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.FocusUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun FocusScreen(
    state: FocusUiState,
    onSelectMode: (FocusMode, Int) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onFinishAndLog: () -> Unit,
    onSelectContext: (courseId: Long?, taskId: Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val timer = state.timer
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val timeText = String.format("%02d:%02d", mins, secs)
    val progress = if (timer.totalSeconds > 0) {
        1f - (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat())
    } else 0f

    val ringTrack = semantic.divider
    val ringActive = if (timer.isBreakPhase) semantic.success else MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Focus", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (timer.isBreakPhase) "Break Phase" else "Deep academic study timer",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.secondaryText,
                        )
                    }
                    StatusPill(
                        text = "${state.todayFocusMinutes}m today",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = timer.mode == FocusMode.POMODORO && !timer.isBreakPhase,
                        onClick = { onSelectMode(FocusMode.POMODORO, state.pomodoroMinutes) },
                        label = { Text("Pomodoro (${state.pomodoroMinutes}m)") },
                    )
                    FilterChip(
                        selected = timer.mode == FocusMode.DEEP_WORK && !timer.isBreakPhase,
                        onClick = { onSelectMode(FocusMode.DEEP_WORK, state.deepWorkMinutes) },
                        label = { Text("Deep Work (${state.deepWorkMinutes}m)") },
                    )
                    FilterChip(
                        selected = timer.mode == FocusMode.CUSTOM && !timer.isBreakPhase,
                        onClick = { onSelectMode(FocusMode.CUSTOM, 15) },
                        label = { Text("Sprint (15m)") },
                    )
                }
            }

            item {
                ScholarCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(184.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = ringTrack,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke,
                                )
                                drawArc(
                                    color = ringActive,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = stroke,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.displayMedium,
                                    modifier = Modifier.testTag("focus_timer_readout"),
                                )
                                Text(
                                    text = if (timer.isBreakPhase) "Recharge" else timer.mode.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                )
                            }
                        }

                        timer.lastCompletedMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(8.dp))
                            StatusPill(text = msg, color = semantic.success)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(onClick = onReset) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Reset timer", modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = onToggleStartPause,
                                modifier = Modifier.testTag("focus_start_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (timer.isRunning) "Pause" else "Start")
                            }
                            FilledTonalButton(onClick = onFinishAndLog) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log")
                            }
                        }
                    }
                }
            }

            if (state.courses.isNotEmpty() || state.pendingTasks.isNotEmpty()) {
                item {
                    ScholarCard {
                        Text("Link Session To", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (state.courses.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = timer.selectedCourseId == null,
                                    onClick = { onSelectContext(null, timer.selectedTaskId) },
                                    label = { Text("No Course") },
                                )
                                state.courses.forEach { c ->
                                    FilterChip(
                                        selected = timer.selectedCourseId == c.id,
                                        onClick = { onSelectContext(c.id, timer.selectedTaskId) },
                                        label = { Text(c.code) },
                                    )
                                }
                            }
                        }
                        if (state.pendingTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = timer.selectedTaskId == null,
                                    onClick = { onSelectContext(timer.selectedCourseId, null) },
                                    label = { Text("Free Study") },
                                )
                                state.pendingTasks.take(8).forEach { item ->
                                    FilterChip(
                                        selected = timer.selectedTaskId == item.task.id,
                                        onClick = {
                                            onSelectContext(
                                                item.task.courseId ?: timer.selectedCourseId,
                                                item.task.id,
                                            )
                                        },
                                        label = { Text(item.task.title.take(24)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.recentSessions.isNotEmpty()) {
                item {
                    Text("Recent Sessions", style = MaterialTheme.typography.titleMedium)
                }
                items(state.recentSessions, key = { it.id }) { session ->
                    val courseCode = state.courses.firstOrNull { it.id == session.courseId }?.code
                    val timeStr = Instant.ofEpochMilli(session.completedAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d, h:mm a"))
                    ScholarCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = buildString {
                                        append(session.mode.label)
                                        if (courseCode != null) append(" · $courseCode")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(timeStr, style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                            }
                            StatusPill(text = "${session.durationMinutes}m", color = semantic.success)
                        }
                    }
                }
            }
        }
    }
}
