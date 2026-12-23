package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.glass.GlassSurface
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.ScholarElevationTokens
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.TaskPriority
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import java.time.LocalDate

@Immutable
data class TaskBulkActions(
    val onSetCompleted: (taskIds: Set<Long>, markDone: Boolean) -> Unit,
    val onReschedule: (taskIds: Set<Long>, newEpochDay: Long?) -> Unit,
    val onSetPriority: (taskIds: Set<Long>, priority: TaskPriority) -> Unit,
    val onAssignCourse: (taskIds: Set<Long>, courseId: Long?) -> Unit,
    val onDelete: (taskIds: Set<Long>) -> Unit,
)

/**
 * Clean inline selection header strip displayed when multi-select mode is active.
 */
@Composable
fun TaskSelectionHeader(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onExitSelectionMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = totalCount > 0 && selectedCount >= totalCount
    ScholarGroupedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_selection_header"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (selectedCount == 0) "Select tasks" else "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("bulk_selected_count"),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScholarFilterPill(
                    label = if (allSelected) "Deselect All" else "Select All",
                    selected = allSelected,
                    onClick = { if (allSelected) onClearSelection() else onSelectAll() },
                    modifier = Modifier.testTag("bulk_select_all_button"),
                )
                ScholarFilterPill(
                    label = "Done",
                    selected = false,
                    onClick = onExitSelectionMode,
                    modifier = Modifier.testTag("bulk_cancel_button"),
                )
            }
        }
    }
}

/**
 * Floating Liquid Glass bulk management bar for selected tasks.
 * Provides one-tap Complete/Reopen, Reschedule, Priority, Course Assignment, and Delete.
 */
@Composable
fun TaskBulkActionBar(
    visible: Boolean,
    selectedIds: Set<Long>,
    allSelectedAreDone: Boolean,
    courses: List<CourseEntity>,
    actions: TaskBulkActions,
    onActionComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val colorScheme = MaterialTheme.colorScheme
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var showPriorityDialog by remember { mutableStateOf(false) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible && selectedIds.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        GlassSurface(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 88.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("task_bulk_action_bar"),
            shape = ScholarShapeTokens.NavBarCapsule,
            cornerRadiusHint = ScholarShapeTokens.NavBarCornerRadiusDp,
            variant = GlassVariant.REGULAR,
            shadowElevation = ScholarElevationTokens.FloatingNavBar,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BulkActionButton(
                    icon = if (allSelectedAreDone) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                    label = if (allSelectedAreDone) "Reopen" else "Complete",
                    tint = if (allSelectedAreDone) colorScheme.primary else semantic.success,
                    testTag = "bulk_complete_button",
                    onClick = {
                        actions.onSetCompleted(selectedIds, !allSelectedAreDone)
                        onActionComplete()
                    },
                    modifier = Modifier.weight(1f),
                )
                BulkActionButton(
                    icon = Icons.Outlined.Event,
                    label = "Schedule",
                    tint = colorScheme.onSurface,
                    testTag = "bulk_reschedule_button",
                    onClick = { showRescheduleDialog = true },
                    modifier = Modifier.weight(1f),
                )
                BulkActionButton(
                    icon = Icons.Outlined.Flag,
                    label = "Priority",
                    tint = colorScheme.onSurface,
                    testTag = "bulk_priority_button",
                    onClick = { showPriorityDialog = true },
                    modifier = Modifier.weight(1f),
                )
                if (courses.isNotEmpty()) {
                    BulkActionButton(
                        icon = Icons.Outlined.School,
                        label = "Course",
                        tint = colorScheme.onSurface,
                        testTag = "bulk_course_button",
                        onClick = { showCourseDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                BulkActionButton(
                    icon = Icons.Outlined.Delete,
                    label = "Delete",
                    tint = semantic.critical,
                    testTag = "bulk_delete_button",
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showRescheduleDialog) {
        val today = remember { LocalDate.now() }
        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            title = { Text("Reschedule ${selectedIds.size} task${if (selectedIds.size == 1) "" else "s"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(
                        Triple("Today", today.toEpochDay(), "bulk_schedule_today"),
                        Triple("Tomorrow", today.plusDays(1).toEpochDay(), "bulk_schedule_tomorrow"),
                        Triple("Next Week (+7 days)", today.plusDays(7).toEpochDay(), "bulk_schedule_next_week"),
                        Triple("Move to Inbox (No due date)", null, "bulk_schedule_inbox"),
                    )
                    options.forEach { (label, epochDay, tag) ->
                        ScholarFilterPill(
                            label = label,
                            selected = false,
                            onClick = {
                                showRescheduleDialog = false
                                actions.onReschedule(selectedIds, epochDay)
                                onActionComplete()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(tag),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRescheduleDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPriorityDialog) {
        AlertDialog(
            onDismissRequest = { showPriorityDialog = false },
            title = { Text("Set Priority (${selectedIds.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { priority ->
                        val pillColor = when (priority) {
                            TaskPriority.HIGH -> semantic.critical
                            TaskPriority.MEDIUM -> semantic.warning
                            TaskPriority.LOW -> colorScheme.primary
                            TaskPriority.NONE -> semantic.secondaryText
                        }
                        ScholarFilterPill(
                            label = if (priority == TaskPriority.NONE) "No Priority" else "${priority.label} Priority",
                            selected = false,
                            accentColor = pillColor,
                            onClick = {
                                showPriorityDialog = false
                                actions.onSetPriority(selectedIds, priority)
                                onActionComplete()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_priority_${priority.name.lowercase()}"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPriorityDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showCourseDialog) {
        AlertDialog(
            onDismissRequest = { showCourseDialog = false },
            title = { Text("Assign Course (${selectedIds.size})") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScholarFilterPill(
                        label = "No Course (General)",
                        selected = false,
                        onClick = {
                            showCourseDialog = false
                            actions.onAssignCourse(selectedIds, null)
                            onActionComplete()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_course_none"),
                    )
                    courses.forEach { course ->
                        ScholarFilterPill(
                            label = "${course.code} · ${course.name}",
                            selected = false,
                            accentColor = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark),
                            onClick = {
                                showCourseDialog = false
                                actions.onAssignCourse(selectedIds, course.id)
                                onActionComplete()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_course_${course.id}"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCourseDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${selectedIds.size} task${if (selectedIds.size == 1) "" else "s"}?") },
            text = { Text("This permanently deletes the selected tasks and cancels any scheduled reminders.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        actions.onDelete(selectedIds)
                        onActionComplete()
                    },
                    modifier = Modifier.testTag("bulk_delete_confirm_button"),
                ) {
                    Text("Delete", color = semantic.critical)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BulkActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = null,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
