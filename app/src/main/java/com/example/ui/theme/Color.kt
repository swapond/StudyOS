package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Theme Tokens
val LightPrimaryAccent = Color(0xFF526EDB)
val LightBackground = Color(0xFFF7F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF1F7)
val LightPrimaryText = Color(0xFF202534)
val LightSecondaryText = Color(0xFF697386)
val LightDivider = Color(0xFFE6E9F0)
val LightSuccess = Color(0xFF26976B)
val LightWarning = Color(0xFFB7791F)
val LightCritical = Color(0xFFDC4545)

// Dark Theme Tokens
val DarkBackground = Color(0xFF14161C)
val DarkSurface = Color(0xFF1E222B)
val DarkElevatedSurface = Color(0xFF272C36)
val DarkPrimaryText = Color(0xFFF0F2F7)
val DarkSecondaryText = Color(0xFFA6ADBB)
val DarkPrimaryAccent = Color(0xFF9CAFFF)
val DarkDivider = Color(0xFF343A46)
val DarkSuccess = Color(0xFF34D399)
val DarkWarning = Color(0xFFFBBF24)
val DarkCritical = Color(0xFFF87171)

// AMOLED True-Black Tokens
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF0C0E12)
val AmoledElevatedSurface = Color(0xFF161922)
val AmoledDivider = Color(0xFF252A36)

enum class AccentPreset(
    val displayName: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
) {
    INDIGO("Scholar Indigo", Color(0xFF526EDB), Color(0xFF9CAFFF)),
    TEAL("Academic Teal", Color(0xFF0F766E), Color(0xFF5EEAD4)),
    EMERALD("Forest Emerald", Color(0xFF15803D), Color(0xFF6EE7B7)),
    VIOLET("Royal Violet", Color(0xFF6D28D9), Color(0xFFC4B5FD)),
    CRIMSON("Oxford Crimson", Color(0xFFBE123C), Color(0xFFFDA4AF)),
}

enum class CourseColor(
    val key: String,
    val label: String,
    val lightColor: Color,
    val darkColor: Color,
) {
    INDIGO("indigo", "Indigo", Color(0xFF526EDB), Color(0xFF9CAFFF)),
    EMERALD("emerald", "Emerald", Color(0xFF26976B), Color(0xFF34D399)),
    AMBER("amber", "Amber", Color(0xFFB7791F), Color(0xFFFBBF24)),
    CORAL("coral", "Coral", Color(0xFFDC4545), Color(0xFFF87171)),
    TEAL("teal", "Teal", Color(0xFF0D9488), Color(0xFF2DD4BF)),
    VIOLET("violet", "Violet", Color(0xFF7C3AED), Color(0xFFA78BFA)),
    ROSE("rose", "Rose", Color(0xFFDB2777), Color(0xFFF472B6)),
    SLATE("slate", "Slate", Color(0xFF475569), Color(0xFF94A3B8));

    fun resolve(isDark: Boolean): Color = if (isDark) darkColor else lightColor

    companion object {
        fun fromKey(key: String): CourseColor =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: INDIGO
    }
}
