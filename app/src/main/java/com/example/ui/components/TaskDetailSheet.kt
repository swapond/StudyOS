package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayFull
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.LocalScholarColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    item: TaskWithSubtasks,
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onAddSubtask: (taskId: Long, title: String, sortOrder: Int) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    onStartFocus: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
) {
    val task = item.task
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current

    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var courseId by remember(task.id) { mutableStateOf(task.courseId) }
    var dueDate by remember(task.id) { mutableStateOf(task.dueDateEpochDay) }
    var dueMinute by remember(task.id) { mutableStateOf(task.dueMinuteOfDay) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var status by remember(task.id) { mutableStateOf(task.status) }
    var isImportant by remember(task.id) { mutableStateOf(task.isImportant) }
    var isUrgent by remember(task.id) { mutableStateOf(task.isUrgent) }
    var taskType by remember(task.id) { mutableStateOf(task.taskType) }
    var reminderMin by remember(task.id) { mutableStateOf(task.reminderMinutesBefore) }
    var recurrence by remember(task.id) { mutableStateOf(task.recurrence) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Task Details", style = MaterialTheme.typography.titleLarge)
                Row {
                    IconButton(onClick = { onStartFocus(task) }) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Start focus session")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete task", tint = semantic.critical)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth().testTag("task_detail_title"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("Status & Priority", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskStatus.entries.forEach { s ->
                    FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                }
                TaskPriority.entries.forEach { p ->
                    FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text("P: ${p.label}") })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Due Date & Time", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val todayEpoch = LocalDate.now().toEpochDay()
                FilterChip(
                    selected = dueDate == todayEpoch,
                    onClick = { dueDate = todayEpoch },
                    label = { Text("Today") },
                )
                FilterChip(
                    selected = dueDate == todayEpoch + 1,
                    onClick = { dueDate = todayEpoch + 1 },
                    label = { Text("Tomorrow") },
                )
                FilterChip(
                    selected = dueDate != null && dueDate != todayEpoch && dueDate != todayEpoch + 1,
                    onClick = { showDatePicker = true },
                    label = { Text(dueDate?.let { formatEpochDayFull(it) } ?: "Pick Date") },
                )
                FilterChip(
                    selected = dueDate == null,
                    onClick = { dueDate = null; dueMinute = null },
                    label = { Text("No Date") },
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(null, 9 * 60, 13 * 60, 17 * 60, 20 * 60).forEach { min ->
                    FilterChip(
                        selected = dueMinute == min,
                        onClick = { dueMinute = min },
                        label = { Text(min?.let { formatMinuteOfDay(it) } ?: "All Day") },
                    )
                }
            }

            if (courses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Course", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = courseId == null, onClick = { courseId = null }, label = { Text("None") })
                    courses.forEach { c ->
                        FilterChip(selected = courseId == c.id, onClick = { courseId = c.id }, label = { Text(c.code) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Category, Reminder & Repeat", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskType.entries.forEach { t ->
                    FilterChip(selected = taskType == t, onClick = { taskType = t }, label = { Text(t.label) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(null to "No Reminder", 15 to "15m before", 60 to "1h before", 1440 to "1d before").forEach { (m, label) ->
                    FilterChip(selected = reminderMin == m, onClick = { reminderMin = m }, label = { Text(label) })
                }
                RecurrenceRule.entries.forEach { rule ->
                    FilterChip(selected = recurrence == rule, onClick = { recurrence = rule }, label = { Text("Repeat: ${rule.label}") })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Eisenhower: Important", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isImportant, onCheckedChange = { isImportant = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Eisenhower: Urgent", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isUrgent, onCheckedChange = { isUrgent = it })
            }

            Spacer(modifier = Modifier.height(12.dp))
            ScholarHairlineDivider()
            Spacer(modifier = Modifier.height(10.dp))
            Text("Subtasks (${item.subtasks.count { it.isCompleted }}/${item.subtasks.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))

            item.subtasks.sortedBy { it.sortOrder }.forEach { sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = sub.isCompleted,
                        onCheckedChange = { onToggleSubtask(sub) },
                    )
                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onDeleteSubtask(sub.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Remove subtask", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text("Add subtask step") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        if (newSubtaskTitle.isNotBlank()) {
                            onAddSubtask(task.id, newSubtaskTitle, item.subtasks.size)
                            newSubtaskTitle = ""
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            task.copy(
                                title = title.trim(),
                                notes = notes.trim(),
                                courseId = courseId,
                                dueDateEpochDay = dueDate,
                                dueMinuteOfDay = dueMinute,
                                priority = priority,
                                status = status,
                                isImportant = isImportant,
                                isUrgent = isUrgent,
                                taskType = taskType,
                                reminderMinutesBefore = reminderMin,
                                recurrence = recurrence,
                                completedAtMillis = if (status == TaskStatus.DONE) (task.completedAtMillis ?: System.currentTimeMillis()) else null,
                            ),
                        )
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("task_detail_save_button"),
            ) {
                Text("Save Changes")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (dueDate ?: LocalDate.now().toEpochDay()).let {
                LocalDate.ofEpochDay(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete) {
        ScholarConfirmDialog(
            title = "Delete Task?",
            message = "This will permanently remove \"${task.title}\" and its subtasks.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                confirmDelete = false
                onDeleteTask(task.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
