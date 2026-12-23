package com.example.ui.screens.courses

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassButton
import com.example.core.designsystem.components.GlassButtonStyle
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.components.ScholarInsetDivider
import com.example.data.local.AssessmentItemEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubtasks
import com.example.domain.CourseStudyIntelligence
import com.example.domain.GradeCalculator
import com.example.ui.components.ScholarCard
import com.example.ui.components.TaskRowItem
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseDetailUiState
import kotlin.math.abs

@Composable
fun CourseDetailTasksTab(
    state: CourseDetailUiState,
    listState: LazyListState,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenTaskDetail: (TaskWithSubtasks) -> Unit,
    onSnoozeTaskTomorrow: (TaskEntity) -> Unit,
    onStartFocusForTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onQuickAddForCourse: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val course = state.course ?: return
    val semantic = LocalScholarColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val grouped = remember(state.tasks) {
        CourseStudyIntelligence.groupCourseTasks(state.tasks)
    }
    var completedExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "course_tasks_header") {
            ScholarCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Course Tasks",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        val summaryText = buildString {
                            append("${grouped.activeCount} active")
                            if (grouped.overdue.isNotEmpty()) append(" · ${grouped.overdue.size} overdue")
                            if (grouped.completed.isNotEmpty()) append(" · ${grouped.completed.size} completed")
                        }
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (grouped.overdue.isNotEmpty()) semantic.critical else semantic.secondaryText,
                        )
                    }
                    GlassButton(
                        text = "Add Task",
                        onClick = { onQuickAddForCourse(course.id) },
                        leadingIcon = Icons.Outlined.Add,
                        style = GlassButtonStyle.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("course_add_task_button"),
                    )
                }
            }
        }

        val activeSections = listOfNotNull(
            grouped.overdue.takeIf { it.isNotEmpty() }?.let { Triple("Overdue", it, semantic.critical) },
            grouped.today.takeIf { it.isNotEmpty() }?.let { Triple("Today", it, primaryColor) },
            grouped.upcoming.takeIf { it.isNotEmpty() }?.let { Triple("Upcoming", it, semantic.secondaryText) },
            grouped.unscheduled.takeIf { it.isNotEmpty() }?.let { Triple("Unscheduled", it, semantic.secondaryText) },
        )

        if (activeSections.isEmpty() && grouped.completed.isEmpty()) {
            item(key = "course_tasks_empty") {
                Text(
                    text = "No tasks linked to ${course.code} yet. Tap Add Task to create one automatically assigned to this course.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.secondaryText,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }
        }

        activeSections.forEach { (sectionTitle, items, headerColor) ->
            item(key = "tasks_sec_$sectionTitle") {
                Text(
                    text = "${sectionTitle.uppercase()} (${items.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = headerColor,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                )
            }
            item(key = "tasks_group_$sectionTitle") {
                ScholarGroupedCard {
                    items.forEachIndexed { idx, item ->
                        TaskRowItem(
                            item = item,
                            course = course,
                            onToggleComplete = { onToggleTask(item.task) },
                            onClick = { onOpenTaskDetail(item) },
                            onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                            onStartFocus = { onStartFocusForTask(item.task) },
                            onDelete = { onDeleteTask(item.task.id) },
                            showDivider = idx < items.lastIndex,
                            showCourseCode = false,
                        )
                    }
                }
            }
        }

        if (grouped.completed.isNotEmpty()) {
            item(key = "tasks_completed_group") {
                ScholarGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable { completedExpanded = !completedExpanded }
                            .testTag("course_completed_tasks_toggle")
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Completed (${grouped.completed.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = semantic.secondaryText,
                        )
                        Icon(
                            imageVector = if (completedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (completedExpanded) "Collapse completed tasks" else "Expand completed tasks",
                            tint = semantic.secondaryText,
                        )
                    }
                    AnimatedVisibility(visible = completedExpanded) {
                        Column {
                            grouped.completed.forEachIndexed { idx, item ->
                                if (idx == 0) {
                                    ScholarInsetDivider(startIndent = 16.dp)
                                }
                                TaskRowItem(
                                    item = item,
                                    course = course,
                                    onToggleComplete = { onToggleTask(item.task) },
                                    onClick = { onOpenTaskDetail(item) },
                                    onSnoozeTomorrow = { onSnoozeTaskTomorrow(item.task) },
                                    onStartFocus = { onStartFocusForTask(item.task) },
                                    onDelete = { onDeleteTask(item.task.id) },
                                    showDivider = idx < grouped.completed.lastIndex,
                                    showCourseCode = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CourseDetailGradesTab(
    state: CourseDetailUiState,
    listState: LazyListState,
    onOpenBreakdown: () -> Unit,
    onOpenTargetCalculator: () -> Unit,
    onOpenAddAssessment: () -> Unit,
    onEditAssessment: (AssessmentItemEntity) -> Unit,
    onOpenLinkExam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gs = state.gradeSummary ?: return
    val semantic = LocalScholarColors.current

    val hasUnlinkedExams = remember(state.exams, state.assessments) {
        state.exams.any { !GradeCalculator.isExamAlreadyRepresented(it, state.assessments) }
    }
    val gradedItems = remember(state.assessments) { state.assessments.filter { it.earnedScore != null } }
    val ungradedItems = remember(state.assessments) { state.assessments.filter { it.earnedScore == null } }
    val needsGrouping = gradedItems.isNotEmpty() && ungradedItems.isNotEmpty()
    val hasWeightIssue = state.assessments.isNotEmpty() && !gs.isWeightComplete
    var addMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Single minimalist Grades summary card (progressive disclosure into Breakdown & Target sheets)
        item(key = "grades_overview") {
            ScholarGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBreakdown)
                        .testTag("grades_summary_breakdown_trigger")
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current Graded Average",
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.secondaryText,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (gs.currentAveragePercent != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = String.format("%.1f%%", gs.currentAveragePercent),
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.alignByBaseline(),
                                    )
                                    Text(
                                        text = gs.letterGrade,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = when {
                                            gs.currentAveragePercent >= 80f -> semantic.success
                                            gs.currentAveragePercent >= 65f -> semantic.warning
                                            else -> semantic.critical
                                        },
                                        modifier = Modifier.alignByBaseline(),
                                    )
                                }
                            } else {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = semantic.secondaryText,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatWeight(gs.gradedWeightPercent)}% of course weight graded",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = semantic.secondaryText,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open assessment breakdown",
                            tint = semantic.tertiaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Actionable weight warning (tapping card or warning opens Assessment Breakdown)
                    if (hasWeightIssue) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val diff = gs.totalDefinedWeightPercent - 100f
                        val warningColor = if (gs.isWeightOverLimit) semantic.critical else semantic.warning
                        val warningMsg = if (gs.isWeightOverLimit) {
                            "Weights total ${formatWeight(gs.totalDefinedWeightPercent)}% (+${formatWeight(diff)}% over) · Tap to fix"
                        } else {
                            "Weights total ${formatWeight(gs.totalDefinedWeightPercent)}% (${formatWeight(abs(diff))}% missing) · Tap to review"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grades_weight_warning"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = warningColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = warningMsg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = warningColor,
                            )
                        }
                    }
                }

                ScholarInsetDivider(startIndent = 16.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(onClick = onOpenTargetCalculator)
                        .testTag("open_target_calculator_row")
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Target Grade Calculator",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open target grade calculator",
                        tint = semantic.tertiaryText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Assessments heading with compact "+ Add" action
        item(key = "grades_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Assessments",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Box {
                    TextButton(
                        onClick = {
                            if (hasUnlinkedExams) addMenuExpanded = true else onOpenAddAssessment()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_assessment_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    DropdownMenu(
                        expanded = addMenuExpanded,
                        onDismissRequest = { addMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add Assessment") },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = {
                                addMenuExpanded = false
                                onOpenAddAssessment()
                            },
                            modifier = Modifier.testTag("menu_add_assessment"),
                        )
                        DropdownMenuItem(
                            text = { Text("Link Exam") },
                            leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                            onClick = {
                                addMenuExpanded = false
                                onOpenLinkExam()
                            },
                            modifier = Modifier.testTag("link_exam_grade_button"),
                        )
                    }
                }
            }
        }

        if (state.assessments.isEmpty()) {
            item(key = "grades_empty") {
                Text(
                    text = "No assessments recorded yet. Tap + Add to record assignments, quizzes, or exams.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.secondaryText,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        } else if (needsGrouping) {
            item(key = "grades_graded_label") {
                SectionMicroLabel("Graded (${gradedItems.size})")
            }
            item(key = "grades_graded_card") {
                AssessmentGroupCard(items = gradedItems, onEditAssessment = onEditAssessment)
            }
            item(key = "grades_ungraded_label") {
                SectionMicroLabel("Ungraded (${ungradedItems.size})")
            }
            item(key = "grades_ungraded_card") {
                AssessmentGroupCard(items = ungradedItems, onEditAssessment = onEditAssessment)
            }
        } else {
            item(key = "grades_assessments_card") {
                AssessmentGroupCard(items = state.assessments, onEditAssessment = onEditAssessment)
            }
        }
    }
}

@Composable
private fun SectionMicroLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
        ),
        color = LocalScholarColors.current.secondaryText,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun AssessmentGroupCard(
    items: List<AssessmentItemEntity>,
    onEditAssessment: (AssessmentItemEntity) -> Unit,
) {
    val semantic = LocalScholarColors.current
    ScholarGroupedCard {
        items.forEachIndexed { idx, item ->
            val isGraded = item.earnedScore != null
            val scorePct = if (isGraded && item.maxScore > 0f) {
                ((item.earnedScore ?: 0f) / item.maxScore) * 100f
            } else null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable { onEditAssessment(item) }
                    .testTag("assessment_row_${item.id}")
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.category.label} · ${formatWeight(item.weightPercent)}%",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = semantic.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (isGraded && scorePct != null) {
                        Text(
                            text = "${formatWeight(item.earnedScore ?: 0f)}/${formatWeight(item.maxScore)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${formatWeight(scorePct)}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = semantic.secondaryText,
                        )
                    } else {
                        Text(
                            text = "Ungraded",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = semantic.tertiaryText,
                        )
                    }
                }
            }
            if (idx < items.lastIndex) {
                ScholarInsetDivider(startIndent = 16.dp)
            }
        }
    }
}

private fun formatWeight(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format("%.1f", value)
