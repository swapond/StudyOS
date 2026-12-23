package com.example.ui.screens.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.GradingScale
import com.example.data.preferences.UserPreferences
import com.example.domain.formatMinuteOfDay
import com.example.notifications.ScholarNotificationHelper
import com.example.ui.components.AttendancePercentCustomSheet
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.LocalScholarColors
import com.example.ui.theme.ThemeMode

enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    APPEARANCE("Appearance"),
    ACCESSIBILITY("Accessibility"),
    ACADEMIC("Academic Preferences"),
    FOCUS("Focus"),
    NOTIFICATIONS("Notifications"),
    DATA_BACKUP("Data & Backup"),
}

private enum class FocusPreset(val label: String, val focusMin: Int?, val breakMin: Int?, val deepMin: Int?) {
    CLASSIC("Classic (25 / 5)", 25, 5, 50),
    EXTENDED("Extended (45 / 10)", 45, 10, 90),
    CUSTOM("Custom", null, null, null),
}

@Composable
fun AppearanceSettingsSubpage(
    prefs: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetDensity: (DisplayDensity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalScholarColors.current
    var showThemeSheet by remember { mutableStateOf(false) }
    var showAccentSheet by remember { mutableStateOf(false) }
    var showDensitySheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_appearance"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Theme",
                    value = prefs.themeMode.label,
                    onClick = { showThemeSheet = true },
                    modifier = Modifier.testTag("settings_theme_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Accent Color",
                    value = prefs.accentPreset.displayName,
                    onClick = { showAccentSheet = true },
                    modifier = Modifier.testTag("settings_accent_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Display Density",
                    value = prefs.displayDensity.label,
                    onClick = { showDensitySheet = true },
                    modifier = Modifier.testTag("settings_density_row"),
                )
            }
        }
    }

    if (showThemeSheet) {
        SettingsSelectionSheet(
            title = "Theme",
            options = ThemeMode.entries.map { mode ->
                SettingsOption(
                    value = mode,
                    label = mode.label,
                    testTag = "theme_${mode.name}",
                )
            },
            selected = prefs.themeMode,
            onSelect = onSetThemeMode,
            onDismiss = { showThemeSheet = false },
        )
    }

    if (showAccentSheet) {
        SettingsSelectionSheet(
            title = "Accent Color",
            options = AccentPreset.entries.map { preset ->
                SettingsOption(
                    value = preset,
                    label = preset.displayName,
                    swatchColor = if (semantic.isDark) preset.darkPrimary else preset.lightPrimary,
                    testTag = "accent_${preset.name}",
                )
            },
            selected = prefs.accentPreset,
            onSelect = onSetAccentPreset,
            onDismiss = { showAccentSheet = false },
        )
    }

    if (showDensitySheet) {
        SettingsSelectionSheet(
            title = "Display Density",
            options = DisplayDensity.entries.map { density ->
                SettingsOption(
                    value = density,
                    label = density.label,
                    testTag = "density_${density.name}",
                )
            },
            selected = prefs.displayDensity,
            onSelect = onSetDensity,
            onDismiss = { showDensitySheet = false },
        )
    }
}

@Composable
fun AccessibilitySettingsSubpage(
    prefs: UserPreferences,
    onSetReducedTransparency: (Boolean) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetEnhancedContrast: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_accessibility"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsGroup {
                SettingsToggleRow(
                    title = "Reduce Transparency",
                    checked = prefs.reducedTransparency,
                    onCheckedChange = onSetReducedTransparency,
                    toggleTestTag = "settings_reduced_transparency",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Reduce Motion",
                    checked = prefs.reducedMotion,
                    onCheckedChange = onSetReducedMotion,
                    toggleTestTag = "settings_reduced_motion",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Enhanced Contrast",
                    checked = prefs.enhancedContrast,
                    onCheckedChange = onSetEnhancedContrast,
                    toggleTestTag = "settings_enhanced_contrast",
                )
            }
        }
    }
}

@Composable
fun AcademicSettingsSubpage(
    prefs: UserPreferences,
    onSetGradingScale: (GradingScale) -> Unit,
    onSetAttendanceMinimum: (Int) -> Unit,
    onSetAttendanceTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showScaleSheet by remember { mutableStateOf(false) }
    var showMinAttendanceSheet by remember { mutableStateOf(false) }
    var showTargetAttendanceSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_academic"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Grading Scale",
                    value = prefs.gradingScale.label,
                    onClick = { showScaleSheet = true },
                    modifier = Modifier.testTag("settings_grading_scale_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Minimum Attendance",
                    value = "${prefs.defaultMinimumAttendance}%",
                    onClick = { showMinAttendanceSheet = true },
                    modifier = Modifier.testTag("settings_min_attendance_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Safety Target",
                    value = "${prefs.defaultAttendanceTarget}%",
                    onClick = { showTargetAttendanceSheet = true },
                    modifier = Modifier.testTag("settings_target_attendance_row"),
                )
            }
        }
    }

    if (showScaleSheet) {
        SettingsSelectionSheet(
            title = "Grading Scale",
            options = GradingScale.entries.map { scale ->
                SettingsOption(
                    value = scale,
                    label = scale.label,
                    testTag = "grading_scale_${scale.name}",
                )
            },
            selected = prefs.gradingScale,
            onSelect = onSetGradingScale,
            onDismiss = { showScaleSheet = false },
        )
    }

    if (showMinAttendanceSheet) {
        AttendancePercentCustomSheet(
            title = "Minimum Attendance",
            subtitle = "Choose minimum required attendance (30%–95%)",
            initialPercent = prefs.defaultMinimumAttendance,
            minAllowed = 30,
            maxAllowed = 95,
            onConfirm = onSetAttendanceMinimum,
            onDismiss = { showMinAttendanceSheet = false },
        )
    }

    if (showTargetAttendanceSheet) {
        AttendancePercentCustomSheet(
            title = "Safety Target",
            subtitle = "Must be at least ${prefs.defaultMinimumAttendance}%",
            initialPercent = prefs.defaultAttendanceTarget.coerceAtLeast(prefs.defaultMinimumAttendance),
            minAllowed = prefs.defaultMinimumAttendance,
            maxAllowed = 99,
            onConfirm = onSetAttendanceTarget,
            onDismiss = { showTargetAttendanceSheet = false },
        )
    }
}

@Composable
fun FocusSettingsSubpage(
    prefs: UserPreferences,
    onSetFocusDurations: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePreset = when {
        prefs.pomodoroFocusMinutes == 25 && prefs.pomodoroBreakMinutes == 5 && prefs.deepWorkMinutes == 50 -> FocusPreset.CLASSIC
        prefs.pomodoroFocusMinutes == 45 && prefs.pomodoroBreakMinutes == 10 && prefs.deepWorkMinutes == 90 -> FocusPreset.EXTENDED
        else -> FocusPreset.CUSTOM
    }

    var showPresetSheet by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_focus"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Timer Preset",
                    value = activePreset.label,
                    onClick = { showPresetSheet = true },
                    modifier = Modifier.testTag("settings_focus_preset_row"),
                )
            }
        }
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Focus Duration",
                    value = "${prefs.pomodoroFocusMinutes} min",
                    onClick = { editingField = "focus" },
                    modifier = Modifier.testTag("settings_focus_duration_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Break Duration",
                    value = "${prefs.pomodoroBreakMinutes} min",
                    onClick = { editingField = "break" },
                    modifier = Modifier.testTag("settings_break_duration_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Deep Work Duration",
                    value = "${prefs.deepWorkMinutes} min",
                    onClick = { editingField = "deep" },
                    modifier = Modifier.testTag("settings_deep_work_duration_row"),
                )
            }
        }
    }

    if (showPresetSheet) {
        SettingsSelectionSheet(
            title = "Timer Preset",
            options = FocusPreset.entries.filter { it != FocusPreset.CUSTOM }.map { preset ->
                SettingsOption(
                    value = preset,
                    label = preset.label,
                    testTag = "focus_preset_${preset.name}",
                )
            },
            selected = activePreset,
            onSelect = { preset ->
                if (preset.focusMin != null && preset.breakMin != null && preset.deepMin != null) {
                    onSetFocusDurations(preset.focusMin, preset.breakMin, preset.deepMin)
                }
            },
            onDismiss = { showPresetSheet = false },
        )
    }

    when (editingField) {
        "focus" -> FocusDurationDialog(
            title = "Focus Duration",
            initialMinutes = prefs.pomodoroFocusMinutes,
            minMinutes = 5,
            maxMinutes = 120,
            onConfirm = { mins ->
                onSetFocusDurations(mins, prefs.pomodoroBreakMinutes, prefs.deepWorkMinutes)
            },
            onDismiss = { editingField = null },
        )
        "break" -> FocusDurationDialog(
            title = "Break Duration",
            initialMinutes = prefs.pomodoroBreakMinutes,
            minMinutes = 1,
            maxMinutes = 60,
            onConfirm = { mins ->
                onSetFocusDurations(prefs.pomodoroFocusMinutes, mins, prefs.deepWorkMinutes)
            },
            onDismiss = { editingField = null },
        )
        "deep" -> FocusDurationDialog(
            title = "Deep Work Duration",
            initialMinutes = prefs.deepWorkMinutes,
            minMinutes = 15,
            maxMinutes = 180,
            onConfirm = { mins ->
                onSetFocusDurations(prefs.pomodoroFocusMinutes, prefs.pomodoroBreakMinutes, mins)
            },
            onDismiss = { editingField = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSettingsSubpage(
    prefs: UserPreferences,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetClassRemindersEnabled: (Boolean) -> Unit = {},
    onSetAttendanceRemindersEnabled: (Boolean) -> Unit = {},
    onSetCriticalAttendanceAlertsEnabled: (Boolean) -> Unit = {},
    onSetFocusAlertsEnabled: (Boolean) -> Unit = {},
    onSetQuietHours: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSetDailyDigest: (Boolean, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showBriefingTimePicker by remember { mutableStateOf(false) }
    var editingQuietField by remember { mutableStateOf<String?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var hasNotificationAccess by remember {
        mutableStateOf(ScholarNotificationHelper.hasNotificationPermission(context))
    }
    var hasExactAlarmAccess by remember {
        mutableStateOf(ScholarNotificationHelper.canScheduleExactAlarms(context))
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = ScholarNotificationHelper.hasNotificationPermission(context)
                hasExactAlarmAccess = ScholarNotificationHelper.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationAccess = granted && ScholarNotificationHelper.hasNotificationPermission(context)
        when (pendingPermissionAction) {
            "reminders" -> onSetRemindersEnabled(granted)
            "briefing" -> onSetDailyDigest(granted, prefs.dailyDigestHour, prefs.dailyDigestMinute)
            "classes" -> onSetClassRemindersEnabled(granted)
            "attendance" -> onSetAttendanceRemindersEnabled(granted)
            "critical" -> onSetCriticalAttendanceAlertsEnabled(granted)
            "focus" -> onSetFocusAlertsEnabled(granted)
        }
        pendingPermissionAction = null
    }

    fun requestOrRun(actionKey: String, enable: Boolean, onApply: (Boolean) -> Unit) {
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ScholarNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingPermissionAction = actionKey
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onApply(enable)
        }
    }

    val briefingMinuteOfDay = prefs.dailyDigestHour * 60 + prefs.dailyDigestMinute

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_notifications"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!hasNotificationAccess) {
            item {
                SettingsGroup {
                    SettingsNavRow(
                        title = "Notifications Disabled",
                        value = "Open Settings",
                        onClick = { ScholarNotificationHelper.openNotificationSettings(context) },
                        modifier = Modifier.testTag("settings_notification_permission_row"),
                    )
                }
            }
        }

        item {
            SettingsGroup {
                SettingsToggleRow(
                    title = "Task & Exam Reminders",
                    checked = prefs.remindersEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("reminders", enable, onSetRemindersEnabled)
                    },
                    toggleTestTag = "settings_reminders_toggle",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Class Reminders",
                    checked = prefs.classRemindersEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("classes", enable, onSetClassRemindersEnabled)
                    },
                    toggleTestTag = "settings_class_reminders_toggle",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Attendance Prompts",
                    checked = prefs.attendanceRemindersEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("attendance", enable, onSetAttendanceRemindersEnabled)
                    },
                    toggleTestTag = "settings_attendance_prompts_toggle",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Critical Attendance Warnings",
                    checked = prefs.criticalAttendanceAlertsEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("critical", enable, onSetCriticalAttendanceAlertsEnabled)
                    },
                    toggleTestTag = "settings_critical_attendance_toggle",
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Focus Timer Alerts",
                    checked = prefs.focusAlertsEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("focus", enable, onSetFocusAlertsEnabled)
                    },
                    toggleTestTag = "settings_focus_alerts_toggle",
                )
            }
        }

        item {
            SettingsGroup {
                SettingsToggleRow(
                    title = "Morning Academic Briefing",
                    checked = prefs.dailyDigestEnabled,
                    onCheckedChange = { enable ->
                        requestOrRun("briefing", enable) {
                            onSetDailyDigest(it, prefs.dailyDigestHour, prefs.dailyDigestMinute)
                        }
                    },
                    toggleTestTag = "settings_briefing_toggle",
                )
                if (prefs.dailyDigestEnabled) {
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Briefing Time",
                        value = formatMinuteOfDay(briefingMinuteOfDay),
                        onClick = { showBriefingTimePicker = true },
                        modifier = Modifier.testTag("settings_briefing_time_row"),
                    )
                }
            }
        }

        item {
            SettingsGroup {
                SettingsToggleRow(
                    title = "Quiet Hours",
                    checked = prefs.quietHoursEnabled,
                    onCheckedChange = { enable ->
                        onSetQuietHours(enable, prefs.quietHoursStartMinutes, prefs.quietHoursEndMinutes)
                    },
                    toggleTestTag = "settings_quiet_hours_toggle",
                )
                if (prefs.quietHoursEnabled) {
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Starts",
                        value = formatMinuteOfDay(prefs.quietHoursStartMinutes),
                        onClick = { editingQuietField = "start" },
                        modifier = Modifier.testTag("settings_quiet_start_row"),
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Ends",
                        value = formatMinuteOfDay(prefs.quietHoursEndMinutes),
                        onClick = { editingQuietField = "end" },
                        modifier = Modifier.testTag("settings_quiet_end_row"),
                    )
                }
            }
        }

        item {
            SettingsGroup {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsNavRow(
                        title = "Exact Alarms",
                        value = if (hasExactAlarmAccess) "Allowed" else "Allow",
                        onClick = { ScholarNotificationHelper.openExactAlarmSettings(context) },
                        modifier = Modifier.testTag("settings_exact_alarm_row"),
                    )
                    SettingsDivider()
                }
                SettingsNavRow(
                    title = "Alerts",
                    value = "Critical only",
                    showChevron = false,
                    onClick = {},
                    modifier = Modifier.testTag("settings_alerts_policy_row"),
                )
            }
        }
    }

    if (showBriefingTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = prefs.dailyDigestHour.coerceIn(0, 23),
            initialMinute = prefs.dailyDigestMinute.coerceIn(0, 59),
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showBriefingTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Briefing Time",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetDailyDigest(prefs.dailyDigestEnabled, timeState.hour, timeState.minute)
                        showBriefingTimePicker = false
                    },
                    modifier = Modifier.testTag("briefing_time_confirm_button"),
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBriefingTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    editingQuietField?.let { field ->
        val initialMinutes = if (field == "start") prefs.quietHoursStartMinutes else prefs.quietHoursEndMinutes
        val timeState = rememberTimePickerState(
            initialHour = (initialMinutes / 60).coerceIn(0, 23),
            initialMinute = (initialMinutes % 60).coerceIn(0, 59),
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { editingQuietField = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = if (field == "start") "Quiet Hours Start" else "Quiet Hours End",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minutes = timeState.hour * 60 + timeState.minute
                        if (field == "start") {
                            onSetQuietHours(prefs.quietHoursEnabled, minutes, prefs.quietHoursEndMinutes)
                        } else {
                            onSetQuietHours(prefs.quietHoursEnabled, prefs.quietHoursStartMinutes, minutes)
                        }
                        editingQuietField = null
                    },
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingQuietField = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
fun DataBackupSettingsSubpage(
    isCloudSignedIn: Boolean,
    cloudUserEmail: String?,
    onOpenCloudSync: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("settings_subpage_data_backup"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Cloud Sync",
                    value = if (isCloudSignedIn) cloudUserEmail ?: "Active" else "Offline",
                    onClick = onOpenCloudSync,
                    modifier = Modifier.testTag("settings_cloud_sync_button"),
                )
            }
        }
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Export Backup",
                    onClick = { exportLauncher.launch("scholar_os_backup.json") },
                    modifier = Modifier.testTag("settings_export_backup_row"),
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Restore Backup",
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.testTag("settings_restore_backup_row"),
                )
            }
        }
        item {
            SettingsGroup {
                SettingsNavRow(
                    title = "Clear All Data",
                    showChevron = false,
                    isDestructive = true,
                    onClick = { confirmClear = true },
                    modifier = Modifier.testTag("settings_clear_data_row"),
                )
            }
        }
    }

    if (confirmClear) {
        ScholarConfirmDialog(
            title = "Clear All Data?",
            message = "All courses, tasks, attendance logs, syllabus topics, and focus sessions will be permanently deleted.",
            confirmLabel = "Delete Everything",
            isDestructive = true,
            onConfirm = {
                confirmClear = false
                onClearAllData()
            },
            onDismiss = { confirmClear = false },
        )
    }
}
