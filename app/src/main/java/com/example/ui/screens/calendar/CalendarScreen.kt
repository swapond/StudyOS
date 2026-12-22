package com.example.ui.screens.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceStatus
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatMinuteOfDay
import com.example.domain.formatTimeRange
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskCompletionCircle
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CalendarDayData
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onSelectDate: (LocalDate) -> Unit,
    onShiftDate: (Long) -> Unit,
    onChangeMode: (CalendarViewMode) -> Unit,
    onLogAttendance: (courseId: Long, epochDay: Long, slotId: Long, status: AttendanceStatus) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onOpenCourse: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val headerTitle = state.selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(headerTitle, style = MaterialTheme.typography.headlineSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onSelectDate(LocalDate.now()) }) {
                                Text("Today")
                            }
                            IconButton(
                                onClick = {
                                    val step = when (state.viewMode) {
                                        CalendarViewMode.DAY -> -1L
                                        CalendarViewMode.THREE_DAY -> -3L
                                        CalendarViewMode.WEEK -> -7L
                                        CalendarViewMode.MONTH -> -28L
                                    }
                                    onShiftDate(step)
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous period")
                            }
                            IconButton(
                                onClick = {
                                    val step = when (state.viewMode) {
                                        CalendarViewMode.DAY -> 1L
                                        CalendarViewMode.THREE_DAY -> 3L
                                        CalendarViewMode.WEEK -> 7L
                                        CalendarViewMode.MONTH -> 28L
                                    }
                                    onShiftDate(step)
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next period")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalendarViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.viewMode == mode,
                                onClick = { onChangeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("calendar_mode_${mode.name}"),
                            )
                        }
                    }
                }
            }

            if (state.viewMode == CalendarViewMode.MONTH) {
                item {
                    MonthGrid(
                        selectedDate = state.selectedDate,
                        eventCounts = state.monthEventCounts,
                        onSelectDate = onSelectDate,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            items(state.dayDataList, key = { it.date.toEpochDay() }) { dayData ->
                CalendarDayAgendaBlock(
                    dayData = dayData,
                    onLogAttendance = onLogAttendance,
                    onToggleTask = onToggleTask,
                    onOpenTaskDetail = onOpenTaskDetail,
                    onOpenCourse = onOpenCourse,
                )
            }
        }
    }
}

@Composable
private fun MonthGrid(
    selectedDate: LocalDate,
    eventCounts: Map<Long, Int>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val ym = YearMonth.from(selectedDate)
    val firstDay = ym.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val daysInMonth = ym.lengthOfMonth()
    val today = LocalDate.now()

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                )
            }
        }
        val totalCells = leadingBlanks + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c
                    val dayNum = idx - leadingBlanks + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = ym.atDay(dayNum)
                        val epoch = date.toEpochDay()
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val count = eventCounts[epoch] ?: 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                )
                                .clickable { onSelectDate(date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (count > 0) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.primary,
                                            ),
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayAgendaBlock(
    dayData: CalendarDayData,
    onLogAttendance: (courseId: Long, epochDay: Long, slotId: Long, status: AttendanceStatus) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onOpenCourse: (Long) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val dayHeader = dayData.date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    val epochDay = dayData.date.toEpochDay()
    val isEmpty = dayData.classes.isEmpty() && dayData.exams.isEmpty() && dayData.tasks.isEmpty()

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(dayHeader, style = MaterialTheme.typography.titleMedium)
            if (dayData.hasScheduleConflict) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = "Schedule conflict",
                        tint = semantic.warning,
                        modifier = Modifier.size(16.dp),
                    )
                    Text("Time overlap", style = MaterialTheme.typography.labelSmall, color = semantic.warning)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        if (isEmpty) {
            ScholarEmptyState(
                icon = Icons.Outlined.CalendarMonth,
                title = "Open day",
                subtitle = "No classes, exams, or due tasks on $dayHeader.",
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayData.exams.forEach { (course, exam) ->
                    ScholarCard(borderColor = semantic.warning.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${course?.code ?: "Exam"} · ${exam.examType.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.warning,
                                )
                                Text(exam.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(formatMinuteOfDay(exam.startMinuteOfDay))
                                        append(" (${exam.durationMinutes}m)")
                                        if (exam.location.isNotBlank()) append(" · ${exam.location}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                )
                            }
                            StatusPill(text = "${exam.weightPercent.toInt()}%", color = semantic.warning)
                        }
                    }
                }

                dayData.classes.forEach { (course, slot) ->
                    val cColor = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark)
                    val loggedStatus = dayData.attendanceBySlotKey[slot.id]
                    ScholarCard(
                        onClick = { onOpenCourse(course.id) },
                        borderColor = cColor.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${course.code} · ${slot.sessionType.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cColor,
                                )
                                Text(course.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = buildString {
                                        append(formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay))
                                        val loc = slot.locationOverride.ifBlank { course.room }
                                        if (loc.isNotBlank()) append(" · $loc")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { onLogAttendance(course.id, epochDay, slot.id, AttendanceStatus.PRESENT) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (loggedStatus == AttendanceStatus.PRESENT) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (loggedStatus == AttendanceStatus.PRESENT) BorderStroke(1.dp, semantic.success) else null,
                                ) {
                                    Text(
                                        "P",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (loggedStatus == AttendanceStatus.PRESENT) semantic.success else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                                Surface(
                                    onClick = { onLogAttendance(course.id, epochDay, slot.id, AttendanceStatus.ABSENT) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (loggedStatus == AttendanceStatus.ABSENT) semantic.criticalContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (loggedStatus == AttendanceStatus.ABSENT) BorderStroke(1.dp, semantic.critical) else null,
                                ) {
                                    Text(
                                        "A",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (loggedStatus == AttendanceStatus.ABSENT) semantic.critical else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                dayData.tasks.forEach { item ->
                    ScholarCard(onClick = { onOpenTaskDetail(item) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TaskCompletionCircle(
                                checked = item.task.status == com.example.data.local.TaskStatus.DONE,
                                priority = item.task.priority,
                                onToggle = { onToggleTask(item.task) },
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.task.title, style = MaterialTheme.typography.titleSmall)
                                item.task.dueMinuteOfDay?.let { min ->
                                    Text(
                                        "Due ${formatMinuteOfDay(min)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.secondaryText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
