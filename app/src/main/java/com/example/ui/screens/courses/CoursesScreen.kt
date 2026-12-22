package com.example.ui.screens.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassSlotEntity
import com.example.data.local.CourseEntity
import com.example.data.local.SessionType
import com.example.domain.AttendanceHealth
import com.example.domain.dayOfWeekShort
import com.example.domain.formatTimeRange
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseOverviewCardModel
import com.example.ui.viewmodel.CoursesUiState

@Composable
fun CoursesScreen(
    state: CoursesUiState,
    onOpenCourseDetail: (Long) -> Unit,
    onCreateCourse: (
        code: String,
        name: String,
        instructor: String,
        room: String,
        credits: Float,
        colorKey: String,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    var showAddSheet by remember { mutableStateOf(false) }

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
                        Text("Courses", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = state.activeSemester?.name ?: "No active semester",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.secondaryText,
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("add_course_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Course")
                    }
                }
            }

            if (state.courses.isEmpty()) {
                item {
                    ScholarEmptyState(
                        icon = Icons.Outlined.School,
                        title = "No courses added yet",
                        subtitle = "Add your university courses with weekly class times and attendance targets, or load a sample semester.",
                        primaryAction = {
                            Button(onClick = { showAddSheet = true }) {
                                Text("Add Course")
                            }
                        },
                        secondaryAction = {
                            OutlinedButton(onClick = onLoadSampleSemester) {
                                Text("Sample Semester")
                            }
                        },
                    )
                }
            } else {
                items(state.courses, key = { it.course.id }) { model ->
                    CourseOverviewCard(
                        model = model,
                        onClick = { onOpenCourseDetail(model.course.id) },
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddOrEditCourseSheet(
            existing = null,
            existingSlots = emptyList(),
            defaultTarget = state.defaultAttendanceTarget,
            onDismiss = { showAddSheet = false },
            onSave = { code, name, instructor, room, credits, colorKey, target, slots ->
                onCreateCourse(code, name, instructor, room, credits, colorKey, target, slots)
                showAddSheet = false
            },
        )
    }
}

@Composable
private fun CourseOverviewCard(
    model: CourseOverviewCardModel,
    onClick: () -> Unit,
) {
    val semantic = LocalScholarColors.current
    val cColor = CourseColor.fromKey(model.course.colorKey).resolve(semantic.isDark)
    val attColor = when (model.attendance.health) {
        AttendanceHealth.SAFE -> semantic.success
        AttendanceHealth.CAUTION -> semantic.warning
        AttendanceHealth.CRITICAL -> semantic.critical
        AttendanceHealth.NO_DATA -> semantic.secondaryText
    }

    ScholarCard(
        onClick = onClick,
        modifier = Modifier.testTag("course_card_${model.course.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(cColor),
                )
                Column {
                    Text(
                        text = "${model.course.code} · ${model.course.credits} cr",
                        style = MaterialTheme.typography.labelMedium,
                        color = cColor,
                    )
                    Text(model.course.name, style = MaterialTheme.typography.titleMedium)
                    val meta = listOfNotNull(
                        model.course.instructor.takeIf { it.isNotBlank() },
                        model.course.room.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                    }
                }
            }

            StatusPill(
                text = if (model.attendance.countedTotal == 0) "No logs" else "${model.attendance.currentPercent.toInt()}% Att.",
                color = attColor,
            )
        }

        if (model.slots.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = model.slots.joinToString("  |  ") {
                    "${dayOfWeekShort(it.dayOfWeek)} ${formatTimeRange(it.startMinuteOfDay, it.endMinuteOfDay)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = model.attendance.guidanceText,
                style = MaterialTheme.typography.bodySmall,
                color = attColor,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${model.pendingTasksCount} tasks",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.secondaryText,
            )
        }

        if (model.syllabusTotalCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            val progress = model.syllabusDoneCount.toFloat() / model.syllabusTotalCount.toFloat()
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                color = cColor,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Syllabus: ${model.syllabusDoneCount}/${model.syllabusTotalCount} topics · Grade: ${model.gradeSummary.letterGrade}",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.secondaryText,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditCourseSheet(
    existing: CourseEntity?,
    existingSlots: List<ClassSlotEntity>,
    defaultTarget: Int,
    onDismiss: () -> Unit,
    onSave: (
        code: String,
        name: String,
        instructor: String,
        room: String,
        credits: Float,
        colorKey: String,
        attendanceTargetPercent: Int,
        slots: List<ClassSlotEntity>,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current

    var code by remember { mutableStateOf(existing?.code ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var instructor by remember { mutableStateOf(existing?.instructor ?: "") }
    var room by remember { mutableStateOf(existing?.room ?: "") }
    var creditsText by remember { mutableStateOf((existing?.credits ?: 3.0f).toString()) }
    var colorKey by remember { mutableStateOf(existing?.colorKey ?: CourseColor.INDIGO.key) }
    var targetPercent by remember { mutableIntStateOf(existing?.attendanceTargetPercent ?: defaultTarget) }

    val slots = remember {
        mutableStateListOf<ClassSlotEntity>().apply {
            if (existingSlots.isNotEmpty()) addAll(existingSlots)
            else add(ClassSlotEntity(courseId = 0, dayOfWeek = 1, startMinuteOfDay = 9 * 60, endMinuteOfDay = 10 * 60))
        }
    }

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
            Text(if (existing == null) "New Course" else "Edit Course", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code (e.g. CS 301)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("course_code_input"),
                )
                OutlinedTextField(
                    value = creditsText,
                    onValueChange = { creditsText = it },
                    label = { Text("Credits") },
                    singleLine = true,
                    modifier = Modifier.width(100.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Course Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("course_name_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Instructor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Lab") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Course Color", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CourseColor.entries.forEach { c ->
                    val resolved = c.resolve(semantic.isDark)
                    Surface(
                        onClick = { colorKey = c.key },
                        shape = RoundedCornerShape(10.dp),
                        color = if (colorKey == c.key) resolved.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (colorKey == c.key) BorderStroke(1.5.dp, resolved) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(resolved))
                            Text(c.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Attendance Target: $targetPercent%", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(70, 75, 80, 85).forEach { pct ->
                    FilterChip(
                        selected = targetPercent == pct,
                        onClick = { targetPercent = pct },
                        label = { Text("$pct%") },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Weekly Class Slots", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = {
                        slots.add(ClassSlotEntity(courseId = 0, dayOfWeek = 3, startMinuteOfDay = 11 * 60, endMinuteOfDay = 12 * 60))
                    },
                ) {
                    Text("Add Slot")
                }
            }

            slots.forEachIndexed { idx, slot ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, semantic.divider),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                (1..7).forEach { dow ->
                                    FilterChip(
                                        selected = slot.dayOfWeek == dow,
                                        onClick = { slots[idx] = slot.copy(dayOfWeek = dow) },
                                        label = { Text(dayOfWeekShort(dow)) },
                                    )
                                }
                            }
                            if (slots.size > 1) {
                                IconButton(onClick = { slots.removeAt(idx) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove slot")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SessionType.entries.forEach { st ->
                                FilterChip(
                                    selected = slot.sessionType == st,
                                    onClick = { slots[idx] = slot.copy(sessionType = st) },
                                    label = { Text(st.label) },
                                )
                            }
                            listOf(
                                (9 * 60 to 10 * 60) to "9–10 AM",
                                (11 * 60 to 12 * 60) to "11–12 PM",
                                (14 * 60 to 15 * 60 + 30) to "2–3:30 PM",
                                (16 * 60 to 17 * 60) to "4–5 PM",
                            ).forEach { (range, label) ->
                                FilterChip(
                                    selected = slot.startMinuteOfDay == range.first,
                                    onClick = { slots[idx] = slot.copy(startMinuteOfDay = range.first, endMinuteOfDay = range.second) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val credits = creditsText.toFloatOrNull() ?: 3.0f
                    onSave(code, name, instructor, room, credits, colorKey, targetPercent, slots.toList())
                },
                enabled = code.isNotBlank() && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("save_course_button"),
            ) {
                Text(if (existing == null) "Create Course" else "Save Course")
            }
        }
    }
}
