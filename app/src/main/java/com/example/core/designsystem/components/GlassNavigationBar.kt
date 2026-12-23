package com.example.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.core.designsystem.glass.GlassSurface
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassMaterialTokens
import com.example.core.designsystem.tokens.ScholarElevationTokens
import com.example.core.designsystem.tokens.ScholarMotionTokens
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalScholarColors

@Immutable
data class GlassNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val testTag: String,
)

/**
 * Floating capsule Liquid Glass bottom navigation bar (Layer B).
 * Uses an animated sliding optical pill lens behind the active destination while keeping
 * icons and compact labels crisp and high-contrast.
 */
@Composable
fun GlassNavigationBar(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    configOverride: GlassAccessibilityConfig? = null,
) {
    if (items.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val glassConfig = configOverride ?: LocalGlassConfig.current
    val semanticColors = LocalScholarColors.current
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    GlassSurface(
        modifier = modifier
            .height(GlassMaterialTokens.FloatingNavHeight),
        shape = ScholarShapeTokens.NavBarCapsule,
        cornerRadiusHint = ScholarShapeTokens.NavBarCornerRadiusDp,
        variant = GlassVariant.REGULAR,
        shadowElevation = ScholarElevationTokens.FloatingNavBar,
        configOverride = configOverride,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
        ) {
            val itemWidth = maxWidth / items.size
            val lensOffsetState = animateDpAsState(
                targetValue = itemWidth * clampedIndex,
                animationSpec = if (glassConfig.reducedMotion) {
                    snap()
                } else {
                    spring(
                        dampingRatio = ScholarMotionTokens.SpringDampingSnappy,
                        stiffness = ScholarMotionTokens.SpringStiffnessGentle,
                    )
                },
                label = "nav_lens_offset",
            )

            // Animated selected capsule lens inside the floating glass bar
            val lensFill = if (semanticColors.isDark) {
                colorScheme.primary.copy(alpha = if (glassConfig.enhancedContrast) 0.30f else 0.22f)
            } else {
                colorScheme.primary.copy(alpha = if (glassConfig.enhancedContrast) 0.18f else 0.13f)
            }
            val lensBorder = if (semanticColors.isDark) {
                colorScheme.primary.copy(alpha = 0.32f)
            } else {
                colorScheme.primary.copy(alpha = 0.22f)
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(lensOffsetState.value.roundToPx(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(lensFill)
                    .border(0.75.dp, lensBorder, CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == clampedIndex
                    val itemColor = if (isSelected) {
                        colorScheme.primary
                    } else {
                        semanticColors.secondaryText
                    }
                    val interactionSource = remember(item.id) { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = colorScheme.primary),
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(index)
                                },
                            )
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            modifier = Modifier.size(21.dp),
                            tint = itemColor,
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = itemColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
