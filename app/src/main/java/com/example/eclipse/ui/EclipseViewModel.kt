package com.example.eclipse.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.eclipse.audio.EclipseAudioEngine
import com.example.eclipse.audio.MusicMood
import com.example.eclipse.data.EclipseDatabase
import com.example.eclipse.data.GameSettingsEntity
import com.example.eclipse.data.SaveRepository
import com.example.eclipse.data.SaveSlotEntity
import com.example.eclipse.game.engine.EclipseGameEngine
import com.example.eclipse.game.engine.HudSnapshot
import com.example.eclipse.game.model.TouchControlConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen { TITLE, GAME }

data class AppUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val saveSlot: SaveSlotEntity? = null,
    val settings: GameSettingsEntity = GameSettingsEntity(),
    val hud: HudSnapshot = HudSnapshot(),
    val showMap: Boolean = false,
    val showSettings: Boolean = false
) {
    val touchConfig: TouchControlConfig
        get() = TouchControlConfig(
            buttonScale = settings.buttonScale,
            opacity = settings.controlsOpacity,
            floatingJoystick = settings.floatingJoystick,
            hapticsEnabled = settings.hapticsEnabled
        )
}

class EclipseViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = EclipseDatabase.getInstance(application).eclipseDao()
    private val repository = SaveRepository(dao)
    val audioEngine = EclipseAudioEngine()
    val touchTracker = TouchInputTracker()

    val engine = EclipseGameEngine(
        audioEngine = audioEngine,
        onAutoSave = { slot ->
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveProgress(slot)
            }
        }
    )

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        audioEngine.initialize()
        audioEngine.setMood(MusicMood.TITLE)

        viewModelScope.launch {
            val loadedSettings = repository.loadSettings()
            applyAudioSettings(loadedSettings)
            _uiState.update { it.copy(settings = loadedSettings) }
        }
        viewModelScope.launch {
            repository.saveSlotFlow.collect { slot ->
                _uiState.update { it.copy(saveSlot = slot) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { s ->
                if (s != null) {
                    applyAudioSettings(s)
                    _uiState.update { it.copy(settings = s) }
                }
            }
        }
    }

    private fun applyAudioSettings(s: GameSettingsEntity) {
        audioEngine.musicVolume = s.musicVolume
        audioEngine.sfxVolume = s.sfxVolume
    }

    fun startNewGame() {
        engine.startNewGame()
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                hud = engine.snapshotHud(),
                showMap = false,
                showSettings = false
            )
        }
    }

    fun continueGame() {
        val slot = _uiState.value.saveSlot
        if (slot != null && slot.hasStarted) {
            engine.loadFromSave(slot)
        } else {
            engine.startNewGame()
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                hud = engine.snapshotHud(),
                showMap = false,
                showSettings = false
            )
        }
    }

    fun returnToTitle() {
        engine.saveProgress()
        audioEngine.setMood(MusicMood.TITLE)
        _uiState.update {
            it.copy(
                screen = AppScreen.TITLE,
                showMap = false,
                showSettings = false
            )
        }
    }

    fun tickFrame(dt: Float, viewW: Float, viewH: Float) {
        val st = _uiState.value
        if (st.screen != AppScreen.GAME || st.showMap || st.showSettings) return
        val input = touchTracker.consumeFrameInput()
        engine.step(dt, input, viewW, viewH)
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun toggleMap(open: Boolean? = null) {
        _uiState.update {
            val next = open ?: !it.showMap
            it.copy(showMap = next, showSettings = false)
        }
    }

    fun toggleSettings(open: Boolean? = null) {
        _uiState.update {
            val next = open ?: !it.showSettings
            it.copy(showSettings = next, showMap = false)
        }
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        val updated = transform(_uiState.value.settings)
        applyAudioSettings(updated)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveSettings(updated)
        }
    }

    fun resetSaveData() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetSave()
        }
        audioEngine.setMood(MusicMood.TITLE)
        _uiState.update {
            it.copy(
                screen = AppScreen.TITLE,
                saveSlot = null,
                showMap = false,
                showSettings = false
            )
        }
    }

    fun onAppPaused() {
        audioEngine.setPaused(true)
        if (_uiState.value.screen == AppScreen.GAME) {
            engine.saveProgress()
        }
    }

    fun onAppResumed() {
        audioEngine.setPaused(false)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
