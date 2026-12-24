package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalScholarColors

/**
 * Shared neutral monochromatic icon container used across creation and editing form rows.
 * Matches the Course editor's exact 28.dp rounded tile and 17.dp outlined icon sizing.
 */
@Composable
fun ScholarFormIconTile(
    icon: ImageVector,
    palette: TaskEditorPalette,
    iconTint: Color? = null,
    modifier: Modifier = Modifier,
) {
    val resolvedIconTint = iconTint
        ?: palette.primaryText.copy(alpha = if (palette.isDark) 0.88f else 0.78f)
    val badgeBackground = if (iconTint != null) {
        iconTint.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
    } else {
        palette.primaryText.copy(alpha = if (palette.isDark) 0.11f else 0.06f)
    }

    Box(
        modifier = modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(badgeBackground),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedIconTint,
            modifier = Modifier.size(17.dp),
        )
    }
}

/**
 * Shared form selection row reused across all creation and editing bottom sheets
 * (Course, Class Slot, Exam, Task, Syllabus Topic, Focus Session, Calendar).
 *
 * Uses a neutral monochromatic leading icon by default for calm, consistent visual hierarchy.
 */
@Composable
fun ScholarFormSelectionRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    palette: TaskEditorPalette,
    iconTint: Color? = null,
    valueColor: Color? = null,
    emphasizeValue: Boolean = false,
    showChevron: Boolean = true,
    trailingDotColor: Color? = null,
    labelColor: Color? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    val resolvedValueColor = valueColor
        ?: if (emphasizeValue) palette.primaryText else palette.secondaryValueText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScholarFormIconTile(
            icon = icon,
            palette = palette,
            iconTint = iconTint,
        )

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

/**
 * Shared collapsible section row with the exact same leading icon tile, height, padding,
 * typography, and trailing chevron alignment as [ScholarFormSelectionRow].
 */
@Composable
fun ScholarFormExpandableRow(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    palette: TaskEditorPalette,
    summary: String = "",
    summaryColor: Color? = null,
    iconTint: Color? = null,
    testTag: String? = null,
    expandContentDescription: String = "Expand $label",
    collapseContentDescription: String = "Collapse $label",
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "form_expandable_chevron_rotation",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onToggle)
                .let { if (testTag != null) it.testTag(testTag) else it }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScholarFormIconTile(
                icon = icon,
                palette = palette,
                iconTint = iconTint,
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 176.dp),
            ) {
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = summaryColor ?: palette.secondaryValueText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) collapseContentDescription else expandContentDescription,
                    tint = palette.placeholderText,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(content = content)
        }
    }
}

/**
 * Shared prominent primary title input matching the Course editor's 20.sp SemiBold field.
 */
@Composable
fun ScholarFormTitleField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: TaskEditorPalette,
    testTag: String,
    errorMessage: String? = null,
    singleLine: Boolean = false,
    maxLines: Int = 2,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val semantic = LocalScholarColors.current
    val titleStyle = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.primaryText,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = titleStyle.copy(color = palette.placeholderText),
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = titleStyle,
                singleLine = singleLine,
                maxLines = maxLines,
                cursorBrush = SolidColor(accent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = semantic.critical,
            )
        }
    }
}

/**
 * Shared grouped inline text/numeric input row matching the Course editor's row height and typography.
 */
@Composable
fun ScholarFormLabeledInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: TaskEditorPalette,
    testTag: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    errorMessage: String? = null,
    alignEnd: Boolean = false,
    labelWidth: Dp? = 86.dp,
    inputWidth: Dp? = null,
    tabularNumbers: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val semantic = LocalScholarColors.current
    val isError = !errorMessage.isNullOrBlank()
    val textStyle = TextStyle(
        fontSize = if (alignEnd) 15.sp else 16.sp,
        fontWeight = if (alignEnd) FontWeight.Medium else FontWeight.Normal,
        fontFeatureSettings = if (tabularNumbers) "tnum" else null,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        color = if (isError) semantic.critical else palette.primaryText,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = when {
                alignEnd -> Modifier.weight(1f)
                labelWidth != null -> Modifier.width(labelWidth)
                else -> Modifier.weight(1f)
            },
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isError) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.critical,
                )
            }
        }

        if (alignEnd) {
            Spacer(modifier = Modifier.width(12.dp))
        }

        Box(
            modifier = when {
                inputWidth != null -> Modifier.width(inputWidth)
                else -> Modifier.weight(1f)
            },
            contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(
                        fontWeight = FontWeight.Normal,
                        color = palette.placeholderText,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = textStyle,
                singleLine = true,
                cursorBrush = SolidColor(accent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }
    }
}
