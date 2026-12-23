package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.theme.LocalScholarSpacing
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TaskRowItem(
    item: TaskWithSubtasks,
    course: CourseEntity?,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onStartFocus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    showCourseCode: Boolean = true,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val task = item.task
    val isDone = task.status == TaskStatus.DONE
    val semantic = LocalScholarColors.current
    val spacing = LocalScholarSpacing.current
    val haptics = LocalHapticFeedback.current
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val isOverdue = !isDone && task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpoch

    var menuExpanded by remember { mutableStateOf(false) }

    val rowHighlight = if (selectionMode && isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (semantic.isDark) 0.16f else 0.09f)
    } else {
        Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(rowHighlight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    if (selectionMode) {
                        selected = isSelected
                    }
                }
                .combinedClickable(
                    onClick = {
                        if (selectionMode && onToggleSelect != null) {
                            onToggleSelect()
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = if (onLongClick != null) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    } else {
                        null
                    },
                )
                .padding(horizontal = 10.dp, vertical = spacing.rowVerticalPadding)
                .alpha(if (isDone && !selectionMode) 0.56f else 1f)
                .testTag("task_row_${task.id}"),
            verticalAlignment = Alignment.Top,
        ) {
            if (selectionMode) {
                IconButton(
                    onClick = { onToggleSelect?.invoke() },
                    modifier = Modifier.testTag("task_select_${task.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            )
                            .border(
                                width = if (isSelected) 0.dp else 1.75.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    semantic.secondaryText.copy(alpha = 0.55f)
                                },
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            } else {
                TaskCompletionCircle(
                    checked = isDone,
                    priority = task.priority,
                    onToggle = onToggleComplete,
                    modifier = Modifier.testTag("task_check_${task.id}"),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 10.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (task.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val hasMetadata = (showCourseCode && course != null) ||
                    task.dueDateEpochDay != null ||
                    item.subtasks.isNotEmpty() ||
                    task.taskType != TaskType.GENERAL ||
                    task.reminderMinutesBefore != null ||
                    task.recurrence != RecurrenceRule.NONE

                if (hasMetadata) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (showCourseCode && course != null) {
                            CourseTagChip(
                                code = course.code,
                                color = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark),
                            )
                        }

                        if (task.dueDateEpochDay != null) {
                            val dateLabel = buildString {
                                append(formatEpochDayRelative(task.dueDateEpochDay))
                                if (task.dueMinuteOfDay != null) {
                                    append(" · ")
                                    append(formatMinuteOfDay(task.dueMinuteOfDay))
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (isOverdue) semantic.critical else semantic.secondaryText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOverdue) semantic.critical else semantic.secondaryText,
                                )
                            }
                        }

                        if (item.subtasks.isNotEmpty()) {
                            val doneCount = item.subtasks.count { it.isCompleted }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckBox,
                                    contentDescription = null,
                                    tint = semantic.secondaryText,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "$doneCount/${item.subtasks.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                )
                            }
                        }

                        if (task.taskType != TaskType.GENERAL) {
                            Text(
                                text = task.taskType.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                        }

                        if (task.reminderMinutesBefore != null) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = "Reminder set",
                                tint = semantic.secondaryText,
                                modifier = Modifier.size(13.dp),
                            )
                        }

                        if (task.recurrence != RecurrenceRule.NONE) {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = "Recurring",
                                tint = semantic.secondaryText,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }

            if (!selectionMode) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("task_menu_${task.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Task actions",
                        tint = semantic.secondaryText,
                        modifier = Modifier.size(18.dp),
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        if (onLongClick != null) {
                            DropdownMenuItem(
                                text = { Text("Select Multiple") },
                                onClick = {
                                    menuExpanded = false
                                    onLongClick()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Start Focus Session") },
                            onClick = {
                                menuExpanded = false
                                onStartFocus()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Snooze to Tomorrow") },
                            onClick = {
                                menuExpanded = false
                                onSnoozeTomorrow()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Task", color = semantic.critical) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
        if (showDivider) {
            ScholarHairlineDivider(modifier = Modifier.padding(start = 52.dp, end = 14.dp))
        }
    }
}
