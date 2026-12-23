package com.example.ui.screens.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.ScholarProgressBar
import com.example.data.local.ExamEntity
import com.example.data.local.TaskEntity
import com.example.domain.formatMinuteOfDay
import com.example.ui.components.NeedsAttentionSection
import com.example.ui.components.ScholarEmptyState
import com.example.ui.theme.AmoledBackground
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.ExamCardModel
import com.example.ui.viewmodel.ExamsUiState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ExamsScreen(
    state: ExamsUiState,
    onSaveExam: (ExamEntity) -> Unit,
    onDeleteExam: (Long) -> Unit,
    onPreviewStudyPlan: (ExamCardModel) -> List<TaskEntity>,
    onCommitStudyPlan: (List<TaskEntity>) -> Unit,
    initialExamId: Long? = null,
    onInitialExamConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val screenBackground = if (semantic.isDark) AmoledBackground else MaterialTheme.colorScheme.background
    val primaryText = if (semantic.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val dividerColor = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.7f)

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var selectedExamModel by remember { mutableStateOf<Pair<ExamCardModel, Boolean>?>(null) }
    var studyPlanPreview by remember { mutableStateOf<Pair<ExamCardModel, List<TaskEntity>>?>(null) }
    var showCompleted by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(initialExamId, state.upcomingExams, state.pastExams) {
        val targetId = initialExamId ?: return@LaunchedEffect
        val upcomingMatch = state.upcomingExams.firstOrNull { it.exam.id == targetId }
        val pastMatch = state.pastExams.firstOrNull { it.exam.id == targetId }
        when {
            upcomingMatch != null -> {
                selectedExamModel = upcomingMatch to false
                onInitialExamConsumed()
            }
            pastMatch != null -> {
                selectedExamModel = pastMatch to true
                onInitialExamConsumed()
            }
        }
    }

    // Keep detail sheet reactive when DB state changes
    val activeDetail = selectedExamModel?.let { (initial, isPast) ->
        val updated = (state.upcomingExams + state.pastExams).firstOrNull { it.exam.id == initial.exam.id }
        updated?.let { it to (it.readiness.daysRemaining < 0 || isPast) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(screenBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("exams_list"),
            // Generous bottom inset prevents overlap with the floating bottom navigation capsule
            contentPadding = PaddingValues(top = 66.dp, bottom = 136.dp),
        ) {
            // Clean minimal header: "Exams" title + single small "+" action
            item(key = "exams_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Exams",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = primaryText,
                    )
                    IconButton(
                        onClick = {
                            editingExam = null
                            showEditorSheet = true
                        },
                        enabled = state.courses.isNotEmpty(),
                        modifier = Modifier.testTag("add_exam_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add exam",
                            tint = if (state.courses.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                semantic.tertiaryText
                            },
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            // Single "Needs attention" section — completely hidden when no genuine critical issues exist
            if (state.criticalAlerts.isNotEmpty()) {
                item(key = "exams_needs_attention") {
                    NeedsAttentionSection(
                        alerts = state.criticalAlerts,
                        onAlertClick = { alert ->
                            val target = state.upcomingExams.firstOrNull { it.exam.id == alert.examId }
                            if (target != null) {
                                selectedExamModel = target to false
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            if (state.upcomingExams.isEmpty() && state.pastExams.isEmpty()) {
                item(key = "exams_empty") {
                    ScholarEmptyState(
                        icon = Icons.Outlined.Quiz,
                        title = "No exams scheduled",
                        subtitle = if (state.courses.isEmpty()) {
                            "Add a course first, then tap + to schedule exams."
                        } else {
                            "Tap + to add your first exam."
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    )
                }
            } else {
                if (state.upcomingExams.isNotEmpty()) {
                    item(key = "exams_top_divider") {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                    }
                    itemsIndexed(
                        items = state.upcomingExams,
                        key = { _, it -> it.exam.id },
                    ) { index, model ->
                        ExamChronologicalRow(
                            model = model,
                            isPast = false,
                            primaryText = primaryText,
                            onClick = { selectedExamModel = model to false },
                        )
                        if (index < state.upcomingExams.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp),
                                thickness = 0.6.dp,
                                color = dividerColor,
                            )
                        } else {
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                        }
                    }
                }

                // Completed exams inside a collapsible section
                if (state.pastExams.isNotEmpty()) {
                    item(key = "completed_exams_header") {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showCompleted = !showCompleted }
                                .testTag("completed_exams_toggle")
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Completed (${state.pastExams.size})",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = semantic.secondaryText,
                            )
                            Icon(
                                imageVector = if (showCompleted) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showCompleted) "Collapse completed exams" else "Expand completed exams",
                                tint = semantic.secondaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (showCompleted) {
                        item(key = "completed_top_divider") {
                            HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                        }
                        itemsIndexed(
                            items = state.pastExams,
                            key = { _, it -> "past_${it.exam.id}" },
                        ) { index, model ->
                            ExamChronologicalRow(
                                model = model,
                                isPast = true,
                                primaryText = primaryText,
                                onClick = { selectedExamModel = model to true },
                            )
                            if (index < state.pastExams.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp),
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                )
                            } else {
                                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                            }
                        }
                    }
                }
            }
        }
    }

    // Exam Details bottom sheet (holds study plan generation, syllabus details, tasks, focus stats, edit, delete)
    activeDetail?.let { (model, isPast) ->
        ExamDetailSheet(
            model = model,
            isPast = isPast,
            onGenerateStudyPlan = {
                selectedExamModel = null
                studyPlanPreview = model to onPreviewStudyPlan(model)
            },
            onEdit = {
                editingExam = model.exam
                selectedExamModel = null
                showEditorSheet = true
            },
            onDelete = {
                selectedExamModel = null
                onDeleteExam(model.exam.id)
            },
            onDismiss = { selectedExamModel = null },
        )
    }

    // Add / Edit Exam sheet
    if (showEditorSheet && state.courses.isNotEmpty()) {
        ExamEditorSheet(
            courses = state.courses,
            topicsByCourse = state.topicsByCourse,
            existing = editingExam,
            onDismiss = {
                showEditorSheet = false
                editingExam = null
            },
            onSave = { exam ->
                onSaveExam(exam)
                showEditorSheet = false
                editingExam = null
            },
        )
    }

    // Study plan confirmation dialog
    studyPlanPreview?.let { (model, tasks) ->
        StudyPlanPreviewDialog(
            model = model,
            tasks = tasks,
            onConfirm = {
                onCommitStudyPlan(tasks)
                studyPlanPreview = null
            },
            onDismiss = { studyPlanPreview = null },
        )
    }
}

@Composable
private fun ExamChronologicalRow(
    model: ExamCardModel,
    isPast: Boolean,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val date = remember(model.exam.dateEpochDay) { LocalDate.ofEpochDay(model.exam.dateEpochDay) }
    val monthLabel = remember(date) {
        date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault())
    }
    val dayLabel = remember(date) { date.dayOfMonth.toString() }
    val weekdayLabel = remember(date) {
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
    val daysRemaining = model.readiness.daysRemaining
    val countdownLabel = when {
        daysRemaining < 0L -> "${-daysRemaining}d ago"
        daysRemaining == 0L -> "Today"
        daysRemaining == 1L -> "Tomorrow"
        else -> "In ${daysRemaining}d"
    }
    val progressTrack = semantic.divider.copy(alpha = if (semantic.isDark) 0.55f else 0.72f)
    val neutralProgress = if (semantic.isDark) Color(0xFFAEAEB2) else Color(0xFF636366)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .alpha(if (isPast) 0.62f else 1f)
            .testTag("exam_row_${model.exam.id}")
            .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left date column
        Column(
            modifier = Modifier.width(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                ),
                color = semantic.secondaryText,
                maxLines = 1,
            )
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = primaryText,
                maxLines = 1,
            )
            Text(
                text = weekdayLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = semantic.secondaryText,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right exam information column (title, course code, exam type, time, countdown, syllabus coverage)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = model.exam.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = countdownLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = semantic.secondaryText,
                    maxLines = 1,
                )
            }

            Text(
                text = buildString {
                    model.course?.code?.let { append(it).append(" · ") }
                    append(model.exam.examType.label)
                    append(" · ")
                    append(formatMinuteOfDay(model.exam.startMinuteOfDay))
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!isPast) {
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Syllabus ${model.readiness.syllabusProgressPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = semantic.secondaryText,
                        maxLines = 1,
                    )
                    ScholarProgressBar(
                        progress = (model.readiness.syllabusProgressPercent / 100f).coerceIn(0f, 1f),
                        height = 3.5.dp,
                        progressColor = neutralProgress,
                        trackColor = progressTrack,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Open exam details",
            tint = semantic.tertiaryText,
            modifier = Modifier.size(18.dp),
        )
    }
}
