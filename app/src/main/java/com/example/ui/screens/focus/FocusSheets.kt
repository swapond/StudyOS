package com.example.ui.screens.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.CourseEntity
import com.example.data.local.FocusMode
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.FocusHistoryGroup
import com.example.domain.formatFocusDuration
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.TaskEditorCard
import com.example.ui.components.TaskEditorOption
import com.example.ui.components.TaskEditorPalette
import com.example.ui.components.TaskEditorPropertyRow
import com.example.ui.components.TaskEditorRowDivider
import com.example.ui.components.TaskEditorSectionLabel
import com.example.ui.components.TaskEditorSelectionSheet
import com.example.ui.theme.CourseColor
import com.example.ui.theme.LocalScholarColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun SheetSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    palette: TaskEditorPalette,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE9E9EE))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.secondaryValueText,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.placeholderText,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    color = palette.primaryText,
                ),
                singleLine = true,
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = palette.secondaryValueText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun SheetTitleRow(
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
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp),
        ) {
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
fun FocusCoursePickerSheet(
    courses: List<CourseEntity>,
    selectedCourseId: Long?,
    onSelectCourse: (Long?) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(courses, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) courses
        else courses.filter {
            it.code.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true)
        }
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetTitleRow(
                title = "Select Course",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(Modifier.height(8.dp))
            SheetSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search courses",
                palette = palette,
                testTag = "focus_course_search_input",
            )
            Spacer(Modifier.height(14.dp))

            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            onSelectCourse(null)
                            onDismiss()
                        }
                        .testTag("focus_course_option_none")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = palette.secondaryValueText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "No Course",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (selectedCourseId == null) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedCourseId == null) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (filtered.isNotEmpty()) {
                    TaskEditorRowDivider(palette = palette, startIndent = 48.dp)
                }
            }

            if (filtered.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardSurface),
                ) {
                    itemsIndexed(filtered, key = { _, c -> c.id }) { idx, course ->
                        val isSelected = course.id == selectedCourseId
                        val courseColor = CourseColor.fromKey(course.colorKey).resolve(palette.isDark)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    onSelectCourse(course.id)
                                    onDismiss()
                                }
                                .testTag("focus_course_option_${course.code}")
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(courseColor),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = course.code,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = palette.primaryText,
                                )
                                Text(
                                    text = course.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryValueText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (idx < filtered.lastIndex) {
                            TaskEditorRowDivider(palette = palette, startIndent = 42.dp)
                        }
                    }
                }
            } else if (searchQuery.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "No courses match \"$searchQuery\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryValueText,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTaskPickerSheet(
    tasks: List<TaskWithSubtasks>,
    courses: List<CourseEntity>,
    selectedCourseId: Long?,
    selectedTaskId: Long?,
    onSelectTask: (courseId: Long?, taskId: Long?) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    var searchQuery by remember { mutableStateOf("") }
    var showAllCourses by remember { mutableStateOf(false) }

    val selectedCourse = remember(courses, selectedCourseId) {
        courses.firstOrNull { it.id == selectedCourseId }
    }
    val courseMap = remember(courses) { courses.associateBy { it.id } }

    val filtered = remember(tasks, selectedCourseId, showAllCourses, searchQuery) {
        val scoped = if (selectedCourseId != null && !showAllCourses) {
            tasks.filter { it.task.courseId == selectedCourseId }
        } else {
            tasks
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) scoped
        else scoped.filter {
            it.task.title.contains(q, ignoreCase = true) ||
                it.task.notes.contains(q, ignoreCase = true)
        }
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetTitleRow(
                title = "Select Task",
                subtitle = if (selectedCourse != null && !showAllCourses) {
                    "Filtered by ${selectedCourse.code}"
                } else {
                    "All pending tasks"
                },
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(Modifier.height(8.dp))
            SheetSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search tasks",
                palette = palette,
                testTag = "focus_task_search_input",
            )
            if (selectedCourse != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = { showAllCourses = !showAllCourses },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = if (showAllCourses) "Only ${selectedCourse.code}" else "Show all courses",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(14.dp))
            }

            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            onSelectTask(selectedCourseId, null)
                            onDismiss()
                        }
                        .testTag("focus_task_option_free_study")
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TaskAlt,
                        contentDescription = null,
                        tint = palette.secondaryValueText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Free Study",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (selectedTaskId == null) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedTaskId == null) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (filtered.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardSurface),
                ) {
                    itemsIndexed(filtered, key = { _, item -> item.task.id }) { idx, item ->
                        val isSelected = item.task.id == selectedTaskId
                        val course = item.task.courseId?.let { courseMap[it] }
                        val courseColor = course?.let { CourseColor.fromKey(it.colorKey).resolve(palette.isDark) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    onSelectTask(item.task.courseId ?: selectedCourseId, item.task.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(courseColor ?: palette.placeholderText),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.task.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (course != null) {
                                    Text(
                                        text = course.code,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryValueText,
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (idx < filtered.lastIndex) {
                            TaskEditorRowDivider(palette = palette, startIndent = 40.dp)
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = when {
                        searchQuery.isNotBlank() -> "No tasks match \"$searchQuery\""
                        selectedCourse != null && !showAllCourses -> "No pending tasks for ${selectedCourse.code}"
                        else -> "No pending tasks available"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryValueText,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusCustomDurationSheet(
    initialMinutes: Int,
    onConfirmMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    var minutes by remember(initialMinutes) { mutableIntStateOf(initialMinutes.coerceIn(5, 180)) }
    val presets = remember { listOf(10, 15, 25, 40, 50, 60, 90, 120) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            SheetTitleRow(
                title = "Custom Duration",
                subtitle = "Choose between 5 and 180 minutes",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(Modifier.height(12.dp))

            TaskEditorCard(palette = palette) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                minutes = (minutes - 5).coerceAtLeast(5)
                            },
                            enabled = minutes > 5,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE9E9EE)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease 5 minutes",
                                tint = palette.primaryText,
                            )
                        }

                        Text(
                            text = formatFocusDuration(minutes),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.primaryText,
                            modifier = Modifier.testTag("focus_custom_duration_value"),
                        )

                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                minutes = (minutes + 5).coerceAtMost(180)
                            },
                            enabled = minutes < 180,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (palette.isDark) Color(0xFF2C2C2E) else Color(0xFFE9E9EE)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase 5 minutes",
                                tint = palette.primaryText,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { minutes = (it / 5f).roundToInt().coerceIn(1, 36) * 5 },
                        valueRange = 5f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = palette.divider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            TaskEditorSectionLabel(text = "Quick Presets", palette = palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.take(4).forEach { preset ->
                    val selected = minutes == preset
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            minutes = preset
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent else palette.cardSurface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = formatFocusDuration(preset),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (selected) Color.White else palette.primaryText,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.drop(4).forEach { preset ->
                    val selected = minutes == preset
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            minutes = preset
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accent else palette.cardSurface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = formatFocusDuration(preset),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (selected) Color.White else palette.primaryText,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            GlassButton(
                text = "Set ${formatFocusDuration(minutes)}",
                onClick = {
                    onConfirmMinutes(minutes)
                    onDismiss()
                },
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_custom_duration_apply"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusHistorySheet(
    groups: List<FocusHistoryGroup>,
    courses: List<CourseEntity>,
    onSelectSession: (FocusSessionEntity) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val courseMap = remember(courses) { courses.associateBy { it.id } }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ScholarShapeTokens.SheetTop,
        containerColor = palette.sheetBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetTitleRow(
                title = "Session History",
                subtitle = "Tap any session to view, edit, or delete",
                onDismiss = onDismiss,
                palette = palette,
            )
            Spacer(Modifier.height(10.dp))

            if (groups.isEmpty()) {
                Text(
                    text = "No focus sessions logged yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryValueText,
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    groups.forEach { group ->
                        item(key = "hdr_${group.date}") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                TaskEditorSectionLabel(
                                    text = group.headerLabel,
                                    trailing = formatFocusDuration(group.totalMinutes),
                                    palette = palette,
                                )
                                TaskEditorCard(palette = palette) {
                                    group.sessions.forEachIndexed { idx, session ->
                                        val course = session.courseId?.let { courseMap[it] }
                                        val timeLabel = remember(session.completedAtMillis) {
                                            Instant.ofEpochMilli(session.completedAtMillis)
                                                .atZone(ZoneId.systemDefault())
                                                .format(timeFormatter)
                                        }
                                        FocusSessionCompactRow(
                                            session = session,
                                            course = course,
                                            timestampLabel = timeLabel,
                                            palette = palette,
                                            onClick = { onSelectSession(session) },
                                        )
                                        if (idx < group.sessions.lastIndex) {
                                            TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FocusSessionCompactRow(
    session: FocusSessionEntity,
    course: CourseEntity?,
    timestampLabel: String,
    palette: TaskEditorPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor = course?.let { CourseColor.fromKey(it.colorKey).resolve(palette.isDark) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(session.mode.label)
                        if (course != null) append(" · ${course.code}")
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = timestampLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = palette.secondaryValueText,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = formatFocusDuration(session.durationMinutes),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = palette.primaryText,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSessionDetailSheet(
    session: FocusSessionEntity,
    courses: List<CourseEntity>,
    onSave: (FocusSessionEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalScholarColors.current
    val accent = MaterialTheme.colorScheme.primary

    var selectedMode by remember(session.id) { mutableStateOf(session.mode) }
    var selectedCourseId by remember(session.id) { mutableStateOf(session.courseId) }
    var durationMinutes by remember(session.id) { mutableIntStateOf(session.durationMinutes.coerceIn(1, 360)) }
    var showModePicker by remember { mutableStateOf(false) }
    var showCoursePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedCourse = remember(courses, selectedCourseId) {
        courses.firstOrNull { it.id == selectedCourseId }
    }
    val completedLabel = remember(session.completedAtMillis) {
        Instant.ofEpochMilli(session.completedAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", Locale.getDefault()))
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetTitleRow(
                title = "Edit Session",
                subtitle = completedLabel,
                onDismiss = onDismiss,
                palette = palette,
            )

            TaskEditorCard(palette = palette) {
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.Timer,
                    iconTint = accent,
                    label = "Session Type",
                    value = selectedMode.label,
                    onClick = { showModePicker = true },
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette)
                TaskEditorPropertyRow(
                    icon = Icons.Outlined.School,
                    iconTint = selectedCourse?.let { CourseColor.fromKey(it.colorKey).resolve(palette.isDark) }
                        ?: palette.secondaryValueText,
                    label = "Course",
                    value = selectedCourse?.code ?: "No Course",
                    trailingDotColor = selectedCourse?.let { CourseColor.fromKey(it.colorKey).resolve(palette.isDark) },
                    onClick = { showCoursePicker = true },
                    palette = palette,
                )
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Duration",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            color = palette.primaryText,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = { durationMinutes = (durationMinutes - 5).coerceAtLeast(1) },
                                enabled = durationMinutes > 1,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease duration", tint = palette.primaryText)
                            }
                            Text(
                                text = formatFocusDuration(durationMinutes),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.primaryText,
                            )
                            IconButton(
                                onClick = { durationMinutes = (durationMinutes + 5).coerceAtMost(360) },
                                enabled = durationMinutes < 360,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase duration", tint = palette.primaryText)
                            }
                        }
                    }
                    Slider(
                        value = durationMinutes.toFloat(),
                        onValueChange = { durationMinutes = it.roundToInt().coerceIn(1, 360) },
                        valueRange = 1f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = palette.divider,
                        ),
                    )
                }
            }

            TaskEditorCard(palette = palette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { showDeleteConfirm = true }
                        .testTag("focus_session_delete_button")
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
                        text = "Delete session",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = semantic.critical,
                    )
                }
            }

            GlassButton(
                text = "Save Changes",
                onClick = {
                    onSave(
                        session.copy(
                            mode = selectedMode,
                            courseId = selectedCourseId,
                            durationMinutes = durationMinutes,
                        ),
                    )
                    onDismiss()
                },
                style = GlassButtonStyle.PRIMARY,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_session_save_button"),
            )
        }
    }

    if (showModePicker) {
        TaskEditorSelectionSheet(
            title = "Session Type",
            options = FocusMode.entries.map {
                TaskEditorOption(value = it, label = it.label)
            },
            selectedValue = selectedMode,
            onSelect = { selectedMode = it },
            onDismiss = { showModePicker = false },
            palette = palette,
        )
    }

    if (showCoursePicker) {
        FocusCoursePickerSheet(
            courses = courses,
            selectedCourseId = selectedCourseId,
            onSelectCourse = { selectedCourseId = it },
            onDismiss = { showCoursePicker = false },
            palette = palette,
        )
    }

    if (showDeleteConfirm) {
        ScholarConfirmDialog(
            title = "Delete focus session?",
            message = "This will remove this ${formatFocusDuration(session.durationMinutes)} session from your history and totals.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(session.id)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
