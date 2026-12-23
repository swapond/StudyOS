package com.example.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.glass.GlassSurface
import com.example.core.designsystem.glass.GlassVariant
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassMaterialTokens
import com.example.core.designsystem.tokens.ScholarElevationTokens
import com.example.ui.theme.LocalScholarColors

enum class GlassButtonStyle {
    PRIMARY,
    SECONDARY,
    NEUTRAL,
    DESTRUCTIVE,
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GlassButtonStyle = GlassButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    configOverride: GlassAccessibilityConfig? = null,
) {
    val haptics = LocalHapticFeedback.current
    val semanticColors = LocalScholarColors.current
    val colorScheme = MaterialTheme.colorScheme

    val variant = when (style) {
        GlassButtonStyle.PRIMARY -> GlassVariant.TINTED
        GlassButtonStyle.SECONDARY -> GlassVariant.REGULAR
        GlassButtonStyle.NEUTRAL -> GlassVariant.CLEAR
        GlassButtonStyle.DESTRUCTIVE -> GlassVariant.REGULAR
    }

    val tintColor: Color? = when (style) {
        GlassButtonStyle.PRIMARY -> colorScheme.primary
        GlassButtonStyle.DESTRUCTIVE -> semanticColors.criticalContainer
        else -> null
    }

    val resolvedContentColor: Color = when (style) {
        GlassButtonStyle.PRIMARY -> colorScheme.onPrimary
        GlassButtonStyle.DESTRUCTIVE -> semanticColors.critical
        GlassButtonStyle.SECONDARY -> colorScheme.onSurface
        GlassButtonStyle.NEUTRAL -> colorScheme.onSurface
    }

    val interactive = enabled && !loading
    GlassSurface(
        modifier = modifier
            .defaultMinSize(minWidth = GlassMaterialTokens.MinTouchTarget, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.48f),
        shape = CircleShape,
        cornerRadiusHint = 24.dp,
        variant = variant,
        tintColor = tintColor,
        contentColor = resolvedContentColor,
        shadowElevation = if (style == GlassButtonStyle.PRIMARY) {
            ScholarElevationTokens.FloatingControl
        } else {
            ScholarElevationTokens.Subtle
        },
        configOverride = configOverride,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = interactive,
        role = Role.Button,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = resolvedContentColor,
                )
                Spacer(Modifier.width(10.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = resolvedContentColor,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = resolvedContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassVariant = GlassVariant.REGULAR,
    tintColor: Color? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    size: Dp = GlassMaterialTokens.MinTouchTarget,
    iconSize: Dp = 20.dp,
    configOverride: GlassAccessibilityConfig? = null,
) {
    val haptics = LocalHapticFeedback.current
    val resolvedSize = size.coerceAtLeast(GlassMaterialTokens.MinTouchTarget)

    GlassSurface(
        modifier = modifier
            .size(resolvedSize)
            .alpha(if (enabled) 1f else 0.45f),
        shape = CircleShape,
        cornerRadiusHint = resolvedSize / 2,
        variant = variant,
        tintColor = tintColor,
        contentColor = iconTint,
        shadowElevation = ScholarElevationTokens.FloatingControl,
        configOverride = configOverride,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        role = Role.Button,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = iconTint ?: androidx.compose.material3.LocalContentColor.current,
        )
    }
}

@Composable
fun GlassFloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 56.dp,
    configOverride: GlassAccessibilityConfig? = null,
) {
    val haptics = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme

    GlassSurface(
        modifier = modifier
            .size(size.coerceAtLeast(GlassMaterialTokens.MinTouchTarget))
            .alpha(if (enabled) 1f else 0.5f),
        shape = CircleShape,
        cornerRadiusHint = size / 2,
        variant = GlassVariant.TINTED,
        tintColor = colorScheme.primary,
        contentColor = colorScheme.onPrimary,
        shadowElevation = ScholarElevationTokens.FloatingFab,
        configOverride = configOverride,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        role = Role.Button,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
            tint = colorScheme.onPrimary,
        )
    }
}
