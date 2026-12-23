package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.tokens.GlassAccessibilityConfig
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.ScholarAppShell
import com.example.ui.theme.ScholarOsTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefsRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openQuickAdd = intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true

        setContent {
            val prefs by prefsRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences(),
            )
            ScholarOsTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset,
                displayDensity = prefs.displayDensity,
                glassConfig = GlassAccessibilityConfig(
                    qualityMode = com.example.core.designsystem.tokens.GlassQualityMode.AUTO,
                    reducedMotion = prefs.reducedMotion,
                    reducedTransparency = prefs.reducedTransparency,
                    enhancedContrast = prefs.enhancedContrast,
                ),
            ) {
                ScholarAppShell(openQuickAddInitially = openQuickAdd)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
    }
}
