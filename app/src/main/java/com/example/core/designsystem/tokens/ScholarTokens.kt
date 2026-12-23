package com.example.core.designsystem.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * User-configurable Liquid Glass rendering quality mode.
 * Persisted in DataStore so students can tune visual fidelity vs battery usage.
 */
enum class GlassQualityMode(
    val label: String,
    val description: String,
) {
    AUTO("Auto", "Adapts to Android version and system capabilities"),
    HIGH("High", "Full AGSL optical refraction and real-time backdrop blur (API 33+)"),
    BALANCED("Balanced", "Hardware backdrop blur with specular rim (API 31+)"),
    REDUCED("Reduced", "Translucent neutral frosted surface without live blur"),
    OFF("Off", "High-contrast near-opaque controls with zero blur"),
}

@Immutable
data class GlassAccessibilityConfig(
    val qualityMode: GlassQualityMode = GlassQualityMode.AUTO,
    val reducedMotion: Boolean = false,
    val reducedTransparency: Boolean = false,
    val enhancedContrast: Boolean = false,
)

object ScholarShapeTokens {
    val ExtraSmall: Shape = RoundedCornerShape(8.dp)
    val Control: Shape = RoundedCornerShape(12.dp)
    val Card: Shape = RoundedCornerShape(16.dp)
    val GroupedCard: Shape = RoundedCornerShape(18.dp)
    val LargeCard: Shape = RoundedCornerShape(22.dp)
    val SheetTop: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val NavBarCapsule: Shape = RoundedCornerShape(32.dp)
    val Capsule: Shape = CircleShape

    val CardCornerRadiusDp: Dp = 16.dp
    val ControlCornerRadiusDp: Dp = 12.dp
    val NavBarCornerRadiusDp: Dp = 32.dp
    val SheetCornerRadiusDp: Dp = 28.dp
}

object ScholarElevationTokens {
    val None: Dp = 0.dp
    val ContentCard: Dp = 0.dp
    val Subtle: Dp = 2.dp
    val FloatingControl: Dp = 6.dp
    val FloatingNavBar: Dp = 8.dp
    val FloatingFab: Dp = 8.dp
    val Sheet: Dp = 12.dp
}

object GlassMaterialTokens {
    // Blur radii (dp) tuned for crisp optical clarity and smooth 60fps rendering
    val BlurRegularDp: Dp = 14.dp
    val BlurClearDp: Dp = 10.dp
    val BlurTintedDp: Dp = 12.dp
    val BlurBalancedDp: Dp = 10.dp

    // Optical refraction edge displacement (normalized to AGSL shader band)
    const val RefractionRegular: Float = 0.14f
    const val RefractionClear: Float = 0.18f
    const val RefractionTinted: Float = 0.12f

    // Specular edge intensities
    const val SpecularLight: Float = 0.72f
    const val SpecularDark: Float = 0.34f
    const val SpecularHighContrast: Float = 0.85f

    // Minimum touch target across all controls
    val MinTouchTarget: Dp = 48.dp
    val FloatingNavHeight: Dp = 64.dp
    val FloatingNavHorizontalPadding: Dp = 16.dp
    val FloatingContentBottomClearance: Dp = 120.dp
}

object ScholarMotionTokens {
    const val PressScaleDefault: Float = 0.97f
    const val PressScaleProminent: Float = 0.95f
    const val SpringStiffnessSnappy: Float = 520f
    const val SpringDampingSnappy: Float = 0.78f
    const val SpringStiffnessGentle: Float = 360f
    const val SpringDampingGentle: Float = 0.84f
}
