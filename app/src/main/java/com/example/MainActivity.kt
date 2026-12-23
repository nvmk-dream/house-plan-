package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FloorPlanEditorScreen
import com.example.ui.FloorPlanViewModel
import com.example.ui.HomeRequirementsScreen
import com.example.ui.theme.PlanCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FloorPlanViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var isEditorOpen by rememberSaveable { mutableStateOf(false) }

            PlanCraftTheme(
                darkTheme = isEditorOpen && (uiState.isBlueprintMode || isSystemInDarkTheme())
            ) {
                Crossfade(targetState = isEditorOpen, label = "home_to_editor") { editorActive ->
                    if (editorActive) {
                        FloorPlanEditorScreen(
                            viewModel = viewModel,
                            onNavigateBack = { isEditorOpen = false }
                        )
                    } else {
                        HomeRequirementsScreen(
                            uiState = uiState,
                            onUpdateRequirements = viewModel::updateRequirements,
                            onToggleUnit = viewModel::toggleUnitSystem,
                            onGeneratePlan = {
                                viewModel.generatePlanFromRequirements()
                                isEditorOpen = true
                            },
                            onOpenCurrentEditor = { isEditorOpen = true },
                            onLoadSavedPlan = { meta ->
                                viewModel.loadSavedPlan(meta)
                                isEditorOpen = true
                            },
                            onToggleFavorite = viewModel::toggleFavoriteSavedPlan,
                            onDeleteSavedPlan = viewModel::deleteSavedPlan,
                            onLoadTemplate = { tpl ->
                                viewModel.loadTemplate(tpl)
                                isEditorOpen = true
                            }
                        )
                    }
                }
            }
        }
    }
}
