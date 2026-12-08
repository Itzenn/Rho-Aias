package com.rhoaias.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.rhoaias.studio.ui.screens.StudioScreen
import com.rhoaias.studio.ui.theme.StudioTheme
import com.rhoaias.studio.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudioTheme {
                StudioScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al volver de Termux o de Ajustes, re-detectar estado
        viewModel.refreshTermux()
    }
}
