package com.example.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.GradingScale
import com.example.notifications.ScholarNotificationHelper
import com.example.ui.components.ScholarCard
import com.example.ui.components.ScholarConfirmDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.LocalScholarColors
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    cloudUserEmail: String? = null,
    isCloudSignedIn: Boolean = false,
    onOpenCloudSync: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetDensity: (DisplayDensity) -> Unit,
    onSetGradingScale: (GradingScale) -> Unit,
    onSetAttendanceTarget: (Int) -> Unit,
    onSetFocusDurations: (Int, Int, Int) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetDailyDigest: (Boolean, Int, Int) -> Unit,
    onLoadSampleSemester: () -> Unit,
    onClearAllData: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = LocalScholarColors.current
    val prefs = state.preferences

    var confirmSample by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onSetRemindersEnabled(granted)
    }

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

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (isCloudSignedIn) {
                            "Offline-first workspace · Cloud sync connected"
                        } else {
                            "Offline-first workspace · All data stored locally on device"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.secondaryText,
                    )
                    state.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(text = msg, color = semantic.success)
                    }
                }
            }

            item {
                ScholarCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Firebase Cloud Sync", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (isCloudSignedIn) {
                                    "Signed in as ${cloudUserEmail ?: "Google Account"}"
                                } else {
                                    "Back up semesters, tasks, syllabus & exams privately"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText,
                            )
                        }
                        StatusPill(
                            text = if (isCloudSignedIn) "Active" else "Offline",
                            color = if (isCloudSignedIn) semantic.success else semantic.secondaryText,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenCloudSync,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_cloud_sync_button"),
                    ) {
                        Text(if (isCloudSignedIn) "Manage Cloud Sync" else "Connect Google Cloud Sync")
                    }
                }
            }

            item {
                ScholarCard {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.accentPreset == preset,
                                onClick = { onSetAccentPreset(preset) },
                                label = { Text(preset.displayName) },
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material Dynamic Color", style = MaterialTheme.typography.bodyMedium)
                                Text("Match Android wallpaper palette", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                            }
                            Switch(checked = prefs.useDynamicColor, onCheckedChange = onSetDynamicColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Display Density", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DisplayDensity.entries.forEach { density ->
                            FilterChip(
                                selected = prefs.displayDensity == density,
                                onClick = { onSetDensity(density) },
                                label = { Text(density.label) },
                            )
                        }
                    }
                }
            }

            item {
                ScholarCard {
                    Text("Academic Standards", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Grading Scale", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GradingScale.entries.forEach { scale ->
                            FilterChip(
                                selected = prefs.gradingScale == scale,
                                onClick = { onSetGradingScale(scale) },
                                label = { Text(scale.label) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Default Attendance Threshold (${prefs.defaultAttendanceTarget}%)", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(70, 75, 80, 85).forEach { pct ->
                            FilterChip(
                                selected = prefs.defaultAttendanceTarget == pct,
                                onClick = { onSetAttendanceTarget(pct) },
                                label = { Text("$pct%") },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Focus Timer Presets", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.pomodoroFocusMinutes == 25,
                            onClick = { onSetFocusDurations(25, 5, 50) },
                            label = { Text("Classic 25/5") },
                        )
                        FilterChip(
                            selected = prefs.pomodoroFocusMinutes == 45,
                            onClick = { onSetFocusDurations(45, 10, 90) },
                            label = { Text("Extended 45/10") },
                        )
                    }
                }
            }

            item {
                ScholarCard {
                    Text("Reminders & Daily Briefing", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Task & Exam Reminders", style = MaterialTheme.typography.bodyMedium)
                            Text("Exact alerts before deadlines", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                        }
                        Switch(
                            checked = prefs.remindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ScholarNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetRemindersEnabled(enable)
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Morning Academic Briefing", style = MaterialTheme.typography.bodyMedium)
                            Text("Daily digest at 8:00 AM", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                        }
                        Switch(
                            checked = prefs.dailyDigestEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ScholarNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onSetDailyDigest(enable, prefs.dailyDigestHour, prefs.dailyDigestMinute)
                            },
                        )
                    }
                }
            }

            item {
                ScholarCard {
                    Text("Local Data & Backup", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("scholar_os_backup.json") },
                            modifier = Modifier.weight(1f),
                        ) { Text("Export JSON") }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Import JSON") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { confirmSample = true },
                            modifier = Modifier.weight(1f),
                        ) { Text("Sample Semester") }
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.critical),
                            modifier = Modifier.weight(1f),
                        ) { Text("Clear All Data") }
                    }
                }
            }
        }
    }

    if (confirmSample) {
        ScholarConfirmDialog(
            title = "Load Sample Semester?",
            message = "This replaces current workspace data with realistic courses, attendance, syllabus, exams, and tasks.",
            confirmLabel = "Load Sample",
            onConfirm = {
                confirmSample = false
                onLoadSampleSemester()
            },
            onDismiss = { confirmSample = false },
        )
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
