package com.example.ui.screens.exams

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.ScholarProgressBar
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.MasteryLevel
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.domain.formatEpochDayFull
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.ExamCardModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDetailSheet(
    model: ExamCardModel,
    isPast: Boolean,
    onGenerateStudyPlan: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainer = if (semantic.isDark) AmoledSurface else MaterialTheme.colorScheme.surface
    val primaryText = if (semantic.isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val dividerColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.7f)
    val progressTrack = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.68f)
    val neutralProgress = if (semantic.isDark) Color(0xFFAEAEB2) else Color(0xFF636366)

    val r = model.readiness
    val exam = model.exam
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = sheetContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .testTag("exam_detail_sheet"),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            model.course?.code?.let { append(it).append(" · ") }
                            append(exam.examType.label)
                            if (exam.weightPercent > 0f) {
                                val wt = if (exam.weightPercent % 1f == 0f) exam.weightPercent.toInt().toString() else String.format("%.1f", exam.weightPercent)
                                append(" · $wt%")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.secondaryText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = primaryText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(formatEpochDayFull(exam.dateEpochDay))
                            append(" · ")
                            append(formatMinuteOfDay(exam.startMinuteOfDay))
                            if (exam.durationMinutes > 0) append(" (${exam.durationMinutes} min)")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                    if (exam.location.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = exam.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.secondaryText,
                        )
                    }
                }
            }

            if (!isPast) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Preparation & Focus statistics (moved inside Exam Details)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ExamDetailStat("Readiness", "${r.readinessPercent}%", primaryText)
                    ExamDetailStat("Syllabus", "${r.syllabusProgressPercent}%", primaryText)
                    ExamDetailStat("Tasks", "${r.revisionTasksDone}/${r.revisionTasksTotal}", primaryText)
                    ExamDetailStat("Focus", "${r.focusedMinutesLogged}m", primaryText)
                }

                Spacer(modifier = Modifier.height(12.dp))
                ScholarProgressBar(
                    progress = (r.syllabusProgressPercent / 100f).coerceIn(0f, 1f),
                    height = 5.dp,
                    progressColor = neutralProgress,
                    trackColor = progressTrack,
                )
            }

            // Syllabus Scope & Topics
            if (exam.syllabusScope.isNotBlank() || model.courseTopics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Syllabus",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryText,
                )
                if (exam.syllabusScope.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = exam.syllabusScope,
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                }
                if (model.courseTopics.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    model.courseTopics.forEach { topic ->
                        val masteryLabel = when (topic.masteryLevel) {
                            MasteryLevel.NOT_STARTED -> "Not Started"
                            MasteryLevel.LEARNING -> "Learning"
                            MasteryLevel.FAMILIAR -> "Familiar"
                            MasteryLevel.NEEDS_REVIEW -> "Needs Review"
                            MasteryLevel.MASTERED -> "Mastered"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = primaryText,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = masteryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.secondaryText,
                            )
                        }
                    }
                }
            }

            // Preparation Tasks
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Preparation Tasks",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = primaryText,
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (model.examTasks.isEmpty()) {
                Text(
                    text = "No preparation tasks linked yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.secondaryText,
                )
            } else {
                model.examTasks.forEach { task ->
                    val isDone = task.status == TaskStatus.DONE
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isDone) semantic.tertiaryText else semantic.secondaryText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (isDone) TextDecoration.LineThrough else null,
                            ),
                            color = if (isDone) semantic.secondaryText else primaryText,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        task.dueDateEpochDay?.let { due ->
                            Text(
                                text = formatEpochDayRelative(due),
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.secondaryText,
                            )
                        }
                    }
                }
            }

            // Actions (Study Plan Generation, Edit, Delete)
            Spacer(modifier = Modifier.height(24.dp))
            if (!isPast) {
                GlassButton(
                    text = "Generate Study Plan",
                    onClick = onGenerateStudyPlan,
                    style = GlassButtonStyle.PRIMARY,
                    leadingIcon = Icons.Outlined.AutoFixHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_study_plan_${exam.id}"),
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_exam_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit", color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("delete_exam_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = semantic.critical,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete", color = semantic.critical)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = sheetContainer,
            title = { Text("Delete Exam?", color = primaryText) },
            text = {
                Text(
                    "Remove \"${exam.title}\" from your schedule?",
                    color = semantic.secondaryText,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                ) {
                    Text("Delete", color = semantic.critical, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ExamDetailStat(
    label: String,
    value: String,
    valueColor: Color,
) {
    val semantic = LocalScholarColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = valueColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = semantic.secondaryText,
        )
    }
}

@Composable
fun StudyPlanPreviewDialog(
    model: ExamCardModel,
    tasks: List<TaskEntity>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val container = if (semantic.isDark) AmoledSurface else MaterialTheme.colorScheme.surface
    val primaryText = if (semantic.isDark) Color.White else MaterialTheme.colorScheme.onSurface

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = container,
        title = { Text("Study Plan for ${model.exam.title}", color = primaryText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Schedule ${tasks.size} balanced revision task${if (tasks.size == 1) "" else "s"} before ${formatEpochDayFull(model.exam.dateEpochDay)}:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryText,
                )
                tasks.take(5).forEach { t ->
                    Text(
                        "• ${t.title} (${t.dueDateEpochDay?.let { formatEpochDayRelative(it) } ?: "Soon"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText,
                    )
                }
                if (tasks.size > 5) {
                    Text(
                        "…and ${tasks.size - 5} more",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Schedule Tasks") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
