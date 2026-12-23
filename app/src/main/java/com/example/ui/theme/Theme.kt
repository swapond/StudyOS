package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.tokens.GlassAccessibilityConfig

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class DisplayDensity(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact"),
}

@Immutable
data class ScholarSemanticColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val divider: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val elevatedSurface: Color,
    val groupedBackground: Color,
    val neutralControlSurface: Color,
)

@Immutable
data class ScholarSpacing(
    val isCompact: Boolean,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
    val rowVerticalPadding: Dp = if (isCompact) 8.dp else 12.dp,
    val cardPadding: Dp = if (isCompact) 14.dp else 16.dp,
    val sectionGap: Dp = if (isCompact) 14.dp else 20.dp,
)

val LocalScholarColors = staticCompositionLocalOf {
    ScholarSemanticColors(
        isDark = false,
        success = LightSuccess,
        successContainer = LightSuccess.copy(alpha = 0.14f),
        warning = LightWarning,
        warningContainer = LightWarning.copy(alpha = 0.14f),
        critical = LightCritical,
        criticalContainer = LightCritical.copy(alpha = 0.13f),
        divider = LightDivider,
        secondaryText = LightSecondaryText,
        tertiaryText = LightTertiaryText,
        elevatedSurface = LightSurface,
        groupedBackground = LightBackground,
        neutralControlSurface = LightSurfaceVariant,
    )
}

val LocalScholarSpacing = staticCompositionLocalOf {
    ScholarSpacing(isCompact = false)
}

val LocalGlassConfig = staticCompositionLocalOf {
    GlassAccessibilityConfig()
}

private val ScholarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ScholarOsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.SYSTEM_BLUE,
    displayDensity: DisplayDensity = DisplayDensity.COMFORTABLE,
    glassConfig: GlassAccessibilityConfig = GlassAccessibilityConfig(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val highContrast = glassConfig.enhancedContrast

    val colorScheme = when {
        useDark -> darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.darkPrimary.copy(alpha = 0.20f),
            onPrimaryContainer = accentPreset.darkPrimary,
            secondary = if (highContrast) Color(0xFFD1D1D6) else DarkSecondaryText,
            onSecondary = AmoledBackground,
            secondaryContainer = AmoledElevatedSurface,
            onSecondaryContainer = DarkPrimaryText,
            tertiary = DarkSuccess,
            background = AmoledBackground,
            onBackground = DarkPrimaryText,
            surface = AmoledSurface,
            onSurface = DarkPrimaryText,
            surfaceVariant = AmoledElevatedSurface,
            onSurfaceVariant = if (highContrast) Color(0xFFD1D1D6) else DarkSecondaryText,
            surfaceContainerLowest = AmoledBackground,
            surfaceContainerLow = AmoledSurface,
            surfaceContainer = AmoledElevatedSurface,
            surfaceContainerHigh = Color(0xFF26262A),
            outline = if (highContrast) Color(0xFF636366) else AmoledDivider,
            outlineVariant = if (highContrast) Color(0xFF48484A) else AmoledDivider,
            error = DarkCritical,
            onError = Color.White,
        )
        else -> lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.lightPrimary.copy(alpha = 0.13f),
            onPrimaryContainer = accentPreset.lightPrimary,
            secondary = if (highContrast) Color(0xFF3A3A3C) else LightSecondaryText,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightPrimaryText,
            tertiary = LightSuccess,
            background = LightBackground,
            onBackground = LightPrimaryText,
            surface = LightSurface,
            onSurface = LightPrimaryText,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = if (highContrast) Color(0xFF3A3A3C) else LightSecondaryText,
            surfaceContainerLowest = LightPureBackground,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurfaceVariant,
            surfaceContainerHigh = Color(0xFFE2E2E8),
            outline = if (highContrast) Color(0xFF8E8E93) else LightDivider,
            outlineVariant = if (highContrast) Color(0xFFA0A0A8) else LightDivider,
            error = LightCritical,
            onError = Color.White,
        )
    }

    val semanticColors = if (useDark) {
        ScholarSemanticColors(
            isDark = true,
            success = DarkSuccess,
            successContainer = DarkSuccess.copy(alpha = 0.16f),
            warning = DarkWarning,
            warningContainer = DarkWarning.copy(alpha = 0.16f),
            critical = DarkCritical,
            criticalContainer = DarkCritical.copy(alpha = 0.16f),
            divider = if (highContrast) Color(0xFF545458) else AmoledDivider,
            secondaryText = if (highContrast) Color(0xFFD1D1D6) else DarkSecondaryText,
            tertiaryText = if (highContrast) Color(0xFFAEAEB2) else DarkTertiaryText,
            elevatedSurface = AmoledSurface,
            groupedBackground = AmoledBackground,
            neutralControlSurface = AmoledElevatedSurface,
        )
    } else {
        ScholarSemanticColors(
            isDark = false,
            success = LightSuccess,
            successContainer = LightSuccess.copy(alpha = 0.14f),
            warning = LightWarning,
            warningContainer = LightWarning.copy(alpha = 0.14f),
            critical = LightCritical,
            criticalContainer = LightCritical.copy(alpha = 0.13f),
            divider = if (highContrast) Color(0xFFB8B8C0) else LightDivider,
            secondaryText = if (highContrast) Color(0xFF3A3A3C) else LightSecondaryText,
            tertiaryText = if (highContrast) Color(0xFF636366) else LightTertiaryText,
            elevatedSurface = LightSurface,
            groupedBackground = LightBackground,
            neutralControlSurface = LightSurfaceVariant,
        )
    }

    val spacing = ScholarSpacing(isCompact = displayDensity == DisplayDensity.COMPACT)

    CompositionLocalProvider(
        LocalScholarColors provides semanticColors,
        LocalScholarSpacing provides spacing,
        LocalGlassConfig provides glassConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScholarTypography,
            shapes = ScholarShapes,
            content = content,
        )
    }
}
