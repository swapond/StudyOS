package com.example.ui.screens.today

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceStatus
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.AttendanceHealth
import com.example.domain.formatTimeRange
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.ScholarSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskRowItem
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.theme.LocalScholarSpacing
import com.example.ui.viewmodel.TaskDashboardState
import com.example.ui.viewmodel.TodayClassItem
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

    val hasAnyContent = state.todayClasses.isNotEmpty() ||
        state.overdueTasks.isNotEmpty() ||
        state.todayTasks.isNotEmpty() ||
        state.completedTodayTasks.isNotEmpty() ||
        state.courses.isNotEmpty()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("today_list"),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = dateSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.secondaryText,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.activeSemester?.let { sem ->
                                StatusPill(
                                    text = sem.name,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (state.upcomingExamsCount > 0) {
                                StatusPill(
                                    text = "${state.upcomingExamsCount} exam${if (state.upcomingExamsCount > 1) "s" else ""}",
                                    color = semantic.warning,
                                    containerColor = semantic.warningContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Optional first-launch welcome card when workspace is empty
            if (!hasAnyContent && !state.isLoading) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.School,
                        title = "Your university workspace is ready",
                        subtitle = "Capture your first task in seconds, add your semester courses, or load a realistic sample semester to explore attendance intelligence and exam prep.",
                        primaryAction = {
                            Button(
                                onClick = onOpenQuickAdd,
                                modifier = Modifier.testTag("empty_add_task_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Task")
                            }
                        },
                        secondaryAction = {
                            FilledTonalButton(
                                onClick = onLoadSampleSemester,
                                modifier = Modifier.testTag("load_sample_semester_button"),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Sample Semester")
                            }
                        },
                    )
                }
            } else {
                // Today's Classes Schedule Strip
                if (state.todayClasses.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 4.dp, bottom = spacing.sectionGap)) {
                            ScholarSectionHeader(
                                title = "Today's Classes",
                                trailing = "${state.todayClasses.size}",
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(state.todayClasses, key = { it.slot.id }) { classItem ->
                                    TodayClassCard(
                                        item = classItem,
                                        onOpenCourse = { onOpenCourse(classItem.course.id) },
                                        onMarkPresent = {
                                            onLogClassAttendance(classItem.course.id, classItem.slot.id, AttendanceStatus.PRESENT)
                                        },
                                        onMarkAbsent = {
                                            onLogClassAttendance(classItem.course.id, classItem.slot.id, AttendanceStatus.ABSENT)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Overdue Section
                if (state.overdueTasks.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOverdue = !showOverdue }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                StatusPill(
                                    text = "${state.overdueTasks.size}",
                                    color = semantic.critical,
                                    containerColor = semantic.criticalContainer,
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
                        items(state.overdueTasks, key = { "od_${it.task.id}" }) { taskItem ->
                            TaskRowItem(
                                item = taskItem,
                                course = taskItem.task.courseId?.let { state.coursesById[it] },
                                onToggleComplete = { onToggleTask(taskItem.task) },
                                onClick = { onOpenTaskDetail(taskItem) },
                                onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                onStartFocus = { onStartFocusForTask(taskItem.task) },
                                onDelete = { onDeleteTask(taskItem.task.id) },
                            )
                        }
                    }
                }

                // Today's Tasks Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ScholarSectionHeader(
                            title = "Today's Tasks",
                            trailing = "${state.todayTasks.size}",
                        )
                    }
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
                                        "Use + to capture a task or check Upcoming in the menu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.secondaryText,
                                    )
                                }
                                OutlinedButton(onClick = onOpenQuickAdd) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                } else {
                    items(state.todayTasks, key = { "td_${it.task.id}" }) { taskItem ->
                        TaskRowItem(
                            item = taskItem,
                            course = taskItem.task.courseId?.let { state.coursesById[it] },
                            onToggleComplete = { onToggleTask(taskItem.task) },
                            onClick = { onOpenTaskDetail(taskItem) },
                            onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                            onStartFocus = { onStartFocusForTask(taskItem.task) },
                            onDelete = { onDeleteTask(taskItem.task.id) },
                        )
                    }
                }

                // Completed Today Collapsible Section
                if (state.completedTodayTasks.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCompleted = !showCompleted }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        items(state.completedTodayTasks, key = { "done_${it.task.id}" }) { taskItem ->
                            TaskRowItem(
                                item = taskItem,
                                course = taskItem.task.courseId?.let { state.coursesById[it] },
                                onToggleComplete = { onToggleTask(taskItem.task) },
                                onClick = { onOpenTaskDetail(taskItem) },
                                onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                onStartFocus = { onStartFocusForTask(taskItem.task) },
                                onDelete = { onDeleteTask(taskItem.task.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayClassCard(
    item: TodayClassItem,
    onOpenCourse: () -> Unit,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val cColor = CourseColor.fromKey(item.course.colorKey).resolve(semantic.isDark)
    val healthColor = when (item.attendanceSummary.health) {
        AttendanceHealth.SAFE -> semantic.success
        AttendanceHealth.CAUTION -> semantic.warning
        AttendanceHealth.CRITICAL -> semantic.critical
        AttendanceHealth.NO_DATA -> semantic.secondaryText
    }

    Surface(
        onClick = onOpenCourse,
        modifier = Modifier.width(236.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.divider),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                        style = MaterialTheme.typography.labelMedium,
                        color = cColor,
                    )
                }
                Text(
                    text = "${item.attendanceSummary.currentPercent.toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = healthColor,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.course.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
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
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(8.dp),
                    color = if (presentSelected) semantic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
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
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(8.dp),
                    color = if (absentSelected) semantic.criticalContainer else MaterialTheme.colorScheme.surfaceVariant,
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
