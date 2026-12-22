package com.example.ui.screens.courses

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AssessmentCategory
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryLevel
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.AttendanceHealth
import com.example.domain.GradeCalculator
import com.example.domain.formatEpochDayFull
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TaskRowItem
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseDetailUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    state: CourseDetailUiState,
    onBack: () -> Unit,
    onUpdateCourse: (
        code: String,
        name: String,
        instructor: String,
        room: String,
        credits: Float,
        colorKey: String,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
    onDeleteCourse: (Long) -> Unit,
    onLogAttendance: (Long, AttendanceStatus) -> Unit,
    onDeleteAttendance: (Long) -> Unit,
    onAddSyllabusTopic: (courseId: Long, moduleName: String, title: String, estimatedMinutes: Int, sortOrder: Int) -> Unit,
    onCycleTopicMastery: (SyllabusTopicEntity) -> Unit,
    onToggleTopicCompleted: (SyllabusTopicEntity) -> Unit,
    onScheduleStudyTask: (CourseEntity, SyllabusTopicEntity) -> Unit,
    onDeleteSyllabusTopic: (Long) -> Unit,
    onSaveAssessment: (AssessmentItemEntity) -> Unit,
    onDeleteAssessment: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onSnoozeTaskTomorrow: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onQuickAddForCourse: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val course = state.course
    val semantic = LocalScholarColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditCourse by remember { mutableStateOf(false) }
    var showDeleteCourseConfirm by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var showAddAssessmentDialog by remember { mutableStateOf(false) }

    if (course == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Loading course...", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val cColor = CourseColor.fromKey(course.colorKey).resolve(semantic.isDark)
    val tabs = listOf("Attendance", "Syllabus", "Tasks", "Grades")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(course.code, style = MaterialTheme.typography.labelMedium, color = cColor)
                    Text(course.name, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                }
                IconButton(onClick = { showEditCourse = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                }
                IconButton(onClick = { showDeleteCourseConfirm = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete course", tint = semantic.critical)
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    // Tab 0: Attendance Intelligence
                    0 -> {
                        val att = state.attendanceSummary
                        if (att != null) {
                            item {
                                val healthColor = when (att.health) {
                                    AttendanceHealth.SAFE -> semantic.success
                                    AttendanceHealth.CAUTION -> semantic.warning
                                    AttendanceHealth.CRITICAL -> semantic.critical
                                    AttendanceHealth.NO_DATA -> semantic.secondaryText
                                }
                                ScholarCard(borderColor = healthColor.copy(alpha = 0.4f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = if (att.countedTotal == 0) "—" else "${String.format("%.1f", att.currentPercent)}%",
                                                style = MaterialTheme.typography.displayMedium,
                                                color = healthColor,
                                            )
                                            Text(
                                                text = "${att.presentCount + att.excusedCount} attended of ${att.countedTotal} classes (Target ${att.targetPercent}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = semantic.secondaryText,
                                            )
                                        }
                                        StatusPill(text = att.health.name, color = healthColor)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (att.currentPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                        color = healthColor,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(att.guidanceText, style = MaterialTheme.typography.titleSmall, color = healthColor)

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { onLogAttendance(course.id, AttendanceStatus.PRESENT) },
                                            modifier = Modifier.weight(1f).testTag("mark_present_button"),
                                        ) { Text("Present") }
                                        OutlinedButton(
                                            onClick = { onLogAttendance(course.id, AttendanceStatus.ABSENT) },
                                            modifier = Modifier.weight(1f).testTag("mark_absent_button"),
                                        ) { Text("Absent") }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TextButton(
                                            onClick = { onLogAttendance(course.id, AttendanceStatus.EXCUSED) },
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Excused") }
                                        TextButton(
                                            onClick = { onLogAttendance(course.id, AttendanceStatus.CANCELLED) },
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Cancelled") }
                                    }
                                }
                            }
                        }

                        item {
                            Text("Recent Attendance History", style = MaterialTheme.typography.titleMedium)
                        }

                        items(state.attendanceRecords, key = { it.id }) { rec ->
                            val sColor = when (rec.status) {
                                AttendanceStatus.PRESENT -> semantic.success
                                AttendanceStatus.ABSENT -> semantic.critical
                                AttendanceStatus.EXCUSED -> MaterialTheme.colorScheme.primary
                                AttendanceStatus.CANCELLED -> semantic.secondaryText
                            }
                            ScholarCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(formatEpochDayFull(rec.dateEpochDay), style = MaterialTheme.typography.titleSmall)
                                        StatusPill(text = rec.status.label, color = sColor)
                                    }
                                    IconButton(onClick = { onDeleteAttendance(rec.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete attendance record")
                                    }
                                }
                            }
                        }
                    }

                    // Tab 1: Syllabus Tracker
                    1 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val done = state.syllabusTopics.count { it.isCompleted }
                                Text(
                                    text = "Topics ($done/${state.syllabusTopics.size} covered)",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                FilledTonalButton(onClick = { showAddTopicDialog = true }) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Topic")
                                }
                            }
                        }

                        items(state.syllabusTopics, key = { it.id }) { topic ->
                            val masteryColor = when (topic.masteryLevel) {
                                MasteryLevel.MASTERED -> semantic.success
                                MasteryLevel.FAMILIAR -> MaterialTheme.colorScheme.primary
                                MasteryLevel.NEEDS_REVIEW -> semantic.warning
                                MasteryLevel.NOT_STARTED -> semantic.secondaryText
                            }
                            ScholarCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = topic.isCompleted,
                                        onCheckedChange = { onToggleTopicCompleted(topic) },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(topic.moduleName, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                                        Text(topic.title, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                onClick = { onCycleTopicMastery(topic) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = masteryColor.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, masteryColor.copy(alpha = 0.4f)),
                                            ) {
                                                Text(
                                                    text = "${topic.masteryLevel.label} (tap)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = masteryColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                            Text(
                                                text = "${topic.estimatedMinutes}m",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = semantic.secondaryText,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onScheduleStudyTask(course, topic) }) {
                                        Icon(Icons.Outlined.CalendarToday, contentDescription = "Schedule study task")
                                    }
                                    IconButton(onClick = { onDeleteSyllabusTopic(topic.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete topic")
                                    }
                                }
                            }
                        }
                    }

                    // Tab 2: Course Tasks
                    2 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Course Tasks (${state.tasks.size})", style = MaterialTheme.typography.titleMedium)
                                FilledTonalButton(onClick = { onQuickAddForCourse(course.id) }) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Task")
                                }
                            }
                        }
                        items(state.tasks, key = { it.task.id }) { taskItem ->
                            TaskRowItem(
                                item = taskItem,
                                course = course,
                                onToggleComplete = { onToggleTask(taskItem.task) },
                                onClick = { onOpenTaskDetail(taskItem) },
                                onSnoozeTomorrow = { onSnoozeTaskTomorrow(taskItem.task) },
                                onStartFocus = { onStartFocusForTask(taskItem.task) },
                                onDelete = { onDeleteTask(taskItem.task.id) },
                            )
                        }
                    }

                    // Tab 3: Grades & Assessments
                    3 -> {
                        val gs = state.gradeSummary
                        item {
                            ScholarCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Current Course Average", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                                        Text(
                                            text = gs?.currentAveragePercent?.let { "${String.format("%.1f", it)}% (${gs.letterGrade})" } ?: "No graded items",
                                            style = MaterialTheme.typography.displaySmall,
                                        )
                                        Text(
                                            text = "Graded weight: ${gs?.gradedWeightPercent?.toInt() ?: 0}% of ${gs?.totalDefinedWeightPercent?.toInt() ?: 0}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.secondaryText,
                                        )
                                    }
                                    FilledTonalButton(onClick = { showAddAssessmentDialog = true }) {
                                        Text("Add Grade")
                                    }
                                }
                                val remainingWeight = (100f - (gs?.gradedWeightPercent ?: 0f)).coerceAtLeast(0f)
                                if (remainingWeight > 0f && gs?.currentAveragePercent != null) {
                                    val neededForA = GradeCalculator.requiredScoreForTarget(
                                        assessments = state.assessments,
                                        targetCoursePercent = 90f,
                                        remainingWeightPercent = remainingWeight,
                                    )
                                    if (neededForA != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (neededForA <= 100f) {
                                                "Need ${String.format("%.1f", neededForA.coerceAtLeast(0f))}% average on remaining ${remainingWeight.toInt()}% for an A- (90%)."
                                            } else {
                                                "90% target requires ${String.format("%.1f", neededForA)}% on remaining ${remainingWeight.toInt()}%."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        items(state.assessments, key = { it.id }) { item ->
                            ScholarCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.category.label} · ${item.weightPercent.toInt()}% weight", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = item.earnedScore?.let { "${it.toInt()}/${item.maxScore.toInt()}" } ?: "Pending",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.earnedScore != null) MaterialTheme.colorScheme.primary else semantic.secondaryText,
                                    )
                                    IconButton(onClick = { onDeleteAssessment(item.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete assessment")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditCourse) {
        AddOrEditCourseSheet(
            existing = course,
            existingSlots = state.slots,
            defaultTarget = course.attendanceTargetPercent,
            onDismiss = { showEditCourse = false },
            onSave = { code, name, instructor, room, credits, colorKey, target, slots ->
                onUpdateCourse(code, name, instructor, room, credits, colorKey, target, slots)
                showEditCourse = false
            },
        )
    }

    if (showDeleteCourseConfirm) {
        ScholarConfirmDialog(
            title = "Delete ${course.code}?",
            message = "This removes the course, its attendance logs, syllabus topics, and exams. Linked tasks remain unassigned.",
            confirmLabel = "Delete Course",
            isDestructive = true,
            onConfirm = {
                showDeleteCourseConfirm = false
                onDeleteCourse(course.id)
                onBack()
            },
            onDismiss = { showDeleteCourseConfirm = false },
        )
    }

    if (showAddTopicDialog) {
        var modName by remember { mutableStateOf("") }
        var topicTitle by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("45") }
        AlertDialog(
            onDismissRequest = { showAddTopicDialog = false },
            title = { Text("Add Syllabus Topic") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = modName, onValueChange = { modName = it }, label = { Text("Module / Unit") }, singleLine = true)
                    OutlinedTextField(value = topicTitle, onValueChange = { topicTitle = it }, label = { Text("Topic Title") }, singleLine = true)
                    OutlinedTextField(value = mins, onValueChange = { mins = it }, label = { Text("Est. Minutes") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddSyllabusTopic(course.id, modName, topicTitle, mins.toIntOrNull() ?: 45, state.syllabusTopics.size)
                        showAddTopicDialog = false
                    },
                    enabled = topicTitle.isNotBlank(),
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTopicDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddAssessmentDialog) {
        var title by remember { mutableStateOf("") }
        var weight by remember { mutableStateOf("20") }
        var earned by remember { mutableStateOf("") }
        var max by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddAssessmentDialog = false },
            title = { Text("Add Graded Assessment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Assessment Title") }, singleLine = true)
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (%)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = earned, onValueChange = { earned = it }, label = { Text("Earned") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = max, onValueChange = { max = it }, label = { Text("Max") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveAssessment(
                            AssessmentItemEntity(
                                courseId = course.id,
                                title = title.trim(),
                                category = AssessmentCategory.ASSIGNMENT,
                                weightPercent = weight.toFloatOrNull() ?: 20f,
                                maxScore = max.toFloatOrNull() ?: 100f,
                                earnedScore = earned.toFloatOrNull(),
                                isCompleted = earned.toFloatOrNull() != null,
                            ),
                        )
                        showAddAssessmentDialog = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAssessmentDialog = false }) { Text("Cancel") } },
        )
    }
}
