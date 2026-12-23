package com.example.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.ScholarMotionTokens
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalScholarColors

/**
 * Apple-inspired Liquid Glass Segmented Control:
 * - Recessed neutral track
 * - Spring-animated raised capsule lens for the selected option
 * - Full 48.dp touch target height
 */
@Composable
fun <T> ScholarSegmentedControl(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    labelFor: (T) -> String,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null,
) {
    if (options.isEmpty()) return
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val semanticColors = LocalScholarColors.current
    val glassConfig = LocalGlassConfig.current
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    val trackColor = if (semanticColors.isDark) {
        Color(0xFF1C1C1E)
    } else {
        Color(0xFFDCDCE2)
    }
    val thumbColor = if (semanticColors.isDark) {
        Color(0xFF48484D)
    } else {
        Color.White
    }
    val thumbBorder = if (semanticColors.isDark) {
        Color.White.copy(alpha = if (glassConfig.enhancedContrast) 0.42f else 0.24f)
    } else {
        Color.Black.copy(alpha = if (glassConfig.enhancedContrast) 0.22f else 0.10f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = if (glassConfig.enhancedContrast) 1.dp else 0.6.dp,
                color = if (semanticColors.isDark) {
                    Color.White.copy(alpha = 0.09f)
                } else {
                    Color.Black.copy(alpha = 0.06f)
                },
                shape = CircleShape,
            )
            .padding(3.5.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segmentWidth = maxWidth / options.size
            val indicatorOffsetState = animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = if (glassConfig.reducedMotion) {
                    snap()
                } else {
                    spring(
                        dampingRatio = 0.82f,
                        stiffness = ScholarMotionTokens.SpringStiffnessSnappy,
                    )
                },
                label = "segmented_indicator_offset",
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetState.value.roundToPx(), 0) }
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (semanticColors.isDark) 3.dp else 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.16f),
                        spotColor = Color.Black.copy(alpha = 0.20f),
                    )
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(0.75.dp, thumbBorder, CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = index == selectedIndex
                    val label = labelFor(option)
                    val interactionSource = remember(option) { MutableInteractionSource() }
                    val labelColor by androidx.compose.animation.animateColorAsState(
                        targetValue = if (isSelected) {
                            colorScheme.onSurface
                        } else if (semanticColors.isDark) {
                            Color(0xFFB5B5BC)
                        } else {
                            Color(0xFF3A3A3C)
                        },
                        label = "segment_label_color",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onOptionSelected(option)
                                },
                            )
                            .then(
                                if (testTagPrefix != null) {
                                    Modifier.testTag("${testTagPrefix}_$index")
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
