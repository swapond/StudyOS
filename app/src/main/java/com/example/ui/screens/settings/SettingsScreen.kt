package com.example.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.GradingScale
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit = {},
    cloudUserEmail: String? = null,
    isCloudSignedIn: Boolean = false,
    onOpenCloudSync: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetDensity: (DisplayDensity) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit = {},
    onSetReducedTransparency: (Boolean) -> Unit = {},
    onSetEnhancedContrast: (Boolean) -> Unit = {},
    onSetGradingScale: (GradingScale) -> Unit,
    onSetAttendanceTarget: (Int) -> Unit,
    onSetAttendanceMinimum: (Int) -> Unit = {},
    onSetFocusDurations: (Int, Int, Int) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetClassRemindersEnabled: (Boolean) -> Unit = {},
    onSetAttendanceRemindersEnabled: (Boolean) -> Unit = {},
    onSetCriticalAttendanceAlertsEnabled: (Boolean) -> Unit = {},
    onSetFocusAlertsEnabled: (Boolean) -> Unit = {},
    onSetQuietHours: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSetDailyDigest: (Boolean, Int, Int) -> Unit,
    onClearAllData: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onClearMessage: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val prefs = state.preferences
    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Replace persistent status banner with temporary feedback
    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short,
        )
        onClearMessage()
    }

    BackHandler(enabled = currentPage != SettingsPage.ROOT) {
        currentPage = SettingsPage.ROOT
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SettingsTopBar(
                title = currentPage.title,
                onBack = {
                    if (currentPage == SettingsPage.ROOT) onBack() else currentPage = SettingsPage.ROOT
                },
            )

            Crossfade(
                targetState = currentPage,
                animationSpec = tween(durationMillis = if (prefs.reducedMotion) 0 else 180),
                label = "settings_page_transition",
                modifier = Modifier.weight(1f),
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (page) {
                        SettingsPage.ROOT -> {
                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                                    .testTag("settings_root_list"),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                item {
                                    SettingsGroup {
                                        SettingsNavRow(
                                            title = "Appearance",
                                            icon = Icons.Outlined.Palette,
                                            value = prefs.themeMode.label,
                                            onClick = { currentPage = SettingsPage.APPEARANCE },
                                            modifier = Modifier.testTag("settings_nav_appearance"),
                                        )
                                        SettingsDivider(startIndent = 51.dp)
                                        SettingsNavRow(
                                            title = "Accessibility",
                                            icon = Icons.Outlined.AccessibilityNew,
                                            onClick = { currentPage = SettingsPage.ACCESSIBILITY },
                                            modifier = Modifier.testTag("settings_nav_accessibility"),
                                        )
                                    }
                                }

                                item {
                                    SettingsGroup {
                                        SettingsNavRow(
                                            title = "Academic Preferences",
                                            icon = Icons.Outlined.School,
                                            onClick = { currentPage = SettingsPage.ACADEMIC },
                                            modifier = Modifier.testTag("settings_nav_academic"),
                                        )
                                        SettingsDivider(startIndent = 51.dp)
                                        SettingsNavRow(
                                            title = "Focus",
                                            icon = Icons.Outlined.Timer,
                                            value = "${prefs.pomodoroFocusMinutes}/${prefs.pomodoroBreakMinutes}m",
                                            onClick = { currentPage = SettingsPage.FOCUS },
                                            modifier = Modifier.testTag("settings_nav_focus"),
                                        )
                                        SettingsDivider(startIndent = 51.dp)
                                        SettingsNavRow(
                                            title = "Notifications",
                                            icon = Icons.Outlined.Notifications,
                                            onClick = { currentPage = SettingsPage.NOTIFICATIONS },
                                            modifier = Modifier.testTag("settings_nav_notifications"),
                                        )
                                    }
                                }

                                item {
                                    SettingsGroup {
                                        SettingsNavRow(
                                            title = "Data & Backup",
                                            icon = Icons.Outlined.CloudUpload,
                                            value = if (isCloudSignedIn) "Synced" else null,
                                            onClick = { currentPage = SettingsPage.DATA_BACKUP },
                                            modifier = Modifier.testTag("settings_nav_data_backup"),
                                        )
                                    }
                                }
                            }
                        }

                        SettingsPage.APPEARANCE -> AppearanceSettingsSubpage(
                            prefs = prefs,
                            onSetThemeMode = onSetThemeMode,
                            onSetAccentPreset = onSetAccentPreset,
                            onSetDensity = onSetDensity,
                        )

                        SettingsPage.ACCESSIBILITY -> AccessibilitySettingsSubpage(
                            prefs = prefs,
                            onSetReducedTransparency = onSetReducedTransparency,
                            onSetReducedMotion = onSetReducedMotion,
                            onSetEnhancedContrast = onSetEnhancedContrast,
                        )

                        SettingsPage.ACADEMIC -> AcademicSettingsSubpage(
                            prefs = prefs,
                            onSetGradingScale = onSetGradingScale,
                            onSetAttendanceMinimum = onSetAttendanceMinimum,
                            onSetAttendanceTarget = onSetAttendanceTarget,
                        )

                        SettingsPage.FOCUS -> FocusSettingsSubpage(
                            prefs = prefs,
                            onSetFocusDurations = onSetFocusDurations,
                        )

                        SettingsPage.NOTIFICATIONS -> NotificationsSettingsSubpage(
                            prefs = prefs,
                            onSetRemindersEnabled = onSetRemindersEnabled,
                            onSetClassRemindersEnabled = onSetClassRemindersEnabled,
                            onSetAttendanceRemindersEnabled = onSetAttendanceRemindersEnabled,
                            onSetCriticalAttendanceAlertsEnabled = onSetCriticalAttendanceAlertsEnabled,
                            onSetFocusAlertsEnabled = onSetFocusAlertsEnabled,
                            onSetQuietHours = onSetQuietHours,
                            onSetDailyDigest = onSetDailyDigest,
                        )

                        SettingsPage.DATA_BACKUP -> DataBackupSettingsSubpage(
                            isCloudSignedIn = isCloudSignedIn,
                            cloudUserEmail = cloudUserEmail,
                            onOpenCloudSync = onOpenCloudSync,
                            onExportBackup = onExportBackup,
                            onImportBackup = onImportBackup,
                            onClearAllData = onClearAllData,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        )
    }
}
