package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayFull
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import java.time.LocalDate

private enum class TaskDetailPicker {
    NONE,
    STATUS,
    PRIORITY,
    REMINDER,
    REPEAT,
    COURSE,
    CATEGORY,
}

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
    val palette = rememberTaskEditorPalette()
    val accent = MaterialTheme.colorScheme.primary
    val todayEpoch = remember { LocalDate.now().toEpochDay() }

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
    var newSubtaskTitle by remember(task.id) { mutableStateOf("") }

    var advancedExpanded by remember(task.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf(TaskDetailPicker.NONE) }
    var confirmDelete by remember { mutableStateOf(false) }

    val isDirty by remember(task) {
        derivedStateOf {
            title.trim() != task.title.trim() ||
                notes.trim() != task.notes.trim() ||
                courseId != task.courseId ||
                dueDate != task.dueDateEpochDay ||
                dueMinute != task.dueMinuteOfDay ||
                priority != task.priority ||
                status != task.status ||
                isImportant != task.isImportant ||
                isUrgent != task.isUrgent ||
                taskType != task.taskType ||
                reminderMin != task.reminderMinutesBefore ||
                recurrence != task.recurrence
        }
    }

    val selectedCourse = remember(courses, courseId) { courses.firstOrNull { it.id == courseId } }
    val courseDotColor = selectedCourse?.let { CourseColor.fromKey(it.colorKey).resolve(semantic.isDark) }

    val priorityColor = when (priority) {
        TaskPriority.HIGH -> semantic.critical
        TaskPriority.MEDIUM -> semantic.warning
        TaskPriority.LOW -> accent
        TaskPriority.NONE -> palette.secondaryValueText
    }

    val statusColor = when (status) {
        TaskStatus.DONE -> semantic.success
        TaskStatus.IN_PROGRESS -> accent
        TaskStatus.TODO -> palette.secondaryValueText
    }

    val dateDisplay = remember(dueDate, todayEpoch) {
        dueDate?.let { epoch ->
            val rel = formatEpochDayRelative(epoch, LocalDate.ofEpochDay(todayEpoch))
            if (rel == "Today" || rel == "Tomorrow" || rel == "Yesterday") {
                "$rel (${formatEpochDayFull(epoch)})"
            } else {
                formatEpochDayFull(epoch)
            }
        } ?: "No Date"
    }

    val canSave = title.isNotBlank()

    fun saveAndDismiss() {
        if (!canSave) return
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
                completedAtMillis = if (status == TaskStatus.DONE) {
                    task.completedAtMillis ?: System.currentTimeMillis()
                } else {
                    null
                },
            ),
        )
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
        ) {
            TaskEditorHeader(
                title = "Task Details",
                statusLabel = if (isDirty) "Unsaved changes" else "Saved",
                statusHighlighted = isDirty,
                canSave = canSave,
                onClose = onDismiss,
                onSave = ::saveAndDismiss,
                saveTestTag = "task_detail_save_button",
                saveContentDescription = "Save changes",
                palette = palette,
                onDeleteRequest = { confirmDelete = true },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
            ) {
                // Borderless grouped Title + Notes card
                TaskEditorTitleNotesCard(
                    title = title,
                    onTitleChange = { title = it },
                    titlePlaceholder = "Task title",
                    notes = notes,
                    onNotesChange = { notes = it },
                    notesPlaceholder = "Notes",
                    palette = palette,
                    titleTestTag = "task_detail_title",
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Prominent Start Focus Session action row
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.PlayArrow,
                        iconTint = accent,
                        label = "Start focus session",
                        labelColor = accent,
                        value = "${task.estimatedMinutes} min",
                        onClick = { onStartFocus(task) },
                        palette = palette,
                        testTag = "task_detail_start_focus_button",
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Scheduling group: Date, Time, Reminder, Repeat
                TaskEditorSectionLabel(text = "Schedule", palette = palette)
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.CalendarToday,
                        iconTint = semantic.critical,
                        label = "Date",
                        value = dateDisplay,
                        emphasizeValue = dueDate != null,
                        valueColor = if (dueDate != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { showDatePicker = true },
                        palette = palette,
                        testTag = "task_detail_date_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Schedule,
                        iconTint = accent,
                        label = "Time",
                        value = dueMinute?.let { formatMinuteOfDay(it) } ?: "All Day",
                        emphasizeValue = dueMinute != null,
                        valueColor = if (dueMinute != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { showTimePicker = true },
                        palette = palette,
                        testTag = "task_detail_time_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.NotificationsNone,
                        iconTint = semantic.warning,
                        label = "Reminder",
                        value = formatReminderLabel(reminderMin),
                        emphasizeValue = reminderMin != null,
                        valueColor = if (reminderMin != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = TaskDetailPicker.REMINDER },
                        palette = palette,
                        testTag = "task_detail_reminder_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Repeat,
                        iconTint = semantic.success,
                        label = "Repeat",
                        value = recurrence.label,
                        emphasizeValue = recurrence != RecurrenceRule.NONE,
                        valueColor = if (recurrence != RecurrenceRule.NONE) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = TaskDetailPicker.REPEAT },
                        palette = palette,
                        testTag = "task_detail_repeat_row",
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Details group: Status, Priority, Course, Category
                TaskEditorSectionLabel(text = "Details", palette = palette)
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.CheckCircleOutline,
                        iconTint = if (status == TaskStatus.TODO) accent else statusColor,
                        label = "Status",
                        value = status.label,
                        emphasizeValue = status != TaskStatus.TODO,
                        valueColor = if (status != TaskStatus.TODO) statusColor else palette.primaryText,
                        onClick = { activePicker = TaskDetailPicker.STATUS },
                        palette = palette,
                        testTag = "task_detail_status_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Flag,
                        iconTint = if (priority == TaskPriority.NONE) palette.secondaryValueText else priorityColor,
                        label = "Priority",
                        value = priority.label,
                        emphasizeValue = priority != TaskPriority.NONE,
                        valueColor = if (priority != TaskPriority.NONE) priorityColor else palette.secondaryValueText,
                        onClick = { activePicker = TaskDetailPicker.PRIORITY },
                        palette = palette,
                        testTag = "task_detail_priority_row",
                    )
                    if (courses.isNotEmpty()) {
                        TaskEditorRowDivider(palette = palette)
                        TaskEditorPropertyRow(
                            icon = Icons.Rounded.Class,
                            iconTint = courseDotColor ?: accent,
                            label = "Course",
                            value = selectedCourse?.code ?: "None",
                            emphasizeValue = selectedCourse != null,
                            valueColor = if (selectedCourse != null) palette.primaryText else palette.secondaryValueText,
                            trailingDotColor = courseDotColor,
                            onClick = { activePicker = TaskDetailPicker.COURSE },
                            palette = palette,
                            testTag = "task_detail_course_row",
                        )
                    }
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.FolderOpen,
                        iconTint = accent,
                        label = "Category",
                        value = taskType.label,
                        emphasizeValue = taskType != TaskType.GENERAL,
                        valueColor = if (taskType != TaskType.GENERAL) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = TaskDetailPicker.CATEGORY },
                        palette = palette,
                        testTag = "task_detail_category_row",
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Subtasks checklist card
                TaskEditorSubtasksSection(
                    subtasks = item.subtasks,
                    newSubtaskTitle = newSubtaskTitle,
                    onNewSubtaskTitleChange = { newSubtaskTitle = it },
                    onAddSubtask = {
                        val trimmed = newSubtaskTitle.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddSubtask(task.id, trimmed, item.subtasks.size)
                            newSubtaskTitle = ""
                        }
                    },
                    onToggleSubtask = onToggleSubtask,
                    onDeleteSubtask = onDeleteSubtask,
                    palette = palette,
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Collapsible Advanced Options (Eisenhower Important & Urgent)
                TaskEditorAdvancedSection(
                    expanded = advancedExpanded,
                    onToggleExpanded = { advancedExpanded = !advancedExpanded },
                    isImportant = isImportant,
                    onImportantChange = { isImportant = it },
                    isUrgent = isUrgent,
                    onUrgentChange = { isUrgent = it },
                    palette = palette,
                )
            }
        }
    }

    if (showDatePicker) {
        TaskEditorDatePickerDialog(
            initialEpochDay = dueDate,
            onSelectDate = { selected ->
                dueDate = selected
                if (selected == null) dueMinute = null
            },
            onDismiss = { showDatePicker = false },
            palette = palette,
        )
    }

    if (showTimePicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = dueMinute,
            onSelectMinute = { minute ->
                dueMinute = minute
                if (minute != null && dueDate == null) {
                    dueDate = todayEpoch
                }
            },
            onDismiss = { showTimePicker = false },
            palette = palette,
        )
    }

    when (activePicker) {
        TaskDetailPicker.STATUS -> {
            TaskEditorSelectionSheet(
                title = "Status",
                options = TaskStatus.entries.map { s ->
                    TaskEditorOption(
                        value = s,
                        label = s.label,
                        dotColor = when (s) {
                            TaskStatus.DONE -> semantic.success
                            TaskStatus.IN_PROGRESS -> accent
                            TaskStatus.TODO -> palette.secondaryValueText
                        },
                    )
                },
                selectedValue = status,
                onSelect = { status = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.PRIORITY -> {
            TaskEditorSelectionSheet(
                title = "Priority",
                options = TaskPriority.entries.map { p ->
                    TaskEditorOption(
                        value = p,
                        label = p.label,
                        dotColor = when (p) {
                            TaskPriority.HIGH -> semantic.critical
                            TaskPriority.MEDIUM -> semantic.warning
                            TaskPriority.LOW -> accent
                            TaskPriority.NONE -> palette.secondaryValueText
                        },
                    )
                },
                selectedValue = priority,
                onSelect = { priority = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.REMINDER -> {
            TaskEditorSelectionSheet(
                title = "Reminder",
                options = TaskReminderOptions.map { min ->
                    TaskEditorOption(
                        value = min,
                        label = formatReminderLabel(min),
                    )
                },
                selectedValue = reminderMin,
                onSelect = { reminderMin = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.REPEAT -> {
            TaskEditorSelectionSheet(
                title = "Repeat",
                options = RecurrenceRule.entries.map { rule ->
                    TaskEditorOption(
                        value = rule,
                        label = rule.label,
                    )
                },
                selectedValue = recurrence,
                onSelect = { recurrence = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.COURSE -> {
            TaskEditorSelectionSheet(
                title = "Course",
                options = listOf(
                    TaskEditorOption<Long?>(value = null, label = "None"),
                ) + courses.map { c ->
                    TaskEditorOption(
                        value = c.id,
                        label = c.code,
                        subtitle = c.name,
                        dotColor = CourseColor.fromKey(c.colorKey).resolve(semantic.isDark),
                    )
                },
                selectedValue = courseId,
                onSelect = { courseId = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.CATEGORY -> {
            TaskEditorSelectionSheet(
                title = "Category",
                options = TaskType.entries.map { t ->
                    TaskEditorOption(
                        value = t,
                        label = t.label,
                    )
                },
                selectedValue = taskType,
                onSelect = { taskType = it },
                onDismiss = { activePicker = TaskDetailPicker.NONE },
                palette = palette,
            )
        }

        TaskDetailPicker.NONE -> Unit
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
