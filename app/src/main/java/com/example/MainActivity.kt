package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.BootStage
import com.example.ui.WasmdroidViewModel
import com.example.ui.screens.GateScreen
import com.example.ui.screens.VirtualPhoneShell
import com.example.ui.theme.WasmdroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WasmdroidViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DisposableEffect(viewModel) {
                viewModel.registerShizuku()
                onDispose {
                    viewModel.unregisterShizuku()
                }
            }

            WasmdroidTheme(darkTheme = uiState.look.isDark && uiState.bootStage == BootStage.RUNNING_PHONE) {
                Crossfade(
                    targetState = uiState.bootStage == BootStage.RUNNING_PHONE,
                    label = "wasmdroid_root_stage"
                ) { isRunning ->
                    if (isRunning) {
                        VirtualPhoneShell(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    } else {
                        GateScreen(
                            uiState = uiState,
                            onVerifyHuman = viewModel::onVerifyHumanClicked,
                            onStartPhone = viewModel::onStartPhoneClicked,
                            onUpdateProfile = viewModel::updateSnapshotProfile,
                            onUpdateServerUrl = viewModel::updateServerBaseUrl,
                            onClearCache = viewModel::onClearSnapshotCache
                        )
                    }
                }
            }
        }
    }
}
