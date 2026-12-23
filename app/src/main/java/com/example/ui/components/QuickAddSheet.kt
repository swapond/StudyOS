package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.TaskPriority
import com.example.data.local.TaskType
import com.example.domain.QuickAddParser
import com.example.domain.formatEpochDayFull
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import java.time.LocalDate

private enum class QuickAddPicker {
    NONE,
    PRIORITY,
    REMINDER,
    REPEAT,
    COURSE,
    CATEGORY,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    courses: List<CourseEntity>,
    initialCourseId: Long? = null,
    initialDateEpochDay: Long? = LocalDate.now().toEpochDay(),
    onDismiss: () -> Unit,
    onCreateTask: (
        title: String,
        notes: String,
        courseId: Long?,
        dueDateEpochDay: Long?,
        dueMinuteOfDay: Int?,
        priority: TaskPriority,
        taskType: TaskType,
        reminderMinutesBefore: Int?,
        recurrence: RecurrenceRule,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val semantic = LocalScholarColors.current
    val palette = rememberTaskEditorPalette()
    val accent = MaterialTheme.colorScheme.primary
    val todayEpoch = remember { LocalDate.now().toEpochDay() }

    var rawInput by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf(QuickAddPicker.NONE) }

    // Manual selections with explicit override flags so parsed tokens work immediately
    // while explicit picker choices are always respected afterwards.
    var manualCourseId by remember { mutableStateOf(initialCourseId) }
    var hasManualCourse by remember { mutableStateOf(false) }

    var manualDateEpoch by remember { mutableStateOf(initialDateEpochDay) }
    var hasManualDate by remember { mutableStateOf(false) }

    var manualMinuteOfDay by remember { mutableStateOf<Int?>(null) }
    var hasManualTime by remember { mutableStateOf(false) }

    var manualPriority by remember { mutableStateOf(TaskPriority.NONE) }
    var hasManualPriority by remember { mutableStateOf(false) }

    var manualType by remember { mutableStateOf(TaskType.GENERAL) }
    var hasManualType by remember { mutableStateOf(false) }

    var reminderMinutes by remember { mutableStateOf<Int?>(null) }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }

    val parsed = remember(rawInput, courses) {
        QuickAddParser.parse(rawInput, courses)
    }

    val effectiveCourseId = if (hasManualCourse) manualCourseId else (parsed.matchedCourse?.id ?: manualCourseId)
    val effectiveDate = if (hasManualDate) manualDateEpoch else (parsed.dueDateEpochDay ?: manualDateEpoch)
    val effectiveMinute = if (hasManualTime) manualMinuteOfDay else (parsed.dueMinuteOfDay ?: manualMinuteOfDay)
    val effectivePriority = if (hasManualPriority) manualPriority else (parsed.priority ?: manualPriority)
    val effectiveType = if (hasManualType) manualType else (parsed.taskType ?: manualType)

    val selectedCourse = remember(courses, effectiveCourseId) {
        courses.firstOrNull { it.id == effectiveCourseId }
    }
    val courseDotColor = selectedCourse?.let { CourseColor.fromKey(it.colorKey).resolve(semantic.isDark) }

    val priorityColor = when (effectivePriority) {
        TaskPriority.HIGH -> semantic.critical
        TaskPriority.MEDIUM -> semantic.warning
        TaskPriority.LOW -> accent
        TaskPriority.NONE -> palette.secondaryValueText
    }

    val dateDisplay = remember(effectiveDate, todayEpoch) {
        effectiveDate?.let { epoch ->
            val rel = formatEpochDayRelative(epoch, LocalDate.ofEpochDay(todayEpoch))
            if (rel == "Today" || rel == "Tomorrow" || rel == "Yesterday") {
                "$rel (${formatEpochDayFull(epoch)})"
            } else {
                formatEpochDayFull(epoch)
            }
        } ?: "No Date"
    }

    val statusLabel = when {
        parsed.tokensMatched.isNotEmpty() -> "Smart tokens detected"
        rawInput.isNotBlank() || notes.isNotBlank() -> "Unsaved draft"
        else -> "Not saved yet"
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun submit() {
        val finalTitle = parsed.cleanedTitle.ifBlank { rawInput.trim() }
        if (finalTitle.isBlank()) return
        onCreateTask(
            finalTitle,
            notes.trim(),
            effectiveCourseId,
            effectiveDate,
            effectiveMinute,
            effectivePriority,
            effectiveType,
            reminderMinutes,
            recurrence,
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
                title = "New Task",
                statusLabel = statusLabel,
                statusHighlighted = parsed.tokensMatched.isNotEmpty() || rawInput.isNotBlank(),
                canSave = rawInput.isNotBlank(),
                onClose = onDismiss,
                onSave = ::submit,
                saveTestTag = "quick_add_submit_button",
                saveContentDescription = "Create task",
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
            ) {
                // Borderless grouped Title + Notes card with inline smart-token pills
                TaskEditorTitleNotesCard(
                    title = rawInput,
                    onTitleChange = { rawInput = it },
                    titlePlaceholder = "e.g. CS 301 Lab tomorrow 5pm !high",
                    notes = notes,
                    onNotesChange = { notes = it },
                    notesPlaceholder = "Notes",
                    palette = palette,
                    titleTestTag = "quick_add_title_input",
                    titleFocusRequester = focusRequester,
                    onTitleDone = { submit() },
                    detectedContent = if (parsed.tokensMatched.isNotEmpty()) {
                        {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                parsed.tokensMatched.forEach { token ->
                                    StatusPill(
                                        text = token,
                                        color = accent,
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    },
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Scheduling group: Date, Time, Reminder, Repeat
                TaskEditorSectionLabel(text = "Schedule", palette = palette)
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.CalendarToday,
                        iconTint = semantic.critical,
                        label = "Date",
                        value = dateDisplay,
                        emphasizeValue = effectiveDate != null,
                        valueColor = if (effectiveDate != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { showDatePicker = true },
                        palette = palette,
                        testTag = "quick_add_date_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Schedule,
                        iconTint = accent,
                        label = "Time",
                        value = effectiveMinute?.let { formatMinuteOfDay(it) } ?: "All Day",
                        emphasizeValue = effectiveMinute != null,
                        valueColor = if (effectiveMinute != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { showTimePicker = true },
                        palette = palette,
                        testTag = "quick_add_time_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.NotificationsNone,
                        iconTint = semantic.warning,
                        label = "Reminder",
                        value = formatReminderLabel(reminderMinutes),
                        emphasizeValue = reminderMinutes != null,
                        valueColor = if (reminderMinutes != null) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = QuickAddPicker.REMINDER },
                        palette = palette,
                        testTag = "quick_add_reminder_row",
                    )
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Repeat,
                        iconTint = semantic.success,
                        label = "Repeat",
                        value = recurrence.label,
                        emphasizeValue = recurrence != RecurrenceRule.NONE,
                        valueColor = if (recurrence != RecurrenceRule.NONE) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = QuickAddPicker.REPEAT },
                        palette = palette,
                        testTag = "quick_add_repeat_row",
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Details group: Priority, Course, Category
                TaskEditorSectionLabel(text = "Details", palette = palette)
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.Flag,
                        iconTint = if (effectivePriority == TaskPriority.NONE) palette.secondaryValueText else priorityColor,
                        label = "Priority",
                        value = effectivePriority.label,
                        emphasizeValue = effectivePriority != TaskPriority.NONE,
                        valueColor = if (effectivePriority != TaskPriority.NONE) priorityColor else palette.secondaryValueText,
                        onClick = { activePicker = QuickAddPicker.PRIORITY },
                        palette = palette,
                        testTag = "quick_add_priority_row",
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
                            onClick = { activePicker = QuickAddPicker.COURSE },
                            palette = palette,
                            testTag = "quick_add_course_row",
                        )
                    }
                    TaskEditorRowDivider(palette = palette)
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.FolderOpen,
                        iconTint = accent,
                        label = "Category",
                        value = effectiveType.label,
                        emphasizeValue = effectiveType != TaskType.GENERAL,
                        valueColor = if (effectiveType != TaskType.GENERAL) palette.primaryText else palette.secondaryValueText,
                        onClick = { activePicker = QuickAddPicker.CATEGORY },
                        palette = palette,
                        testTag = "quick_add_category_row",
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        TaskEditorDatePickerDialog(
            initialEpochDay = effectiveDate,
            onSelectDate = { selected ->
                manualDateEpoch = selected
                hasManualDate = true
                if (selected == null) {
                    manualMinuteOfDay = null
                    hasManualTime = true
                }
            },
            onDismiss = { showDatePicker = false },
            palette = palette,
        )
    }

    if (showTimePicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = effectiveMinute,
            onSelectMinute = { minute ->
                manualMinuteOfDay = minute
                hasManualTime = true
                if (minute != null && effectiveDate == null) {
                    manualDateEpoch = todayEpoch
                    hasManualDate = true
                }
            },
            onDismiss = { showTimePicker = false },
            palette = palette,
        )
    }

    when (activePicker) {
        QuickAddPicker.PRIORITY -> {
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
                selectedValue = effectivePriority,
                onSelect = {
                    manualPriority = it
                    hasManualPriority = true
                },
                onDismiss = { activePicker = QuickAddPicker.NONE },
                palette = palette,
            )
        }

        QuickAddPicker.REMINDER -> {
            TaskEditorSelectionSheet(
                title = "Reminder",
                options = TaskReminderOptions.map { min ->
                    TaskEditorOption(
                        value = min,
                        label = formatReminderLabel(min),
                    )
                },
                selectedValue = reminderMinutes,
                onSelect = { reminderMinutes = it },
                onDismiss = { activePicker = QuickAddPicker.NONE },
                palette = palette,
            )
        }

        QuickAddPicker.REPEAT -> {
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
                onDismiss = { activePicker = QuickAddPicker.NONE },
                palette = palette,
            )
        }

        QuickAddPicker.COURSE -> {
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
                selectedValue = effectiveCourseId,
                onSelect = {
                    manualCourseId = it
                    hasManualCourse = true
                },
                onDismiss = { activePicker = QuickAddPicker.NONE },
                palette = palette,
            )
        }

        QuickAddPicker.CATEGORY -> {
            TaskEditorSelectionSheet(
                title = "Category",
                options = TaskType.entries.map { t ->
                    TaskEditorOption(
                        value = t,
                        label = t.label,
                    )
                },
                selectedValue = effectiveType,
                onSelect = {
                    manualType = it
                    hasManualType = true
                },
                onDismiss = { activePicker = QuickAddPicker.NONE },
                palette = palette,
            )
        }

        QuickAddPicker.NONE -> Unit
    }
}
