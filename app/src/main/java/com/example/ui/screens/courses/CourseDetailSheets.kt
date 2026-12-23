package com.example.ui.screens.courses

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.ScholarFilterPill
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.ExamEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.CourseStudyIntelligence
import com.example.domain.dayOfWeekShort
import com.example.domain.formatEpochDayFull
import com.example.domain.formatTimeRange
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorDatePickerDialog
import com.example.ui.components.TaskEditorPalette
import com.example.ui.components.TaskEditorPropertyRow
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.TaskEditorSectionLabel
import com.example.ui.components.rememberTaskEditorPalette
import com.example.ui.theme.LocalScholarColors
import java.time.LocalDate

/**
 * Restrained semantic colors for the 5-level Topic Mastery system:
 * Gray (Not Started), Blue (Learning), Teal (Familiar), Amber (Needs Review), Green (Mastered).
 */
@Composable
fun masterySemanticColor(level: MasteryLevel): Color {
    val semantic = LocalScholarColors.current
    return when (level) {
        MasteryLevel.NOT_STARTED -> semantic.secondaryText
        MasteryLevel.LEARNING -> if (semantic.isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
        MasteryLevel.FAMILIAR -> if (semantic.isDark) Color(0xFF40C8E0) else Color(0xFF0E7C86)
        MasteryLevel.NEEDS_REVIEW -> semantic.warning
        MasteryLevel.MASTERED -> semantic.success
    }
}

@Composable
private fun CourseSheetHeader(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.primaryText,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryValueText,
                )
            }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close $title",
                tint = palette.secondaryValueText,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicMasterySelectionSheet(
    topic: SyllabusTopicEntity,
    onSelectMastery: (MasteryLevel) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            CourseSheetHeader(
                title = "Topic Mastery",
                subtitle = topic.title,
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))

            TaskEditorCard(palette = palette) {
                MasteryLevel.entries.forEachIndexed { idx, level ->
                    val isSelected = topic.masteryLevel == level
                    val levelColor = masterySemanticColor(level)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clickable {
                                onSelectMastery(level)
                                onDismiss()
                            }
                            .testTag("mastery_option_${level.name.lowercase()}")
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(levelColor),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = level.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) levelColor else palette.primaryText,
                            )
                            Text(
                                text = "${level.description} · ${level.suggestedAction}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = palette.secondaryValueText,
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = levelColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (idx < MasteryLevel.entries.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 39.dp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordAttendanceSheet(
    existing: AttendanceRecordEntity?,
    slots: List<ClassSlotEntity>,
    onSave: (dateEpochDay: Long, slotId: Long?, status: AttendanceStatus, note: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current

    var selectedDate by remember(existing?.id) {
        mutableStateOf(existing?.dateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var selectedSlotId by remember(existing?.id, slots) {
        mutableStateOf(
            if (existing != null) existing.slotId
            else {
                val dow = LocalDate.ofEpochDay(selectedDate).dayOfWeek.value
                slots.firstOrNull { it.dayOfWeek == dow }?.id ?: slots.firstOrNull()?.id
            },
        )
    }
    var selectedStatus by remember(existing?.id) {
        mutableStateOf(existing?.status ?: AttendanceStatus.PRESENT)
    }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = if (existing == null) "Record Attendance" else "Edit Attendance",
                subtitle = if (existing == null) "Select date, class occurrence and status" else "Update or remove this attendance log",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))

            TaskEditorCard(palette = palette) {
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.CalendarToday,
                    iconTint = MaterialTheme.colorScheme.primary,
                    label = "Date",
                    value = formatEpochDayFull(selectedDate),
                    onClick = { showDatePicker = true },
                    palette = palette,
                    testTag = "attendance_date_row",
                )
            }

            if (slots.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                TaskEditorSectionLabel(text = "Class Occurrence", palette = palette)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScholarFilterPill(
                        label = "General",
                        selected = selectedSlotId == null,
                        onClick = { selectedSlotId = null },
                    )
                    slots.forEach { slot ->
                        ScholarFilterPill(
                            label = "${dayOfWeekShort(slot.dayOfWeek)} · ${formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay)}",
                            selected = selectedSlotId == slot.id,
                            onClick = { selectedSlotId = slot.id },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            TaskEditorSectionLabel(text = "Status", palette = palette)
            TaskEditorCard(palette = palette) {
                val options = listOf(
                    AttendanceStatus.PRESENT to semantic.success,
                    AttendanceStatus.ABSENT to semantic.critical,
                    AttendanceStatus.EXCUSED to MaterialTheme.colorScheme.primary,
                    AttendanceStatus.CANCELLED to semantic.secondaryText,
                )
                options.forEachIndexed { idx, (status, color) ->
                    val isSelected = selectedStatus == status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable { selectedStatus = status }
                            .testTag("record_att_status_${status.name.lowercase()}")
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) color else palette.primaryText,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = color, modifier = Modifier.size(20.dp))
                        }
                    }
                    if (idx < options.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 38.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(18.dp))
            GlassButton(
                text = if (existing == null) "Save Attendance" else "Update Attendance",
                onClick = {
                    onSave(selectedDate, selectedSlotId, selectedStatus, note.trim())
                    onDismiss()
                },
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("save_attendance_button"),
            )

            if (existing != null && onDelete != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = semantic.critical,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Record", color = semantic.critical, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (showDatePicker) {
        TaskEditorDatePickerDialog(
            initialEpochDay = selectedDate,
            onSelectDate = { epoch -> if (epoch != null) selectedDate = epoch },
            onDismiss = { showDatePicker = false },
            palette = palette,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAttendanceSheet(
    slots: List<ClassSlotEntity>,
    existingRecords: List<AttendanceRecordEntity>,
    onApply: (occurrences: List<Pair<Long, Long?>>, status: AttendanceStatus, overwriteExisting: Boolean) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val candidates = remember(slots) { CourseStudyIntelligence.recentClassOccurrenceDates(slots) }
    val existingKeys = remember(existingRecords) {
        existingRecords.map { it.dateEpochDay to it.slotId }.toSet()
    }
    val selectedKeys = remember { mutableStateListOf<Pair<Long, Long?>>() }
    var status by remember { mutableStateOf(AttendanceStatus.PRESENT) }
    var overwriteExisting by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = "Bulk Attendance Entry",
                subtitle = "Log multiple past classes without duplicates",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AttendanceStatus.entries.forEach { st ->
                    ScholarFilterPill(
                        label = st.label,
                        selected = status == st,
                        onClick = { status = st },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Overwrite existing logs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.primaryText,
                )
                Switch(checked = overwriteExisting, onCheckedChange = { overwriteExisting = it })
            }

            Spacer(modifier = Modifier.height(10.dp))
            TaskEditorCard(palette = palette) {
                candidates.forEachIndexed { idx, (day, slot) ->
                    val key = day to slot?.id
                    val checked = key in selectedKeys
                    val alreadyLogged = key in existingKeys || (day to null) in existingKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                if (checked) selectedKeys.remove(key) else selectedKeys.add(key)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) {
                                    if (!checked) selectedKeys.add(key)
                                } else {
                                    selectedKeys.remove(key)
                                }
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatEpochDayFull(day),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.primaryText,
                            )
                            val sub = buildString {
                                if (slot != null) {
                                    append(slot.sessionType.label)
                                    append(" · ")
                                    append(formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay))
                                } else {
                                    append("Course occurrence")
                                }
                                if (alreadyLogged) append(" · Already logged")
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = if (alreadyLogged) semantic.warning else palette.secondaryValueText,
                            )
                        }
                    }
                    if (idx < candidates.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 52.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            GlassButton(
                text = if (selectedKeys.isEmpty()) "Select classes to log" else "Save ${selectedKeys.size} ${if (selectedKeys.size == 1) "class" else "classes"}",
                onClick = {
                    onApply(selectedKeys.toList(), status, overwriteExisting)
                    onDismiss()
                },
                enabled = selectedKeys.isNotEmpty(),
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("bulk_attendance_apply_button"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicEditorSheet(
    existing: SyllabusTopicEntity?,
    existingModules: List<String>,
    exams: List<ExamEntity>,
    onSave: (
        moduleName: String,
        title: String,
        estimatedMinutes: Int,
        nextRevisionEpochDay: Long?,
        linkedExamId: Long?,
        notes: String,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current

    var moduleName by remember(existing?.id) {
        mutableStateOf(existing?.moduleName ?: existingModules.firstOrNull().orEmpty())
    }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var minutesText by remember(existing?.id) { mutableStateOf((existing?.estimatedMinutes ?: 45).toString()) }
    var nextRevisionDay by remember(existing?.id) { mutableStateOf(existing?.nextRevisionEpochDay) }
    var linkedExamId by remember(existing?.id) { mutableStateOf(existing?.linkedExamId) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var showRevisionPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = if (existing == null) "Add Topic" else "Edit Topic",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Topic Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("topic_title_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = moduleName,
                onValueChange = { moduleName = it },
                label = { Text("Module / Unit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("topic_module_input"),
            )
            if (existingModules.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    existingModules.forEach { mod ->
                        ScholarFilterPill(
                            label = mod,
                            selected = moduleName == mod,
                            onClick = { moduleName = mod },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = minutesText,
                onValueChange = { minutesText = it.filter(Char::isDigit) },
                label = { Text("Estimated study minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))
            TaskEditorCard(palette = palette) {
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.Schedule,
                    iconTint = MaterialTheme.colorScheme.primary,
                    label = "Next revision date",
                    value = nextRevisionDay?.let { formatEpochDayFull(it) } ?: "None",
                    onClick = { showRevisionPicker = true },
                    palette = palette,
                )
            }

            if (exams.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                TaskEditorSectionLabel(text = "Linked Exam", palette = palette)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScholarFilterPill(
                        label = "None",
                        selected = linkedExamId == null,
                        onClick = { linkedExamId = null },
                    )
                    exams.forEach { exam ->
                        ScholarFilterPill(
                            label = exam.title,
                            selected = linkedExamId == exam.id,
                            onClick = { linkedExamId = exam.id },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Study notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(18.dp))
            GlassButton(
                text = if (existing == null) "Add Topic" else "Save Topic",
                onClick = {
                    onSave(
                        moduleName,
                        title,
                        minutesText.toIntOrNull() ?: 45,
                        nextRevisionDay,
                        linkedExamId,
                        notes,
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("save_topic_button"),
            )

            if (existing != null && onDelete != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = semantic.critical, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Topic", color = semantic.critical, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    if (showRevisionPicker) {
        TaskEditorDatePickerDialog(
            initialEpochDay = nextRevisionDay ?: LocalDate.now().plusDays(2).toEpochDay(),
            onSelectDate = { nextRevisionDay = it },
            onDismiss = { showRevisionPicker = false },
            palette = palette,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAddTopicsSheet(
    existingModules: List<String>,
    onAddTopics: (moduleName: String, rawText: String, defaultMinutes: Int) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var moduleName by remember { mutableStateOf(existingModules.firstOrNull().orEmpty()) }
    var rawText by remember { mutableStateOf("") }
    var defaultMinutesText by remember { mutableStateOf("45") }
    val parsed = remember(rawText) { CourseStudyIntelligence.parseBulkTopicLines(rawText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = "Bulk Add Topics",
                subtitle = "Paste one syllabus topic per line",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = moduleName,
                onValueChange = { moduleName = it },
                label = { Text("Module / Unit") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("bulk_topic_module_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text("Topics (one per line)") },
                placeholder = { Text("Paging & TLB\nPage Replacement\nThrashing") },
                minLines = 5,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth().testTag("bulk_topic_lines_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = defaultMinutesText,
                onValueChange = { defaultMinutesText = it.filter(Char::isDigit) },
                label = { Text("Default est. minutes per topic") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (parsed.isEmpty()) "No topics detected yet." else "${parsed.size} ${if (parsed.size == 1) "topic" else "topics"} ready to add",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryValueText,
            )

            Spacer(modifier = Modifier.height(16.dp))
            GlassButton(
                text = if (parsed.isEmpty()) "Add Topics" else "Add ${parsed.size} ${if (parsed.size == 1) "Topic" else "Topics"}",
                onClick = {
                    onAddTopics(moduleName, rawText, defaultMinutesText.toIntOrNull() ?: 45)
                    onDismiss()
                },
                enabled = parsed.isNotEmpty(),
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("bulk_add_topics_confirm"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentEditorSheet(
    courseId: Long,
    existing: AssessmentItemEntity?,
    otherConfiguredWeightPercent: Float = 0f,
    onSave: (AssessmentItemEntity) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: AssessmentCategory.ASSIGNMENT) }
    var weightText by remember(existing?.id) {
        mutableStateOf((existing?.weightPercent ?: 20f).let { if (it % 1f == 0f) it.toInt().toString() else it.toString() })
    }
    var maxText by remember(existing?.id) {
        mutableStateOf((existing?.maxScore ?: 100f).let { if (it % 1f == 0f) it.toInt().toString() else it.toString() })
    }
    var earnedText by remember(existing?.id) {
        mutableStateOf(existing?.earnedScore?.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() } ?: "")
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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = if (existing == null) "Add Assessment" else "Edit Assessment",
                subtitle = "Leave earned blank if ungraded (never counted as 0)",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Assessment Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("assessment_title_input"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            TaskEditorSectionLabel(text = "Category", palette = palette)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssessmentCategory.entries.forEach { cat ->
                    ScholarFilterPill(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val parsedWeight = (weightText.toFloatOrNull() ?: 0f).coerceAtLeast(0f)
            val projectedTotal = otherConfiguredWeightPercent + parsedWeight
            val remainingAllowed = (100f - otherConfiguredWeightPercent).coerceAtLeast(0f)
            val isIncreasingOverLimit = projectedTotal > 100.1f && (existing == null || parsedWeight > existing.weightPercent + 0.01f)
            OutlinedTextField(
                value = weightText,
                onValueChange = { s -> weightText = s.filter { it.isDigit() || it == '.' } },
                label = { Text("Weight (%)") },
                isError = projectedTotal > 100.1f,
                supportingText = {
                    val fmt: (Float) -> String = { if (it % 1f == 0f) it.toInt().toString() else String.format("%.1f", it) }
                    if (projectedTotal > 100.1f) {
                        Text(
                            text = "Course total would be ${fmt(projectedTotal)}% (exceeds 100%). Remaining: ${fmt(remainingAllowed)}%.",
                            color = semantic.critical,
                        )
                    } else {
                        Text(
                            text = "Course total: ${fmt(projectedTotal)}% (${fmt((100f - projectedTotal).coerceAtLeast(0f))}% unconfigured)",
                            color = palette.secondaryValueText,
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("assessment_weight_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = earnedText,
                    onValueChange = { s -> earnedText = s.filter { it.isDigit() || it == '.' } },
                    label = { Text("Earned (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { s -> maxText = s.filter { it.isDigit() || it == '.' } },
                    label = { Text("Max Score") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            GlassButton(
                text = if (existing == null) "Add Assessment" else "Save Changes",
                onClick = {
                    val earned = earnedText.toFloatOrNull()
                    val max = (maxText.toFloatOrNull() ?: 100f).coerceAtLeast(1f)
                    val weight = (weightText.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
                    onSave(
                        (existing ?: AssessmentItemEntity(courseId = courseId, title = "", weightPercent = weight)).copy(
                            title = title.trim(),
                            category = category,
                            weightPercent = weight,
                            maxScore = max,
                            earnedScore = earned,
                            isCompleted = earned != null,
                        ),
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && !isIncreasingOverLimit,
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("save_assessment_button"),
            )

            if (existing != null && onDelete != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = semantic.critical, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Assessment", color = semantic.critical, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkExamScoreSheet(
    unlinkedExams: List<ExamEntity>,
    onLinkExam: (ExamEntity) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = "Link Exam to Grades",
                subtitle = "Import existing exam records without duplicate entry",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))
            TaskEditorCard(palette = palette) {
                unlinkedExams.forEachIndexed { idx, exam ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clickable {
                                onLinkExam(exam)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val scoreText = exam.earnedScore?.let { "${it.toInt()}/${exam.maxScore.toInt()}" } ?: "Ungraded"
                            Text(
                                text = "${exam.examType.label} · ${exam.weightPercent.toInt()}% weight · $scoreText",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryValueText,
                            )
                        }
                    }
                    if (idx < unlinkedExams.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 48.dp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyllabusMasteryBreakdownSheet(
    topics: List<SyllabusTopicEntity>,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val coveragePct = remember(topics) { CourseStudyIntelligence.calculateOverallCoveragePercent(topics) }
    val masteryPct = remember(topics) { CourseStudyIntelligence.calculateOverallMasteryPercent(topics) }
    val coveredCount = remember(topics) { topics.count { it.isCompleted } }
    val moduleGroups = remember(topics, todayEpoch) {
        CourseStudyIntelligence.groupSyllabusByModule(topics, todayEpoch)
    }
    val totalEstMins = remember(topics) { topics.sumOf { it.estimatedMinutes } }
    val totalActualMins = remember(topics) { topics.sumOf { it.actualMinutesStudied } }
    val overdueCount = remember(topics, todayEpoch) {
        topics.count { CourseStudyIntelligence.isOverdueRevision(it, todayEpoch) }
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            CourseSheetHeader(
                title = "Syllabus Progress",
                subtitle = "${topics.size} ${if (topics.size == 1) "topic" else "topics"} · Detailed mastery breakdown",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))

            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProgressStatCell("Coverage", "$coveragePct% ($coveredCount/${topics.size})", MaterialTheme.colorScheme.primary)
                    ProgressStatCell("Mastery", "$masteryPct%", semantic.success)
                    ProgressStatCell("Overdue", "$overdueCount", if (overdueCount > 0) semantic.warning else palette.secondaryValueText)
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Study time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.primaryText,
                    )
                    Text(
                        text = "Est ${totalEstMins}m · Actual ${totalActualMins}m",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.secondaryValueText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TaskEditorSectionLabel(text = "Mastery Distribution", palette = palette)
            TaskEditorCard(palette = palette) {
                MasteryLevel.entries.forEachIndexed { idx, level ->
                    val count = topics.count { it.masteryLevel == level }
                    val fraction = if (topics.isEmpty()) 0f else count.toFloat() / topics.size.toFloat()
                    val levelColor = masterySemanticColor(level)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = level.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = levelColor,
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.secondaryValueText,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(semantic.divider.copy(alpha = 0.5f)),
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(levelColor),
                                )
                            }
                        }
                    }
                    if (idx < MasteryLevel.entries.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                    }
                }
            }

            if (moduleGroups.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                TaskEditorSectionLabel(text = "By Module", palette = palette)
                TaskEditorCard(palette = palette) {
                    moduleGroups.forEachIndexed { idx, group ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = group.moduleName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Covered ${group.coveredCount}/${group.totalCount} (${group.coveragePercent}%) · Mastery ${group.masteryPercent}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = palette.secondaryValueText,
                            )
                        }
                        if (idx < moduleGroups.lastIndex) {
                            TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressStatCell(
    label: String,
    value: String,
    color: Color,
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalScholarColors.current.secondaryText,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailSheet(
    topic: SyllabusTopicEntity,
    linkedExam: ExamEntity?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpenMasterySelector: () -> Unit,
    onToggleCompleted: () -> Unit,
    onStartFocus: () -> Unit,
    onScheduleRevision: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val levelColor = masterySemanticColor(topic.masteryLevel)
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val isOverdue = remember(topic, todayEpoch) { CourseStudyIntelligence.isOverdueRevision(topic, todayEpoch) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = topic.title,
                subtitle = topic.moduleName,
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    text = "Start Focus",
                    onClick = {
                        onDismiss()
                        onStartFocus()
                    },
                    style = GlassButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("topic_detail_start_focus"),
                )
                GlassButton(
                    text = "Schedule Revision",
                    onClick = {
                        onDismiss()
                        onScheduleRevision()
                    },
                    style = GlassButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f).testTag("topic_detail_schedule_revision"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onOpenMasterySelector() }
                        .testTag("topic_detail_mastery_row")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Mastery", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp), color = palette.primaryText)
                    Text(
                        text = topic.masteryLevel.label,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = levelColor,
                    )
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Covered", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp), color = palette.primaryText)
                    Switch(checked = topic.isCompleted, onCheckedChange = { onToggleCompleted() })
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = "Estimated duration",
                    value = "${topic.estimatedMinutes} min",
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = "Actual studied",
                    value = if (topic.actualMinutesStudied > 0) "${topic.actualMinutesStudied} min" else "Not logged",
                    palette = palette,
                )
                topic.lastStudiedEpochDay?.let { lastDay ->
                    TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                    DetailInfoRow(
                        label = "Last studied",
                        value = formatEpochDayFull(lastDay),
                        palette = palette,
                    )
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = "Next revision",
                    value = topic.nextRevisionEpochDay?.let { formatEpochDayFull(it) } ?: "Not scheduled",
                    valueColor = if (isOverdue) semantic.warning else palette.secondaryValueText,
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = "Linked exam",
                    value = linkedExam?.title ?: "None",
                    palette = palette,
                )
            }

            if (topic.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                TaskEditorSectionLabel(text = "Notes", palette = palette)
                TaskEditorCard(palette = palette) {
                    Text(
                        text = topic.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.primaryText,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TaskEditorCard(palette = palette) {
                DetailActionRow("Edit Topic", palette.primaryText) {
                    onDismiss()
                    onEdit()
                }
                if (canMoveUp) {
                    TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                    DetailActionRow("Move Up", palette.primaryText) {
                        onMoveUp()
                        onDismiss()
                    }
                }
                if (canMoveDown) {
                    TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                    DetailActionRow("Move Down", palette.primaryText) {
                        onMoveDown()
                        onDismiss()
                    }
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailActionRow("Delete Topic", semantic.critical) {
                    onDismiss()
                    onDelete()
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    palette: TaskEditorPalette,
    valueColor: Color = palette.secondaryValueText,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
            color = palette.primaryText,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailActionRow(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
            color = color,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddModuleSheet(
    onAddModule: (moduleName: String, firstTopicTitle: String) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var moduleName by remember { mutableStateOf("") }
    var firstTopic by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
        ) {
            CourseSheetHeader(
                title = "Add Module",
                subtitle = "Create a new module with its first topic",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = moduleName,
                onValueChange = { moduleName = it },
                label = { Text("Module Name") },
                placeholder = { Text("e.g. Module 4 · Trees & Heaps") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_module_name_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = firstTopic,
                onValueChange = { firstTopic = it },
                label = { Text("First Topic") },
                placeholder = { Text("e.g. Binary Heaps & Priority Queues") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_module_first_topic_input"),
            )
            Spacer(modifier = Modifier.height(18.dp))
            GlassButton(
                text = "Add Module",
                onClick = {
                    onAddModule(moduleName.trim(), firstTopic.trim())
                    onDismiss()
                },
                enabled = moduleName.isNotBlank() && firstTopic.isNotBlank(),
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("add_module_confirm_button"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentBreakdownSheet(
    assessments: List<AssessmentItemEntity>,
    gradeSummary: com.example.domain.CourseGradeSummary,
    gradingScale: com.example.data.preferences.GradingScale,
    onEditAssessment: (AssessmentItemEntity) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val duplicateIds = remember(assessments) {
        com.example.domain.GradeCalculator.findLikelyDuplicateAssessmentIds(assessments)
    }
    val fmt: (Float) -> String = { if (it % 1f == 0f) it.toInt().toString() else String.format("%.1f", it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            CourseSheetHeader(
                title = "Assessment Breakdown",
                subtitle = "${assessments.size} ${if (assessments.size == 1) "assessment" else "assessments"} · Weight & grading details",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(12.dp))

            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProgressStatCell("Graded", "${fmt(gradeSummary.gradedWeightPercent)}%", semantic.success)
                    ProgressStatCell("Pending", "${fmt(gradeSummary.pendingWeightPercent)}%", MaterialTheme.colorScheme.primary)
                    ProgressStatCell(
                        "Unconfigured",
                        "${fmt(gradeSummary.unconfiguredWeightPercent)}%",
                        if (gradeSummary.isWeightOverLimit) semantic.critical else palette.secondaryValueText,
                    )
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = "Total configured",
                    value = "${fmt(gradeSummary.totalDefinedWeightPercent)}%",
                    valueColor = when {
                        gradeSummary.isWeightOverLimit -> semantic.critical
                        !gradeSummary.isWeightComplete -> semantic.warning
                        else -> semantic.success
                    },
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                val projectionValue = when {
                    gradeSummary.isWeightOverLimit -> "Invalid weights (>100%)"
                    gradeSummary.currentAveragePercent == null -> "No graded work"
                    gradeSummary.isWeightComplete && gradeSummary.pendingWeightPercent <= 0.05f ->
                        "${String.format("%.1f%%", gradeSummary.currentAveragePercent)} (Final)"
                    else -> "${String.format("%.1f%%", gradeSummary.currentAveragePercent)} (Partial)"
                }
                DetailInfoRow(
                    label = "Course projection",
                    value = projectionValue,
                    valueColor = if (gradeSummary.isWeightOverLimit) semantic.critical else palette.secondaryValueText,
                    palette = palette,
                )
                val scaleLabel = when (gradingScale) {
                    com.example.data.preferences.GradingScale.GPA_4_0 -> "Course grade point (4.0)"
                    com.example.data.preferences.GradingScale.CGPA_10_0 -> "Course grade point (10.0)"
                    com.example.data.preferences.GradingScale.PERCENTAGE -> "Course percentage"
                }
                val scaleValue = when {
                    gradeSummary.currentAveragePercent == null -> "—"
                    gradingScale == com.example.data.preferences.GradingScale.GPA_4_0 ->
                        String.format("%.2f (%s)", gradeSummary.gpa4Point ?: 0f, gradeSummary.letterGrade)
                    gradingScale == com.example.data.preferences.GradingScale.CGPA_10_0 ->
                        String.format("%.2f (%s)", gradeSummary.cgpa10Point ?: 0f, gradeSummary.letterGrade)
                    else -> String.format("%.1f%% (%s)", gradeSummary.currentAveragePercent, gradeSummary.letterGrade)
                }
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                DetailInfoRow(
                    label = scaleLabel,
                    value = scaleValue,
                    palette = palette,
                )
            }

            if (gradeSummary.isWeightOverLimit || duplicateIds.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                TaskEditorSectionLabel(text = "Fix Weights", palette = palette)
                TaskEditorCard(palette = palette) {
                    val overMsg = if (gradeSummary.isWeightOverLimit) {
                        val extra = gradeSummary.totalDefinedWeightPercent - 100f
                        "Total weight is ${fmt(gradeSummary.totalDefinedWeightPercent)}% (+${fmt(extra)}% over 100%). Tap any assessment below to adjust or remove duplicates."
                    } else {
                        "Possible duplicate exam-linked assessment detected."
                    }
                    Text(
                        text = overMsg,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = semantic.critical,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                    assessments.forEach { item ->
                        val isDuplicate = item.id in duplicateIds
                        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable {
                                    onDismiss()
                                    onEditAssessment(item)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isDuplicate) "${item.category.label} · ${fmt(item.weightPercent)}% · Possible duplicate" else "${item.category.label} · ${fmt(item.weightPercent)}%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = if (isDuplicate) semantic.critical else palette.secondaryValueText,
                                )
                            }
                            if (isDuplicate) {
                                TextButton(
                                    onClick = { onDeleteAssessment(item.id) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("remove_duplicate_assessment_${item.id}"),
                                ) {
                                    Text("Remove", color = semantic.critical, fontWeight = FontWeight.Medium)
                                }
                            } else {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetGradeCalculatorSheet(
    assessments: List<AssessmentItemEntity>,
    onOpenBreakdown: () -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette = rememberTaskEditorPalette(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    var targetPercent by remember { mutableStateOf(85f) }
    val targetEval = remember(assessments, targetPercent) {
        com.example.domain.GradeCalculator.evaluateTargetScore(assessments, targetPercent)
    }
    val fmt: (Float) -> String = { if (it % 1f == 0f) it.toInt().toString() else String.format("%.1f", it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            CourseSheetHeader(
                title = "Target Grade Calculator",
                subtitle = "Required average on remaining weight",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(modifier = Modifier.height(14.dp))

            TaskEditorCard(palette = palette) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Target course grade",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.primaryText,
                        )
                        Text(
                            text = "${targetPercent.toInt()}% (${com.example.domain.GradeCalculator.percentToLetter(targetPercent)})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { targetPercent = (targetPercent - 5f).coerceIn(40f, 100f) },
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.neutralControlSurface,
                            modifier = Modifier.size(48.dp).testTag("target_grade_minus_5"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("−5", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.primaryText)
                            }
                        }
                        androidx.compose.material3.Slider(
                            value = targetPercent,
                            onValueChange = { targetPercent = kotlin.math.round(it) },
                            valueRange = 40f..100f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = semantic.divider,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = { targetPercent = (targetPercent + 5f).coerceIn(40f, 100f) },
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.neutralControlSurface,
                            modifier = Modifier.size(48.dp).testTag("target_grade_plus_5"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+5", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.primaryText)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val (evalText, evalColor) = when (targetEval.status) {
                        com.example.domain.TargetScoreStatus.ACHIEVABLE -> {
                            val req = targetEval.requiredPercent ?: 0f
                            "Need ${String.format("%.1f%%", req)} across the remaining ${fmt(targetEval.remainingWeightPercent)}% weight." to MaterialTheme.colorScheme.primary
                        }
                        com.example.domain.TargetScoreStatus.ALREADY_SECURED -> {
                            "Already secured — even 0% on the remaining ${fmt(targetEval.remainingWeightPercent)}% keeps you at ${targetPercent.toInt()}%." to semantic.success
                        }
                        com.example.domain.TargetScoreStatus.IMPOSSIBLE -> {
                            val req = targetEval.requiredPercent ?: 0f
                            "Not reachable — would need ${String.format("%.1f%%", req)} on the remaining ${fmt(targetEval.remainingWeightPercent)}% weight." to semantic.critical
                        }
                        com.example.domain.TargetScoreStatus.NO_REMAINING_WEIGHT -> {
                            "No remaining ungraded weight left to adjust your final score." to palette.secondaryValueText
                        }
                        com.example.domain.TargetScoreStatus.INVALID_WEIGHTS -> {
                            "Assessment weights exceed 100%. Fix weights in Assessment Breakdown before calculating." to semantic.critical
                        }
                    }
                    Text(
                        text = evalText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                        color = evalColor,
                        modifier = Modifier.testTag("target_grade_result"),
                    )
                    if (targetEval.status == com.example.domain.TargetScoreStatus.INVALID_WEIGHTS) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenBreakdown()
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Open Assessment Breakdown", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                        }
                    } else if (targetEval.isIncompleteScope && targetEval.status != com.example.domain.TargetScoreStatus.NO_REMAINING_WEIGHT) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Calculated against a 100% course total because weights are below 100%.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryValueText,
                        )
                    }
                }
            }
        }
    }
}

