package com.pulsenews.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsenews.app.ui.PulseNewsApp
import com.pulsenews.app.ui.theme.PulseNewsTheme
import com.pulsenews.app.ui.viewmodel.PulseViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PulseNewsApplication
        setContent {
            val vm: PulseViewModel = viewModel(
                factory = PulseViewModel.Factory(app.repository)
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            PulseNewsTheme(
                themeMode = uiState.themeMode,
                colorPalette = uiState.colorPalette
            ) {
                PulseNewsApp(viewModel = vm)
            }
        }
    }
}
