package com.example.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.core.designsystem.tokens.GlassQualityMode
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.ThemeMode
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class GradingScale(val label: String, val maxLabel: String) {
    GPA_4_0("4.0 GPA Scale", "4.0"),
    CGPA_10_0("10.0 CGPA Scale", "10.0"),
    PERCENTAGE("Percentage (0–100%)", "100%"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.SYSTEM_BLUE,
    val useDynamicColor: Boolean = false,
    val displayDensity: DisplayDensity = DisplayDensity.COMFORTABLE,
    val glassQuality: GlassQualityMode = GlassQualityMode.AUTO,
    val reducedMotion: Boolean = false,
    val reducedTransparency: Boolean = false,
    val enhancedContrast: Boolean = false,
    val gradingScale: GradingScale = GradingScale.GPA_4_0,
    val defaultMinimumAttendance: Int = 60,
    val defaultAttendanceTarget: Int = 75,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val deepWorkMinutes: Int = 50,
    val remindersEnabled: Boolean = true,
    val classRemindersEnabled: Boolean = true,
    val attendanceRemindersEnabled: Boolean = true,
    val criticalAttendanceAlertsEnabled: Boolean = true,
    val focusAlertsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinutes: Int = 22 * 60,
    val quietHoursEndMinutes: Int = 7 * 60,
    val dailyDigestEnabled: Boolean = true,
    val dailyDigestHour: Int = 8,
    val dailyDigestMinute: Int = 0,
    val hasSeenWelcomeBanner: Boolean = false,
    val cloudAutoSyncEnabled: Boolean = false,
    val lastCloudSyncMillis: Long = 0L,
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DISPLAY_DENSITY = stringPreferencesKey("display_density")
        val GLASS_QUALITY = stringPreferencesKey("glass_quality")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val REDUCED_TRANSPARENCY = booleanPreferencesKey("reduced_transparency")
        val ENHANCED_CONTRAST = booleanPreferencesKey("enhanced_contrast")
        val GRADING_SCALE = stringPreferencesKey("grading_scale")
        val DEFAULT_MINIMUM_ATTENDANCE = intPreferencesKey("default_minimum_attendance")
        val DEFAULT_ATTENDANCE_TARGET = intPreferencesKey("default_attendance_target")
        val POMODORO_FOCUS_MINUTES = intPreferencesKey("pomodoro_focus_minutes")
        val POMODORO_BREAK_MINUTES = intPreferencesKey("pomodoro_break_minutes")
        val DEEP_WORK_MINUTES = intPreferencesKey("deep_work_minutes")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val CLASS_REMINDERS_ENABLED = booleanPreferencesKey("class_reminders_enabled")
        val ATTENDANCE_REMINDERS_ENABLED = booleanPreferencesKey("attendance_reminders_enabled")
        val CRITICAL_ATTENDANCE_ALERTS_ENABLED = booleanPreferencesKey("critical_attendance_alerts_enabled")
        val FOCUS_ALERTS_ENABLED = booleanPreferencesKey("focus_alerts_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START_MINUTES = intPreferencesKey("quiet_hours_start_minutes")
        val QUIET_HOURS_END_MINUTES = intPreferencesKey("quiet_hours_end_minutes")
        val DAILY_DIGEST_ENABLED = booleanPreferencesKey("daily_digest_enabled")
        val DAILY_DIGEST_HOUR = intPreferencesKey("daily_digest_hour")
        val DAILY_DIGEST_MINUTE = intPreferencesKey("daily_digest_minute")
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val CLOUD_AUTO_SYNC_ENABLED = booleanPreferencesKey("cloud_auto_sync_enabled")
        val LAST_CLOUD_SYNC_MILLIS = longPreferencesKey("last_cloud_sync_millis")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserPreferences(
                themeMode = when (val raw = prefs[Keys.THEME_MODE]) {
                    "AMOLED" -> ThemeMode.DARK
                    null -> ThemeMode.SYSTEM
                    else -> runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
                },
                accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() } ?: AccentPreset.SYSTEM_BLUE,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
                displayDensity = prefs[Keys.DISPLAY_DENSITY]?.let { runCatching { DisplayDensity.valueOf(it) }.getOrNull() } ?: DisplayDensity.COMFORTABLE,
                glassQuality = prefs[Keys.GLASS_QUALITY]?.let { runCatching { GlassQualityMode.valueOf(it) }.getOrNull() } ?: GlassQualityMode.AUTO,
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                reducedTransparency = prefs[Keys.REDUCED_TRANSPARENCY] ?: false,
                enhancedContrast = prefs[Keys.ENHANCED_CONTRAST] ?: false,
                gradingScale = prefs[Keys.GRADING_SCALE]?.let { runCatching { GradingScale.valueOf(it) }.getOrNull() } ?: GradingScale.GPA_4_0,
                defaultMinimumAttendance = prefs[Keys.DEFAULT_MINIMUM_ATTENDANCE] ?: 60,
                defaultAttendanceTarget = prefs[Keys.DEFAULT_ATTENDANCE_TARGET] ?: 75,
                pomodoroFocusMinutes = prefs[Keys.POMODORO_FOCUS_MINUTES] ?: 25,
                pomodoroBreakMinutes = prefs[Keys.POMODORO_BREAK_MINUTES] ?: 5,
                deepWorkMinutes = prefs[Keys.DEEP_WORK_MINUTES] ?: 50,
                remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
                classRemindersEnabled = prefs[Keys.CLASS_REMINDERS_ENABLED] ?: true,
                attendanceRemindersEnabled = prefs[Keys.ATTENDANCE_REMINDERS_ENABLED] ?: true,
                criticalAttendanceAlertsEnabled = prefs[Keys.CRITICAL_ATTENDANCE_ALERTS_ENABLED] ?: true,
                focusAlertsEnabled = prefs[Keys.FOCUS_ALERTS_ENABLED] ?: true,
                quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
                quietHoursStartMinutes = prefs[Keys.QUIET_HOURS_START_MINUTES] ?: (22 * 60),
                quietHoursEndMinutes = prefs[Keys.QUIET_HOURS_END_MINUTES] ?: (7 * 60),
                dailyDigestEnabled = prefs[Keys.DAILY_DIGEST_ENABLED] ?: true,
                dailyDigestHour = prefs[Keys.DAILY_DIGEST_HOUR] ?: 8,
                dailyDigestMinute = prefs[Keys.DAILY_DIGEST_MINUTE] ?: 0,
                hasSeenWelcomeBanner = prefs[Keys.HAS_SEEN_WELCOME] ?: false,
                cloudAutoSyncEnabled = prefs[Keys.CLOUD_AUTO_SYNC_ENABLED] ?: false,
                lastCloudSyncMillis = prefs[Keys.LAST_CLOUD_SYNC_MILLIS] ?: 0L,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDisplayDensity(density: DisplayDensity) {
        dataStore.edit { it[Keys.DISPLAY_DENSITY] = density.name }
    }

    suspend fun setGlassQuality(mode: GlassQualityMode) {
        dataStore.edit { it[Keys.GLASS_QUALITY] = mode.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setReducedTransparency(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_TRANSPARENCY] = enabled }
    }

    suspend fun setEnhancedContrast(enabled: Boolean) {
        dataStore.edit { it[Keys.ENHANCED_CONTRAST] = enabled }
    }

    suspend fun setGradingScale(scale: GradingScale) {
        dataStore.edit { it[Keys.GRADING_SCALE] = scale.name }
    }

    suspend fun setDefaultMinimumAttendance(percent: Int) {
        dataStore.edit { it[Keys.DEFAULT_MINIMUM_ATTENDANCE] = percent.coerceIn(30, 95) }
    }

    suspend fun setDefaultAttendanceTarget(percent: Int) {
        dataStore.edit { it[Keys.DEFAULT_ATTENDANCE_TARGET] = percent.coerceIn(30, 99) }
    }

    suspend fun setFocusDurations(pomodoro: Int, breakMin: Int, deepWork: Int) {
        dataStore.edit {
            it[Keys.POMODORO_FOCUS_MINUTES] = pomodoro.coerceIn(5, 120)
            it[Keys.POMODORO_BREAK_MINUTES] = breakMin.coerceIn(1, 60)
            it[Keys.DEEP_WORK_MINUTES] = deepWork.coerceIn(15, 180)
        }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setClassRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CLASS_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setAttendanceRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ATTENDANCE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setCriticalAttendanceAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CRITICAL_ATTENDANCE_ALERTS_ENABLED] = enabled }
    }

    suspend fun setFocusAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FOCUS_ALERTS_ENABLED] = enabled }
    }

    suspend fun setQuietHours(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
        dataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_HOURS_START_MINUTES] = startMinutes.coerceIn(0, 1439)
            it[Keys.QUIET_HOURS_END_MINUTES] = endMinutes.coerceIn(0, 1439)
        }
    }

    suspend fun setDailyDigest(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.DAILY_DIGEST_ENABLED] = enabled
            it[Keys.DAILY_DIGEST_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_DIGEST_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun markWelcomeDismissed() {
        dataStore.edit { it[Keys.HAS_SEEN_WELCOME] = true }
    }

    suspend fun setCloudAutoSyncEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CLOUD_AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun setLastCloudSyncMillis(millis: Long) {
        dataStore.edit { it[Keys.LAST_CLOUD_SYNC_MILLIS] = millis }
    }
}

