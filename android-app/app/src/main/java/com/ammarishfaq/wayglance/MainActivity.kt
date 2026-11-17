package com.ammarishfaq.wayglance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ammarishfaq.wayglance.ui.navigation.AppNavHost
import com.ammarishfaq.wayglance.ui.navigation.NavRoutes
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()
    private val splashReady = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !splashReady.value }
        enableEdgeToEdge()

        lifecycleScope.launch {
            settingsViewModel.loaded.first { it }
            delay(SPLASH_MIN_MS)
            splashReady.value = true
        }

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val loaded by settingsViewModel.loaded.collectAsStateWithLifecycle()

            WayglanceTheme(themeMode = settings.themeMode) {
                if (loaded) {
                    AppNavHost(
                        // Once a board is paired the app opens on the map; the service connects
                        // with the saved details, and Settings can change them.
                        startDestination = when {
                            !settings.onboardingCompleted -> NavRoutes.Onboarding.route
                            settings.devicePairingCode.isBlank() -> NavRoutes.Connection.route
                            else -> NavRoutes.Main.route
                        }
                    )
                }
            }
        }
    }

    private companion object {
        const val SPLASH_MIN_MS = 900L
    }
}
