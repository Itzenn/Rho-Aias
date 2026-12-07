package com.rhoaias.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rhoaias.studio.domain.model.AppConfig
import com.rhoaias.studio.ui.screens.StudioScreen
import com.rhoaias.studio.ui.theme.StudioTheme
import com.rhoaias.studio.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudioTheme {
                StudioScreen(
                    config = viewModel.config,
                    onConfigChange = { viewModel.updateConfig(it) },
                    onBuildClick = { viewModel.buildApk() },
                    onImportAssets = { viewModel.importAssets() },
                    isBuilding = viewModel.isBuilding,
                    buildProgress = viewModel.buildProgress,
                    buildStatus = viewModel.buildStatus
                )
            }
        }
    }
}