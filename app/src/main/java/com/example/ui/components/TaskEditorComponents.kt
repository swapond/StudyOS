package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.components.GlassIconButton
import com.example.core.designsystem.components.ScholarToggle
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.data.local.SubtaskEntity
import com.example.ui.theme.AmoledBackground
import com.example.ui.theme.DarkDivider
import com.example.ui.theme.DarkPrimaryText
import com.example.ui.theme.DarkSecondaryText
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkTertiaryText
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightDivider
import com.example.ui.theme.LightPrimaryText
import com.example.ui.theme.LightSecondaryText
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightTertiaryText
import com.example.ui.theme.LocalScholarColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Immutable
data class TaskEditorPalette(
    val isDark: Boolean,
    val sheetBackground: Color,
    val cardSurface: Color,
    val divider: Color,
    val primaryText: Color,
    val secondaryValueText: Color,
    val placeholderText: Color,
)

@Composable
fun rememberTaskEditorPalette(): TaskEditorPalette {
    val isDark = LocalScholarColors.current.isDark
    return remember(isDark) {
        if (isDark) {
            TaskEditorPalette(
                isDark = true,
                sheetBackground = AmoledBackground, // #000000
                cardSurface = DarkSurface,          // #1C1C1E
                divider = DarkDivider,
                primaryText = DarkPrimaryText,
                secondaryValueText = DarkSecondaryText,
                placeholderText = DarkTertiaryText,
            )
        } else {
            TaskEditorPalette(
                isDark = false,
                sheetBackground = LightBackground,
                cardSurface = LightSurface,
                divider = LightDivider,
                primaryText = LightPrimaryText,
                secondaryValueText = LightSecondaryText,
                placeholderText = LightTertiaryText,
            )
        }
    }
}

@Composable
fun TaskEditorHeader(
    title: String,
    statusLabel: String?,
    statusHighlighted: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
    saveTestTag: String,
    saveContentDescription: String = "Save task",
    palette: TaskEditorPalette,
    onDeleteRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var overflowExpanded by remember { mutableStateOf(false) }
    val semantic = LocalScholarColors.current
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Close",
            onClick = onClose,
            variant = GlassVariant.REGULAR,
            iconTint = palette.primaryText,
            size = 48.dp,
            iconSize = 22.dp,
            modifier = Modifier.testTag("task_editor_close_button"),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!statusLabel.isNullOrBlank()) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = if (statusHighlighted) primary else palette.secondaryValueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("task_editor_save_status"),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onDeleteRequest != null) {
                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("task_editor_overflow_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More actions",
                            tint = palette.primaryText,
                        )
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = palette.cardSurface,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete task",
                                    color = semantic.critical,
                                    fontWeight = FontWeight.Medium,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = semantic.critical,
                                )
                            },
                            onClick = {
                                overflowExpanded = false
                                onDeleteRequest()
                            },
                            modifier = Modifier.testTag("task_editor_delete_menu_item"),
                        )
                    }
                }
            }

            GlassIconButton(
                icon = Icons.Rounded.Check,
                contentDescription = saveContentDescription,
                onClick = onSave,
                variant = GlassVariant.TINTED,
                tintColor = primary,
                iconTint = Color.White,
                enabled = canSave,
                size = 48.dp,
                iconSize = 22.dp,
                modifier = Modifier.testTag(saveTestTag),
            )
        }
    }
}

@Composable
fun TaskEditorCard(
    palette: TaskEditorPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun TaskEditorSectionLabel(
    text: String,
    palette: TaskEditorPalette,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
            ),
            color = palette.secondaryValueText,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = palette.secondaryValueText,
            )
        }
    }
}

@Composable
fun TaskEditorRowDivider(
    palette: TaskEditorPalette,
    startIndent: Dp = 56.dp,
    endIndent: Dp = 0.dp,
) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.6.dp,
        color = palette.divider.copy(alpha = if (palette.isDark) 0.72f else 0.85f),
    )
}

@Composable
fun TaskEditorTitleNotesCard(
    title: String,
    onTitleChange: (String) -> Unit,
    titlePlaceholder: String,
    notes: String,
    onNotesChange: (String) -> Unit,
    notesPlaceholder: String = "Notes",
    palette: TaskEditorPalette,
    titleTestTag: String,
    notesTestTag: String? = null,
    titleFocusRequester: FocusRequester? = null,
    onTitleDone: (() -> Unit)? = null,
    detectedContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val titleStyle = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.primaryText,
    )
    val notesStyle = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        color = palette.primaryText,
    )

    TaskEditorCard(palette = palette, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            if (title.isEmpty()) {
                Text(
                    text = titlePlaceholder,
                    style = titleStyle.copy(color = palette.placeholderText),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = title,
                onValueChange = onTitleChange,
                textStyle = titleStyle,
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = if (onTitleDone != null) ImeAction.Done else ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onTitleDone?.invoke() },
                ),
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .let { if (titleFocusRequester != null) it.focusRequester(titleFocusRequester) else it }
                    .testTag(titleTestTag),
            )
        }

        if (detectedContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            ) {
                detectedContent()
            }
        }

        TaskEditorRowDivider(palette = palette, startIndent = 16.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (notes.isEmpty()) {
                Text(
                    text = notesPlaceholder,
                    style = notesStyle.copy(color = palette.placeholderText),
                )
            }
            BasicTextField(
                value = notes,
                onValueChange = onNotesChange,
                textStyle = notesStyle,
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                minLines = 2,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .let { if (notesTestTag != null) it.testTag(notesTestTag) else it },
            )
        }
    }
}

@Composable
fun TaskEditorPropertyRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    palette: TaskEditorPalette,
    valueColor: Color? = null,
    emphasizeValue: Boolean = false,
    showChevron: Boolean = true,
    trailingDotColor: Color? = null,
    labelColor: Color? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    val badgeBackground = iconTint.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
    val resolvedValueColor = valueColor ?: if (emphasizeValue) palette.primaryText else palette.secondaryValueText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                fontWeight = if (labelColor != null) FontWeight.Medium else FontWeight.Normal,
            ),
            color = labelColor ?: palette.primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.widthIn(max = 176.dp),
        ) {
            if (trailingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(trailingDotColor),
                )
            }
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = if (emphasizeValue) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = resolvedValueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.placeholderText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun TaskEditorAdvancedSection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    isImportant: Boolean,
    onImportantChange: (Boolean) -> Unit,
    isUrgent: Boolean,
    onUrgentChange: (Boolean) -> Unit,
    palette: TaskEditorPalette,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "advanced_chevron_rotation",
    )
    val accent = MaterialTheme.colorScheme.primary
    val activeSummary = remember(isImportant, isUrgent) {
        when {
            isImportant && isUrgent -> "Important · Urgent"
            isImportant -> "Important"
            isUrgent -> "Urgent"
            else -> "Off"
        }
    }

    TaskEditorCard(palette = palette, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onToggleExpanded)
                .testTag("task_editor_advanced_toggle")
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.secondaryValueText.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = palette.secondaryValueText,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Advanced Options",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = palette.primaryText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = activeSummary,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = if (isImportant || isUrgent) accent else palette.secondaryValueText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse advanced options" else "Expand advanced options",
                tint = palette.placeholderText,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column {
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                TaskEditorSwitchRow(
                    title = "Important",
                    subtitle = "High academic or long-term impact",
                    checked = isImportant,
                    onCheckedChange = onImportantChange,
                    contentDescription = "Toggle Important",
                    palette = palette,
                    testTag = "task_editor_important_switch",
                )
                TaskEditorRowDivider(palette = palette, startIndent = 16.dp)
                TaskEditorSwitchRow(
                    title = "Urgent",
                    subtitle = "Needs immediate attention",
                    checked = isUrgent,
                    onCheckedChange = onUrgentChange,
                    contentDescription = "Toggle Urgent",
                    palette = palette,
                    testTag = "task_editor_urgent_switch",
                )
            }
        }
    }
}

@Composable
private fun TaskEditorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    palette: TaskEditorPalette,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = palette.primaryText,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = palette.secondaryValueText,
            )
        }
        ScholarToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = contentDescription,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
fun TaskEditorSubtasksSection(
    subtasks: List<SubtaskEntity>,
    newSubtaskTitle: String,
    onNewSubtaskTitleChange: (String) -> Unit,
    onAddSubtask: () -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onDeleteSubtask: (Long) -> Unit,
    palette: TaskEditorPalette,
    modifier: Modifier = Modifier,
) {
    val sorted = remember(subtasks) { subtasks.sortedBy { it.sortOrder } }
    val completedCount = remember(sorted) { sorted.count { it.isCompleted } }
    val accent = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxWidth()) {
        TaskEditorSectionLabel(
            text = "Subtasks",
            trailing = if (sorted.isEmpty()) "None" else "$completedCount of ${sorted.size} done",
            palette = palette,
        )

        TaskEditorCard(palette = palette) {
            sorted.forEachIndexed { index, sub ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 22.dp),
                                role = Role.Checkbox,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSubtask(sub)
                                },
                            )
                            .semantics {
                                contentDescription = if (sub.isCompleted) {
                                    "Mark ${sub.title} incomplete"
                                } else {
                                    "Complete ${sub.title}"
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (sub.isCompleted) accent else Color.Transparent)
                                .border(
                                    width = if (sub.isCompleted) 0.dp else 1.7.dp,
                                    color = if (sub.isCompleted) accent else palette.placeholderText,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sub.isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (sub.isCompleted) palette.secondaryValueText else palette.primaryText,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                    )

                    IconButton(
                        onClick = { onDeleteSubtask(sub.id) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove subtask ${sub.title}",
                            tint = palette.placeholderText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                TaskEditorRowDivider(palette = palette, startIndent = 52.dp)
            }

            // Inline Add subtask row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (newSubtaskTitle.isNotBlank()) accent else palette.secondaryValueText,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (newSubtaskTitle.isEmpty()) {
                        Text(
                            text = "Add subtask",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = palette.placeholderText,
                        )
                    }
                    BasicTextField(
                        value = newSubtaskTitle,
                        onValueChange = onNewSubtaskTitleChange,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            color = palette.primaryText,
                        ),
                        cursorBrush = SolidColor(accent),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newSubtaskTitle.isNotBlank()) {
                                    onAddSubtask()
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_editor_subtask_input"),
                    )
                }
                TextButton(
                    onClick = onAddSubtask,
                    enabled = newSubtaskTitle.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_editor_add_subtask_button"),
                ) {
                    Text(
                        text = "Add",
                        fontWeight = FontWeight.SemiBold,
                        color = if (newSubtaskTitle.isNotBlank()) accent else palette.placeholderText,
                    )
                }
            }
        }
    }
}

@Immutable
data class TaskEditorOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val dotColor: Color? = null,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> TaskEditorSelectionSheet(
    title: String,
    options: List<TaskEditorOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.primaryText,
                    modifier = Modifier.padding(start = 4.dp),
                )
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

            TaskEditorCard(palette = palette) {
                options.forEachIndexed { index, option ->
                    val isSelected = option.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                onSelect(option.value)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (option.dotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(option.dotColor),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                        } else if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = option.iconTint ?: palette.secondaryValueText,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = palette.primaryText,
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = palette.secondaryValueText,
                                )
                            }
                        }

                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (index < options.lastIndex) {
                        val indent = if (option.dotColor != null || option.icon != null) 42.dp else 16.dp
                        TaskEditorRowDivider(palette = palette, startIndent = indent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDatePickerDialog(
    initialEpochDay: Long?,
    onSelectDate: (Long?) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = (initialEpochDay ?: todayEpoch).let {
            LocalDate.ofEpochDay(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = palette.cardSurface),
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val epochDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toEpochDay()
                        onSelectDate(epochDay)
                    }
                    onDismiss()
                },
            ) {
                Text("Set Date", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (initialEpochDay != null) {
                    TextButton(
                        onClick = {
                            onSelectDate(null)
                            onDismiss()
                        },
                    ) {
                        Text("Clear", color = LocalScholarColors.current.critical)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            colors = DatePickerDefaults.colors(containerColor = palette.cardSurface),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorTimePickerDialog(
    initialMinuteOfDay: Int?,
    onSelectMinute: (Int?) -> Unit,
    onDismiss: () -> Unit,
    palette: TaskEditorPalette,
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val initialHour = (initialMinuteOfDay ?: 9 * 60) / 60
    val initialMinute = (initialMinuteOfDay ?: 9 * 60) % 60
    val timeState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = is24Hour,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Select Time",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.primaryText,
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        containerColor = palette.cardSurface,
                        clockDialColor = palette.sheetBackground,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSelectMinute(timeState.hour * 60 + timeState.minute)
                    onDismiss()
                },
            ) {
                Text("Set Time", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (initialMinuteOfDay != null) {
                    TextButton(
                        onClick = {
                            onSelectMinute(null)
                            onDismiss()
                        },
                    ) {
                        Text("All Day", color = LocalScholarColors.current.critical)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}

fun formatReminderLabel(minutesBefore: Int?): String = when (minutesBefore) {
    null -> "None"
    0 -> "At due time"
    15 -> "15 min before"
    30 -> "30 min before"
    60 -> "1 hour before"
    1440 -> "1 day before"
    else -> "$minutesBefore min before"
}

val TaskReminderOptions: List<Int?> = listOf(null, 0, 15, 30, 60, 1440)
