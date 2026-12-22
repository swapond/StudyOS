package com.example.ui.screens.exams

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CourseEntity
import com.example.data.local.ExamType
import com.example.data.local.TaskEntity
import com.example.domain.formatEpochDayFull
import com.example.domain.formatEpochDayRelative
import com.example.domain.formatMinuteOfDay
import com.example.ui.components.CourseTagChip
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.ExamCardModel
import com.example.ui.viewmodel.ExamsUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun ExamsScreen(
    state: ExamsUiState,
    onSaveExam: (
        courseId: Long,
        title: String,
        examType: ExamType,
        dateEpochDay: Long,
        startMinuteOfDay: Int,
        durationMinutes: Int,
        location: String,
        weightPercent: Float,
        syllabusScope: String,
    ) -> Unit,
    onDeleteExam: (Long) -> Unit,
    onPreviewStudyPlan: (ExamCardModel) -> List<TaskEntity>,
    onCommitStudyPlan: (List<TaskEntity>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    var showAddExam by remember { mutableStateOf(false) }
    var studyPlanPreview by remember { mutableStateOf<Pair<ExamCardModel, List<TaskEntity>>?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Exams & Prep", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Readiness scores combine syllabus mastery, revision tasks, and focus hours.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.secondaryText,
                        )
                    }
                    Button(
                        onClick = { showAddExam = true },
                        enabled = state.courses.isNotEmpty(),
                        modifier = Modifier.testTag("add_exam_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Exam")
                    }
                }
            }

            if (state.upcomingExams.isEmpty() && state.pastExams.isEmpty()) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.Quiz,
                        title = "No exams scheduled",
                        subtitle = if (state.courses.isEmpty()) {
                            "Add a course first, then track midterms, finals, quizzes, and study blocks."
                        } else {
                            "Add your upcoming exams to track readiness and generate pre-exam study plans."
                        },
                        primaryAction = if (state.courses.isNotEmpty()) {
                            {
                                Button(onClick = { showAddExam = true }) { Text("Add Exam") }
                            }
                        } else null,
                    )
                }
            } else {
                items(state.upcomingExams, key = { it.exam.id }) { model ->
                    ExamCard(
                        model = model,
                        onGenerateStudyPlan = {
                            studyPlanPreview = model to onPreviewStudyPlan(model)
                        },
                        onDelete = { onDeleteExam(model.exam.id) },
                    )
                }
                if (state.pastExams.isNotEmpty()) {
                    item {
                        Text("Past Exams", style = MaterialTheme.typography.titleMedium, color = semantic.secondaryText)
                    }
                    items(state.pastExams, key = { "past_${it.exam.id}" }) { model ->
                        ExamCard(
                            model = model,
                            onGenerateStudyPlan = {},
                            onDelete = { onDeleteExam(model.exam.id) },
                            isPast = true,
                        )
                    }
                }
            }
        }
    }

    if (showAddExam && state.courses.isNotEmpty()) {
        AddExamSheet(
            courses = state.courses,
            onDismiss = { showAddExam = false },
            onSave = { courseId, title, type, dateEpoch, startMin, duration, loc, weight, scope ->
                onSaveExam(courseId, title, type, dateEpoch, startMin, duration, loc, weight, scope)
                showAddExam = false
            },
        )
    }

    studyPlanPreview?.let { (model, tasks) ->
        AlertDialog(
            onDismissRequest = { studyPlanPreview = null },
            title = { Text("Study Plan for ${model.exam.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Scholar OS will schedule ${tasks.size} balanced revision task${if (tasks.size > 1) "s" else ""} before ${formatEpochDayFull(model.exam.dateEpochDay)}:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    tasks.take(5).forEach { t ->
                        Text(
                            "• ${t.title} (${t.dueDateEpochDay?.let { formatEpochDayRelative(it) } ?: "Soon"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.secondaryText,
                        )
                    }
                    if (tasks.size > 5) {
                        Text("…and ${tasks.size - 5} more", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCommitStudyPlan(tasks)
                        studyPlanPreview = null
                    },
                ) {
                    Text("Schedule Tasks")
                }
            },
            dismissButton = {
                TextButton(onClick = { studyPlanPreview = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ExamCard(
    model: ExamCardModel,
    onGenerateStudyPlan: () -> Unit,
    onDelete: () -> Unit,
    isPast: Boolean = false,
) {
    val semantic = LocalScholarColors.current
    val r = model.readiness
    val readinessColor = when {
        r.readinessPercent >= 75 -> semantic.success
        r.readinessPercent >= 45 -> semantic.warning
        else -> semantic.critical
    }
    val daysLabel = when {
        r.daysRemaining < 0 -> "${-r.daysRemaining}d ago"
        r.daysRemaining == 0L -> "Today"
        r.daysRemaining == 1L -> "Tomorrow"
        else -> "In ${r.daysRemaining} days"
    }

    ScholarCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    model.course?.let { c ->
                        CourseTagChip(code = c.code, color = CourseColor.fromKey(c.colorKey).resolve(semantic.isDark))
                    }
                    StatusPill(text = model.exam.examType.label, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(model.exam.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = buildString {
                        append(formatEpochDayFull(model.exam.dateEpochDay))
                        append(" · ")
                        append(formatMinuteOfDay(model.exam.startMinuteOfDay))
                        if (model.exam.location.isNotBlank()) append(" · ${model.exam.location}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.secondaryText,
                )
                if (model.exam.syllabusScope.isNotBlank()) {
                    Text(
                        "Scope: ${model.exam.syllabusScope}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    text = daysLabel,
                    color = if (r.daysRemaining in 0..3) semantic.critical else MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete exam", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (!isPast) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Readiness: ${r.readinessPercent}%", style = MaterialTheme.typography.labelMedium, color = readinessColor)
                Text(
                    "Syllabus ${r.syllabusProgressPercent}% · Tasks ${r.revisionTasksDone}/${r.revisionTasksTotal} · ${r.focusedMinutesLogged}m focus",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { r.readinessPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = readinessColor,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onGenerateStudyPlan,
                modifier = Modifier.fillMaxWidth().testTag("generate_study_plan_${model.exam.id}"),
            ) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generate Pre-Exam Study Plan")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExamSheet(
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onSave: (
        courseId: Long,
        title: String,
        examType: ExamType,
        dateEpochDay: Long,
        startMinuteOfDay: Int,
        durationMinutes: Int,
        location: String,
        weightPercent: Float,
        syllabusScope: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCourseId by remember { mutableStateOf(courses.first().id) }
    var title by remember { mutableStateOf("") }
    var examType by remember { mutableStateOf(ExamType.MIDTERM) }
    var dateEpoch by remember { mutableStateOf(LocalDate.now().plusDays(7).toEpochDay()) }
    var location by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("25") }
    var scope by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Schedule Exam", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                courses.forEach { c ->
                    FilterChip(selected = selectedCourseId == c.id, onClick = { selectedCourseId = c.id }, label = { Text(c.code) })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExamType.entries.forEach { t ->
                    FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t.label) })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                    Text(formatEpochDayFull(dateEpoch))
                }
                OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight %") }, singleLine = true, modifier = Modifier.width(100.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Room / Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = scope, onValueChange = { scope = it }, label = { Text("Syllabus Scope") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        selectedCourseId,
                        title,
                        examType,
                        dateEpoch,
                        9 * 60,
                        120,
                        location,
                        weight.toFloatOrNull() ?: 25f,
                        scope,
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Exam") }
        }
    }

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
}
