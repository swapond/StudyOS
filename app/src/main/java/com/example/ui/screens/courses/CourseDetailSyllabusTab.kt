package com.example.ui.screens.courses

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.ScholarGroupedCard
import com.example.core.designsystem.components.ScholarInsetDivider
import com.example.core.designsystem.components.ScholarProgressBar
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.CourseStudyIntelligence
import com.example.ui.theme.LocalScholarColors
import com.example.ui.viewmodel.CourseDetailUiState
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CourseDetailSyllabusTab(
    state: CourseDetailUiState,
    listState: LazyListState,
    onOpenProgressDetails: () -> Unit,
    onOpenAddTopic: () -> Unit,
    onOpenAddModule: () -> Unit,
    onOpenBulkAdd: () -> Unit,
    onOpenMasterySheet: (SyllabusTopicEntity) -> Unit,
    onOpenTopicDetail: (topic: SyllabusTopicEntity, moduleTopics: List<SyllabusTopicEntity>, index: Int) -> Unit,
    onToggleTopicCompleted: (SyllabusTopicEntity) -> Unit,
    onEditTopic: (SyllabusTopicEntity) -> Unit,
    onMoveTopic: (moduleTopics: List<SyllabusTopicEntity>, fromIndex: Int, delta: Int) -> Unit,
    onScheduleRevisionTask: (SyllabusTopicEntity) -> Unit,
    onStartFocusForTopic: (SyllabusTopicEntity) -> Unit,
    onDeleteTopic: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    val haptics = LocalHapticFeedback.current
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val moduleGroups = remember(state.syllabusTopics, todayEpoch) {
        CourseStudyIntelligence.groupSyllabusByModule(state.syllabusTopics, todayEpoch)
    }
    val overallCoverage = remember(state.syllabusTopics) {
        CourseStudyIntelligence.calculateOverallCoveragePercent(state.syllabusTopics)
    }
    val coveredTotal = remember(state.syllabusTopics) {
        state.syllabusTopics.count { it.isCompleted }
    }
    val collapsedModules = remember { mutableStateMapOf<String, Boolean>() }
    var addMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Minimal single coverage progress bar + one small "+" menu
        item(key = "syllabus_overview") {
            ScholarGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenProgressDetails)
                                .testTag("syllabus_progress_details_trigger"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Coverage",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "$overallCoverage% · $coveredTotal/${state.syllabusTopics.size}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = semantic.secondaryText,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "View mastery breakdown",
                                tint = semantic.tertiaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { addMenuExpanded = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("syllabus_add_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Add syllabus item",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = addMenuExpanded,
                                onDismissRequest = { addMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Add Topic") },
                                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                    onClick = {
                                        addMenuExpanded = false
                                        onOpenAddTopic()
                                    },
                                    modifier = Modifier.testTag("syllabus_menu_add_topic"),
                                )
                                DropdownMenuItem(
                                    text = { Text("Add Module") },
                                    leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                                    onClick = {
                                        addMenuExpanded = false
                                        onOpenAddModule()
                                    },
                                    modifier = Modifier.testTag("syllabus_menu_add_module"),
                                )
                                DropdownMenuItem(
                                    text = { Text("Bulk Add") },
                                    leadingIcon = { Icon(Icons.Outlined.PlaylistAdd, contentDescription = null) },
                                    onClick = {
                                        addMenuExpanded = false
                                        onOpenBulkAdd()
                                    },
                                    modifier = Modifier.testTag("syllabus_menu_bulk_add"),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        ScholarProgressBar(
                            progress = overallCoverage / 100f,
                            height = 4.dp,
                            progressColor = MaterialTheme.colorScheme.primary,
                            trackColor = semantic.neutralControlSurface,
                        )
                    }
                }
            }
        }

        if (moduleGroups.isEmpty()) {
            item(key = "syllabus_empty") {
                Text(
                    text = "Tap + to add a topic, module, or bulk list.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.secondaryText,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }
        } else {
            moduleGroups.forEach { group ->
                val isCollapsed = collapsedModules[group.moduleName] == true
                item(key = "module_card_${group.moduleName}") {
                    ScholarGroupedCard {
                        // Collapsible module header: name + simple covered/total count only
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable { collapsedModules[group.moduleName] = !isCollapsed }
                                .testTag("syllabus_module_header_${group.moduleName}")
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = group.moduleName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "${group.coveredCount}/${group.totalCount}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = semantic.secondaryText,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = if (isCollapsed) "Expand module" else "Collapse module",
                                tint = semantic.tertiaryText,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        AnimatedVisibility(visible = !isCollapsed) {
                            Column {
                                group.topics.forEachIndexed { idx, topic ->
                                    ScholarInsetDivider(startIndent = 52.dp)
                                    val levelColor = masterySemanticColor(topic.masteryLevel)
                                    var contextMenuExpanded by remember { mutableStateOf(false) }

                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = { onOpenTopicDetail(topic, group.topics, idx) },
                                                    onLongClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        contextMenuExpanded = true
                                                    },
                                                )
                                                .testTag("syllabus_topic_row_${topic.id}")
                                                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            // Compact circular coverage checkbox (48dp touch target, strictly independent of mastery)
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable(role = Role.Checkbox) { onToggleTopicCompleted(topic) }
                                                    .semantics {
                                                        role = Role.Checkbox
                                                        toggleableState = ToggleableState(topic.isCompleted)
                                                    }
                                                    .testTag("topic_coverage_checkbox_${topic.id}"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                val circleColor = if (topic.isCompleted) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    androidx.compose.ui.graphics.Color.Transparent
                                                }
                                                val borderColor = if (topic.isCompleted) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    semantic.tertiaryText
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(circleColor)
                                                        .border(1.5.dp, borderColor, CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (topic.isCompleted) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                    }
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = topic.title,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium,
                                                    ),
                                                    color = if (topic.isCompleted) {
                                                        semantic.secondaryText
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                // Simple semantic mastery status text (no pill background or border)
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clickable(role = Role.Button) { onOpenMasterySheet(topic) }
                                                        .testTag("topic_mastery_pill_${topic.id}"),
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    Text(
                                                        text = topic.masteryLevel.label,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                        ),
                                                        color = levelColor,
                                                    )
                                                }
                                            }
                                        }

                                        // Contextual actions via long press (no permanently visible overflow icons)
                                        DropdownMenu(
                                            expanded = contextMenuExpanded,
                                            onDismissRequest = { contextMenuExpanded = false },
                                            containerColor = MaterialTheme.colorScheme.surface,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Start Focus") },
                                                leadingIcon = { Icon(Icons.Outlined.PlayArrow, null) },
                                                onClick = {
                                                    contextMenuExpanded = false
                                                    onStartFocusForTopic(topic)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Schedule Revision") },
                                                leadingIcon = { Icon(Icons.Outlined.CalendarToday, null) },
                                                onClick = {
                                                    contextMenuExpanded = false
                                                    onScheduleRevisionTask(topic)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Edit Topic") },
                                                leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                                onClick = {
                                                    contextMenuExpanded = false
                                                    onEditTopic(topic)
                                                },
                                            )
                                            if (idx > 0) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Up") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowUpward, null) },
                                                    onClick = {
                                                        contextMenuExpanded = false
                                                        onMoveTopic(group.topics, idx, -1)
                                                    },
                                                )
                                            }
                                            if (idx < group.topics.lastIndex) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Down") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowDownward, null) },
                                                    onClick = {
                                                        contextMenuExpanded = false
                                                        onMoveTopic(group.topics, idx, 1)
                                                    },
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = semantic.critical) },
                                                leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = semantic.critical) },
                                                onClick = {
                                                    contextMenuExpanded = false
                                                    onDeleteTopic(topic.id)
                                                },
                                            )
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
