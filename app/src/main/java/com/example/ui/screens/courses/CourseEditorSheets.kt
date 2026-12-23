package com.example.ui.screens.courses

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.SessionType
import com.example.domain.CourseScheduleValidator
import com.example.domain.ScheduleIssueSeverity
import com.example.domain.dayOfWeekFull
import com.example.domain.formatMinuteOfDay
import com.example.domain.formatTimeRange
import com.example.ui.components.AttendancePercentCustomSheet
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorHeader
import com.example.ui.components.TaskEditorOption
import com.example.ui.components.TaskEditorPalette
import com.example.ui.components.TaskEditorPropertyRow
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.TaskEditorSectionLabel
import com.example.ui.components.TaskEditorSelectionSheet
import com.example.ui.components.TaskEditorTimePickerDialog
import com.example.ui.components.rememberTaskEditorPalette
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors

/**
 * Apple Settings-inspired New Course & Edit Course sheet.
 *
 * Fields kept strictly to:
 * - Course Title, Course Code, Credits, Course Color
 * - Attendance Policy (Minimum Requirement & Safety Target with custom percentages)
 * - Weekly Class Schedule (compact editable rows with dedicated slot editor sheet)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditCourseSheet(
    existing: CourseEntity?,
    existingSlots: List<ClassSlotEntity>,
    otherCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>> = emptyList(),
    defaultMinimum: Int = 60,
    defaultTarget: Int = 75,
    onDismiss: () -> Unit,
    onSave: (
        code: String,
        name: String,
        credits: Float,
        colorKey: String,
        attendanceMinimumPercent: Int,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
) {
    val palette = rememberTaskEditorPalette()
    val semantic = LocalScholarColors.current
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialCode = existing?.code ?: ""
    val initialName = existing?.name ?: ""
    val initialCreditsText = remember(existing?.credits) {
        val c = existing?.credits ?: 3.0f
        if (c % 1f == 0f) "${c.toInt()}.0" else c.toString()
    }
    val initialColorKey = existing?.colorKey ?: CourseColor.INDIGO.key
    val initialMinimum = existing?.attendanceMinimumPercent ?: defaultMinimum
    val initialTarget = (existing?.attendanceTargetPercent ?: defaultTarget).coerceAtLeast(initialMinimum)
    val initialSlots = remember(existingSlots) {
        existingSlots.sortedWith(compareBy({ it.dayOfWeek }, { it.startMinuteOfDay }))
    }

    var name by remember { mutableStateOf(initialName) }
    var code by remember { mutableStateOf(initialCode) }
    var creditsText by remember { mutableStateOf(initialCreditsText) }
    var colorKey by remember { mutableStateOf(initialColorKey) }
    var minimumPercent by remember { mutableIntStateOf(initialMinimum) }
    var targetPercent by remember { mutableIntStateOf(initialTarget) }

    val slots = remember {
        mutableStateListOf<ClassSlotEntity>().apply { addAll(initialSlots) }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showCustomMinSheet by remember { mutableStateOf(false) }
    var showCustomTargetSheet by remember { mutableStateOf(false) }
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showNewSlotEditor by remember { mutableStateOf(false) }

    val policyError = remember(minimumPercent, targetPercent) {
        CourseScheduleValidator.validateAttendancePolicy(minimumPercent, targetPercent)
    }
    val scheduleIssues = remember(slots.toList(), otherCourseSlots) {
        CourseScheduleValidator.findScheduleIssues(slots.toList(), otherCourseSlots)
    }
    val hasBlockingScheduleError = scheduleIssues.any { it.severity == ScheduleIssueSeverity.ERROR }
    val creditsParsed = creditsText.toFloatOrNull()
    val hasValidCredits = creditsParsed != null && creditsParsed in 0.5f..12f

    val isDirty = remember(name, code, creditsText, colorKey, minimumPercent, targetPercent, slots.toList()) {
        name != initialName ||
            code != initialCode ||
            creditsText != initialCreditsText ||
            colorKey != initialColorKey ||
            minimumPercent != initialMinimum ||
            targetPercent != initialTarget ||
            slots.toList() != initialSlots
    }

    val canSave = name.isNotBlank() &&
        code.isNotBlank() &&
        hasValidCredits &&
        policyError == null &&
        !hasBlockingScheduleError

    val requestClose: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    val activeCourseColor = CourseColor.fromKey(colorKey).resolve(palette.isDark)

    BackHandler(enabled = true) { requestClose() }

    ModalBottomSheet(
        onDismissRequest = requestClose,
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
                title = if (existing == null) "New Course" else "Edit Course",
                statusLabel = when {
                    policyError != null -> "Check attendance policy"
                    hasBlockingScheduleError -> "Fix schedule conflict"
                    isDirty -> "Unsaved changes"
                    else -> null
                },
                statusHighlighted = isDirty && policyError == null && !hasBlockingScheduleError,
                canSave = canSave,
                onClose = requestClose,
                onSave = {
                    val credits = (creditsText.toFloatOrNull() ?: 3.0f).coerceIn(0.5f, 12f)
                    onSave(
                        code.trim(),
                        name.trim(),
                        credits,
                        colorKey,
                        minimumPercent,
                        targetPercent,
                        slots.toList(),
                    )
                },
                saveTestTag = "save_course_button",
                saveContentDescription = if (existing == null) "Create course" else "Save course",
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Section 1: Course Information (Title, Code, Credits, Color ONLY)
                Column {
                    TaskEditorSectionLabel(text = "Course Information", palette = palette)
                    TaskEditorCard(palette = palette) {
                        // Prominent Course Title input
                        val titleStyle = TextStyle(
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (name.isEmpty()) {
                                Text(
                                    text = "Course title",
                                    style = titleStyle.copy(color = palette.placeholderText),
                                )
                            }
                            BasicTextField(
                                value = name,
                                onValueChange = { name = it },
                                textStyle = titleStyle,
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                ),
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("course_name_input"),
                            )
                        }

                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)

                        // Course Code row
                        LabeledGroupedTextFieldRow(
                            label = "Code",
                            value = code,
                            onValueChange = { code = it },
                            placeholder = "e.g. CS 301",
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                            ),
                            palette = palette,
                            testTag = "course_code_input",
                        )

                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)

                        // Credits row
                        LabeledGroupedTextFieldRow(
                            label = "Credits",
                            value = creditsText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) creditsText = filtered
                            },
                            placeholder = "3.0",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            palette = palette,
                            testTag = "course_credits_input",
                        )
                        if (creditsText.isNotEmpty() && !hasValidCredits) {
                            Text(
                                text = "Enter credits between 0.5 and 12.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.critical,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                            )
                        }

                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)

                        // Responsive horizontally scrollable circular color swatches
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Color",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                    color = palette.primaryText,
                                )
                                Text(
                                    text = CourseColor.fromKey(colorKey).label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = palette.secondaryValueText,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp)
                                    .testTag("course_color_row"),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CourseColor.entries.forEach { entry ->
                                    val resolved = entry.resolve(palette.isDark)
                                    val isSelected = colorKey == entry.key
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .semantics {
                                                selected = isSelected
                                                contentDescription = "${entry.label} color"
                                            }
                                            .clickable(role = Role.RadioButton) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                colorKey = entry.key
                                            }
                                            .testTag("course_color_${entry.key}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isSelected) 34.dp else 28.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .border(2.dp, palette.primaryText, CircleShape)
                                                            .padding(3.dp)
                                                            .clip(CircleShape)
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .background(resolved),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Attendance Policy (Minimum Requirement & Safety Target separated)
                Column {
                    TaskEditorSectionLabel(
                        text = "Attendance Policy",
                        palette = palette,
                    )
                    TaskEditorCard(palette = palette) {
                        TaskEditorPropertyRow(
                            icon = Icons.Outlined.Shield,
                            iconTint = semantic.critical,
                            label = "Minimum requirement",
                            value = "$minimumPercent%",
                            emphasizeValue = true,
                            onClick = { showCustomMinSheet = true },
                            palette = palette,
                            testTag = "course_min_attendance_row",
                        )
                        TaskEditorRowDivider(palette = palette)
                        TaskEditorPropertyRow(
                            icon = Icons.Outlined.CheckCircle,
                            iconTint = semantic.success,
                            label = "Safety target",
                            value = "$targetPercent%",
                            emphasizeValue = true,
                            valueColor = if (policyError != null) semantic.critical else null,
                            onClick = { showCustomTargetSheet = true },
                            palette = palette,
                            testTag = "course_target_attendance_row",
                        )
                    }

                    if (policyError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = semantic.critical,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = policyError,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.critical,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("course_attendance_policy_error"),
                            )
                            TextButton(
                                onClick = { targetPercent = minimumPercent },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Fix", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Section 3: Weekly Class Schedule (compact editable rows, no room label)
                Column {
                    TaskEditorSectionLabel(
                        text = "Weekly Class Schedule",
                        trailing = when (slots.size) {
                            0 -> "None"
                            1 -> "1 class"
                            else -> "${slots.size} classes"
                        },
                        palette = palette,
                    )
                    TaskEditorCard(palette = palette) {
                        slots.forEachIndexed { idx, slot ->
                            val rowIssues = scheduleIssues.filter { it.slotIndex == idx }
                            val hasError = rowIssues.any { it.severity == ScheduleIssueSeverity.ERROR }
                            val primaryIssue = rowIssues.firstOrNull()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable { editingSlotIndex = idx }
                                    .testTag("course_slot_row_$idx")
                                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (hasError) semantic.critical else activeCourseColor),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dayOfWeekFull(slot.dayOfWeek)} · ${formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay)}",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = slot.sessionType.label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = palette.secondaryValueText,
                                        maxLines = 1,
                                    )
                                    if (primaryIssue != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = primaryIssue.message,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                            color = if (hasError) semantic.critical else semantic.warning,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { slots.removeAt(idx) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("course_slot_delete_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete class on ${dayOfWeekFull(slot.dayOfWeek)}",
                                        tint = palette.secondaryValueText,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.placeholderText,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(20.dp),
                                )
                            }
                            TaskEditorRowDivider(palette = palette, startIndent = 38.dp)
                        }

                        // Clear Add Class action row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { showNewSlotEditor = true }
                                .testTag("add_class_slot_button")
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Add Class",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = accent,
                            )
                        }
                    }

                    if (existing != null) {
                        Text(
                            text = "Editing recurring classes preserves all historical attendance records.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = palette.secondaryValueText,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
                        )
                    }
                }
            }
        }
    }

    // Unsaved changes confirmation
    if (showDiscardDialog) {
        ScholarConfirmDialog(
            title = "Discard changes?",
            message = "You have unsaved changes to this course.",
            confirmLabel = "Discard",
            isDestructive = true,
            onConfirm = {
                showDiscardDialog = false
                onDismiss()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }

    if (showCustomMinSheet) {
        AttendancePercentCustomSheet(
            title = "Minimum Requirement",
            subtitle = "Choose minimum required attendance (30%–95%)",
            initialPercent = minimumPercent,
            minAllowed = 30,
            maxAllowed = 95,
            onConfirm = { pct ->
                minimumPercent = pct
                if (targetPercent < pct) targetPercent = pct
            },
            onDismiss = { showCustomMinSheet = false },
            palette = palette,
        )
    }

    if (showCustomTargetSheet) {
        AttendancePercentCustomSheet(
            title = "Safety Target",
            subtitle = "Must be at least $minimumPercent%",
            initialPercent = targetPercent.coerceAtLeast(minimumPercent),
            minAllowed = minimumPercent,
            maxAllowed = 99,
            onConfirm = { pct -> targetPercent = pct },
            onDismiss = { showCustomTargetSheet = false },
            palette = palette,
        )
    }

    // Dedicated Add Class slot editor sheet
    if (showNewSlotEditor) {
        val suggestedDay = remember(slots.size) {
            val used = slots.map { it.dayOfWeek }.toSet()
            listOf(1, 3, 5, 2, 4, 6, 7).firstOrNull { it !in used } ?: 1
        }
        ClassSlotEditorSheet(
            initialSlot = ClassSlotEntity(
                id = 0L,
                courseId = existing?.id ?: 0L,
                dayOfWeek = suggestedDay,
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 10 * 60,
                sessionType = SessionType.LECTURE,
            ),
            editingIndex = null,
            allDraftSlots = slots.toList(),
            otherCourseSlots = otherCourseSlots,
            courseColor = activeCourseColor,
            onSaveSlot = { newSlot ->
                slots.add(newSlot)
                val sorted = slots.sortedWith(compareBy({ it.dayOfWeek }, { it.startMinuteOfDay }))
                slots.clear()
                slots.addAll(sorted)
                showNewSlotEditor = false
            },
            onDeleteSlot = null,
            onDismiss = { showNewSlotEditor = false },
            palette = palette,
        )
    }

    // Dedicated Edit Class slot editor sheet
    editingSlotIndex?.let { idx ->
        if (idx in slots.indices) {
            ClassSlotEditorSheet(
                initialSlot = slots[idx],
                editingIndex = idx,
                allDraftSlots = slots.toList(),
                otherCourseSlots = otherCourseSlots,
                courseColor = activeCourseColor,
                onSaveSlot = { updated ->
                    slots[idx] = updated
                    val sorted = slots.sortedWith(compareBy({ it.dayOfWeek }, { it.startMinuteOfDay }))
                    slots.clear()
                    slots.addAll(sorted)
                    editingSlotIndex = null
                },
                onDeleteSlot = {
                    slots.removeAt(idx)
                    editingSlotIndex = null
                },
                onDismiss = { editingSlotIndex = null },
                palette = palette,
            )
        }
    }
}

@Composable
private fun LabeledGroupedTextFieldRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    palette: TaskEditorPalette,
    testTag: String,
) {
    val accent = MaterialTheme.colorScheme.primary
    val textStyle = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        color = palette.primaryText,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = palette.primaryText,
            modifier = Modifier.width(86.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(color = palette.placeholderText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = textStyle,
                singleLine = true,
                cursorBrush = SolidColor(accent),
                keyboardOptions = keyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassSlotEditorSheet(
    initialSlot: ClassSlotEntity,
    editingIndex: Int?,
    allDraftSlots: List<ClassSlotEntity>,
    otherCourseSlots: List<Pair<CourseEntity, ClassSlotEntity>>,
    courseColor: Color,
    onSaveSlot: (ClassSlotEntity) -> Unit,
    onDeleteSlot: (() -> Unit)?,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current

    var dayOfWeek by remember(initialSlot) { mutableIntStateOf(initialSlot.dayOfWeek.coerceIn(1, 7)) }
    var startMinute by remember(initialSlot) { mutableIntStateOf(initialSlot.startMinuteOfDay) }
    var endMinute by remember(initialSlot) { mutableIntStateOf(initialSlot.endMinuteOfDay) }
    var sessionType by remember(initialSlot) { mutableStateOf(initialSlot.sessionType) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showTypePicker by remember { mutableStateOf(false) }

    val candidate = remember(dayOfWeek, startMinute, endMinute, sessionType) {
        initialSlot.copy(
            dayOfWeek = dayOfWeek,
            startMinuteOfDay = startMinute,
            endMinuteOfDay = endMinute,
            sessionType = sessionType,
        )
    }

    val (blockingError, conflictWarning) = remember(candidate, editingIndex, allDraftSlots, otherCourseSlots) {
        CourseScheduleValidator.validateCandidateSlot(
            candidate = candidate,
            editingIndex = editingIndex,
            allDraftSlots = allDraftSlots,
            otherCourseSlots = otherCourseSlots,
        )
    }

    val dayLabels = remember {
        listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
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
                .navigationBarsPadding(),
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            TaskEditorHeader(
                title = if (editingIndex == null) "Add Class" else "Edit Class",
                statusLabel = null,
                statusHighlighted = false,
                canSave = blockingError == null,
                onClose = onDismiss,
                onSave = { onSaveSlot(candidate) },
                saveTestTag = "slot_editor_save_button",
                saveContentDescription = "Save class slot",
                palette = palette,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // All 7 weekdays selector
                Column {
                    TaskEditorSectionLabel(
                        text = "Day of Week",
                        trailing = dayOfWeekFull(dayOfWeek),
                        palette = palette,
                    )
                    TaskEditorCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dayLabels.forEach { (dow, short) ->
                                val isSelected = dayOfWeek == dow
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics {
                                            selected = isSelected
                                            contentDescription = dayOfWeekFull(dow)
                                        }
                                        .clickable(role = Role.RadioButton) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dayOfWeek = dow
                                        }
                                        .testTag("slot_day_$dow"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) courseColor else Color.Transparent,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = short,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (isSelected) Color.White else palette.primaryText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Time pickers & Class type
                Column {
                    TaskEditorSectionLabel(text = "Time & Type", palette = palette)
                    TaskEditorCard(palette = palette) {
                        TaskEditorPropertyRow(
                            icon = Icons.Outlined.Schedule,
                            iconTint = accent,
                            label = "Start time",
                            value = formatMinuteOfDay(startMinute),
                            emphasizeValue = true,
                            onClick = { showStartPicker = true },
                            palette = palette,
                            testTag = "slot_start_time_row",
                        )
                        TaskEditorRowDivider(palette = palette)
                        TaskEditorPropertyRow(
                            icon = Icons.Outlined.Schedule,
                            iconTint = accent,
                            label = "End time",
                            value = formatMinuteOfDay(endMinute),
                            emphasizeValue = true,
                            valueColor = if (endMinute <= startMinute) semantic.critical else null,
                            onClick = { showEndPicker = true },
                            palette = palette,
                            testTag = "slot_end_time_row",
                        )
                        TaskEditorRowDivider(palette = palette)
                        TaskEditorPropertyRow(
                            icon = Icons.Outlined.CalendarToday,
                            iconTint = courseColor,
                            label = "Class type",
                            value = sessionType.label,
                            emphasizeValue = true,
                            onClick = { showTypePicker = true },
                            palette = palette,
                            testTag = "slot_type_row",
                        )
                    }
                }

                // Validation / Conflict feedback banner
                if (blockingError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.criticalContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = semantic.critical,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = blockingError,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.critical,
                                modifier = Modifier.testTag("slot_editor_error"),
                            )
                        }
                    }
                } else if (conflictWarning != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.warningContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = semantic.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = conflictWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.primaryText,
                                modifier = Modifier.testTag("slot_editor_warning"),
                            )
                        }
                    }
                }

                if (onDeleteSlot != null) {
                    TaskEditorCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { onDeleteSlot() }
                                .testTag("slot_editor_delete_button")
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = semantic.critical,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Delete class",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = semantic.critical,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = startMinute,
            onSelectMinute = { minute ->
                if (minute != null) {
                    val duration = (endMinute - startMinute).coerceAtLeast(60)
                    startMinute = minute
                    if (endMinute <= minute) {
                        endMinute = (minute + duration).coerceAtMost(24 * 60 - 1)
                    }
                }
            },
            onDismiss = { showStartPicker = false },
            palette = palette,
        )
    }

    if (showEndPicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = endMinute,
            onSelectMinute = { minute ->
                if (minute != null) endMinute = minute
            },
            onDismiss = { showEndPicker = false },
            palette = palette,
        )
    }

    if (showTypePicker) {
        TaskEditorSelectionSheet(
            title = "Class Type",
            options = SessionType.entries.map {
                TaskEditorOption(value = it, label = it.label)
            },
            selectedValue = sessionType,
            onSelect = { sessionType = it },
            onDismiss = { showTypePicker = false },
            palette = palette,
        )
    }
}
