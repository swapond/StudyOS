package com.example.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayFull
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.ScholarSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskCompletionCircle
import com.example.ui.components.TaskRowItem
import com.example.ui.navigation.SmartListKind
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.TaskDashboardState
import java.time.LocalDate

@Composable
fun SmartListScreen(
    kind: SmartListKind,
    state: TaskDashboardState,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onSnoozeTaskTomorrow: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCourseId by remember { mutableStateOf<Long?>(null) }
    var includeDone by remember { mutableStateOf(kind == SmartListKind.ALL_TASKS) }

    val filteredTasks = remember(state.allTasks, kind, searchQuery, selectedCourseId, includeDone, todayEpoch) {
        state.allTasks.filter { item ->
            val t = item.task
            val matchesKind = when (kind) {
                SmartListKind.INBOX -> t.dueDateEpochDay == null && t.status != TaskStatus.DONE
                SmartListKind.NEXT_7_DAYS -> t.dueDateEpochDay != null && t.dueDateEpochDay in todayEpoch..(todayEpoch + 7) && t.status != TaskStatus.DONE
                SmartListKind.ALL_TASKS -> includeDone || t.status != TaskStatus.DONE
            }
            val matchesCourse = selectedCourseId == null || t.courseId == selectedCourseId
            val matchesQuery = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.notes.contains(searchQuery, ignoreCase = true)
            matchesKind && matchesCourse && matchesQuery
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(kind.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tasks or notes") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("smart_list_search"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (kind == SmartListKind.ALL_TASKS) {
                            FilterChip(
                                selected = includeDone,
                                onClick = { includeDone = !includeDone },
                                label = { Text("Show Completed") },
                            )
                        }
                        FilterChip(
                            selected = selectedCourseId == null,
                            onClick = { selectedCourseId = null },
                            label = { Text("All Courses") },
                        )
                        state.courses.forEach { c ->
                            FilterChip(
                                selected = selectedCourseId == c.id,
                                onClick = { selectedCourseId = if (selectedCourseId == c.id) null else c.id },
                                label = { Text(c.code) },
                            )
                        }
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.Inbox,
                        title = "No matching tasks",
                        subtitle = "Tasks in ${kind.title} will appear here as you capture and organize your semester.",
                    )
                }
            } else if (kind == SmartListKind.NEXT_7_DAYS) {
                val grouped = filteredTasks.groupBy { it.task.dueDateEpochDay ?: todayEpoch }
                grouped.toSortedMap().forEach { (epochDay, dayTasks) ->
                    item(key = "hdr_$epochDay") {
                        ScholarSectionHeader(
                            title = formatEpochDayFull(epochDay),
                            trailing = "${dayTasks.size}",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    items(dayTasks, key = { "n7_${it.task.id}" }) { item ->
                        TaskRowItem(
                            item = item,
                            course = item.task.courseId?.let { state.coursesById[it] },
                            onToggleComplete = { onToggleTask(item.task) },
                            onClick = { onOpenTaskDetail(item) },
                            onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                            onStartFocus = { onStartFocusForTask(item.task) },
                            onDelete = { onDeleteTask(item.task.id) },
                        )
                    }
                }
            } else {
                items(filteredTasks, key = { "sl_${it.task.id}" }) { item ->
                    TaskRowItem(
                        item = item,
                        course = item.task.courseId?.let { state.coursesById[it] },
                        onToggleComplete = { onToggleTask(item.task) },
                        onClick = { onOpenTaskDetail(item) },
                        onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                        onStartFocus = { onStartFocusForTask(item.task) },
                        onDelete = { onDeleteTask(item.task.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun EisenhowerMatrixScreen(
    state: TaskDashboardState,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onMoveQuadrant: (TaskEntity, important: Boolean, urgent: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val pending = remember(state.allTasks) {
        state.allTasks.filter { it.task.status != TaskStatus.DONE }
    }

    val quadrants = listOf(
        MatrixQuadrantSpec("Do First", "Urgent & Important", true, true, semantic.critical),
        MatrixQuadrantSpec("Schedule", "Important · Not Urgent", true, false, MaterialTheme.colorScheme.primary),
        MatrixQuadrantSpec("Delegate / Batch", "Urgent · Low Impact", false, true, semantic.warning),
        MatrixQuadrantSpec("Defer / Optional", "Low Priority", false, false, semantic.secondaryText),
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Eisenhower Priority Matrix", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Prioritize academic work by urgency and long-term impact.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                }
            }

            if (pending.isEmpty()) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.GridView,
                        title = "No active tasks to prioritize",
                        subtitle = "Active tasks automatically organize into the four quadrants here.",
                    )
                }
            } else {
                items(quadrants, key = { it.title }) { q ->
                    val qTasks = pending.filter { it.task.isImportant == q.important && it.task.isUrgent == q.urgent }
                    ScholarCard(borderColor = q.accent.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(q.title, style = MaterialTheme.typography.titleMedium, color = q.accent)
                                Text(q.subtitle, style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                            }
                            StatusPill(text = "${qTasks.size}", color = q.accent)
                        }
                        if (qTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            qTasks.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TaskCompletionCircle(
                                        checked = false,
                                        priority = item.task.priority,
                                        onToggle = { onToggleTask(item.task) },
                                    )
                                    Text(
                                        text = item.task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp),
                                        maxLines = 2,
                                    )
                                    androidx.compose.material3.TextButton(
                                        onClick = { onOpenTaskDetail(item) },
                                    ) {
                                        Text("Edit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MatrixQuadrantSpec(
    val title: String,
    val subtitle: String,
    val important: Boolean,
    val urgent: Boolean,
    val accent: Color,
)

@Composable
fun KanbanBoardScreen(
    state: TaskDashboardState,
    onUpdateStatus: (TaskEntity, TaskStatus) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Task Board", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Track coursework across To Do, In Progress, and Done.",
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.secondaryText,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (state.allTasks.isEmpty()) {
            ScholarEmptyState(
                icon = Icons.Outlined.ViewKanban,
                title = "Board is empty",
                subtitle = "Create tasks with + and advance them across workflow columns.",
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TaskStatus.entries.forEach { columnStatus ->
                    val colItems = state.allTasks.filter { it.task.status == columnStatus }
                    Surface(
                        modifier = Modifier
                            .width(292.dp)
                            .fillMaxHeight()
                            .padding(bottom = 84.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, semantic.divider),
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(columnStatus.label, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(text = "${colItems.size}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            items(colItems, key = { "kb_${it.task.id}" }) { item ->
                                ScholarCard(onClick = { onOpenTaskDetail(item) }) {
                                    Text(item.task.title, style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = item.task.priority.let { if (it == TaskPriority.NONE) "Normal" else "${it.label} Priority" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.secondaryText,
                                        )
                                        val nextStatus = when (columnStatus) {
                                            TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                                            TaskStatus.IN_PROGRESS -> TaskStatus.DONE
                                            TaskStatus.DONE -> TaskStatus.TODO
                                        }
                                        androidx.compose.material3.TextButton(
                                            onClick = { onUpdateStatus(item.task, nextStatus) },
                                        ) {
                                            Text(
                                                when (nextStatus) {
                                                    TaskStatus.IN_PROGRESS -> "Start"
                                                    TaskStatus.DONE -> "Complete"
                                                    TaskStatus.TODO -> "Reopen"
                                                },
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
    }
}
