package com.zghonnyk.plateau.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zghonnyk.plateau.feature.main.ui.BackAwareAppRoot
import com.zghonnyk.plateau.ui.state.viewmodel.PlantsViewModel
import com.zghonnyk.ui.theme.PlateauTheme

@Composable
fun PlateauApp(viewModel: PlantsViewModel) {
    PlateauTheme(isSystemInDarkTheme()) {
        EffectsHandler(viewModel)
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val pendingDeletes by viewModel.pendingDeletes.collectAsStateWithLifecycle()
        val uiPlants by viewModel.uiPlants.collectAsStateWithLifecycle()
        BackAwareAppRoot(
            state = state,
            pendingDeletes = pendingDeletes,
            onIntent = viewModel::handleIntent,
            uiPlants = uiPlants,
        )
    }
}