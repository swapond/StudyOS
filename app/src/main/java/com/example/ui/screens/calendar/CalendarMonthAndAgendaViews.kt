package com.example.ui.screens.calendar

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.domain.CalendarEventKind
import com.example.domain.CalendarTimedBlock
import com.example.domain.formatTimeRange
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.TaskCompletionCircle
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CalendarDayData
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AgendaDayHeaderFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

@Composable
fun CalendarMonthView(
    selectedDate: LocalDate,
    selectedDayData: CalendarDayData?,
    monthDayColorKeys: Map<Long, List<String>>,
    unscheduledTasks: List<TaskWithSubtasks>,
    listState: LazyListState,
    bottomPadding: Dp,
    onSelectDate: (LocalDate) -> Unit,
    onBlockClick: (CalendarTimedBlock) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onQuickScheduleTask: (TaskWithSubtasks) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
    ) {
        item(key = "month_grid_${selectedDate.year}_${selectedDate.monthValue}") {
            MonthCalendarGrid(
                selectedDate = selectedDate,
                dayColorKeys = monthDayColorKeys,
                onSelectDate = onSelectDate,
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.6.dp,
                color = LocalScholarColors.current.divider.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (selectedDayData != null) {
            item(key = "month_selected_header_${selectedDayData.date.toEpochDay()}") {
                AgendaDayHeaderRow(dayData = selectedDayData)
            }

            val schedule = selectedDayData.schedule
            val hasAny = schedule.allDayTasks.isNotEmpty() || schedule.timedBlocks.isNotEmpty()

            if (!hasAny) {
                item(key = "month_empty_${selectedDayData.date.toEpochDay()}") {
                    ScholarEmptyState(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "Open day",
                        subtitle = "No classes, exams, or due tasks on ${selectedDayData.date.format(AgendaDayHeaderFormatter)}.",
                    )
                }
            } else {
                if (schedule.allDayTasks.isNotEmpty()) {
                    item(key = "month_all_day_label") {
                        AgendaSubSectionLabel("All-day")
                    }
                    items(schedule.allDayTasks, key = { "month_allday_${it.task.id}" }) { taskItem ->
                        AgendaTaskRow(
                            item = taskItem,
                            onToggle = { onToggleTask(taskItem.task) },
                            onClick = { onOpenTaskDetail(taskItem) },
                        )
                    }
                }

                if (schedule.timedBlocks.isNotEmpty()) {
                    if (schedule.allDayTasks.isNotEmpty()) {
                        item(key = "month_scheduled_label") {
                            AgendaSubSectionLabel("Scheduled")
                        }
                    }
                    items(schedule.timedBlocks, key = { "month_${it.key}" }) { block ->
                        AgendaTimedBlockRow(
                            block = block,
                            onClick = { onBlockClick(block) },
                            onToggleTask = { block.taskItem?.task?.let(onToggleTask) },
                        )
                    }
                }
            }
        }

        if (unscheduledTasks.isNotEmpty()) {
            item(key = "month_unscheduled_label") {
                Spacer(modifier = Modifier.height(10.dp))
                AgendaSubSectionLabel("Unscheduled (${unscheduledTasks.size})")
            }
            items(unscheduledTasks, key = { "month_unsched_${it.task.id}" }) { taskItem ->
                AgendaTaskRow(
                    item = taskItem,
                    onToggle = { onToggleTask(taskItem.task) },
                    onClick = { onQuickScheduleTask(taskItem) },
                )
            }
        }
    }
}

@Composable
fun CalendarAgendaView(
    days: List<CalendarDayData>,
    unscheduledTasks: List<TaskWithSubtasks>,
    listState: LazyListState,
    bottomPadding: Dp,
    onBlockClick: (CalendarTimedBlock) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onQuickScheduleTask: (TaskWithSubtasks) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
    ) {
        days.forEach { dayData ->
            val epoch = dayData.date.toEpochDay()
            val schedule = dayData.schedule
            val isEmpty = schedule.allDayTasks.isEmpty() && schedule.timedBlocks.isEmpty()

            item(key = "agenda_header_$epoch") {
                Spacer(modifier = Modifier.height(8.dp))
                AgendaDayHeaderRow(dayData = dayData)
            }

            if (isEmpty) {
                item(key = "agenda_empty_$epoch") {
                    Text(
                        text = "No scheduled events",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalScholarColors.current.tertiaryText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            } else {
                if (schedule.allDayTasks.isNotEmpty()) {
                    item(key = "agenda_allday_label_$epoch") {
                        AgendaSubSectionLabel("All-day")
                    }
                    items(schedule.allDayTasks, key = { "agenda_allday_${epoch}_${it.task.id}" }) { taskItem ->
                        AgendaTaskRow(
                            item = taskItem,
                            onToggle = { onToggleTask(taskItem.task) },
                            onClick = { onOpenTaskDetail(taskItem) },
                        )
                    }
                }

                if (schedule.timedBlocks.isNotEmpty()) {
                    items(schedule.timedBlocks, key = { "agenda_${it.key}" }) { block ->
                        AgendaTimedBlockRow(
                            block = block,
                            onClick = { onBlockClick(block) },
                            onToggleTask = { block.taskItem?.task?.let(onToggleTask) },
                        )
                    }
                }
            }

            item(key = "agenda_div_$epoch") {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    thickness = 0.6.dp,
                    color = LocalScholarColors.current.divider.copy(alpha = 0.55f),
                )
            }
        }

        if (unscheduledTasks.isNotEmpty()) {
            item(key = "agenda_unscheduled_label") {
                Spacer(modifier = Modifier.height(6.dp))
                AgendaSubSectionLabel("Unscheduled tasks (${unscheduledTasks.size})")
            }
            items(unscheduledTasks, key = { "agenda_unsched_${it.task.id}" }) { taskItem ->
                AgendaTaskRow(
                    item = taskItem,
                    onToggle = { onToggleTask(taskItem.task) },
                    onClick = { onQuickScheduleTask(taskItem) },
                )
            }
        }
    }
}

@Composable
private fun MonthCalendarGrid(
    selectedDate: LocalDate,
    dayColorKeys: Map<Long, List<String>>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val ym = remember(selectedDate.year, selectedDate.monthValue) { YearMonth.from(selectedDate) }
    val firstDay = ym.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val daysInMonth = ym.lengthOfMonth()
    val today = remember { LocalDate.now() }
    val gridStart = firstDay.minusDays(leadingBlanks.toLong())
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val rows = totalCells / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
        ) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = semantic.tertiaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val date = gridStart.plusDays((r * 7 + c).toLong())
                    val inMonth = date.month == ym.month && date.year == ym.year
                    val isSelected = date == selectedDate
                    val isToday = date == today
                    val dots = dayColorKeys[date.toEpochDay()].orEmpty()

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                                    else -> Color.Transparent
                                },
                            )
                            .clickable { onSelectDate(date) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${date.dayOfMonth}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isToday -> MaterialTheme.colorScheme.primary
                                    inMonth -> MaterialTheme.colorScheme.onSurface
                                    else -> semantic.tertiaryText.copy(alpha = 0.52f)
                                },
                            )
                            if (dots.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                    dots.forEach { key ->
                                        val dotColor = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                        } else {
                                            CourseColor.fromKey(key).resolve(semantic.isDark)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(7.5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaDayHeaderRow(dayData: CalendarDayData) {
    val semantic = LocalScholarColors.current
    val today = remember { LocalDate.now() }
    val dateLabel = dayData.date.format(AgendaDayHeaderFormatter)
    val suffix = when (dayData.date) {
        today -> " · Today"
        today.plusDays(1) -> " · Tomorrow"
        today.minusDays(1) -> " · Yesterday"
        else -> ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dateLabel + suffix,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (dayData.date == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
        )
        if (dayData.hasScheduleConflict) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Schedule conflict",
                    tint = semantic.warning,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Time overlap",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.warning,
                )
            }
        }
    }
}

@Composable
private fun AgendaSubSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
        ),
        color = LocalScholarColors.current.tertiaryText,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun AgendaTimedBlockRow(
    block: CalendarTimedBlock,
    onClick: () -> Unit,
    onToggleTask: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val accent = when (block.kind) {
        CalendarEventKind.EXAM -> semantic.warning
        else -> CourseColor.fromKey(block.colorKey).resolve(semantic.isDark)
    }
    val rowBg = if (block.kind == CalendarEventKind.TASK) {
        Color.Transparent
    } else {
        accent.copy(alpha = if (semantic.isDark) 0.14f else 0.08f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (block.kind == CalendarEventKind.TASK && block.taskItem != null) {
            TaskCompletionCircle(
                checked = block.isCompleted,
                priority = block.priority,
                onToggle = onToggleTask,
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            if (block.kind != CalendarEventKind.TASK) {
                Text(
                    text = "${block.code} · ${block.subtitle}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = block.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (block.isCompleted) semantic.secondaryText else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(formatTimeRange(block.startMinute, block.endMinute))
                    if (block.location.isNotBlank()) {
                        append(" · ")
                        append(block.location)
                    }
                    if (block.kind == CalendarEventKind.TASK && block.code.isNotBlank()) {
                        append(" · ")
                        append(block.code)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        when {
            block.kind == CalendarEventKind.CLASS && block.attendanceStatus != null -> {
                val color = attendanceStatusColor(block.attendanceStatus)
                Surface(
                    shape = CircleShape,
                    color = color.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = attendanceShortLabel(block.attendanceStatus),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            block.kind == CalendarEventKind.EXAM -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Protected exam deadline",
                        tint = semantic.warning,
                        modifier = Modifier.size(13.dp),
                    )
                    block.examWeightPercent?.let { weight ->
                        Text(
                            text = "${weight.toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = semantic.warning,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaTaskRow(
    item: TaskWithSubtasks,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val isDone = item.task.status == TaskStatus.DONE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TaskCompletionCircle(
            checked = isDone,
            priority = item.task.priority,
            onToggle = onToggle,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (isDone) semantic.secondaryText else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.task.dueDateEpochDay == null) {
                Text(
                    text = "Tap to schedule",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.tertiaryText,
                )
            }
        }
    }
}
