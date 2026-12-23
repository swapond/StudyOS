package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.designsystem.tokens.GlassQualityMode
import com.example.data.preferences.GradingScale
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ScholarRepository
import com.example.notifications.DailyDigestWorker
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.ThemeMode
import com.example.widget.ScholarWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val statusMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefsRepo: UserPreferencesRepository,
    private val repository: ScholarRepository,
    private val reminderScheduler: ReminderScheduler,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        prefsRepo.preferencesFlow,
        statusMessage,
    ) { prefs, msg ->
        SettingsUiState(preferences = prefs, statusMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun clearMessage() {
        statusMessage.value = null
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefsRepo.setUseDynamicColor(enabled) }
    fun setDensity(density: DisplayDensity) = viewModelScope.launch { prefsRepo.setDisplayDensity(density) }
    fun setGlassQuality(mode: GlassQualityMode) = viewModelScope.launch { prefsRepo.setGlassQuality(mode) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    fun setReducedTransparency(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedTransparency(enabled) }
    fun setEnhancedContrast(enabled: Boolean) = viewModelScope.launch { prefsRepo.setEnhancedContrast(enabled) }
    fun setGradingScale(scale: GradingScale) = viewModelScope.launch { prefsRepo.setGradingScale(scale) }
    fun setAttendanceMinimum(pct: Int) = viewModelScope.launch {
        val safeMin = pct.coerceIn(30, 95)
        prefsRepo.setDefaultMinimumAttendance(safeMin)
        if (uiState.value.preferences.defaultAttendanceTarget < safeMin) {
            prefsRepo.setDefaultAttendanceTarget(safeMin)
        }
    }

    fun setAttendanceTarget(pct: Int) = viewModelScope.launch {
        val min = uiState.value.preferences.defaultMinimumAttendance
        prefsRepo.setDefaultAttendanceTarget(pct.coerceIn(min, 99))
    }

    fun setFocusDurations(pomodoro: Int, breakMin: Int, deepWork: Int) = viewModelScope.launch {
        prefsRepo.setFocusDurations(pomodoro, breakMin, deepWork)
    }

    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setRemindersEnabled(enabled)
        reminderScheduler.rescheduleAll()
    }

    fun setClassRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setClassRemindersEnabled(enabled)
        reminderScheduler.rescheduleAll()
    }

    fun setAttendanceRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAttendanceRemindersEnabled(enabled)
        reminderScheduler.rescheduleAll()
    }

    fun setCriticalAttendanceAlertsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setCriticalAttendanceAlertsEnabled(enabled)
    }

    fun setFocusAlertsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setFocusAlertsEnabled(enabled)
    }

    fun setQuietHours(enabled: Boolean, startMinutes: Int, endMinutes: Int) = viewModelScope.launch {
        prefsRepo.setQuietHours(enabled, startMinutes, endMinutes)
    }

    fun setDailyDigestEnabled(enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch {
        prefsRepo.setDailyDigest(enabled, hour, minute)
        if (enabled) DailyDigestWorker.schedule(appContext, hour, minute)
        else DailyDigestWorker.cancel(appContext)
    }

    fun loadSampleSemester() = viewModelScope.launch {
        repository.loadSampleSemester()
        reminderScheduler.rescheduleAll()
        if (result.isSuccess) {
            reminderScheduler.rescheduleAll()
        }
        ScholarWidgetUpdater.requestUpdate(appContext)
        statusMessage.value = "Loaded realistic sample semester."
    }

    fun clearAllData() = viewModelScope.launch {
        reminderScheduler.cancelAllFromSnapshot()
        repository.clearAllData()
        ScholarWidgetUpdater.requestUpdate(appContext)
        statusMessage.value = "All local academic data cleared."
    }

    fun exportBackupToUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val json = repository.exportBackupJson()
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file")
            }
        }
        statusMessage.value = if (result.isSuccess) {
            "Backup exported successfully."
        } else {
            "Export failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
        }
    }

    fun importBackupFromUri(uri: Uri) = viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: error("Unable to read backup file")
                repository.importBackupJson(raw).getOrThrow()
            }
        }
        ScholarWidgetUpdater.requestUpdate(appContext)
        statusMessage.value = if (result.isSuccess) {
            "Backup restored successfully."
        } else {
            "Invalid backup file."
        }
    }
}
