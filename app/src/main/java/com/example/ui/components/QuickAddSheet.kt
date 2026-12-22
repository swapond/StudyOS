package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.RecurrenceRule
import com.example.data.local.TaskPriority
import com.example.data.local.TaskType
import com.example.domain.QuickAddParser
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
    val todayEpoch = remember { LocalDate.now().toEpochDay() }

    var rawInput by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Manual overrides (null means defer to parsed token or default)
    var manualCourseId by remember { mutableStateOf(initialCourseId) }
    var manualDateEpoch by remember { mutableStateOf(initialDateEpochDay) }
    var manualMinuteOfDay by remember { mutableStateOf<Int?>(null) }
    var manualPriority by remember { mutableStateOf<TaskPriority?>(null) }
    var manualType by remember { mutableStateOf<TaskType?>(null) }
    var reminderMinutes by remember { mutableStateOf<Int?>(null) }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }

    val parsed = remember(rawInput, courses) {
        QuickAddParser.parse(rawInput, courses)
    }

    val effectiveCourseId = parsed.matchedCourse?.id ?: manualCourseId
    val effectiveDate = parsed.dueDateEpochDay ?: manualDateEpoch
    val effectiveMinute = parsed.dueMinuteOfDay ?: manualMinuteOfDay
    val effectivePriority = parsed.priority ?: manualPriority ?: TaskPriority.NONE
    val effectiveType = parsed.taskType ?: manualType ?: TaskType.GENERAL

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun submit() {
        val finalTitle = parsed.cleanedTitle.ifBlank { rawInput.trim() }
        if (finalTitle.isBlank()) return
        onCreateTask(
            finalTitle,
            notes,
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
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                placeholder = {
                    Text(
                        "e.g. CS 301 Lab report tomorrow 5pm !high",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("quick_add_title_input"),
            )

            if (parsed.tokensMatched.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    parsed.tokensMatched.forEach { token ->
                        StatusPill(
                            text = "Detected: $token",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick horizontal action bar (Date, Course, Priority, Reminder, More)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = effectiveDate == todayEpoch,
                    onClick = { manualDateEpoch = todayEpoch },
                    label = { Text("Today") },
                    leadingIcon = {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
                FilterChip(
                    selected = effectiveDate == todayEpoch + 1,
                    onClick = { manualDateEpoch = todayEpoch + 1 },
                    label = { Text("Tomorrow") },
                )
                FilterChip(
                    selected = effectiveDate != null && effectiveDate > todayEpoch + 1,
                    onClick = { showDatePicker = true },
                    label = {
                        Text(
                            if (effectiveDate != null && effectiveDate > todayEpoch + 1) {
                                formatEpochDayRelative(effectiveDate)
                            } else {
                                "Pick Date"
                            },
                        )
                    },
                )
                FilterChip(
                    selected = effectiveDate == null,
                    onClick = { manualDateEpoch = null },
                    label = { Text("Inbox") },
                )
                FilterChip(
                    selected = effectivePriority != TaskPriority.NONE,
                    onClick = {
                        manualPriority = when (effectivePriority) {
                            TaskPriority.NONE -> TaskPriority.LOW
                            TaskPriority.LOW -> TaskPriority.MEDIUM
                            TaskPriority.MEDIUM -> TaskPriority.HIGH
                            TaskPriority.HIGH -> TaskPriority.NONE
                        }
                    },
                    label = { Text(if (effectivePriority == TaskPriority.NONE) "Priority" else effectivePriority.label) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
                FilterChip(
                    selected = reminderMinutes != null,
                    onClick = {
                        reminderMinutes = when (reminderMinutes) {
                            null -> 30
                            30 -> 60
                            else -> null
                        }
                    },
                    label = {
                        Text(
                            when (reminderMinutes) {
                                null -> "Remind"
                                30 -> "30m before"
                                else -> "1h before"
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
            }

            // Course selector strip
            if (courses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    courses.forEach { course ->
                        val selected = effectiveCourseId == course.id
                        val cColor = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                manualCourseId = if (selected) null else course.id
                            },
                            label = { Text(course.code) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Class,
                                    contentDescription = null,
                                    tint = cColor,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TaskType.entries.forEach { type ->
                            FilterChip(
                                selected = effectiveType == type,
                                onClick = { manualType = type },
                                label = { Text(type.label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Time & Repeat", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(9 * 60, 14 * 60, 18 * 60, 21 * 60).forEach { min ->
                            FilterChip(
                                selected = effectiveMinute == min,
                                onClick = { manualMinuteOfDay = if (effectiveMinute == min) null else min },
                                label = { Text(formatMinuteOfDay(min)) },
                            )
                        }
                        RecurrenceRule.entries.forEach { rule ->
                            FilterChip(
                                selected = recurrence == rule,
                                onClick = { recurrence = rule },
                                label = { Text(if (rule == RecurrenceRule.NONE) "No Repeat" else rule.label) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showMoreOptions = !showMoreOptions }) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showMoreOptions) "Fewer options" else "More options")
                }

                Button(
                    onClick = { submit() },
                    enabled = rawInput.isNotBlank(),
                    modifier = Modifier.testTag("quick_add_submit_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Task")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (effectiveDate ?: todayEpoch).let {
                LocalDate.ofEpochDay(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            manualDateEpoch = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
