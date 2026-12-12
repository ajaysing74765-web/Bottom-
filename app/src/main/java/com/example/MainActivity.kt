package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.BackgroundPhotoStorage
import com.example.data.local.WaterSortDatabase
import com.example.data.repository.WaterSortRepository
import com.example.ui.WaterSortScreen
import com.example.ui.WaterSortViewModel
import com.example.ui.theme.WaterSortTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val database = WaterSortDatabase.getInstance(applicationContext)
        val repository = WaterSortRepository(database.waterSortDao())
        val photoStorage = BackgroundPhotoStorage(applicationContext)
        val factory = viewModelFactory {
            initializer {
                WaterSortViewModel(
                    repository = repository,
                    photoStorage = photoStorage
                )
            }
        }

        setContent {
            val viewModel: WaterSortViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.darkThemeEnabled) {
                val barStyle = if (uiState.darkThemeEnabled) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            WaterSortTheme(darkTheme = uiState.darkThemeEnabled) {
                WaterSortScreen(
                    uiState = uiState,
                    onTubeTap = viewModel::onTubeTapped,
                    onUndo = viewModel::onUndo,
                    onRestart = viewModel::onRestart,
                    onHint = viewModel::onRequestHint,
                    onAddExtraTube = viewModel::onAddExtraTube,
                    onNextLevel = viewModel::onNextLevel,
                    onOpenLevelsFromWin = viewModel::onOpenLevelsFromWin,
                    onReplayLevel = viewModel::onReplayLevel,
                    onSelectLevel = viewModel::onSelectLevel,
                    onToggleLevelsSheet = viewModel::onToggleLevelsSheet,
                    onToggleBackgroundSheet = viewModel::onToggleBackgroundSheet,
                    onPhotoPicked = viewModel::onPhotoPicked,
                    onSelectDefaultPhoto = viewModel::onSelectDefaultPhoto,
                    onSelectClassicGradient = viewModel::onSelectClassicGradient,
                    onSelectCustomPhoto = viewModel::onSelectCustomPhoto,
                    onDeleteCustomPhoto = viewModel::onDeleteCustomPhoto,
                    onBackgroundDimChanged = viewModel::onBackgroundDimChanged,
                    onToggleSound = viewModel::onToggleSound,
                    onToggleSymbols = viewModel::onToggleSymbols,
                    onToggleTheme = viewModel::onToggleTheme
                )
            }
        }
    }
}
