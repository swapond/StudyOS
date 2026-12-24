package com.example.ui.screens.today

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.AttendanceStatus
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.domain.AttendanceAlertLevel
import com.example.domain.CriticalAlertEvaluator
import com.example.domain.formatTimeRange
import com.example.ui.components.NeedsAttentionSection
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.ScholarSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskBulkActionBar
import com.example.ui.components.TaskBulkActions
import com.example.ui.components.TaskRowItem
import com.example.ui.components.TaskSelectionHeader
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.theme.LocalScholarSpacing
import com.example.ui.viewmodel.TaskDashboardState
import com.example.ui.viewmodel.TodayClassItem
import com.example.ui.viewmodel.sortTodayClasses
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    state: TaskDashboardState,
    onOpenQuickAdd: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onSnoozeTaskTomorrow: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onLogClassAttendance: (courseId: Long, slotId: Long, status: AttendanceStatus) -> Unit,
    onOpenCourse: (Long) -> Unit,
    onLoadSampleSemester: () -> Unit,
    onDismissWelcome: () -> Unit,
    bulkActions: TaskBulkActions? = null,
    onSelectionModeChanged: (Boolean) -> Unit = {},
    onOpenCourseTab: (Long, Int) -> Unit = { id, _ -> onOpenCourse(id) },
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val spacing = LocalScholarSpacing.current
    val today = remember { LocalDate.now() }
    val dateSubtitle = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    }
    var showOverdue by remember { mutableStateOf(true) }
    var showCompleted by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedTaskIds by remember { mutableStateOf(setOf<Long>()) }

    val visibleTasks = remember(state.overdueTasks, state.todayTasks, state.completedTodayTasks, showOverdue, showCompleted) {
        buildList {
            if (showOverdue) addAll(state.overdueTasks)
            addAll(state.todayTasks)
            if (showCompleted) addAll(state.completedTodayTasks)
        }
    }
    val allSelectableIds = remember(visibleTasks) { visibleTasks.map { it.task.id }.toSet() }
    val allSelectedAreDone = remember(selectedTaskIds, visibleTasks) {
        selectedTaskIds.isNotEmpty() && visibleTasks
            .filter { it.task.id in selectedTaskIds }
            .all { it.task.status == TaskStatus.DONE }
    }

    LaunchedEffect(allSelectableIds) {
        if (selectedTaskIds.isNotEmpty()) {
            val pruned = selectedTaskIds.intersect(allSelectableIds)
            if (pruned != selectedTaskIds) {
                selectedTaskIds = pruned
                if (pruned.isEmpty()) selectionMode = false
            }
        }
    }

    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionModeChanged(false) }
    }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedTaskIds = emptySet()
    }

    fun toggleSelect(taskId: Long) {
        selectedTaskIds = if (taskId in selectedTaskIds) {
            selectedTaskIds - taskId
        } else {
            selectedTaskIds + taskId
        }
    }

    fun startSelection(taskId: Long) {
        selectionMode = true
        selectedTaskIds = selectedTaskIds + taskId
    }

    val hasAnyContent = state.todayClasses.isNotEmpty() ||
        state.overdueTasks.isNotEmpty() ||
        state.todayTasks.isNotEmpty() ||
        state.completedTodayTasks.isNotEmpty() ||
        state.courses.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("today_list"),
            contentPadding = PaddingValues(top = 66.dp, bottom = if (selectionMode) 176.dp else 132.dp),
        ) {
            // Apple Reminders-inspired crisp large header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (bulkActions != null && visibleTasks.isNotEmpty()) {
                            ScholarFilterPill(
                                label = if (selectionMode) "Cancel" else "Select",
                                selected = selectionMode,
                                onClick = {
                                    selectionMode = !selectionMode
                                    if (!selectionMode) selectedTaskIds = emptySet()
                                },
                                modifier = Modifier.testTag("toggle_select_mode_button"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = dateSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.secondaryText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.activeSemester?.let { sem ->
                                StatusPill(
                                    text = sem.name,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (state.upcomingExamsCount > 0) {
                                StatusPill(
                                    text = "${state.upcomingExamsCount} exam${if (state.upcomingExamsCount > 1) "s" else ""}",
                                    color = semantic.secondaryText,
                                    containerColor = semantic.neutralControlSurface,
                                )
                            }
                        }
                    }
                    if (selectionMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TaskSelectionHeader(
                            selectedCount = selectedTaskIds.size,
                            totalCount = allSelectableIds.size,
                            onSelectAll = { selectedTaskIds = allSelectableIds },
                            onClearSelection = { selectedTaskIds = emptySet() },
                            onExitSelectionMode = {
                                selectionMode = false
                                selectedTaskIds = emptySet()
                            },
                        )
                    }
                }
            }

            if (!hasAnyContent && !state.isLoading) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.School,
                        title = "Your university workspace is ready",
                        subtitle = "Capture your first task in seconds, add your semester courses, or load a realistic sample semester to explore attendance intelligence and exam prep.",
                        primaryAction = {
                            GlassButton(
                                text = "Add Task",
                                onClick = onOpenQuickAdd,
                                style = GlassButtonStyle.PRIMARY,
                                leadingIcon = Icons.Rounded.Add,
                                modifier = Modifier.testTag("empty_add_task_button"),
                            )
                        },
                        secondaryAction = {
                            GlassButton(
                                text = "Load Sample Semester",
                                onClick = onLoadSampleSemester,
                                style = GlassButtonStyle.SECONDARY,
                                leadingIcon = Icons.Outlined.AutoAwesome,
                                modifier = Modifier.testTag("load_sample_semester_button"),
                            )
                        },
                    )
                }
            } else {
                // Consolidated critical alerts only — completely hidden when no critical issues exist
                if (state.criticalAlerts.isNotEmpty()) {
                    item(key = "today_needs_attention") {
                        NeedsAttentionSection(
                            alerts = state.criticalAlerts,
                            onAlertClick = { alert ->
                                alert.courseId?.let { cid -> onOpenCourseTab(cid, alert.initialTab) }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }

                // Today's Classes Schedule Strip (Layer A clean neutral cards)
                if (state.todayClasses.isNotEmpty()) {
                    item {
                        val orderedClasses = remember(state.todayClasses) {
                            sortTodayClasses(state.todayClasses)
                        }
                        val classesRowState = rememberLazyListState()
                        var markTrigger by remember { mutableIntStateOf(0) }

                        LaunchedEffect(orderedClasses, markTrigger) {
                            if (markTrigger > 0 && orderedClasses.any {
                                    it.todayStatus != AttendanceStatus.PRESENT &&
                                        it.todayStatus != AttendanceStatus.ABSENT
                                }
                            ) {
                                classesRowState.animateScrollToItem(0)
                            }
                        }

                        Column(modifier = Modifier.padding(top = 8.dp, bottom = spacing.sectionGap)) {
                            ScholarSectionHeader(
                                title = "Today's Classes",
                                trailing = "${orderedClasses.size}",
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                state = classesRowState,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("today_classes_row"),
                            ) {
                                items(orderedClasses, key = { it.slot.id }) { classItem ->
                                    TodayClassCard(
                                        item = classItem,
                                        onOpenCourse = { onOpenCourse(classItem.course.id) },
                                        onMarkPresent = {
                                            markTrigger++
                                            onLogClassAttendance(classItem.course.id, classItem.slot.id, AttendanceStatus.PRESENT)
                                        },
                                        onMarkAbsent = {
                                            markTrigger++
                                            onLogClassAttendance(classItem.course.id, classItem.slot.id, AttendanceStatus.ABSENT)
                                        },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Overdue Section (Grouped Apple Reminders container)
                if (state.overdueTasks.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOverdue = !showOverdue }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Overdue",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = semantic.critical,
                                )
                                Text(
                                    text = "${state.overdueTasks.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.secondaryText,
                                )
                            }
                            Icon(
                                imageVector = if (showOverdue) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showOverdue) "Collapse overdue" else "Expand overdue",
                                tint = semantic.secondaryText,
                            )
                        }
                    }
                    if (showOverdue) {
                        item(key = "overdue_group") {
                            ScholarGroupedCard(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                state.overdueTasks.forEachIndexed { idx, taskItem ->
                                    TaskRowItem(
                                        item = taskItem,
                                        course = taskItem.task.courseId?.let { state.coursesById[it] },
                                        onToggleComplete = { onToggleTask(taskItem.task) },
                                        onClick = { onOpenTaskDetail(taskItem) },
                                        onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                        onStartFocus = { onStartFocusForTask(taskItem.task) },
                                        onDelete = { onDeleteTask(taskItem.task.id) },
                                        showDivider = idx < state.overdueTasks.lastIndex,
                                        selectionMode = selectionMode,
                                        isSelected = taskItem.task.id in selectedTaskIds,
                                        onToggleSelect = { toggleSelect(taskItem.task.id) },
                                        onLongClick = if (bulkActions != null) {
                                            { startSelection(taskItem.task.id) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }

                // Today's Tasks Section
                item {
                    ScholarSectionHeader(
                        title = "Today's Tasks",
                        trailing = "${state.todayTasks.size}",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }

                if (state.todayTasks.isEmpty()) {
                    item {
                        ScholarCard(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = semantic.success,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("All caught up for today", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Tap + to capture a task or check Upcoming in the menu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.secondaryText,
                                    )
                                }
                                GlassButton(
                                    text = "Add",
                                    onClick = onOpenQuickAdd,
                                    style = GlassButtonStyle.SECONDARY,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                } else {
                    item(key = "today_tasks_group") {
                        ScholarGroupedCard(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            state.todayTasks.forEachIndexed { idx, taskItem ->
                                TaskRowItem(
                                    item = taskItem,
                                    course = taskItem.task.courseId?.let { state.coursesById[it] },
                                    onToggleComplete = { onToggleTask(taskItem.task) },
                                    onClick = { onOpenTaskDetail(taskItem) },
                                    onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                    onStartFocus = { onStartFocusForTask(taskItem.task) },
                                    onDelete = { onDeleteTask(taskItem.task.id) },
                                    showDivider = idx < state.todayTasks.lastIndex,
                                    selectionMode = selectionMode,
                                    isSelected = taskItem.task.id in selectedTaskIds,
                                    onToggleSelect = { toggleSelect(taskItem.task.id) },
                                    onLongClick = if (bulkActions != null) {
                                        { startSelection(taskItem.task.id) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }

                // Completed Today Collapsible Section
                if (state.completedTodayTasks.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCompleted = !showCompleted }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completed (${state.completedTodayTasks.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = semantic.secondaryText,
                            )
                            Icon(
                                imageVector = if (showCompleted) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showCompleted) "Hide completed" else "Show completed",
                                tint = semantic.secondaryText,
                            )
                        }
                    }
                    if (showCompleted) {
                        item(key = "completed_group") {
                            ScholarGroupedCard(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                state.completedTodayTasks.forEachIndexed { idx, taskItem ->
                                    TaskRowItem(
                                        item = taskItem,
                                        course = taskItem.task.courseId?.let { state.coursesById[it] },
                                        onToggleComplete = { onToggleTask(taskItem.task) },
                                        onClick = { onOpenTaskDetail(taskItem) },
                                        onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                        onStartFocus = { onStartFocusForTask(taskItem.task) },
                                        onDelete = { onDeleteTask(taskItem.task.id) },
                                        showDivider = idx < state.completedTodayTasks.lastIndex,
                                        selectionMode = selectionMode,
                                        isSelected = taskItem.task.id in selectedTaskIds,
                                        onToggleSelect = { toggleSelect(taskItem.task.id) },
                                        onLongClick = if (bulkActions != null) {
                                            { startSelection(taskItem.task.id) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bulkActions != null) {
            TaskBulkActionBar(
                visible = selectionMode,
                selectedIds = selectedTaskIds,
                allSelectedAreDone = allSelectedAreDone,
                courses = state.courses,
                actions = bulkActions,
                onActionComplete = {
                    selectionMode = false
                    selectedTaskIds = emptySet()
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun TodayClassCard(
    item: TodayClassItem,
    onOpenCourse: () -> Unit,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val cColor = CourseColor.fromKey(item.course.colorKey).resolve(semantic.isDark)
    val healthColor = when (CriticalAlertEvaluator.attendanceAlertLevel(item.attendanceSummary)) {
        AttendanceAlertLevel.CRITICAL -> semantic.critical
        AttendanceAlertLevel.IMMINENT -> semantic.warning
        AttendanceAlertLevel.NONE -> semantic.secondaryText
    }
    val healthContainerColor = when (CriticalAlertEvaluator.attendanceAlertLevel(item.attendanceSummary)) {
        AttendanceAlertLevel.CRITICAL -> semantic.criticalContainer
        AttendanceAlertLevel.IMMINENT -> semantic.warningContainer
        AttendanceAlertLevel.NONE -> semantic.neutralControlSurface
    }

    Surface(
        onClick = onOpenCourse,
        modifier = modifier
            .width(244.dp)
            .testTag("today_class_card_${item.slot.id}"),
        shape = ScholarShapeTokens.Card,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, semantic.divider.copy(alpha = 0.72f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(cColor),
                    )
                    Text(
                        text = "${item.course.code} · ${item.slot.sessionType.label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cColor,
                    )
                }
                StatusPill(
                    text = if (item.attendanceSummary.countedTotal == 0) "—" else "${item.attendanceSummary.currentPercent.toInt()}%",
                    color = healthColor,
                    containerColor = healthContainerColor,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.course.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(formatTimeRange(item.slot.startMinuteOfDay, item.slot.endMinuteOfDay))
                    val room = item.slot.locationOverride.ifBlank { item.course.room }
                    if (room.isNotBlank()) append(" · $room")
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presentSelected = item.todayStatus == AttendanceStatus.PRESENT
                val absentSelected = item.todayStatus == AttendanceStatus.ABSENT
                Surface(
                    onClick = onMarkPresent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("today_class_present_${item.slot.id}"),
                    shape = CircleShape,
                    color = if (presentSelected) semantic.successContainer else semantic.neutralControlSurface,
                    border = if (presentSelected) BorderStroke(1.dp, semantic.success) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Mark Present",
                            tint = if (presentSelected) semantic.success else semantic.secondaryText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Present",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (presentSelected) semantic.success else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    onClick = onMarkAbsent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("today_class_absent_${item.slot.id}"),
                    shape = CircleShape,
                    color = if (absentSelected) semantic.criticalContainer else semantic.neutralControlSurface,
                    border = if (absentSelected) BorderStroke(1.dp, semantic.critical) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Mark Absent",
                            tint = if (absentSelected) semantic.critical else semantic.secondaryText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Absent",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (absentSelected) semantic.critical else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
