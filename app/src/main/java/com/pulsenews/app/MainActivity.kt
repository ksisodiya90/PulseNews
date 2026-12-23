package com.pulsenews.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
            PulseNewsTheme {
                val vm: PulseViewModel = viewModel(
                    factory = PulseViewModel.Factory(app.repository)
                )
                PulseNewsApp(viewModel = vm)
            }
        }
    }
}
