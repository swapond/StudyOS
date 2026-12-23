package com.example.ui.screens.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.CalendarEventKind
import com.example.domain.CalendarTimedBlock
import com.example.domain.PositionedCalendarBlock
import com.example.domain.formatMinuteOfDay
import com.example.domain.formatTimeRange
import com.example.domain.snapMinuteToQuarterHour
import com.example.ui.components.TaskCompletionCircle
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CalendarDayData
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val TimeAxisWidth: Dp = 54.dp
private val DayHourHeight: Dp = 64.dp
private val MultiDayHourHeight: Dp = 56.dp
private const val TotalHours = 24

@Composable
private fun rememberCurrentMinuteOfDay(): Int {
    var minute by remember {
        val now = LocalTime.now()
        mutableStateOf(now.hour * 60 + now.minute)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val now = LocalTime.now()
            minute = now.hour * 60 + now.minute
        }
    }
    return minute
}

@Composable
fun DayTimelineView(
    dayData: CalendarDayData,
    unscheduledTasks: List<TaskWithSubtasks>,
    scrollState: ScrollState,
    bottomPadding: Dp,
    onBlockClick: (CalendarTimedBlock) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onRescheduleTaskTime: (TaskEntity, Long, Int) -> Unit,
    onQuickScheduleTask: (TaskWithSubtasks) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val today = remember { LocalDate.now() }
    val currentMinute = rememberCurrentMinuteOfDay()
    val isToday = dayData.date == today
    val schedule = dayData.schedule
    var showUnscheduled by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Conflict notice banner (only for genuine academic overlaps)
        if (dayData.hasScheduleConflict) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Schedule conflict",
                    tint = semantic.warning,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Overlapping classes or exams scheduled today",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.warning,
                )
            }
        }

        // All-day strip (separate from timed events)
        if (schedule.allDayTasks.isNotEmpty()) {
            AllDayStrip(
                tasks = schedule.allDayTasks,
                onToggleTask = onToggleTask,
                onOpenTaskDetail = onOpenTaskDetail,
            )
            HorizontalDivider(thickness = 0.6.dp, color = semantic.divider.copy(alpha = 0.65f))
        }

        // Collapsible unscheduled tasks drawer (TickTick-style)
        if (unscheduledTasks.isNotEmpty()) {
            UnscheduledTasksBar(
                tasks = unscheduledTasks,
                expanded = showUnscheduled,
                onToggleExpanded = { showUnscheduled = !showUnscheduled },
                onTapTask = onQuickScheduleTask,
            )
            HorizontalDivider(thickness = 0.6.dp, color = semantic.divider.copy(alpha = 0.65f))
        }

        // Scrollable 24-hour vertical timeline
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = bottomPadding),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DayHourHeight * TotalHours)
                    .padding(end = 16.dp),
            ) {
                val density = LocalDensity.current
                val hourHeightPx = with(density) { DayHourHeight.toPx() }
                val contentWidth = (maxWidth - TimeAxisWidth).coerceAtLeast(120.dp)

                // Hourly grid lines + labels
                HourGridBackground(hourHeight = DayHourHeight)

                // Event blocks with side-by-side overlap layout
                Box(
                    modifier = Modifier
                        .offset(x = TimeAxisWidth)
                        .width(contentWidth)
                        .fillMaxHeight(),
                ) {
                    schedule.positionedBlocks.forEach { positioned ->
                        androidx.compose.runtime.key(positioned.block.key) {
                            TimelineEventBlock(
                                positioned = positioned,
                                columnTotalWidth = contentWidth,
                                hourHeight = DayHourHeight,
                                hourHeightPx = hourHeightPx,
                                compact = false,
                                onClick = { onBlockClick(positioned.block) },
                                onTaskDraggedToMinute = { newStart ->
                                    positioned.block.taskItem?.task?.let { task ->
                                        onRescheduleTaskTime(task, dayData.date.toEpochDay(), newStart)
                                    }
                                },
                            )
                        }
                    }

                    // Current time indicator line
                    if (isToday) {
                        CurrentTimeLine(
                            currentMinute = currentMinute,
                            hourHeight = DayHourHeight,
                            showDot = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MultiDayTimelineView(
    days: List<CalendarDayData>,
    selectedDate: LocalDate,
    scrollState: ScrollState,
    bottomPadding: Dp,
    onSelectDate: (LocalDate) -> Unit,
    onBlockClick: (CalendarTimedBlock) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val today = remember { LocalDate.now() }
    val currentMinute = rememberCurrentMinuteOfDay()
    val isWeek = days.size >= 7
    val hourHeight = if (isWeek) MultiDayHourHeight else DayHourHeight

    Column(modifier = Modifier.fillMaxSize()) {
        // Day column headers aligned with time axis
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TimeAxisWidth, end = 8.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            days.forEach { dayData ->
                val isSelected = dayData.date == selectedDate
                val isToday = dayData.date == today
                val weekdayLabel = dayData.date.dayOfWeek.getDisplayName(
                    if (isWeek) TextStyle.NARROW else TextStyle.SHORT,
                    Locale.getDefault(),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDate(dayData.date) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = weekdayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isWeek) 10.sp else 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = when {
                            isToday -> MaterialTheme.colorScheme.primary
                            isSelected -> MaterialTheme.colorScheme.onBackground
                            else -> semantic.tertiaryText
                        },
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(if (isWeek) 28.dp else 30.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${dayData.date.dayOfMonth}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (isWeek) 12.sp else 13.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    if (dayData.schedule.allDayTasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        )
                    }
                }
            }
        }

        // Compact all-day row if any visible day has all-day tasks
        val anyAllDay = remember(days) { days.any { it.schedule.allDayTasks.isNotEmpty() } }
        if (anyAllDay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = TimeAxisWidth, end = 8.dp, bottom = 6.dp),
            ) {
                days.forEach { dayData ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        dayData.schedule.allDayTasks.take(2).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenTaskDetail(item) },
                            ) {
                                Text(
                                    text = item.task.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = semantic.divider.copy(alpha = 0.7f))

        // Shared synchronized vertical scroll grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = bottomPadding),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(hourHeight * TotalHours)
                    .padding(end = 8.dp),
            ) {
                val density = LocalDensity.current
                val hourHeightPx = with(density) { hourHeight.toPx() }
                val gridWidth = (maxWidth - TimeAxisWidth).coerceAtLeast(120.dp)
                val dayColumnWidth = gridWidth / days.size

                HourGridBackground(hourHeight = hourHeight)

                // Day vertical divider lines & event columns
                Row(
                    modifier = Modifier
                        .offset(x = TimeAxisWidth)
                        .width(gridWidth)
                        .fillMaxHeight(),
                ) {
                    days.forEach { dayData ->
                        val isToday = dayData.date == today
                        val isSelected = dayData.date == selectedDate
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    if (isSelected && !isToday) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.03f)
                                    } else if (isToday) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                    } else {
                                        Color.Transparent
                                    },
                                ),
                        ) {
                            // Vertical hairline separator
                            Box(
                                modifier = Modifier
                                    .width(0.6.dp)
                                    .fillMaxHeight()
                                    .background(semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.7f)),
                            )

                            dayData.schedule.positionedBlocks.forEach { positioned ->
                                androidx.compose.runtime.key(positioned.block.key) {
                                    TimelineEventBlock(
                                        positioned = positioned,
                                        columnTotalWidth = dayColumnWidth,
                                        hourHeight = hourHeight,
                                        hourHeightPx = hourHeightPx,
                                        compact = isWeek,
                                        onClick = { onBlockClick(positioned.block) },
                                        onTaskDraggedToMinute = null,
                                    )
                                }
                            }

                            if (isToday) {
                                CurrentTimeLine(
                                    currentMinute = currentMinute,
                                    hourHeight = hourHeight,
                                    showDot = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourGridBackground(hourHeight: Dp) {
    val semantic = LocalScholarColors.current
    val majorLineColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.62f else 0.78f)
    val minorLineColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.25f else 0.34f)

    Box(modifier = Modifier.fillMaxSize()) {
        for (hour in 0 until TotalHours) {
            val top = hourHeight * hour
            val label = when {
                hour == 0 -> "12 AM"
                hour < 12 -> "$hour AM"
                hour == 12 -> "12 PM"
                else -> "${hour - 12} PM"
            }

            if (hour > 0) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = semantic.tertiaryText,
                    modifier = Modifier
                        .offset(y = top - 8.dp)
                        .width(TimeAxisWidth - 8.dp)
                        .padding(start = 6.dp),
                    maxLines = 1,
                )
            }

            // Full-hour hairline
            Box(
                modifier = Modifier
                    .offset(x = TimeAxisWidth, y = top)
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(majorLineColor),
            )

            // Half-hour subtle guide
            Box(
                modifier = Modifier
                    .offset(x = TimeAxisWidth, y = top + (hourHeight / 2))
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(minorLineColor),
            )
        }
    }
}

@Composable
private fun CurrentTimeLine(
    currentMinute: Int,
    hourHeight: Dp,
    showDot: Boolean,
) {
    val yOffset = hourHeight * (currentMinute / 60f)
    val indicatorColor = LocalScholarColors.current.critical

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = yOffset - 4.dp)
            .zIndex(20f),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .offset(x = (-3).dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(indicatorColor),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.8.dp)
                .background(indicatorColor),
        )
    }
}

@Composable
private fun TimelineEventBlock(
    positioned: PositionedCalendarBlock,
    columnTotalWidth: Dp,
    hourHeight: Dp,
    hourHeightPx: Float,
    compact: Boolean,
    onClick: () -> Unit,
    onTaskDraggedToMinute: ((Int) -> Unit)?,
) {
    val block = positioned.block
    val semantic = LocalScholarColors.current
    val haptics = LocalHapticFeedback.current

    val accentColor = when (block.kind) {
        CalendarEventKind.EXAM -> semantic.warning
        else -> CourseColor.fromKey(block.colorKey).resolve(semantic.isDark)
    }

    val backgroundColor = accentColor.copy(
        alpha = when {
            block.isCompleted -> if (semantic.isDark) 0.10f else 0.07f
            block.kind == CalendarEventKind.EXAM -> if (semantic.isDark) 0.24f else 0.16f
            else -> if (semantic.isDark) 0.22f else 0.13f
        },
    )

    val gap = if (compact) 1.5.dp else 3.dp
    val laneWidth = ((columnTotalWidth - gap * (positioned.totalColumns - 1)) / positioned.totalColumns)
        .coerceAtLeast(18.dp)
    val xOffset = (laneWidth + gap) * positioned.columnIndex

    var isDragging by remember(block.key) { mutableStateOf(false) }
    var dragDeltaPx by remember(block.key) { mutableFloatStateOf(0f) }

    val previewMinute = remember(block.startMinute, dragDeltaPx, hourHeightPx) {
        val deltaMinutes = ((dragDeltaPx / hourHeightPx) * 60f).roundToInt()
        snapMinuteToQuarterHour(block.startMinute + deltaMinutes, block.durationMinutes)
    }
    val displayStartMinute = if (isDragging) previewMinute else block.startMinute
    val topOffset = hourHeight * (displayStartMinute / 60f)
    val rawHeight = hourHeight * (block.durationMinutes / 60f)
    val blockHeight = rawHeight.coerceAtLeast(if (compact) 22.dp else 28.dp)

    val canDrag = onTaskDraggedToMinute != null && block.isDraggableTask

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = xOffset.roundToPx(),
                    y = topOffset.roundToPx(),
                )
            }
            .width(laneWidth)
            .height(blockHeight)
            .zIndex(if (isDragging) 30f else 1f)
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(if (compact) 5.dp else 8.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .then(
                if (canDrag) {
                    Modifier.pointerInput(block.key, hourHeightPx) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                isDragging = true
                                dragDeltaPx = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragCancel = {
                                isDragging = false
                                dragDeltaPx = 0f
                            },
                            onDragEnd = {
                                val deltaMinutes = ((dragDeltaPx / hourHeightPx) * 60f).roundToInt()
                                val target = snapMinuteToQuarterHour(block.startMinute + deltaMinutes, block.durationMinutes)
                                isDragging = false
                                dragDeltaPx = 0f
                                if (target != block.startMinute) {
                                    onTaskDraggedToMinute?.invoke(target)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDeltaPx += dragAmount.y
                            },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .testTag("calendar_block_${block.key}"),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Thin leading color indicator bar
            Box(
                modifier = Modifier
                    .width(if (compact) 2.5.dp else 3.dp)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = if (block.isCompleted) 0.45f else 1f)),
            )

            if (compact) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (block.kind == CalendarEventKind.TASK) block.title else block.code,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (semantic.isDark) Color(0xFFF5F5F7) else Color(0xFF1C1C1E),
                        maxLines = if (blockHeight >= 40.dp) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = if (blockHeight < 42.dp) 3.dp else 6.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (block.kind == CalendarEventKind.TASK) {
                                block.title
                            } else {
                                "${block.code} · ${block.title}"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (blockHeight < 40.dp) 11.5.sp else 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (blockHeight >= 60.dp) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (blockHeight >= 44.dp) {
                            Text(
                                text = buildString {
                                    append(
                                        if (isDragging) {
                                            formatTimeRange(displayStartMinute, displayStartMinute + block.durationMinutes)
                                        } else {
                                            formatTimeRange(block.startMinute, block.endMinute)
                                        },
                                    )
                                    if (block.location.isNotBlank()) {
                                        append(" · ")
                                        append(block.location)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = semantic.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Compact status indicators (no permanent P/A buttons!)
                    if (block.kind == CalendarEventKind.CLASS && block.attendanceStatus != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = attendanceStatusColor(block.attendanceStatus).copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = attendanceShortLabel(block.attendanceStatus),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = attendanceStatusColor(block.attendanceStatus),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    } else if (block.kind == CalendarEventKind.EXAM) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Protected exam deadline",
                            tint = semantic.warning,
                            modifier = Modifier.size(13.dp),
                        )
                    } else if (isDragging) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = formatMinuteOfDay(displayStartMinute),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllDayStrip(
    tasks: List<TaskWithSubtasks>,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
) {
    val semantic = LocalScholarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "All-day",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = semantic.tertiaryText,
            modifier = Modifier.width(TimeAxisWidth - 16.dp),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tasks.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (semantic.isDark) 0.20f else 0.10f),
                    modifier = Modifier.clickable { onOpenTaskDetail(item) },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 2.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TaskCompletionCircle(
                            checked = item.task.status == com.example.data.local.TaskStatus.DONE,
                            priority = item.task.priority,
                            onToggle = { onToggleTask(item.task) },
                        )
                        Text(
                            text = item.task.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnscheduledTasksBar(
    tasks: List<TaskWithSubtasks>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTapTask: (TaskWithSubtasks) -> Unit,
) {
    val semantic = LocalScholarColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Unscheduled tasks (${tasks.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = semantic.secondaryText,
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse unscheduled tasks" else "Expand unscheduled tasks",
                tint = semantic.tertiaryText,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (expanded) 180f else 0f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tasks.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = semantic.neutralControlSurface,
                        modifier = Modifier.clickable { onTapTask(item) },
                    ) {
                        Text(
                            text = item.task.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
