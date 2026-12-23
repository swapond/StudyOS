package com.example.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.GlassToolbarAction
import com.example.core.designsystem.components.GlassToolbarGroup
import com.example.core.designsystem.components.ScholarSegmentedControl
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.CalendarEventKind
import com.example.domain.CalendarTimedBlock
import com.example.ui.theme.CourseColor
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.LightPureBackground
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CalendarViewMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class SelectedClassOccurrence(
    val course: CourseEntity,
    val slot: ClassSlotEntity,
    val dateEpochDay: Long,
)

private data class SelectedExamOccurrence(
    val course: CourseEntity?,
    val exam: ExamEntity,
)

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onSelectDate: (LocalDate) -> Unit,
    onShiftDate: (Long) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onChangeMode: (CalendarViewMode) -> Unit,
    onLogAttendance: (courseId: Long, epochDay: Long, slotId: Long, status: AttendanceStatus) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onOpenCourse: (Long) -> Unit,
    onRescheduleTask: (TaskEntity, Long?, Int?) -> Unit,
    onRescheduleClassSlot: (ClassSlotEntity, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val canvasColor = if (semantic.isDark) DarkBackground else LightPureBackground
    val headerTitle = remember(state.selectedDate.year, state.selectedDate.monthValue) {
        state.selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    // Preserve scroll positions independently when switching between calendar views
    val timelineScrollState = rememberScrollState()
    val monthListState = rememberLazyListState()
    val agendaListState = rememberLazyListState()
    var hasAutoScrolled by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        if (!hasAutoScrolled) {
            hasAutoScrolled = true
            val nowHour = (LocalTime.now().hour - 1).coerceIn(7, 16)
            val targetPx = with(density) { (64.dp * nowHour).toPx() }.toInt()
            timelineScrollState.scrollTo(targetPx)
        }
    }

    var selectedClass by remember { mutableStateOf<SelectedClassOccurrence?>(null) }
    var selectedExam by remember { mutableStateOf<SelectedExamOccurrence?>(null) }
    var schedulingTask by remember { mutableStateOf<TaskWithSubtasks?>(null) }

    val handleBlockClick: (CalendarTimedBlock) -> Unit = remember(state.coursesById) {
        { block ->
            when (block.kind) {
                CalendarEventKind.CLASS -> {
                    val slot = block.slot
                    val course = block.courseId?.let { state.coursesById[it] }
                    if (slot != null && course != null) {
                        selectedClass = SelectedClassOccurrence(course, slot, block.dateEpochDay)
                    }
                }
                CalendarEventKind.EXAM -> {
                    val exam = block.exam
                    if (exam != null) {
                        selectedExam = SelectedExamOccurrence(
                            course = block.courseId?.let { state.coursesById[it] },
                            exam = exam,
                        )
                    }
                }
                CalendarEventKind.TASK -> {
                    block.taskItem?.let(onOpenTaskDetail)
                }
            }
        }
    }

    // Enough bottom inset so content always scrolls cleanly above the floating nav capsule and FAB
    val bottomInsetPadding = 160.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp),
        ) {
            // Single-line responsive header with compact Liquid Glass capsules
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val compactHeader = maxWidth < 370.dp
                    val titleFontSize = when {
                        compactHeader -> 20.sp
                        maxWidth < 430.dp -> 23.sp
                        else -> 26.sp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = titleFontSize,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GlassButton(
                                text = "Today",
                                onClick = { onSelectDate(LocalDate.now()) },
                                style = GlassButtonStyle.SECONDARY,
                                contentPadding = PaddingValues(
                                    horizontal = if (compactHeader) 10.dp else 13.dp,
                                    vertical = 8.dp,
                                ),
                            )
                            GlassToolbarGroup {
                                GlassToolbarAction(
                                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous period",
                                    onClick = {
                                        when (state.viewMode) {
                                            CalendarViewMode.DAY -> onShiftDate(-1L)
                                            CalendarViewMode.THREE_DAY -> onShiftDate(-3L)
                                            CalendarViewMode.WEEK -> onShiftDate(-7L)
                                            CalendarViewMode.MONTH -> onShiftMonth(-1L)
                                            CalendarViewMode.AGENDA -> onShiftDate(-7L)
                                        }
                                    },
                                )
                                GlassToolbarAction(
                                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next period",
                                    onClick = {
                                        when (state.viewMode) {
                                            CalendarViewMode.DAY -> onShiftDate(1L)
                                            CalendarViewMode.THREE_DAY -> onShiftDate(3L)
                                            CalendarViewMode.WEEK -> onShiftDate(7L)
                                            CalendarViewMode.MONTH -> onShiftMonth(1L)
                                            CalendarViewMode.AGENDA -> onShiftDate(7L)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ScholarSegmentedControl(
                    options = CalendarViewMode.entries,
                    selectedOption = state.viewMode,
                    onOptionSelected = onChangeMode,
                    labelFor = { it.label },
                    testTagPrefix = "calendar_mode",
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact week strip with clear selected-date indicator for Day & Agenda views
            if (state.viewMode == CalendarViewMode.DAY || state.viewMode == CalendarViewMode.AGENDA) {
                WeekSelectionStrip(
                    selectedDate = state.selectedDate,
                    dayColorKeys = state.monthDayColorKeys,
                    onSelectDate = onSelectDate,
                )
                HorizontalDivider(thickness = 0.6.dp, color = semantic.divider.copy(alpha = 0.7f))
            }

            // View content area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (state.viewMode) {
                    CalendarViewMode.DAY -> {
                        val dayData = state.dayDataList.firstOrNull()
                        if (dayData != null) {
                            DayTimelineView(
                                dayData = dayData,
                                unscheduledTasks = state.unscheduledTasks,
                                scrollState = timelineScrollState,
                                bottomPadding = bottomInsetPadding,
                                onBlockClick = handleBlockClick,
                                onToggleTask = onToggleTask,
                                onOpenTaskDetail = onOpenTaskDetail,
                                onRescheduleTaskTime = { task, epoch, minute ->
                                    onRescheduleTask(task, epoch, minute)
                                },
                                onQuickScheduleTask = { schedulingTask = it },
                            )
                        }
                    }

                    CalendarViewMode.THREE_DAY -> {
                        MultiDayTimelineView(
                            days = state.dayDataList,
                            selectedDate = state.selectedDate,
                            scrollState = timelineScrollState,
                            bottomPadding = bottomInsetPadding,
                            onSelectDate = onSelectDate,
                            onBlockClick = handleBlockClick,
                            onOpenTaskDetail = onOpenTaskDetail,
                        )
                    }

                    CalendarViewMode.WEEK -> {
                        MultiDayTimelineView(
                            days = state.dayDataList,
                            selectedDate = state.selectedDate,
                            scrollState = timelineScrollState,
                            bottomPadding = bottomInsetPadding,
                            onSelectDate = onSelectDate,
                            onBlockClick = handleBlockClick,
                            onOpenTaskDetail = onOpenTaskDetail,
                        )
                    }

                    CalendarViewMode.MONTH -> {
                        CalendarMonthView(
                            selectedDate = state.selectedDate,
                            selectedDayData = state.dayDataList.firstOrNull(),
                            monthDayColorKeys = state.monthDayColorKeys,
                            unscheduledTasks = state.unscheduledTasks,
                            listState = monthListState,
                            bottomPadding = bottomInsetPadding,
                            onSelectDate = onSelectDate,
                            onBlockClick = handleBlockClick,
                            onToggleTask = onToggleTask,
                            onOpenTaskDetail = onOpenTaskDetail,
                            onQuickScheduleTask = { schedulingTask = it },
                        )
                    }

                    CalendarViewMode.AGENDA -> {
                        CalendarAgendaView(
                            days = state.dayDataList,
                            unscheduledTasks = state.unscheduledTasks,
                            listState = agendaListState,
                            bottomPadding = bottomInsetPadding,
                            onBlockClick = handleBlockClick,
                            onToggleTask = onToggleTask,
                            onOpenTaskDetail = onOpenTaskDetail,
                            onQuickScheduleTask = { schedulingTask = it },
                        )
                    }
                }
            }
        }
    }

    selectedClass?.let { occ ->
        val dayDataForOcc = state.dayDataList.firstOrNull { it.date.toEpochDay() == occ.dateEpochDay }
        val status = dayDataForOcc?.attendanceBySlotKey?.get(occ.slot.id)
            ?: if (occ.dateEpochDay == state.selectedDate.toEpochDay()) {
                state.selectedDateAttendanceBySlot[occ.slot.id]
            } else {
                null
            }
        ClassOccurrenceSheet(
            course = occ.course,
            slot = occ.slot,
            dateEpochDay = occ.dateEpochDay,
            currentStatus = status,
            onSelectAttendance = { newStatus ->
                onLogAttendance(occ.course.id, occ.dateEpochDay, occ.slot.id, newStatus)
            },
            onRescheduleSlot = { newStart ->
                onRescheduleClassSlot(occ.slot, newStart)
            },
            onOpenCourse = { onOpenCourse(occ.course.id) },
            onDismiss = { selectedClass = null },
        )
    }

    selectedExam?.let { occ ->
        ExamOccurrenceSheet(
            course = occ.course,
            exam = occ.exam,
            onOpenCourse = onOpenCourse,
            onDismiss = { selectedExam = null },
        )
    }

    schedulingTask?.let { taskItem ->
        ScheduleTaskQuickSheet(
            item = taskItem,
            targetEpochDay = state.selectedDate.toEpochDay(),
            onSchedule = { epoch, minute ->
                onRescheduleTask(taskItem.task, epoch, minute)
            },
            onOpenDetail = { onOpenTaskDetail(taskItem) },
            onDismiss = { schedulingTask = null },
        )
    }
}

@Composable
private fun WeekSelectionStrip(
    selectedDate: LocalDate,
    dayColorKeys: Map<Long, List<String>>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val today = remember { LocalDate.now() }
    val weekStart = remember(selectedDate) {
        selectedDate.minusDays((selectedDate.dayOfWeek.value - 1).toLong())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for (i in 0L..6L) {
            val date = weekStart.plusDays(i)
            val isSelected = date == selectedDate
            val isToday = date == today
            val dots = dayColorKeys[date.toEpochDay()].orEmpty()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectDate(date) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = when {
                        isToday -> MaterialTheme.colorScheme.primary
                        isSelected -> MaterialTheme.colorScheme.onBackground
                        else -> semantic.tertiaryText
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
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
                        text = "${date.dayOfMonth}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                if (dots.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        dots.take(3).forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(CourseColor.fromKey(key).resolve(semantic.isDark)),
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
