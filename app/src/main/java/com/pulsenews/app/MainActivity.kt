package com.pulsenews.app

import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsenews.app.ui.PulseNewsApp
import com.pulsenews.app.ui.theme.PulseNewsTheme
import com.pulsenews.app.ui.viewmodel.PulseViewModel
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val maxRefreshHz = detectMaxSupportedRefreshRateHz()
        val app = application as PulseNewsApplication

        setContent {
            val vm: PulseViewModel = viewModel(
                factory = PulseViewModel.Factory(app.repository)
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(maxRefreshHz) {
                vm.updateDetectedMaxRefreshHz(maxRefreshHz)
            }

            LaunchedEffect(uiState.highRefreshRate) {
                applyPreferredRefreshRate(uiState.highRefreshRate)
            }

            PulseNewsTheme(
                themeMode = uiState.themeMode,
                colorPalette = uiState.colorPalette
            ) {
                PulseNewsApp(viewModel = vm)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun currentDisplay(): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            windowManager.defaultDisplay
        }
    }

    private fun detectMaxSupportedRefreshRateHz(): Int {
        val display = currentDisplay() ?: return 60
        val currentMode = display.mode
        val best = display.supportedModes
            .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: currentMode
        return best.refreshRate.roundToInt().coerceAtLeast(60)
    }

    private fun applyPreferredRefreshRate(enableHighRefresh: Boolean) {
        val display = currentDisplay() ?: return
        val params = window.attributes
        if (enableHighRefresh) {
            val currentMode = display.mode
            val bestMode = display.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
            }
        } else {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }
        window.attributes = params
    }
}
