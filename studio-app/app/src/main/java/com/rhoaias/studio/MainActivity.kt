package com.rhoaias.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rhoaias.studio.ui.screens.HomeScreen
import com.rhoaias.studio.ui.screens.StudioScreen
import com.rhoaias.studio.ui.theme.StudioTheme
import com.rhoaias.studio.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mode by viewModel.themeMode.collectAsState()
            val dynamic by viewModel.dynamicColor.collectAsState()
            val current by viewModel.currentId.collectAsState()
            StudioTheme(mode = mode, dynamicColor = dynamic) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "pantalla",
                ) { id ->
                    if (id == null) {
                        HomeScreen(viewModel)
                    } else {
                        BackHandler { viewModel.closeProject() }
                        StudioScreen(viewModel)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al volver de Termux o de Ajustes, re-detectar estado
        viewModel.refreshTermux()
    }
}
