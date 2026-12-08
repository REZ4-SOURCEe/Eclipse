package com.example.eclipse.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun EclipseRoot(viewModel: EclipseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.screen) {
            AppScreen.TITLE -> {
                TitleScreen(
                    saveSlot = uiState.saveSlot,
                    onContinue = { viewModel.continueGame() },
                    onNewGame = { viewModel.startNewGame() },
                    onOpenSettings = { viewModel.toggleSettings(true) }
                )
                if (uiState.showSettings) {
                    SettingsOverlay(
                        settings = uiState.settings,
                        inGame = false,
                        onUpdateSettings = viewModel::updateSettings,
                        onReturnToTitle = {},
                        onResetSave = viewModel::resetSaveData,
                        onClose = { viewModel.toggleSettings(false) }
                    )
                }
            }

            AppScreen.GAME -> {
                GameScreen(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}
