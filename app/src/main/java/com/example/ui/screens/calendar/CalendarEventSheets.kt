package com.example.ui.screens.calendar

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.formatEpochDayFull
import com.example.domain.formatMinuteOfDay
import com.example.domain.formatTimeRange
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorPropertyRow
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.TaskEditorTimePickerDialog
import com.example.ui.components.rememberTaskEditorPalette
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassOccurrenceSheet(
    course: CourseEntity,
    slot: ClassSlotEntity,
    dateEpochDay: Long,
    currentStatus: AttendanceStatus?,
    onSelectAttendance: (AttendanceStatus) -> Unit,
    onRescheduleSlot: (newStartMinute: Int) -> Unit,
    onOpenCourse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val palette = rememberTaskEditorPalette()
    val courseColor = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark)
    var showTimePicker by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(courseColor),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${course.code} · ${slot.sessionType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = courseColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.primaryText,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close class details",
                        tint = palette.secondaryValueText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = buildString {
                    append(formatEpochDayFull(dateEpochDay))
                    append(" · ")
                    append(formatTimeRange(slot.startMinuteOfDay, slot.endMinuteOfDay))
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryValueText,
                modifier = Modifier.padding(start = 16.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "ATTENDANCE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryValueText,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )

            TaskEditorCard(palette = palette) {
                val options = listOf(
                    Triple(AttendanceStatus.PRESENT, "Present", semantic.success),
                    Triple(AttendanceStatus.ABSENT, "Absent", semantic.critical),
                    Triple(AttendanceStatus.EXCUSED, "Excused", semantic.warning),
                    Triple(AttendanceStatus.CANCELLED, "Cancelled", palette.secondaryValueText),
                )
                options.forEachIndexed { idx, (status, label, tint) ->
                    val selected = currentStatus == status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable {
                                onSelectAttendance(status)
                                onDismiss()
                            }
                            .testTag("calendar_attendance_${status.name.lowercase()}")
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(tint),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (selected) tint else palette.primaryText,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (idx < options.lastIndex) {
                        TaskEditorRowDivider(palette = palette, startIndent = 38.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            TaskEditorCard(palette = palette) {
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.Schedule,
                    iconTint = MaterialTheme.colorScheme.primary,
                    label = "Reschedule class time",
                    value = formatMinuteOfDay(slot.startMinuteOfDay),
                    onClick = { showTimePicker = true },
                    palette = palette,
                    testTag = "calendar_class_reschedule_row",
                )
                TaskEditorRowDivider(palette = palette)
                TaskEditorPropertyRow(
                    icon = Icons.Rounded.OpenInNew,
                    iconTint = courseColor,
                    label = "Open course",
                    value = course.code,
                    onClick = {
                        onDismiss()
                        onOpenCourse()
                    },
                    palette = palette,
                    testTag = "calendar_class_open_course_row",
                )
            }
        }
    }

    if (showTimePicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = slot.startMinuteOfDay,
            onSelectMinute = { minute ->
                if (minute != null) {
                    onRescheduleSlot(minute)
                    onDismiss()
                }
            },
            onDismiss = { showTimePicker = false },
            palette = palette,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamOccurrenceSheet(
    course: CourseEntity?,
    exam: ExamEntity,
    onOpenCourse: ((Long) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val palette = rememberTaskEditorPalette()
    val accentColor = course?.let { CourseColor.fromKey(it.colorKey).resolve(semantic.isDark) } ?: semantic.warning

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(semantic.warning),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${course?.code ?: "Exam"} · ${exam.examType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.warning,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.primaryText,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close exam details",
                        tint = palette.secondaryValueText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            TaskEditorCard(palette = palette) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${formatEpochDayFull(exam.dateEpochDay)} · ${formatTimeRange(exam.startMinuteOfDay, exam.startMinuteOfDay + exam.durationMinutes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.primaryText,
                    )
                    if (exam.location.isNotBlank()) {
                        Text(
                            text = "Location: ${exam.location}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryValueText,
                        )
                    }
                    Text(
                        text = "Weight: ${exam.weightPercent.toInt()}% · Max score: ${exam.maxScore.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryValueText,
                    )
                    if (exam.syllabusScope.isNotBlank()) {
                        Text(
                            text = "Scope: ${exam.syllabusScope}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryValueText,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semantic.warningContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = semantic.warning,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Exam deadlines are locked on the calendar to prevent accidental rescheduling.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primaryText,
                    )
                }
            }

            if (course != null && onOpenCourse != null) {
                Spacer(modifier = Modifier.height(14.dp))
                TaskEditorCard(palette = palette) {
                    TaskEditorPropertyRow(
                        icon = Icons.Rounded.OpenInNew,
                        iconTint = accentColor,
                        label = "Open course",
                        value = course.code,
                        onClick = {
                            onDismiss()
                            onOpenCourse(course.id)
                        },
                        palette = palette,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleTaskQuickSheet(
    item: TaskWithSubtasks,
    targetEpochDay: Long,
    onSchedule: (epochDay: Long, minuteOfDay: Int?) -> Unit,
    onOpenDetail: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = rememberTaskEditorPalette()
    val accent = MaterialTheme.colorScheme.primary
    var showTimePicker by remember { mutableStateOf(false) }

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
            Text(
                text = "Schedule Task",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = palette.primaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryValueText,
            )
            Spacer(modifier = Modifier.height(16.dp))

            TaskEditorCard(palette = palette) {
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.Schedule,
                    iconTint = accent,
                    label = "Schedule as all-day",
                    value = formatEpochDayFull(targetEpochDay),
                    onClick = {
                        onSchedule(targetEpochDay, null)
                        onDismiss()
                    },
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette)
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.Schedule,
                    iconTint = accent,
                    label = "Pick a time slot",
                    value = formatEpochDayFull(targetEpochDay),
                    onClick = { showTimePicker = true },
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette)
                TaskEditorPropertyRow(
                    icon = Icons.Rounded.OpenInNew,
                    iconTint = palette.secondaryValueText,
                    label = "Edit task details",
                    value = "",
                    onClick = {
                        onDismiss()
                        onOpenDetail()
                    },
                    palette = palette,
                )
            }
        }
    }

    if (showTimePicker) {
        TaskEditorTimePickerDialog(
            initialMinuteOfDay = item.task.dueMinuteOfDay ?: (10 * 60),
            onSelectMinute = { minute ->
                onSchedule(targetEpochDay, minute)
                onDismiss()
            },
            onDismiss = { showTimePicker = false },
            palette = palette,
        )
    }
}

fun attendanceShortLabel(status: AttendanceStatus): String = when (status) {
    AttendanceStatus.PRESENT -> "Present"
    AttendanceStatus.ABSENT -> "Absent"
    AttendanceStatus.EXCUSED -> "Excused"
    AttendanceStatus.CANCELLED -> "Cancelled"
}

@Composable
fun attendanceStatusColor(status: AttendanceStatus): Color {
    val semantic = LocalScholarColors.current
    return when (status) {
        AttendanceStatus.PRESENT -> semantic.success
        AttendanceStatus.ABSENT -> semantic.critical
        AttendanceStatus.EXCUSED -> semantic.warning
        AttendanceStatus.CANCELLED -> semantic.tertiaryText
    }
}
