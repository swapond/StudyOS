package com.example.ui.screens.exams

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassIconButton
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.ExamReadinessCalculator
import com.example.domain.formatEpochDayFull
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.AmoledBackground
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.LocalScholarColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private data class ExamReminderOption(val label: String, val minutesBefore: Int?)

private val ExamReminderOptions = listOf(
    ExamReminderOption("None", null),
    ExamReminderOption("30 min before", 30),
    ExamReminderOption("1 hour before", 60),
    ExamReminderOption("3 hours before", 180),
    ExamReminderOption("1 day before", 1440),
    ExamReminderOption("2 days before", 2880),
    ExamReminderOption("1 week before", 10080),
)

private fun reminderLabel(minutesBefore: Int?): String =
    ExamReminderOptions.firstOrNull { it.minutesBefore == minutesBefore }?.label ?: when {
        minutesBefore == null -> "None"
        minutesBefore >= 1440 -> "${minutesBefore / 1440} days before"
        minutesBefore >= 60 -> "${minutesBefore / 60} hours before"
        else -> "$minutesBefore min before"
    }

private fun formatOptionalFloat(value: Float?): String {
    if (value == null || value <= 0f) return ""
    return if (value % 1f == 0f) value.toInt().toString() else value.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamEditorSheet(
    courses: List<CourseEntity>,
    topicsByCourse: Map<Long, List<SyllabusTopicEntity>>,
    existing: ExamEntity? = null,
    onDismiss: () -> Unit,
    onSave: (ExamEntity) -> Unit,
) {
    val semantic = LocalScholarColors.current
    val sheetBg = if (semantic.isDark) AmoledBackground else MaterialTheme.colorScheme.background
    val cardBg = if (semantic.isDark) AmoledSurface else MaterialTheme.colorScheme.surface
    val primaryText = if (semantic.isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val dividerColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.72f)
    val accentBlue = MaterialTheme.colorScheme.primary

    val initialCourseId = existing?.courseId ?: courses.first().id
    val initialTitle = existing?.title ?: ""
    val initialType = existing?.examType ?: ExamType.MIDTERM
    val initialDate = existing?.dateEpochDay ?: LocalDate.now().plusDays(7).toEpochDay()
    val initialStartMin = existing?.startMinuteOfDay ?: (9 * 60)
    val initialReminder = if (existing == null) 1440 else existing.reminderMinutesBefore
    val initialDuration = (existing?.durationMinutes ?: 120).toString()
    val initialWeight = if (existing != null && existing.weightPercent > 0f) formatOptionalFloat(existing.weightPercent) else ""
    val initialMaxScore = if (existing != null && existing.maxScore > 0f) formatOptionalFloat(existing.maxScore) else ""
    val initialTopicIds = existing?.selectedTopicIds() ?: emptySet()
    val initialScope = existing?.syllabusScope ?: ""

    var selectedCourseId by remember(existing) { mutableStateOf(initialCourseId) }
    var title by remember(existing) { mutableStateOf(initialTitle) }
    var examType by remember(existing) { mutableStateOf(initialType) }
    var dateEpoch by remember(existing) { mutableStateOf(initialDate) }
    var startMinute by remember(existing) { mutableIntStateOf(initialStartMin) }
    var reminderMinutes by remember(existing) { mutableStateOf(initialReminder) }
    var durationText by remember(existing) { mutableStateOf(initialDuration) }
    var weightText by remember(existing) { mutableStateOf(initialWeight) }
    var maxScoreText by remember(existing) { mutableStateOf(initialMaxScore) }
    var selectedTopicIds by remember(existing) { mutableStateOf(initialTopicIds) }
    var customScopeText by remember(existing) { mutableStateOf(initialScope) }

    var advancedExpanded by remember { mutableStateOf(false) }
    var showCoursePicker by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showTopicsPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var attemptedSave by remember { mutableStateOf(false) }

    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.first()
    val availableTopics = remember(selectedCourseId, topicsByCourse) {
        topicsByCourse[selectedCourseId].orEmpty()
    }

    val durationError = durationText.isNotBlank() && ((durationText.toIntOrNull() ?: -1) !in 15..480)
    val weightError = weightText.isNotBlank() && ((weightText.toFloatOrNull() ?: -1f).let { it < 0f || it > 100f })
    val maxScoreError = maxScoreText.isNotBlank() && ((maxScoreText.toFloatOrNull() ?: -1f) <= 0f)
    val titleError = attemptedSave && title.isBlank()
    val canSave = title.isNotBlank() && !durationError && !weightError && !maxScoreError

    val hasUnsavedChanges = selectedCourseId != initialCourseId ||
        title != initialTitle ||
        examType != initialType ||
        dateEpoch != initialDate ||
        startMinute != initialStartMin ||
        reminderMinutes != initialReminder ||
        durationText != initialDuration ||
        weightText != initialWeight ||
        maxScoreText != initialMaxScore ||
        selectedTopicIds != initialTopicIds ||
        customScopeText != initialScope

    fun requestClose() {
        if (hasUnsavedChanges) showDiscardConfirm = true else onDismiss()
    }

    fun performSave() {
        attemptedSave = true
        if (!canSave) return
        val parsedDuration = durationText.toIntOrNull()?.coerceIn(15, 480) ?: 120
        val parsedWeight = if (weightText.isBlank()) 0f else (weightText.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
        val parsedMaxScore = if (maxScoreText.isBlank()) 100f else (maxScoreText.toFloatOrNull() ?: 100f).coerceAtLeast(1f)
        val validTopicIds = selectedTopicIds.intersect(availableTopics.map { it.id }.toSet())
        val saved = ExamEntity(
            id = existing?.id ?: 0L,
            courseId = selectedCourse.id,
            title = title.trim(),
            examType = examType,
            dateEpochDay = dateEpoch,
            startMinuteOfDay = startMinute,
            durationMinutes = parsedDuration,
            location = existing?.location ?: "",
            weightPercent = parsedWeight,
            maxScore = parsedMaxScore,
            earnedScore = existing?.earnedScore,
            syllabusScope = customScopeText.trim(),
            reminderMinutesBefore = reminderMinutes,
            selectedTopicIdsCsv = validTopicIds.sorted().joinToString(","),
        )
        onSave(saved)
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == androidx.compose.material3.SheetValue.Hidden && hasUnsavedChanges) {
                showDiscardConfirm = true
                false
            } else {
                true
            }
        },
    )

    ModalBottomSheet(
        onDismissRequest = { requestClose() },
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = sheetBg,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBg)
                .navigationBarsPadding()
                .imePadding()
                .testTag("exam_editor_sheet"),
        ) {
            // Circular Liquid Glass Close and Save header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    onClick = { requestClose() },
                    variant = GlassVariant.REGULAR,
                    iconTint = primaryText,
                    size = 48.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("exam_editor_close_button"),
                )
                Text(
                    text = if (existing == null) "New Exam" else "Edit Exam",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = if (existing == null) "Save exam" else "Save changes",
                    onClick = { performSave() },
                    variant = GlassVariant.TINTED,
                    tintColor = accentBlue,
                    iconTint = Color.White,
                    enabled = canSave,
                    size = 48.dp,
                    iconSize = 22.dp,
                    modifier = Modifier.testTag("exam_editor_save_button"),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Primary input: Exam Title
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(
                        width = if (titleError) 1.dp else 0.6.dp,
                        color = if (titleError) semantic.critical else dividerColor,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (title.isEmpty()) {
                                Text(
                                    text = "Exam Title",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = semantic.tertiaryText,
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryText,
                                ),
                                cursorBrush = SolidColor(accentBlue),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_title_input"),
                            )
                        }
                        if (titleError) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Exam title is required",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.critical,
                            )
                        }
                    }
                }

                // Core selection rows (Course, Exam Type, Date, Time)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(0.6.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ExamSelectionRow(
                            label = "Course",
                            value = selectedCourse.code,
                            primaryText = primaryText,
                            onClick = { showCoursePicker = true },
                            testTag = "exam_course_row",
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.6.dp,
                            color = dividerColor,
                        )
                        ExamSelectionRow(
                            label = "Type",
                            value = examType.label,
                            primaryText = primaryText,
                            onClick = { showTypePicker = true },
                            testTag = "exam_type_row",
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.6.dp,
                            color = dividerColor,
                        )
                        ExamSelectionRow(
                            label = "Date",
                            value = formatEpochDayFull(dateEpoch),
                            primaryText = primaryText,
                            onClick = { showDatePicker = true },
                            testTag = "exam_date_row",
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.6.dp,
                            color = dividerColor,
                        )
                        ExamSelectionRow(
                            label = "Time",
                            value = formatMinuteOfDay(startMinute),
                            primaryText = primaryText,
                            onClick = { showTimePicker = true },
                            testTag = "exam_time_row",
                        )
                    }
                }

                // Reminder & Syllabus Topics
                val validSelectedCount = selectedTopicIds.count { id -> availableTopics.any { it.id == id } }
                val customCount = ExamReadinessCalculator.parseCustomTopics(customScopeText).size
                val topicsSummary = when {
                    validSelectedCount > 0 && customCount > 0 -> "$validSelectedCount selected · $customCount custom"
                    validSelectedCount > 0 -> "$validSelectedCount topic${if (validSelectedCount == 1) "" else "s"}"
                    customCount > 0 -> "$customCount custom topic${if (customCount == 1) "" else "s"}"
                    availableTopics.isEmpty() -> "Add custom"
                    else -> "All topics"
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(0.6.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        ExamSelectionRow(
                            label = "Reminder",
                            value = reminderLabel(reminderMinutes),
                            primaryText = primaryText,
                            onClick = { showReminderPicker = true },
                            testTag = "exam_reminder_row",
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.6.dp,
                            color = dividerColor,
                        )
                        ExamSelectionRow(
                            label = "Syllabus Topics",
                            value = topicsSummary,
                            primaryText = primaryText,
                            onClick = { showTopicsPicker = true },
                            testTag = "exam_topics_row",
                        )
                    }
                }

                // Collapsible Advanced Options (Duration, Optional Weight, Total Marks)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(0.6.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { advancedExpanded = !advancedExpanded }
                                .testTag("exam_advanced_toggle")
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Advanced Options",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = primaryText,
                            )
                            Icon(
                                imageVector = if (advancedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (advancedExpanded) "Collapse advanced options" else "Expand advanced options",
                                tint = semantic.secondaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = advancedExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column {
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                                ExamNumericRow(
                                    label = "Duration (min)",
                                    value = durationText,
                                    placeholder = "120",
                                    isError = durationError,
                                    errorText = "15–480 min",
                                    primaryText = primaryText,
                                    onValueChange = { durationText = it.filter(Char::isDigit) },
                                    testTag = "exam_duration_input",
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                )
                                ExamNumericRow(
                                    label = "Weight (%)",
                                    value = weightText,
                                    placeholder = "Optional",
                                    isError = weightError,
                                    errorText = "0–100%",
                                    primaryText = primaryText,
                                    onValueChange = { input ->
                                        weightText = input.filter { it.isDigit() || it == '.' }
                                    },
                                    isDecimal = true,
                                    testTag = "exam_weight_input",
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                )
                                ExamNumericRow(
                                    label = "Total Marks",
                                    value = maxScoreText,
                                    placeholder = "100",
                                    isError = maxScoreError,
                                    errorText = "Must be > 0",
                                    primaryText = primaryText,
                                    onValueChange = { input ->
                                        maxScoreText = input.filter { it.isDigit() || it == '.' }
                                    },
                                    isDecimal = true,
                                    testTag = "exam_total_marks_input",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Course picker dialog
    if (showCoursePicker) {
        AlertDialog(
            onDismissRequest = { showCoursePicker = false },
            containerColor = cardBg,
            title = { Text("Select Course", color = primaryText) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    courses.forEach { course ->
                        val isSelected = course.id == selectedCourseId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    if (selectedCourseId != course.id) {
                                        selectedCourseId = course.id
                                        val nextIds = topicsByCourse[course.id].orEmpty().map { it.id }.toSet()
                                        selectedTopicIds = selectedTopicIds.intersect(nextIds)
                                    }
                                    showCoursePicker = false
                                }
                                .testTag("exam_course_option_${course.id}")
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = course.code,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) accentBlue else primaryText,
                                )
                                Text(
                                    text = course.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCoursePicker = false }) { Text("Done") }
            },
        )
    }

    // Exam type picker dialog
    if (showTypePicker) {
        AlertDialog(
            onDismissRequest = { showTypePicker = false },
            containerColor = cardBg,
            title = { Text("Exam Type", color = primaryText) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ExamType.entries.forEach { type ->
                        val isSelected = type == examType
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    examType = type
                                    showTypePicker = false
                                }
                                .testTag("exam_type_option_${type.name}")
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) accentBlue else primaryText,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTypePicker = false }) { Text("Done") }
            },
        )
    }

    // Date picker dialog
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(dateEpoch).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            dateEpoch = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = pickerState) }
    }

    // Time picker dialog
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = (startMinute / 60).coerceIn(0, 23),
            initialMinute = (startMinute % 60).coerceIn(0, 59),
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = cardBg,
            title = { Text("Start Time", color = primaryText) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        startMinute = timeState.hour * 60 + timeState.minute
                        showTimePicker = false
                    },
                ) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
        )
    }

    // Reminder picker dialog
    if (showReminderPicker) {
        AlertDialog(
            onDismissRequest = { showReminderPicker = false },
            containerColor = cardBg,
            title = { Text("Reminder", color = primaryText) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ExamReminderOptions.forEach { opt ->
                        val isSelected = reminderMinutes == opt.minutesBefore
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    reminderMinutes = opt.minutesBefore
                                    showReminderPicker = false
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isSelected) accentBlue else primaryText,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accentBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReminderPicker = false }) { Text("Done") }
            },
        )
    }

    // Linked Syllabus Topics + Custom Exam Topics dialog
    if (showTopicsPicker) {
        ExamSyllabusTopicsDialog(
            courseCode = selectedCourse.code,
            topics = availableTopics,
            selectedTopicIds = selectedTopicIds,
            customScopeText = customScopeText,
            onApply = { newIds, newCustom ->
                selectedTopicIds = newIds
                customScopeText = newCustom
                showTopicsPicker = false
            },
            onDismiss = { showTopicsPicker = false },
        )
    }

    // Unsaved changes guard
    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = cardBg,
            title = { Text("Discard changes?", color = primaryText) },
            text = {
                Text(
                    "Your unsaved exam changes will be lost.",
                    color = semantic.secondaryText,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                ) {
                    Text("Discard", color = semantic.critical, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep Editing")
                }
            },
        )
    }
}

@Composable
private fun ExamSelectionRow(
    label: String,
    value: String,
    primaryText: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val semantic = LocalScholarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = primaryText,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = semantic.tertiaryText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ExamNumericRow(
    label: String,
    value: String,
    placeholder: String,
    isError: Boolean,
    errorText: String,
    primaryText: Color,
    onValueChange: (String) -> Unit,
    isDecimal: Boolean = false,
    testTag: String,
) {
    val semantic = LocalScholarColors.current
    val accentBlue = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = primaryText,
            )
            if (isError) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.critical,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier.width(96.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        textAlign = TextAlign.End,
                    ),
                    color = semantic.tertiaryText,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.End,
                    color = if (isError) semantic.critical else primaryText,
                ),
                cursorBrush = SolidColor(accentBlue),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
    }
}

@Composable
private fun ExamSyllabusTopicsDialog(
    courseCode: String,
    topics: List<SyllabusTopicEntity>,
    selectedTopicIds: Set<Long>,
    customScopeText: String,
    onApply: (Set<Long>, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val cardBg = if (semantic.isDark) AmoledSurface else MaterialTheme.colorScheme.surface
    val primaryText = if (semantic.isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val accentBlue = MaterialTheme.colorScheme.primary

    var draftIds by remember { mutableStateOf(selectedTopicIds) }
    var draftCustom by remember { mutableStateOf(customScopeText) }

    val grouped = remember(topics) {
        topics.groupBy { it.moduleName.ifBlank { "General" } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$courseCode Topics",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (topics.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            draftIds = if (draftIds.size == topics.size) {
                                emptySet()
                            } else {
                                topics.map { it.id }.toSet()
                            }
                        },
                    ) {
                        Text(if (draftIds.size == topics.size) "Clear" else "All")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (topics.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                    ) {
                        grouped.forEach { (moduleName, moduleTopics) ->
                            item(key = "mod_$moduleName") {
                                Text(
                                    text = moduleName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.5.sp,
                                    ),
                                    color = semantic.secondaryText,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )
                            }
                            items(moduleTopics, key = { it.id }) { topic ->
                                val checked = topic.id in draftIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            draftIds = if (checked) draftIds - topic.id else draftIds + topic.id
                                        }
                                        .testTag("exam_topic_checkbox_${topic.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            draftIds = if (isChecked) draftIds + topic.id else draftIds - topic.id
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = accentBlue,
                                            checkmarkColor = Color.White,
                                        ),
                                    )
                                    Text(
                                        text = topic.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = primaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No syllabus topics added for $courseCode yet. You can list custom topics below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText,
                    )
                }

                OutlinedTextField(
                    value = draftCustom,
                    onValueChange = { draftCustom = it },
                    label = { Text("Custom topics (optional)") },
                    placeholder = { Text("One per line or comma-separated") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_custom_topics_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(draftIds, draftCustom) },
                modifier = Modifier.testTag("exam_topics_done_button"),
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
