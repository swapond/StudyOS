package com.example.ui.screens.exams

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamType
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.ExamReadinessCalculator
import com.example.domain.formatEpochDayFull
import com.example.domain.formatMinuteOfDay
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.ScholarFormExpandableRow
import com.example.ui.components.ScholarFormLabeledInputRow
import com.example.ui.components.ScholarFormSelectionRow
import com.example.ui.components.ScholarFormTitleField
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorDatePickerDialog
import com.example.ui.components.TaskEditorHeader
import com.example.ui.components.TaskEditorOption
import com.example.ui.components.TaskEditorPalette
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.TaskEditorSectionLabel
import com.example.ui.components.TaskEditorSelectionSheet
import com.example.ui.components.TaskEditorTimePickerDialog
import com.example.ui.components.rememberTaskEditorPalette
import java.time.LocalDate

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
    val palette = rememberTaskEditorPalette()

    val initialCourseId = existing?.courseId ?: courses.first().id
    val initialTitle = existing?.title ?: ""
    val initialType = existing?.examType ?: ExamType.MIDTERM
    val initialDate = existing?.dateEpochDay ?: LocalDate.now().plusDays(7).toEpochDay()
    val initialStartMin = existing?.startMinuteOfDay ?: (9 * 60)
    val initialReminder = if (existing == null) 1440 else existing.reminderMinutesBefore
    val initialDuration = (existing?.durationMinutes ?: 120).toString()
    val initialWeight = if (existing != null && existing.weightPercent > 0f) {
        formatOptionalFloat(existing.weightPercent)
    } else {
        ""
    }
    val initialMaxScore = if (existing != null && existing.maxScore > 0f) {
        formatOptionalFloat(existing.maxScore)
    } else {
        ""
    }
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
    val hasAdvancedError = durationError || weightError || maxScoreError
    val titleError = attemptedSave && title.isBlank()
    val canSave = title.isNotBlank() && !hasAdvancedError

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
        val parsedWeight = if (weightText.isBlank()) {
            0f
        } else {
            (weightText.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
        }
        val parsedMaxScore = if (maxScoreText.isBlank()) {
            100f
        } else {
            (maxScoreText.toFloatOrNull() ?: 100f).coerceAtLeast(1f)
        }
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
            if (target == SheetValue.Hidden && hasUnsavedChanges) {
                showDiscardConfirm = true
                false
            } else {
                true
            }
        },
    )

    BackHandler(enabled = true) { requestClose() }

    ModalBottomSheet(
        onDismissRequest = { requestClose() },
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .testTag("exam_editor_sheet"),
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            TaskEditorHeader(
                title = if (existing == null) "New Exam" else "Edit Exam",
                statusLabel = when {
                    hasAdvancedError -> "Check advanced options"
                    hasUnsavedChanges -> "Unsaved changes"
                    else -> null
                },
                statusHighlighted = hasUnsavedChanges && !hasAdvancedError,
                canSave = canSave,
                onClose = { requestClose() },
                onSave = { performSave() },
                closeTestTag = "exam_editor_close_button",
                saveTestTag = "exam_editor_save_button",
                saveContentDescription = if (existing == null) "Save exam" else "Save changes",
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Section 1: Exam Information (Title, Course, Exam Type)
                Column {
                    TaskEditorSectionLabel(text = "Exam Information", palette = palette)
                    TaskEditorCard(palette = palette) {
                        ScholarFormTitleField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = "Exam title",
                            palette = palette,
                            testTag = "exam_title_input",
                            errorMessage = if (titleError) "Exam title is required" else null,
                            singleLine = true,
                            maxLines = 1,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done,
                            ),
                        )

                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)

                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.School,
                            label = "Course",
                            value = selectedCourse.code,
                            emphasizeValue = true,
                            onClick = { showCoursePicker = true },
                            palette = palette,
                            testTag = "exam_course_row",
                        )

                        TaskEditorRowDivider(palette = palette)

                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.Assignment,
                            label = "Exam Type",
                            value = examType.label,
                            emphasizeValue = true,
                            onClick = { showTypePicker = true },
                            palette = palette,
                            testTag = "exam_type_row",
                        )
                    }
                }

                // Section 2: Schedule & Syllabus (Date, Time, Reminder, Syllabus Topics)
                val validSelectedCount = selectedTopicIds.count { id -> availableTopics.any { it.id == id } }
                val customCount = ExamReadinessCalculator.parseCustomTopics(customScopeText).size
                val topicsSummary = when {
                    validSelectedCount > 0 && customCount > 0 -> "$validSelectedCount selected · $customCount custom"
                    validSelectedCount > 0 -> "$validSelectedCount topic${if (validSelectedCount == 1) "" else "s"}"
                    customCount > 0 -> "$customCount custom topic${if (customCount == 1) "" else "s"}"
                    availableTopics.isEmpty() -> "Add custom"
                    else -> "All topics"
                }

                Column {
                    TaskEditorSectionLabel(text = "Schedule & Syllabus", palette = palette)
                    TaskEditorCard(palette = palette) {
                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.CalendarToday,
                            label = "Date",
                            value = formatEpochDayFull(dateEpoch),
                            emphasizeValue = true,
                            onClick = { showDatePicker = true },
                            palette = palette,
                            testTag = "exam_date_row",
                        )

                        TaskEditorRowDivider(palette = palette)

                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.Schedule,
                            label = "Time",
                            value = formatMinuteOfDay(startMinute),
                            emphasizeValue = true,
                            onClick = { showTimePicker = true },
                            palette = palette,
                            testTag = "exam_time_row",
                        )

                        TaskEditorRowDivider(palette = palette)

                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.NotificationsNone,
                            label = "Reminder",
                            value = reminderLabel(reminderMinutes),
                            emphasizeValue = reminderMinutes != null,
                            onClick = { showReminderPicker = true },
                            palette = palette,
                            testTag = "exam_reminder_row",
                        )

                        TaskEditorRowDivider(palette = palette)

                        ScholarFormSelectionRow(
                            icon = Icons.Outlined.MenuBook,
                            label = "Syllabus Topics",
                            value = topicsSummary,
                            emphasizeValue = validSelectedCount > 0 || customCount > 0,
                            onClick = { showTopicsPicker = true },
                            palette = palette,
                            testTag = "exam_topics_row",
                        )
                    }
                }

                // Section 3: Collapsible Advanced Options (Duration, Optional Weight, Total Marks)
                TaskEditorCard(palette = palette) {
                    ScholarFormExpandableRow(
                        icon = Icons.Outlined.Settings,
                        label = "Advanced Options",
                        expanded = advancedExpanded,
                        onToggle = { advancedExpanded = !advancedExpanded },
                        palette = palette,
                        testTag = "exam_advanced_toggle",
                        expandContentDescription = "Expand advanced options",
                        collapseContentDescription = "Collapse advanced options",
                    ) {
                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                        ScholarFormLabeledInputRow(
                            label = "Duration (min)",
                            value = durationText,
                            onValueChange = { durationText = it.filter(Char::isDigit) },
                            placeholder = "120",
                            palette = palette,
                            testTag = "exam_duration_input",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            errorMessage = if (durationError) "15–480 min" else null,
                            alignEnd = true,
                            inputWidth = 96.dp,
                            tabularNumbers = true,
                        )
                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                        ScholarFormLabeledInputRow(
                            label = "Weight (%)",
                            value = weightText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) weightText = filtered
                            },
                            placeholder = "Optional",
                            palette = palette,
                            testTag = "exam_weight_input",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            errorMessage = if (weightError) "0–100%" else null,
                            alignEnd = true,
                            inputWidth = 96.dp,
                            tabularNumbers = true,
                        )
                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                        ScholarFormLabeledInputRow(
                            label = "Total Marks",
                            value = maxScoreText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) maxScoreText = filtered
                            },
                            placeholder = "100",
                            palette = palette,
                            testTag = "exam_total_marks_input",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                            errorMessage = if (maxScoreError) "Must be > 0" else null,
                            alignEnd = true,
                            inputWidth = 96.dp,
                            tabularNumbers = true,
                        )
                    }
                }
            }
        }
    }

    // Course picker sheet
    if (showCoursePicker) {
        TaskEditorSelectionSheet(
            title = "Select Course",
            options = courses.map { course ->
                TaskEditorOption(
                    value = course.id,
                    label = course.code,
                    subtitle = course.name,
                    testTag = "exam_course_option_${course.id}",
                )
            },
            selectedValue = selectedCourseId,
            onSelect = { newId ->
                if (selectedCourseId != newId) {
                    selectedCourseId = newId
                    val nextIds = topicsByCourse[newId].orEmpty().map { it.id }.toSet()
                    selectedTopicIds = selectedTopicIds.intersect(nextIds)
                }
            },
            onDismiss = { showCoursePicker = false },
            palette = palette,
        )
    }

    // Exam type picker sheet
    if (showTypePicker) {
        TaskEditorSelectionSheet(
            title = "Exam Type",
            options = ExamType.entries.map { type ->
                TaskEditorOption(
                    value = type,
                    label = type.label,
                    testTag = "exam_type_option_${type.name}",
                )
            },
            selectedValue = examType,
            onSelect = { examType = it },
            onDismiss = { showTypePicker = false },
            palette = palette,
        )
    }

    // Date picker dialog
    if (showDatePicker) {
        TaskEditorDatePickerDialog(
            initialEpochDay = dateEpoch,
            onSelectDate = { epochDay ->
                if (epochDay != null) dateEpoch = epochDay
            },
            onDismiss = { showDatePicker = false },
            palette = palette,
            allowClear = false,
        )
    }

    // Time picker dialog
    if (showTimePicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = startMinute,
            onSelectMinute = { minute ->
                if (minute != null) startMinute = minute
            },
            onDismiss = { showTimePicker = false },
            palette = palette,
            allowClear = false,
        )
    }

    // Reminder picker sheet
    if (showReminderPicker) {
        TaskEditorSelectionSheet(
            title = "Reminder",
            options = ExamReminderOptions.map { opt ->
                TaskEditorOption(
                    value = opt.minutesBefore,
                    label = opt.label,
                )
            },
            selectedValue = reminderMinutes,
            onSelect = { reminderMinutes = it },
            onDismiss = { showReminderPicker = false },
            palette = palette,
        )
    }

    // Linked Syllabus Topics + Custom Exam Topics sheet
    if (showTopicsPicker) {
        ExamSyllabusTopicsSheet(
            courseCode = selectedCourse.code,
            topics = availableTopics,
            selectedTopicIds = selectedTopicIds,
            customScopeText = customScopeText,
            palette = palette,
            onApply = { newIds, newCustom ->
                selectedTopicIds = newIds
                customScopeText = newCustom
                showTopicsPicker = false
            },
            onDismiss = { showTopicsPicker = false },
        )
    }

    // Unsaved changes confirmation
    if (showDiscardConfirm) {
        ScholarConfirmDialog(
            title = "Discard changes?",
            message = "You have unsaved changes to this exam.",
            confirmLabel = "Discard",
            isDestructive = true,
            onConfirm = {
                showDiscardConfirm = false
                onDismiss()
            },
            onDismiss = { showDiscardConfirm = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamSyllabusTopicsSheet(
    courseCode: String,
    topics: List<SyllabusTopicEntity>,
    selectedTopicIds: Set<Long>,
    customScopeText: String,
    palette: TaskEditorPalette,
    onApply: (Set<Long>, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary

    var draftIds by remember { mutableStateOf(selectedTopicIds) }
    var draftCustom by remember { mutableStateOf(customScopeText) }

    val grouped = remember(topics) {
        topics.groupBy { it.moduleName.ifBlank { "General" } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            TaskEditorHeader(
                title = "$courseCode Topics",
                statusLabel = null,
                statusHighlighted = false,
                canSave = true,
                onClose = onDismiss,
                onSave = { onApply(draftIds, draftCustom) },
                saveTestTag = "exam_topics_done_button",
                saveContentDescription = "Apply syllabus topics",
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (topics.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "COURSE SYLLABUS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = palette.secondaryValueText,
                        )
                        TextButton(
                            onClick = {
                                draftIds = if (draftIds.size == topics.size) {
                                    emptySet()
                                } else {
                                    topics.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = if (draftIds.size == topics.size) "Clear all" else "Select all",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    grouped.forEach { (moduleName, moduleTopics) ->
                        Column {
                            TaskEditorSectionLabel(text = moduleName, palette = palette)
                            TaskEditorCard(palette = palette) {
                                moduleTopics.forEachIndexed { index, topic ->
                                    val checked = topic.id in draftIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable {
                                                draftIds = if (checked) {
                                                    draftIds - topic.id
                                                } else {
                                                    draftIds + topic.id
                                                }
                                            }
                                            .testTag("exam_topic_checkbox_${topic.id}")
                                            .padding(start = 6.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                draftIds = if (isChecked) {
                                                    draftIds + topic.id
                                                } else {
                                                    draftIds - topic.id
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = accent,
                                                checkmarkColor = Color.White,
                                            ),
                                        )
                                        Text(
                                            text = topic.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                            color = palette.primaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (index < moduleTopics.lastIndex) {
                                        TaskEditorRowDivider(palette = palette, startIndent = 52.dp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No syllabus topics added for $courseCode yet. You can list custom topics below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryValueText,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                // Custom exam-specific topics
                Column {
                    TaskEditorSectionLabel(text = "Custom Topics (Optional)", palette = palette)
                    TaskEditorCard(palette = palette) {
                        val customStyle = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = palette.primaryText,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 72.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            if (draftCustom.isEmpty()) {
                                Text(
                                    text = "One per line or comma-separated",
                                    style = customStyle.copy(color = palette.placeholderText),
                                )
                            }
                            BasicTextField(
                                value = draftCustom,
                                onValueChange = { draftCustom = it },
                                textStyle = customStyle,
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                ),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_custom_topics_input"),
                            )
                        }
                    }
                }
            }
        }
    }
}
