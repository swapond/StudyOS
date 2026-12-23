package com.example.core.designsystem.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.core.designsystem.tokens.GlassMaterialTokens
import com.example.core.designsystem.tokens.GlassQualityMode

enum class GlassVariant {
    /** Balanced translucent glass for floating navigation bars, toolbars, and search bars. */
    REGULAR,

    /** Higher clarity optical glass for floating pill buttons and icon controls over rich content. */
    CLEAR,

    /** Accent-tinted glass reserved strictly for primary actions, active nav lens, and FAB. */
    TINTED,

    /** High-opacity neutral fallback preserving geometry and contrast without backdrop blur. */
    OPAQUE_FALLBACK,
}

@Immutable
data class GlassMaterialSpec(
    val fillColor: Color,
    val shaderTintColor: Color,
    val borderTopLeft: Color,
    val borderBottomRight: Color,
    val borderWidth: Dp,
    val blurRadius: Dp,
    val refractionStrength: Float,
    val specularStrength: Float,
    val contentColor: Color,
    val useLiveBackdrop: Boolean,
)

object GlassMaterialResolver {

    fun resolve(
        variant: GlassVariant,
        isDark: Boolean,
        tier: GlassRenderTier,
        accentColor: Color,
        onAccentColor: Color,
        primaryText: Color,
        config: GlassAccessibilityConfig,
        customTint: Color? = null,
    ): GlassMaterialSpec {
        val effectiveVariant = if (
            variant == GlassVariant.OPAQUE_FALLBACK ||
            tier == GlassRenderTier.TIER_C_FALLBACK ||
            config.reducedTransparency ||
            config.enhancedContrast ||
            config.qualityMode == GlassQualityMode.OFF
        ) {
            if (variant == GlassVariant.TINTED) GlassVariant.TINTED else GlassVariant.OPAQUE_FALLBACK
        } else {
            variant
        }

        val liveBackdrop = tier != GlassRenderTier.TIER_C_FALLBACK &&
            effectiveVariant != GlassVariant.OPAQUE_FALLBACK &&
            !config.reducedTransparency &&
            !config.enhancedContrast &&
            config.qualityMode != GlassQualityMode.OFF &&
            config.qualityMode != GlassQualityMode.REDUCED

        val tintBase = customTint ?: accentColor
        val highContrast = config.enhancedContrast

        return when (effectiveVariant) {
            GlassVariant.TINTED -> {
                // High-opacity accent tint does not benefit from replaying and blurring the full
                // Layer A RenderNode; keeping it crisp with directional specular rim cuts GPU overdraw.
                val fillAlpha = when {
                    highContrast -> 0.98f
                    isDark -> 0.94f
                    else -> 0.96f
                }
                GlassMaterialSpec(
                    fillColor = tintBase.copy(alpha = fillAlpha),
                    shaderTintColor = tintBase.copy(alpha = if (isDark) 0.34f else 0.28f),
                    borderTopLeft = Color.White.copy(alpha = if (highContrast) 0.70f else 0.45f),
                    borderBottomRight = Color.White.copy(alpha = if (isDark) 0.14f else 0.18f),
                    borderWidth = if (highContrast) 1.25.dp else 0.85.dp,
                    blurRadius = 0.dp,
                    refractionStrength = 0f,
                    specularStrength = if (isDark) 0.38f else 0.56f,
                    contentColor = onAccentColor,
                    useLiveBackdrop = false,
                )
            }

            GlassVariant.CLEAR -> {
                val fill = if (isDark) {
                    Color(0xFF222226).copy(alpha = if (liveBackdrop) 0.52f else 0.88f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = if (liveBackdrop) 0.62f else 0.92f)
                }
                GlassMaterialSpec(
                    fillColor = fill,
                    shaderTintColor = if (isDark) {
                        Color(0xFF242428).copy(alpha = 0.24f)
                    } else {
                        Color.White.copy(alpha = 0.30f)
                    },
                    borderTopLeft = if (isDark) {
                        Color.White.copy(alpha = 0.28f)
                    } else {
                        Color.White.copy(alpha = 0.88f)
                    },
                    borderBottomRight = if (isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        Color(0xFF000000).copy(alpha = 0.08f)
                    },
                    borderWidth = 0.85.dp,
                    blurRadius = GlassMaterialTokens.BlurClearDp,
                    refractionStrength = GlassMaterialTokens.RefractionClear,
                    specularStrength = if (isDark) {
                        GlassMaterialTokens.SpecularDark
                    } else {
                        GlassMaterialTokens.SpecularLight
                    },
                    contentColor = primaryText,
                    useLiveBackdrop = liveBackdrop,
                )
            }

            GlassVariant.REGULAR -> {
                val fill = if (isDark) {
                    Color(0xFF1F1F23).copy(alpha = if (liveBackdrop) 0.68f else 0.92f)
                } else {
                    Color(0xFFFDFDFF).copy(alpha = if (liveBackdrop) 0.74f else 0.94f)
                }
                GlassMaterialSpec(
                    fillColor = fill,
                    shaderTintColor = if (isDark) {
                        Color(0xFF1E1E22).copy(alpha = 0.32f)
                    } else {
                        Color.White.copy(alpha = 0.38f)
                    },
                    borderTopLeft = if (isDark) {
                        Color.White.copy(alpha = 0.22f)
                    } else {
                        Color.White.copy(alpha = 0.85f)
                    },
                    borderBottomRight = if (isDark) {
                        Color.White.copy(alpha = 0.07f)
                    } else {
                        Color(0xFF000000).copy(alpha = 0.09f)
                    },
                    borderWidth = 0.85.dp,
                    blurRadius = if (tier == GlassRenderTier.TIER_B_RENDER_EFFECT) {
                        GlassMaterialTokens.BlurBalancedDp
                    } else {
                        GlassMaterialTokens.BlurRegularDp
                    },
                    refractionStrength = GlassMaterialTokens.RefractionRegular,
                    specularStrength = if (isDark) {
                        GlassMaterialTokens.SpecularDark
                    } else {
                        GlassMaterialTokens.SpecularLight
                    },
                    contentColor = primaryText,
                    useLiveBackdrop = liveBackdrop,
                )
            }

            GlassVariant.OPAQUE_FALLBACK -> {
                val reducedOnly = config.qualityMode == GlassQualityMode.REDUCED &&
                    !config.reducedTransparency &&
                    !highContrast
                val fillAlpha = when {
                    highContrast || config.reducedTransparency || config.qualityMode == GlassQualityMode.OFF -> 0.97f
                    reducedOnly -> 0.88f
                    else -> 0.95f
                }
                val baseFill = if (isDark) Color(0xFF1E1E22) else Color(0xFFFAFAFC)
                val borderTop = when {
                    highContrast && isDark -> Color.White.copy(alpha = 0.42f)
                    highContrast -> Color(0xFF1C1C1E).copy(alpha = 0.28f)
                    isDark -> Color.White.copy(alpha = 0.16f)
                    else -> Color.White.copy(alpha = 0.90f)
                }
                val borderBottom = when {
                    highContrast && isDark -> Color.White.copy(alpha = 0.24f)
                    highContrast -> Color(0xFF1C1C1E).copy(alpha = 0.22f)
                    isDark -> Color.White.copy(alpha = 0.07f)
                    else -> Color(0xFF000000).copy(alpha = 0.10f)
                }
                GlassMaterialSpec(
                    fillColor = baseFill.copy(alpha = fillAlpha),
                    shaderTintColor = baseFill.copy(alpha = fillAlpha),
                    borderTopLeft = borderTop,
                    borderBottomRight = borderBottom,
                    borderWidth = if (highContrast) 1.25.dp else 0.8.dp,
                    blurRadius = 0.dp,
                    refractionStrength = 0f,
                    specularStrength = 0f,
                    contentColor = primaryText,
                    useLiveBackdrop = false,
                )
            }
        }
    }
}
