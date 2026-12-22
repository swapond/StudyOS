package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED Black"),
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
    val elevatedSurface: Color,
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
    val cardPadding: Dp = if (isCompact) 12.dp else 16.dp,
    val sectionGap: Dp = if (isCompact) 12.dp else 16.dp,
)

val LocalScholarColors = staticCompositionLocalOf {
    ScholarSemanticColors(
        isDark = false,
        success = LightSuccess,
        successContainer = LightSuccess.copy(alpha = 0.12f),
        warning = LightWarning,
        warningContainer = LightWarning.copy(alpha = 0.12f),
        critical = LightCritical,
        criticalContainer = LightCritical.copy(alpha = 0.12f),
        divider = LightDivider,
        secondaryText = LightSecondaryText,
        elevatedSurface = LightSurface,
    )
}

val LocalScholarSpacing = staticCompositionLocalOf {
    ScholarSpacing(isCompact = false)
}

private val ScholarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ScholarOsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.INDIGO,
    useDynamicColor: Boolean = false,
    displayDensity: DisplayDensity = DisplayDensity.COMFORTABLE,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val base = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useAmoled) {
                base.copy(
                    background = AmoledBackground,
                    surface = AmoledSurface,
                    surfaceContainerLow = AmoledSurface,
                    surfaceContainer = AmoledElevatedSurface,
                )
            } else {
                base
            }
        }
        useAmoled -> darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color(0xFF101524),
            primaryContainer = accentPreset.darkPrimary.copy(alpha = 0.18f),
            onPrimaryContainer = accentPreset.darkPrimary,
            secondary = DarkSecondaryText,
            onSecondary = AmoledBackground,
            secondaryContainer = AmoledElevatedSurface,
            onSecondaryContainer = DarkPrimaryText,
            tertiary = DarkSuccess,
            background = AmoledBackground,
            onBackground = DarkPrimaryText,
            surface = AmoledSurface,
            onSurface = DarkPrimaryText,
            surfaceVariant = AmoledElevatedSurface,
            onSurfaceVariant = DarkSecondaryText,
            surfaceContainerLowest = AmoledBackground,
            surfaceContainerLow = AmoledSurface,
            surfaceContainer = AmoledElevatedSurface,
            surfaceContainerHigh = Color(0xFF1E222D),
            outline = AmoledDivider,
            outlineVariant = AmoledDivider,
            error = DarkCritical,
            onError = Color(0xFF280808),
        )
        useDark -> darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color(0xFF101524),
            primaryContainer = accentPreset.darkPrimary.copy(alpha = 0.18f),
            onPrimaryContainer = accentPreset.darkPrimary,
            secondary = DarkSecondaryText,
            onSecondary = DarkBackground,
            secondaryContainer = DarkElevatedSurface,
            onSecondaryContainer = DarkPrimaryText,
            tertiary = DarkSuccess,
            background = DarkBackground,
            onBackground = DarkPrimaryText,
            surface = DarkSurface,
            onSurface = DarkPrimaryText,
            surfaceVariant = DarkElevatedSurface,
            onSurfaceVariant = DarkSecondaryText,
            surfaceContainerLowest = DarkBackground,
            surfaceContainerLow = DarkSurface,
            surfaceContainer = DarkElevatedSurface,
            surfaceContainerHigh = Color(0xFF2F3541),
            outline = DarkDivider,
            outlineVariant = DarkDivider,
            error = DarkCritical,
            onError = Color(0xFF280808),
        )
        else -> lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.lightPrimary.copy(alpha = 0.12f),
            onPrimaryContainer = accentPreset.lightPrimary,
            secondary = LightSecondaryText,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightPrimaryText,
            tertiary = LightSuccess,
            background = LightBackground,
            onBackground = LightPrimaryText,
            surface = LightSurface,
            onSurface = LightPrimaryText,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightSecondaryText,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurfaceVariant,
            surfaceContainerHigh = Color(0xFFE7EBF3),
            outline = LightDivider,
            outlineVariant = LightDivider,
            error = LightCritical,
            onError = Color.White,
        )
    }

    val semanticColors = if (useDark) {
        ScholarSemanticColors(
            isDark = true,
            success = DarkSuccess,
            successContainer = DarkSuccess.copy(alpha = 0.15f),
            warning = DarkWarning,
            warningContainer = DarkWarning.copy(alpha = 0.15f),
            critical = DarkCritical,
            criticalContainer = DarkCritical.copy(alpha = 0.15f),
            divider = if (useAmoled) AmoledDivider else DarkDivider,
            secondaryText = DarkSecondaryText,
            elevatedSurface = if (useAmoled) AmoledElevatedSurface else DarkElevatedSurface,
        )
    } else {
        ScholarSemanticColors(
            isDark = false,
            success = LightSuccess,
            successContainer = LightSuccess.copy(alpha = 0.12f),
            warning = LightWarning,
            warningContainer = LightWarning.copy(alpha = 0.12f),
            critical = LightCritical,
            criticalContainer = LightCritical.copy(alpha = 0.12f),
            divider = LightDivider,
            secondaryText = LightSecondaryText,
            elevatedSurface = LightSurface,
        )
    }

    val spacing = ScholarSpacing(isCompact = displayDensity == DisplayDensity.COMPACT)

    CompositionLocalProvider(
        LocalScholarColors provides semanticColors,
        LocalScholarSpacing provides spacing,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScholarTypography,
            shapes = ScholarShapes,
            content = content,
        )
    }
}
