package com.example.ui.screens.tasks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.components.GlassSearchBar
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayFull
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.ScholarSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskBulkActionBar
import com.example.ui.components.TaskBulkActions
import com.example.ui.components.TaskCompletionCircle
import com.example.ui.components.TaskRowItem
import com.example.ui.components.TaskSelectionHeader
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
    bulkActions: TaskBulkActions? = null,
    onSelectionModeChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    var searchQuery by remember(kind) { mutableStateOf("") }
    var selectedCourseId by remember(kind) { mutableStateOf<Long?>(null) }
    var includeDone by remember(kind) { mutableStateOf(kind == SmartListKind.ALL_TASKS) }
    var selectionMode by remember(kind) { mutableStateOf(false) }
    var selectedTaskIds by remember(kind) { mutableStateOf(setOf<Long>()) }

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

    val filteredIds = remember(filteredTasks) { filteredTasks.map { it.task.id }.toSet() }
    val allSelectedAreDone = remember(selectedTaskIds, filteredTasks) {
        selectedTaskIds.isNotEmpty() && filteredTasks
            .filter { it.task.id in selectedTaskIds }
            .all { it.task.status == TaskStatus.DONE }
    }

    LaunchedEffect(filteredIds) {
        if (selectedTaskIds.isNotEmpty()) {
            val pruned = selectedTaskIds.intersect(filteredIds)
            if (pruned != selectedTaskIds) {
                selectedTaskIds = pruned
                if (pruned.isEmpty()) selectionMode = false
            }
        }
    }

    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
    }
    DisposableEffect(kind) {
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
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 66.dp, bottom = if (selectionMode) 176.dp else 132.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = kind.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("smart_list_title"),
                        )
                        if (bulkActions != null && filteredTasks.isNotEmpty()) {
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
                    if (selectionMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TaskSelectionHeader(
                            selectedCount = selectedTaskIds.size,
                            totalCount = filteredIds.size,
                            onSelectAll = { selectedTaskIds = filteredIds },
                            onClearSelection = { selectedTaskIds = emptySet() },
                            onExitSelectionMode = {
                                selectionMode = false
                                selectedTaskIds = emptySet()
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search tasks or notes...",
                        inputTestTag = "smart_list_search",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (kind == SmartListKind.ALL_TASKS) {
                            ScholarFilterPill(
                                label = "Show Completed",
                                selected = includeDone,
                                onClick = { includeDone = !includeDone },
                            )
                        }
                        ScholarFilterPill(
                            label = "All Courses",
                            selected = selectedCourseId == null,
                            onClick = { selectedCourseId = null },
                        )
                        state.courses.forEach { c ->
                            ScholarFilterPill(
                                label = c.code,
                                selected = selectedCourseId == c.id,
                                onClick = { selectedCourseId = if (selectedCourseId == c.id) null else c.id },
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
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                    item(key = "grp_$epochDay") {
                        ScholarGroupedCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            dayTasks.forEachIndexed { idx, item ->
                                TaskRowItem(
                                    item = item,
                                    course = item.task.courseId?.let { state.coursesById[it] },
                                    onToggleComplete = { onToggleTask(item.task) },
                                    onClick = { onOpenTaskDetail(item) },
                                    onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                                    onStartFocus = { onStartFocusForTask(item.task) },
                                    onDelete = { onDeleteTask(item.task.id) },
                                    showDivider = idx < dayTasks.lastIndex,
                                    selectionMode = selectionMode,
                                    isSelected = item.task.id in selectedTaskIds,
                                    onToggleSelect = { toggleSelect(item.task.id) },
                                    onLongClick = if (bulkActions != null) {
                                        { startSelection(item.task.id) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "smart_list_group") {
                    ScholarGroupedCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        filteredTasks.forEachIndexed { idx, item ->
                            TaskRowItem(
                                item = item,
                                course = item.task.courseId?.let { state.coursesById[it] },
                                onToggleComplete = { onToggleTask(item.task) },
                                onClick = { onOpenTaskDetail(item) },
                                onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                                onStartFocus = { onStartFocusForTask(item.task) },
                                onDelete = { onDeleteTask(item.task.id) },
                                showDivider = idx < filteredTasks.lastIndex,
                                selectionMode = selectionMode,
                                isSelected = item.task.id in selectedTaskIds,
                                onToggleSelect = { toggleSelect(item.task.id) },
                                onLongClick = if (bulkActions != null) {
                                    { startSelection(item.task.id) }
                                } else {
                                    null
                                },
                            )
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 66.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                    Text(
                        text = "Priority Matrix",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 66.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Text(
                text = "Task Board",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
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
                            .padding(bottom = 112.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = semantic.neutralControlSurface.copy(alpha = 0.65f),
                        border = BorderStroke(0.75.dp, semantic.divider),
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
