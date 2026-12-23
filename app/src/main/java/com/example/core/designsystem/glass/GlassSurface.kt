package com.example.core.designsystem.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.ScholarElevationTokens
import com.example.core.designsystem.tokens.ScholarShapeTokens
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalScholarColors

/** Non-state holder so layout position updates never trigger recomposition. */
private class GlassBoundsHolder {
    @Volatile
    var topLeft: Offset = Offset.Zero
}

/**
 * Core Liquid Glass container for Layer B functional controls (navigation bars, toolbars,
 * floating action buttons, primary action buttons, search bars, and active lenses).
 *
 * Performance architecture:
 * - Zero interaction/animation overhead when `onClick == null`
 * - Press scale reads `State<Float>` strictly in `graphicsLayer` (draw phase, zero recompositions)
 * - Live backdrop sampling runs only when `LocalGlassBackdrop` is provided AND `useLiveBackdrop` is true
 * - Foreground content renders outside any blur/refraction effect so text & icons stay razor sharp
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ScholarShapeTokens.Capsule,
    cornerRadiusHint: Dp = ScholarShapeTokens.NavBarCornerRadiusDp,
    variant: GlassVariant = GlassVariant.REGULAR,
    tintColor: Color? = null,
    contentColor: Color? = null,
    shadowElevation: Dp = ScholarElevationTokens.FloatingControl,
    configOverride: GlassAccessibilityConfig? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val semanticColors = LocalScholarColors.current
    val colorScheme = MaterialTheme.colorScheme
    val glassConfig = configOverride ?: LocalGlassConfig.current
    val backdrop = LocalGlassBackdrop.current

    val resolvedInteractionSource = if (onClick != null) {
        interactionSource ?: remember { MutableInteractionSource() }
    } else {
        null
    }

    val pressScaleState: State<Float>? = if (resolvedInteractionSource != null && enabled) {
        val isPressed by resolvedInteractionSource.collectIsPressedAsState()
        rememberGlassPressScale(
            isPressed = isPressed,
            reducedMotion = glassConfig.reducedMotion,
        )
    } else {
        null
    }

    val tier = remember(glassConfig) { GlassCapabilities.resolveTier(glassConfig) }
    val material = remember(
        variant,
        semanticColors.isDark,
        tier,
        colorScheme.primary,
        colorScheme.onPrimary,
        colorScheme.onSurface,
        glassConfig,
        tintColor,
    ) {
        GlassMaterialResolver.resolve(
            variant = variant,
            isDark = semanticColors.isDark,
            tier = tier,
            accentColor = colorScheme.primary,
            onAccentColor = colorScheme.onPrimary,
            primaryText = colorScheme.onSurface,
            config = glassConfig,
            customTint = tintColor,
        )
    }

    val needsBackdropTracking = material.useLiveBackdrop && backdrop != null
    val boundsHolder = remember { GlassBoundsHolder() }
    var componentSize by remember { mutableStateOf(IntSize.Zero) }

    val backdropEffect = if (needsBackdropTracking) {
        val density = LocalDensity.current
        val blurPx = with(density) { material.blurRadius.toPx() }
        val cornerPx = with(density) {
            val hintPx = cornerRadiusHint.toPx()
            val maxR = (minOf(componentSize.width, componentSize.height) / 2f).coerceAtLeast(1f)
            hintPx.coerceAtMost(maxR)
        }
        remember(
            tier,
            componentSize,
            cornerPx,
            blurPx,
            material.refractionStrength,
            material.specularStrength,
            material.shaderTintColor,
            material.borderTopLeft,
        ) {
            GlassShaderEngine.buildBackdropRenderEffect(
                tier = tier,
                widthPx = componentSize.width.toFloat(),
                heightPx = componentSize.height.toFloat(),
                cornerRadiusPx = cornerPx,
                blurRadiusPx = blurPx,
                refractionStrength = material.refractionStrength,
                specularStrength = material.specularStrength,
                tintColor = material.shaderTintColor,
                highlightColor = material.borderTopLeft,
            )
        }
    } else {
        null
    }

    val effectiveShadow = if (semanticColors.isDark) {
        (shadowElevation * 0.45f)
    } else {
        shadowElevation
    }
    val rimBrush = remember(material.borderTopLeft, material.borderBottomRight) {
        Brush.linearGradient(
            colors = listOf(material.borderTopLeft, material.borderBottomRight),
        )
    }
    val resolvedContentColor = contentColor ?: material.contentColor

    Box(
        modifier = modifier
            .then(
                if (needsBackdropTracking) {
                    Modifier
                        .onSizeChanged { newSize ->
                            if (newSize != componentSize) {
                                componentSize = newSize
                            }
                        }
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) {
                                boundsHolder.topLeft = coords.positionInRoot()
                            }
                        }
                } else {
                    Modifier
                },
            )
            .then(
                if (pressScaleState != null) {
                    Modifier.graphicsLayer {
                        val s = pressScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                } else {
                    Modifier
                },
            )
            .shadow(
                elevation = effectiveShadow,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (semanticColors.isDark) 0.42f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (semanticColors.isDark) 0.48f else 0.14f),
            )
            .clip(shape)
            .then(
                if (onClick != null && resolvedInteractionSource != null) {
                    Modifier.clickable(
                        interactionSource = resolvedInteractionSource,
                        indication = ripple(bounded = true),
                        enabled = enabled,
                        role = role,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = contentAlignment,
    ) {
        // 1. Live refracted & blurred backdrop sampling Layer A (strictly clipped & recursion-safe)
        if (backdrop != null && backdropEffect != null) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        this.renderEffect = backdropEffect
                        this.clip = true
                        this.shape = shape
                    },
            ) {
                if (
                    size.width >= 1f &&
                    size.height >= 1f &&
                    backdrop.hasRecorded &&
                    !backdrop.isRecording &&
                    !backdrop.graphicsLayer.isReleased
                ) {
                    val dx = backdrop.rootOffset.x - boundsHolder.topLeft.x
                    val dy = backdrop.rootOffset.y - boundsHolder.topLeft.y
                    if (dx.isFinite() && dy.isFinite()) {
                        clipRect(0f, 0f, size.width, size.height) {
                            translate(left = dx, top = dy) {
                                runCatching { drawLayer(backdrop.graphicsLayer) }
                            }
                        }
                    }
                }
            }
        }

        // 2. Material neutral/tinted fill + directional specular rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(material.fillColor, shape)
                .border(width = material.borderWidth, brush = rimBrush, shape = shape),
        )

        // 3. Sharp, unblurred foreground content slot
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}
