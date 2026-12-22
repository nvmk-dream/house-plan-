package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FloorPlanEditorScreen
import com.example.ui.FloorPlanViewModel
import com.example.ui.theme.PlanCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FloorPlanViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            PlanCraftTheme(
                darkTheme = uiState.isBlueprintMode || isSystemInDarkTheme()
            ) {
                FloorPlanEditorScreen(viewModel = viewModel)
            }
        }
    }
}
