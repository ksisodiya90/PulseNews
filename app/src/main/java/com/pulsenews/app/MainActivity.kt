package com.pulsenews.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsenews.app.ui.PulseNewsApp
import com.pulsenews.app.ui.theme.PulseNewsTheme
import com.pulsenews.app.ui.viewmodel.PulseViewModel
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private var pendingLaunchRoute = mutableStateOf<String?>(null)
    private var pendingLaunchArticleId = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeLaunchIntent(intent)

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
                colorPalette = uiState.colorPalette,
                appFontFamily = uiState.appFontFamily
            ) {
                PulseNewsApp(
                    viewModel = vm,
                    externalLaunchRoute = pendingLaunchRoute.value,
                    externalArticleId = pendingLaunchArticleId.longValue.takeIf { it > 0L },
                    onExternalLaunchConsumed = {
                        pendingLaunchRoute.value = null
                        pendingLaunchArticleId.longValue = -1L
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    private fun consumeLaunchIntent(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_START_ROUTE)?.trim()?.lowercase()
        if (!route.isNullOrBlank() && route in ALLOWED_LAUNCH_ROUTES) {
            pendingLaunchRoute.value = route
        }
        val articleId = intent?.getLongExtra(EXTRA_ARTICLE_ID, -1L) ?: -1L
        if (articleId > 0L) {
            pendingLaunchArticleId.longValue = articleId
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

    companion object {
        const val EXTRA_START_ROUTE = "extra_start_route"
        const val EXTRA_ARTICLE_ID = "extra_article_id"
        private val ALLOWED_LAUNCH_ROUTES = setOf("today", "flip", "saved", "sources", "digest")
    }
}
