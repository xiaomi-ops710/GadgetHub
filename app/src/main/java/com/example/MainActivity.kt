package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppThemeMode
import com.example.data.DarkBackgroundStyle
import com.example.ui.GadgetHubApp
import com.example.ui.MainViewModel
import com.example.ui.theme.MyGadgetHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            MyGadgetHubTheme(
                darkTheme = darkTheme,
                dynamicColor = uiState.settings.dynamicColorEnabled,
                accentPreset = uiState.settings.accentPreset,
                pureBlackDark = uiState.settings.darkBackgroundStyle == DarkBackgroundStyle.PURE_BLACK,
                expressiveMotion = uiState.settings.expressiveMotionEnabled,
                hapticsEnabled = uiState.settings.hapticsEnabled,
                neuralGlowEnabled = uiState.settings.aiEnabled && uiState.settings.neuralGlowEnabled,
            ) {
                GadgetHubApp(viewModel = mainViewModel)
            }
        }
    }
}
