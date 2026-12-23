package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Mode — Clean Apple Reminders / Calendar / Settings monochromatic hierarchy
val LightPrimaryAccent = Color(0xFF007AFF)
val LightBackground = Color(0xFFF2F2F7)          // Grouped neutral canvas
val LightPureBackground = Color(0xFFFFFFFF)      // Clean content canvas
val LightSurface = Color(0xFFFFFFFF)             // Crisp elevated grouped card surface
val LightSurfaceVariant = Color(0xFFE9E9EE)      // Recessed neutral control track / search pill
val LightPrimaryText = Color(0xFF111111)
val LightSecondaryText = Color(0xFF636366)
val LightTertiaryText = Color(0xFF8E8E93)
val LightDivider = Color(0xFFE5E5EA)
val LightSuccess = Color(0xFF34C759)
val LightWarning = Color(0xFFFF9500)
val LightCritical = Color(0xFFFF3B30)

// Dark Mode — Deep Graphite & Pure Black calm hierarchy
val DarkBackground = Color(0xFF121214)           // Grouped dark canvas
val DarkSurface = Color(0xFF1C1C1E)              // Elevated dark card surface
val DarkElevatedSurface = Color(0xFF2C2C2E)      // Secondary / recessed control surface
val DarkPrimaryText = Color(0xFFF5F5F7)
val DarkSecondaryText = Color(0xFFAEAEB2)
val DarkTertiaryText = Color(0xFF8E8E93)
val DarkPrimaryAccent = Color(0xFF0A84FF)
val DarkDivider = Color(0xFF38383A)
val DarkSuccess = Color(0xFF30D158)
val DarkWarning = Color(0xFFFF9F0A)
val DarkCritical = Color(0xFFFF453A)

// AMOLED True-Black Tokens
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF121214)
val AmoledElevatedSurface = Color(0xFF1C1C1E)
val AmoledDivider = Color(0xFF2C2C2E)

enum class AccentPreset(
    val displayName: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
) {
    SYSTEM_BLUE("Scholar Blue", Color(0xFF007AFF), Color(0xFF0A84FF)),
    INDIGO("Scholar Indigo", Color(0xFF526EDB), Color(0xFF7D96FF)),
    TEAL("Academic Teal", Color(0xFF0F766E), Color(0xFF38C6B9)),
    EMERALD("Forest Emerald", Color(0xFF15803D), Color(0xFF30D158)),
    VIOLET("Royal Violet", Color(0xFF6D28D9), Color(0xFFAF8BFF)),
    CRIMSON("Oxford Crimson", Color(0xFFBE123C), Color(0xFFFF6482)),
}

enum class CourseColor(
    val key: String,
    val label: String,
    val lightColor: Color,
    val darkColor: Color,
) {
    INDIGO("indigo", "Blue", Color(0xFF007AFF), Color(0xFF0A84FF)),
    EMERALD("emerald", "Green", Color(0xFF28A745), Color(0xFF30D158)),
    AMBER("amber", "Amber", Color(0xFFD97706), Color(0xFFFF9F0A)),
    CORAL("coral", "Red", Color(0xFFE03131), Color(0xFFFF453A)),
    TEAL("teal", "Teal", Color(0xFF0D9488), Color(0xFF40C8E0)),
    VIOLET("violet", "Violet", Color(0xFF7C3AED), Color(0xFFBF5AF2)),
    ROSE("rose", "Rose", Color(0xFFDB2777), Color(0xFFFF375F)),
    SLATE("slate", "Slate", Color(0xFF5856D6), Color(0xFF8E8E93));

    fun resolve(isDark: Boolean): Color = if (isDark) darkColor else lightColor

    companion object {
        fun fromKey(key: String): CourseColor =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: INDIGO
    }
}
