package com.example.ui.screens.analytics

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.domain.AttendanceHealth
import com.example.ui.components.CourseTagChip
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.AnalyticsUiState

@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    onOpenCourse: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = semantic.divider

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Academic Analytics", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "GPA projection, weekly study focus, and attendance health.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ScholarCard(modifier = Modifier.weight(1f)) {
                        Text(state.gradingScale.label, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(state.semesterGpa.formattedPrimary, style = MaterialTheme.typography.displayMedium, color = primaryColor)
                        Text("${state.semesterGpa.totalCredits.toInt()} graded credits", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                    }
                    ScholarCard(modifier = Modifier.weight(1f)) {
                        Text("Tasks Completed", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${state.tasksCompletedCount}", style = MaterialTheme.typography.displayMedium, color = semantic.success)
                        Text("${state.tasksPendingCount} remaining", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                    }
                }
            }

            item {
                ScholarCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("7-Day Study Focus", style = MaterialTheme.typography.titleMedium)
                        val hrs = state.totalFocusMinutesWeek / 60
                        val rem = state.totalFocusMinutesWeek % 60
                        StatusPill(text = "${hrs}h ${rem}m", color = primaryColor)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxMins = (state.dailyFocusBars.maxOfOrNull { it.minutes } ?: 60).coerceAtLeast(60)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                    ) {
                        val barCount = state.dailyFocusBars.size.coerceAtLeast(1)
                        val slotWidth = size.width / barCount
                        val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                        state.dailyFocusBars.forEachIndexed { idx, bar ->
                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.4f),
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                            val frac = (bar.minutes.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f)
                            val barH = size.height * frac
                            if (barH > 2f) {
                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        state.dailyFocusBars.forEach { bar ->
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(bar.dayLabel, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                                Text("${bar.minutes}m", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (state.courseRows.isEmpty()) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.Analytics,
                        title = "No course analytics yet",
                        subtitle = "Add courses, log attendance, and track focus sessions to unlock per-course insights.",
                    )
                }
            } else {
                item {
                    Text("Course Breakdown", style = MaterialTheme.typography.titleMedium)
                }
                items(state.courseRows, key = { it.course.id }) { row ->
                    val attColor = when (row.attendance.health) {
                        AttendanceHealth.SAFE -> semantic.success
                        AttendanceHealth.CAUTION -> semantic.warning
                        AttendanceHealth.CRITICAL -> semantic.critical
                        AttendanceHealth.NO_DATA -> semantic.secondaryText
                    }
                    ScholarCard(onClick = { onOpenCourse(row.course.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CourseTagChip(
                                code = row.course.code,
                                color = CourseColor.fromKey(row.course.colorKey).resolve(semantic.isDark),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(text = "${row.attendance.currentPercent.toInt()}% Att.", color = attColor)
                                StatusPill(text = "Grade: ${row.gradeSummary.letterGrade}", color = primaryColor)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(row.course.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${row.focusMinutes}m focused · ${row.attendance.guidanceText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.secondaryText,
                        )
                    }
                }
            }
        }
    }
}
