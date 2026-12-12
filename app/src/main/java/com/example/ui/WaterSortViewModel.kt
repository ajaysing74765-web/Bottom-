package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LiquidSoundPlayer
import com.example.data.local.BackgroundPhotoStorage
import com.example.data.local.LevelRecordEntity
import com.example.data.local.PlayerProgressEntity
import com.example.data.local.SavedBackgroundPhoto
import com.example.data.repository.WaterSortRepository
import com.example.domain.ActivePourAnimation
import com.example.domain.BackgroundSelection
import com.example.domain.PourMove
import com.example.domain.TubeState
import com.example.domain.WaterSortEngine
import com.example.domain.WaterSortUiState
import com.example.domain.WinBannerInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class UndoSnapshot(
    val tubes: List<TubeState>,
    val moves: Int,
    val extraTubeUsed: Boolean
)

class WaterSortViewModel(
    private val repository: WaterSortRepository,
    private val photoStorage: BackgroundPhotoStorage,
    private val soundPlayer: LiquidSoundPlayer = LiquidSoundPlayer()
) : ViewModel() {

    private val _uiState = MutableStateFlow(WaterSortUiState())
    val uiState: StateFlow<WaterSortUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<UndoSnapshot>()
    private var initialTubesForCurrentLevel: List<TubeState> = emptyList()
    private var pourClearJob: Job? = null
    private var hintJob: Job? = null
    private var dimPersistJob: Job? = null
    private var initialized = false

    init {
        viewModelScope.launch {
            val initialProgress = repository.getOrInitProgress()
            val savedPhotos = photoStorage.listSavedPhotos()
            val resolvedBg = resolveBackgroundSelection(initialProgress.backgroundMode)
            val recordsMap = mutableMapOf<Int, LevelRecordEntity>()

            loadLevelInternal(
                levelNumber = initialProgress.currentLevel,
                highestUnlocked = initialProgress.highestUnlockedLevel,
                records = recordsMap,
                soundEnabled = initialProgress.soundEnabled,
                symbolsEnabled = initialProgress.symbolsEnabled,
                darkThemeEnabled = initialProgress.darkThemeEnabled,
                backgroundSelection = resolvedBg,
                backgroundDimAlpha = initialProgress.backgroundDimAlpha,
                savedPhotos = savedPhotos
            )
            initialized = true
        }

        viewModelScope.launch {
            repository.allRecords.collect { records ->
                _uiState.update { state ->
                    state.copy(
                        recordsByLevel = records,
                        bestMovesForLevel = records[state.levelNumber]?.bestMoves
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.progress.collect { progress ->
                val resolvedBg = resolveBackgroundSelection(progress.backgroundMode)
                _uiState.update { state ->
                    state.copy(
                        highestUnlockedLevel = maxOf(state.highestUnlockedLevel, progress.highestUnlockedLevel),
                        soundEnabled = progress.soundEnabled,
                        symbolsEnabled = progress.symbolsEnabled,
                        darkThemeEnabled = progress.darkThemeEnabled,
                        backgroundSelection = resolvedBg,
                        backgroundDimAlpha = progress.backgroundDimAlpha
                    )
                }
            }
        }
    }

    private fun resolveBackgroundSelection(mode: String): BackgroundSelection {
        return when {
            mode == PlayerProgressEntity.BACKGROUND_GRADIENT -> BackgroundSelection.ClassicGradient
            mode.startsWith(PlayerProgressEntity.BACKGROUND_CUSTOM_PREFIX) -> {
                val fileName = mode.removePrefix(PlayerProgressEntity.BACKGROUND_CUSTOM_PREFIX)
                val path = photoStorage.resolvePhotoPath(fileName)
                if (path != null) {
                    BackgroundSelection.CustomPhoto(fileName = fileName, filePath = path)
                } else {
                    BackgroundSelection.DefaultPhoto
                }
            }
            else -> BackgroundSelection.DefaultPhoto
        }
    }

    private suspend fun loadLevelInternal(
        levelNumber: Int,
        highestUnlocked: Int? = null,
        records: Map<Int, LevelRecordEntity>? = null,
        soundEnabled: Boolean? = null,
        symbolsEnabled: Boolean? = null,
        darkThemeEnabled: Boolean? = null,
        backgroundSelection: BackgroundSelection? = null,
        backgroundDimAlpha: Float? = null,
        savedPhotos: List<SavedBackgroundPhoto>? = null
    ) {
        val safeLevel = levelNumber.coerceIn(1, WaterSortEngine.MAX_LEVELS)
        val generatedTubes = withContext(Dispatchers.Default) {
            WaterSortEngine.generateLevel(safeLevel)
        }
        initialTubesForCurrentLevel = generatedTubes
        undoStack.clear()
        hintJob?.cancel()
        pourClearJob?.cancel()

        _uiState.update { current ->
            val effectiveRecords = records ?: current.recordsByLevel
            current.copy(
                levelNumber = safeLevel,
                difficultyTier = WaterSortEngine.difficultyForLevel(safeLevel),
                tubes = generatedTubes,
                selectedTubeIndex = null,
                moves = 0,
                bestMovesForLevel = effectiveRecords[safeLevel]?.bestMoves,
                highestUnlockedLevel = maxOf(highestUnlocked ?: current.highestUnlockedLevel, safeLevel),
                undoStackSize = 0,
                extraTubeUsed = false,
                isLevelComplete = false,
                winInfo = null,
                isStuck = false,
                hintMove = null,
                isCalculatingHint = false,
                statusNotice = null,
                invalidTubeIndex = null,
                recentlyCompletedTubeIndex = null,
                activePour = null,
                soundEnabled = soundEnabled ?: current.soundEnabled,
                symbolsEnabled = symbolsEnabled ?: current.symbolsEnabled,
                darkThemeEnabled = darkThemeEnabled ?: current.darkThemeEnabled,
                recordsByLevel = effectiveRecords,
                showLevelsSheet = false,
                backgroundSelection = backgroundSelection ?: current.backgroundSelection,
                backgroundDimAlpha = backgroundDimAlpha ?: current.backgroundDimAlpha,
                savedCustomPhotos = savedPhotos ?: current.savedCustomPhotos
            )
        }
    }

    fun onTubeTapped(index: Int) {
        val state = _uiState.value
        if (!initialized || state.isLevelComplete || index !in state.tubes.indices) return

        val tappedTube = state.tubes[index]
        val currentSelected = state.selectedTubeIndex

        if (currentSelected == null) {
            if (tappedTube.isEmpty) {
                triggerInvalidTap(index, state.soundEnabled)
                return
            }
            if (state.soundEnabled) soundPlayer.playSelect()
            _uiState.update {
                it.copy(
                    selectedTubeIndex = index,
                    invalidTubeIndex = null,
                    statusNotice = null
                )
            }
            return
        }

        if (currentSelected == index) {
            _uiState.update { it.copy(selectedTubeIndex = null) }
            return
        }

        val move = WaterSortEngine.calculatePourMove(state.tubes, currentSelected, index)
        if (move == null) {
            if (!tappedTube.isEmpty) {
                if (state.soundEnabled) soundPlayer.playSelect()
                _uiState.update {
                    it.copy(
                        selectedTubeIndex = index,
                        invalidTubeIndex = null,
                        statusNotice = null
                    )
                }
            } else {
                triggerInvalidTap(index, state.soundEnabled)
                _uiState.update { it.copy(selectedTubeIndex = null) }
            }
            return
        }

        executePour(move)
    }

    private fun triggerInvalidTap(index: Int, soundEnabled: Boolean) {
        if (soundEnabled) soundPlayer.playInvalid()
        _uiState.update {
            it.copy(
                invalidTubeIndex = index,
                invalidShakeToken = System.nanoTime()
            )
        }
    }

    private fun executePour(move: PourMove) {
        val state = _uiState.value
        val wasTargetCompletedBefore = state.tubes[move.toIndex].isCompleted
        val updatedTubes = WaterSortEngine.applyMove(state.tubes, move)
        val newMoves = state.moves + 1
        undoStack.addLast(
            UndoSnapshot(
                tubes = state.tubes,
                moves = state.moves,
                extraTubeUsed = state.extraTubeUsed
            )
        )

        val targetJustCompleted = !wasTargetCompletedBefore && updatedTubes[move.toIndex].isCompleted
        val solved = WaterSortEngine.isSolved(updatedTubes)
        val stuck = !solved && !WaterSortEngine.hasAnyMeaningfulMove(updatedTubes)
        val animToken = System.nanoTime()

        if (state.soundEnabled) {
            soundPlayer.playPour(move.count)
            if (targetJustCompleted && !solved) {
                viewModelScope.launch {
                    delay(200)
                    if (_uiState.value.soundEnabled) soundPlayer.playTubeComplete()
                }
            }
        }

        _uiState.update { current ->
            current.copy(
                tubes = updatedTubes,
                selectedTubeIndex = null,
                moves = newMoves,
                undoStackSize = undoStack.size,
                isLevelComplete = solved,
                isStuck = stuck,
                hintMove = null,
                statusNotice = null,
                invalidTubeIndex = null,
                recentlyCompletedTubeIndex = if (targetJustCompleted) move.toIndex else current.recentlyCompletedTubeIndex,
                recentlyCompletedToken = if (targetJustCompleted) animToken else current.recentlyCompletedToken,
                activePour = ActivePourAnimation(
                    fromIndex = move.fromIndex,
                    toIndex = move.toIndex,
                    color = move.color,
                    count = move.count,
                    token = animToken
                )
            )
        }

        pourClearJob?.cancel()
        pourClearJob = viewModelScope.launch {
            delay(430)
            _uiState.update { cur ->
                if (cur.activePour?.token == animToken) cur.copy(activePour = null) else cur
            }
        }

        if (solved) {
            onLevelSolved(levelNumber = state.levelNumber, moves = newMoves, extraTubeUsed = state.extraTubeUsed)
        }
    }

    private fun onLevelSolved(levelNumber: Int, moves: Int, extraTubeUsed: Boolean) {
        val stars = WaterSortEngine.calculateStars(levelNumber, moves, extraTubeUsed)
        viewModelScope.launch {
            val outcome = repository.recordLevelCompletion(
                levelNumber = levelNumber,
                moves = moves,
                stars = stars
            )
            delay(280)
            if (_uiState.value.soundEnabled) {
                soundPlayer.playLevelWin()
            }
            val nextUnlock = minOf(levelNumber + 1, WaterSortEngine.MAX_LEVELS)
            _uiState.update { current ->
                current.copy(
                    bestMovesForLevel = outcome.bestMoves,
                    highestUnlockedLevel = maxOf(current.highestUnlockedLevel, nextUnlock),
                    winInfo = WinBannerInfo(
                        levelNumber = levelNumber,
                        moves = moves,
                        bestMoves = outcome.bestMoves,
                        isNewBest = outcome.isNewBest,
                        stars = outcome.stars,
                        isFinalLevel = levelNumber >= WaterSortEngine.MAX_LEVELS
                    )
                )
            }
        }
    }

    fun onUndo() {
        val state = _uiState.value
        if (state.isLevelComplete || undoStack.isEmpty()) return
        val snapshot = undoStack.removeLast()
        if (state.soundEnabled) soundPlayer.playSelect()

        _uiState.update { current ->
            current.copy(
                tubes = snapshot.tubes,
                selectedTubeIndex = null,
                moves = snapshot.moves,
                extraTubeUsed = snapshot.extraTubeUsed,
                undoStackSize = undoStack.size,
                isStuck = !WaterSortEngine.hasAnyMeaningfulMove(snapshot.tubes),
                hintMove = null,
                statusNotice = null,
                activePour = null
            )
        }
    }

    fun onRestart() {
        val state = _uiState.value
        if (initialTubesForCurrentLevel.isEmpty()) return
        undoStack.clear()
        hintJob?.cancel()
        pourClearJob?.cancel()
        if (state.soundEnabled) soundPlayer.playSelect()

        _uiState.update { current ->
            current.copy(
                tubes = initialTubesForCurrentLevel,
                selectedTubeIndex = null,
                moves = 0,
                undoStackSize = 0,
                extraTubeUsed = false,
                isLevelComplete = false,
                winInfo = null,
                isStuck = false,
                hintMove = null,
                isCalculatingHint = false,
                statusNotice = null,
                invalidTubeIndex = null,
                recentlyCompletedTubeIndex = null,
                activePour = null
            )
        }
    }

    fun onRequestHint() {
        val state = _uiState.value
        if (state.isLevelComplete || state.isCalculatingHint) return

        hintJob?.cancel()
        _uiState.update { it.copy(isCalculatingHint = true, selectedTubeIndex = null, statusNotice = null) }

        hintJob = viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                WaterSortEngine.findHintMove(state.tubes, maxExpanded = 12000)
            }
            if (hint != null) {
                if (_uiState.value.soundEnabled) soundPlayer.playSelect()
                _uiState.update {
                    it.copy(
                        hintMove = hint,
                        selectedTubeIndex = hint.fromIndex,
                        isCalculatingHint = false,
                        statusNotice = null
                    )
                }
            } else {
                if (_uiState.value.soundEnabled) soundPlayer.playInvalid()
                _uiState.update {
                    it.copy(
                        hintMove = null,
                        isCalculatingHint = false,
                        statusNotice = "NO_HINT"
                    )
                }
            }
        }
    }

    fun onAddExtraTube() {
        val state = _uiState.value
        if (state.isLevelComplete || state.extraTubeUsed) return

        undoStack.addLast(
            UndoSnapshot(
                tubes = state.tubes,
                moves = state.moves,
                extraTubeUsed = state.extraTubeUsed
            )
        )

        val nextId = (state.tubes.maxOfOrNull { it.id } ?: -1) + 1
        val updated = state.tubes + TubeState(id = nextId, segments = emptyList())
        if (state.soundEnabled) soundPlayer.playTubeComplete()

        _uiState.update { current ->
            current.copy(
                tubes = updated,
                extraTubeUsed = true,
                undoStackSize = undoStack.size,
                isStuck = false,
                hintMove = null,
                statusNotice = "EXTRA_TUBE"
            )
        }
    }

    fun onNextLevel() {
        val currentLevel = _uiState.value.levelNumber
        if (currentLevel >= WaterSortEngine.MAX_LEVELS) {
            onOpenLevelsFromWin()
            return
        }
        val nextLevel = currentLevel + 1
        viewModelScope.launch {
            repository.setCurrentLevel(nextLevel)
            loadLevelInternal(levelNumber = nextLevel)
        }
    }

    fun onOpenLevelsFromWin() {
        _uiState.update { it.copy(showLevelsSheet = true) }
    }

    fun onReplayLevel() {
        onRestart()
    }

    fun onSelectLevel(levelNumber: Int) {
        val unlocked = _uiState.value.highestUnlockedLevel
        if (levelNumber < 1 || levelNumber > unlocked) return
        viewModelScope.launch {
            repository.setCurrentLevel(levelNumber)
            loadLevelInternal(levelNumber = levelNumber)
        }
    }

    fun onToggleLevelsSheet(show: Boolean) {
        _uiState.update { it.copy(showLevelsSheet = show) }
    }

    fun onToggleBackgroundSheet(show: Boolean) {
        _uiState.update { it.copy(showBackgroundSheet = show, backgroundError = false) }
        if (show) {
            viewModelScope.launch {
                val refreshed = photoStorage.listSavedPhotos()
                _uiState.update { it.copy(savedCustomPhotos = refreshed) }
            }
        }
    }

    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true, backgroundError = false) }
            val result = photoStorage.savePickedPhoto(uri)
            result.onSuccess { saved ->
                val updatedList = photoStorage.listSavedPhotos()
                val selection = BackgroundSelection.CustomPhoto(
                    fileName = saved.fileName,
                    filePath = saved.filePath
                )
                repository.setBackgroundMode(PlayerProgressEntity.BACKGROUND_CUSTOM_PREFIX + saved.fileName)
                if (_uiState.value.soundEnabled) soundPlayer.playSelect()
                _uiState.update {
                    it.copy(
                        backgroundSelection = selection,
                        savedCustomPhotos = updatedList,
                        isUploadingPhoto = false,
                        backgroundError = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isUploadingPhoto = false,
                        backgroundError = true
                    )
                }
            }
        }
    }

    fun onSelectDefaultPhoto() {
        _uiState.update { it.copy(backgroundSelection = BackgroundSelection.DefaultPhoto, backgroundError = false) }
        viewModelScope.launch {
            repository.setBackgroundMode(PlayerProgressEntity.BACKGROUND_DEFAULT_PHOTO)
        }
    }

    fun onSelectClassicGradient() {
        _uiState.update { it.copy(backgroundSelection = BackgroundSelection.ClassicGradient, backgroundError = false) }
        viewModelScope.launch {
            repository.setBackgroundMode(PlayerProgressEntity.BACKGROUND_GRADIENT)
        }
    }

    fun onSelectCustomPhoto(photo: SavedBackgroundPhoto) {
        val selection = BackgroundSelection.CustomPhoto(photo.fileName, photo.filePath)
        _uiState.update { it.copy(backgroundSelection = selection, backgroundError = false) }
        viewModelScope.launch {
            repository.setBackgroundMode(PlayerProgressEntity.BACKGROUND_CUSTOM_PREFIX + photo.fileName)
        }
    }

    fun onDeleteCustomPhoto(fileName: String) {
        viewModelScope.launch {
            photoStorage.deletePhoto(fileName)
            val updatedList = photoStorage.listSavedPhotos()
            val currentBg = _uiState.value.backgroundSelection
            val wasActive = currentBg is BackgroundSelection.CustomPhoto && currentBg.fileName == fileName
            if (wasActive) {
                repository.setBackgroundMode(PlayerProgressEntity.BACKGROUND_DEFAULT_PHOTO)
            }
            _uiState.update { state ->
                state.copy(
                    savedCustomPhotos = updatedList,
                    backgroundSelection = if (wasActive) BackgroundSelection.DefaultPhoto else state.backgroundSelection
                )
            }
        }
    }

    fun onBackgroundDimChanged(alpha: Float) {
        val clamped = alpha.coerceIn(0.08f, 0.75f)
        _uiState.update { it.copy(backgroundDimAlpha = clamped) }
        dimPersistJob?.cancel()
        dimPersistJob = viewModelScope.launch {
            delay(180)
            repository.setBackgroundDimAlpha(clamped)
        }
    }

    fun onToggleSound() {
        val newValue = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = newValue) }
        viewModelScope.launch {
            repository.setSoundEnabled(newValue)
            if (newValue) soundPlayer.playSelect()
        }
    }

    fun onToggleSymbols() {
        val newValue = !_uiState.value.symbolsEnabled
        _uiState.update { it.copy(symbolsEnabled = newValue) }
        viewModelScope.launch {
            repository.setSymbolsEnabled(newValue)
        }
    }

    fun onToggleTheme() {
        val newValue = !_uiState.value.darkThemeEnabled
        _uiState.update { it.copy(darkThemeEnabled = newValue) }
        viewModelScope.launch {
            repository.setDarkThemeEnabled(newValue)
        }
    }

    override fun onCleared() {
        soundPlayer.release()
        super.onCleared()
    }
}
