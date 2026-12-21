package com.amiami.gadgethub

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.DarkBackgroundStyle
import com.amiami.gadgethub.ui.GadgetHubApp
import com.amiami.gadgethub.ui.MainViewModel
import com.amiami.gadgethub.ui.theme.MyGadgetHubTheme
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingDeepLink = MutableStateFlow<AppDeepLinkDestination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeDeepLinkIntent(intent)

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val incomingDeepLink by pendingDeepLink.collectAsStateWithLifecycle()

            LaunchedEffect(incomingDeepLink) {
                val dest = incomingDeepLink ?: return@LaunchedEffect
                pendingDeepLink.value = null
                mainViewModel.handleDeepLink(dest)
            }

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeDeepLinkIntent(intent)
    }

    private fun consumeDeepLinkIntent(intent: Intent?) {
        val destination = AppDeepLinks.parseIntent(intent) ?: return
        AppDeepLinks.clearIntent(intent)
        pendingDeepLink.value = destination
    }
}
