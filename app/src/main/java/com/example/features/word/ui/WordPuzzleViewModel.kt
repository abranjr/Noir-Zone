package com.example.features.word.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.util.BanglaUtils
import com.example.features.word.data.SavedWordPuzzle
import com.example.features.word.data.WordRepository
import com.example.features.word.domain.WordLevel
import com.example.features.word.domain.WordStage
import com.example.features.word.domain.WordTile
import com.example.features.word.domain.WordUiState
import com.example.shared.model.GameConstants
import com.example.shared.model.GameDifficulty
import com.example.shared.repository.HubRepository
import com.example.shared.repository.SettingsRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WordPuzzleViewModel(
    private val repository: WordRepository,
    private val walletRepository: WalletRepository,
    private val hubRepository: HubRepository,
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordUiState())
    val uiState: StateFlow<WordUiState> = _uiState.asStateFlow()

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    private val recentUnlimitedIds = mutableSetOf<String>()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching {
                val levels = repository.getAllLevels()
                val pool = repository.getUnlimitedPool()
                val daily = repository.getDailyLevel()
                _uiState.update {
                    it.copy(
                        allLevels = levels,
                        totalPoolCount = pool.size,
                        dailyLevel = daily,
                        loadError = null,
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(loadError = "শব্দ ধাঁধা লোড করতে সমস্যা হয়েছে।") }
            }
        }
        viewModelScope.launch {
            repository.observeCompletedIds().collect { ids ->
                _uiState.update { it.copy(completedIds = ids) }
            }
        }
        viewModelScope.launch {
            repository.observeUnlimitedSolvedCount().collect { count ->
                _uiState.update { it.copy(unlimitedSolvedCount = count) }
            }
        }
        viewModelScope.launch {
            repository.observeDailyCompletedToday().collect { done ->
                _uiState.update { it.copy(dailyCompletedToday = done) }
            }
        }
        viewModelScope.launch {
            repository.observeHasSavedPuzzle().collect { saved ->
                _uiState.update { it.copy(hasSavedPuzzle = saved) }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { prefs ->
                _uiState.update { it.copy(timerEnabled = prefs.wordTimerEnabled) }
            }
        }
        viewModelScope.launch {
            hubRepository.snapshot.collect { snap ->
                _uiState.update { it.copy(freeWordHints = snap.freeWordHints) }
            }
        }
    }

    fun setDifficulty(difficulty: GameDifficulty) {
        soundManager.playTap()
        _uiState.update { it.copy(difficulty = difficulty, suggestedDifficulty = null) }
    }

    fun openLevel(
        level: WordLevel,
        isDaily: Boolean = false,
        isUnlimited: Boolean = false,
        initialElapsed: Int = 0,
    ) {
        soundManager.playTap()
        val clusters = BanglaUtils.splitGraphemeClusters(level.word)
        val initialTiles = clusters.mapIndexed { idx, grapheme ->
            WordTile(tileId = idx, grapheme = grapheme)
        }
        val shuffled = ensureShuffled(initialTiles, clusters)
        val diff = _uiState.value.difficulty
        viewModelScope.launch {
            repository.saveActivePuzzle(SavedWordPuzzle(level, isDaily, isUnlimited, diff, initialElapsed))
        }
        _uiState.update {
            it.copy(
                stage = WordStage.PLAYING,
                currentLevel = level,
                isDailyMode = isDaily,
                isUnlimitedMode = isUnlimited,
                targetClusters = clusters,
                placedTiles = List(clusters.size) { null },
                bankTiles = shuffled,
                placementOrder = emptyList(),
                isSolved = false,
                isWrongAttempt = false,
                coinsRewarded = 0,
                elapsedSeconds = initialElapsed,
                suggestedDifficulty = null,
                statusNotice = null,
            )
        }
        startTimerIfEnabled(initialElapsed)
    }

    fun resumeSavedPuzzle() {
        viewModelScope.launch {
            val saved = repository.loadSavedPuzzle() ?: return@launch
            _uiState.update { it.copy(difficulty = saved.difficulty) }
            openLevel(saved.level, saved.isDaily, saved.isUnlimited, saved.elapsedSeconds)
        }
    }

    fun openUnlimitedPuzzle() {
        val diff = _uiState.value.difficulty
        viewModelScope.launch {
            val next = repository.getNextUnlimitedLevel(recentUnlimitedIds, diff)
            recentUnlimitedIds.add(next.id)
            if (recentUnlimitedIds.size > 40) {
                recentUnlimitedIds.remove(recentUnlimitedIds.first())
            }
            openLevel(next, isDaily = false, isUnlimited = true)
        }
    }

    fun openDailyPuzzle() {
        viewModelScope.launch {
            val daily = _uiState.value.dailyLevel ?: repository.getDailyLevel()
            openLevel(daily, isDaily = true, isUnlimited = false)
        }
    }

    fun openNextLevel() {
        val state = _uiState.value
        if (state.isUnlimitedMode) {
            openUnlimitedPuzzle()
            return
        }
        val current = state.currentLevel ?: return
        val levels = state.allLevels
        val nextIdx = levels.indexOfFirst { it.id == current.id } + 1
        if (nextIdx in levels.indices) {
            openLevel(levels[nextIdx], isDaily = false, isUnlimited = false)
        } else {
            openUnlimitedPuzzle()
        }
    }

    fun backToLevels() {
        timerJob?.cancel()
        soundManager.playTap()
        _uiState.update { it.copy(stage = WordStage.LEVEL_PICKER, statusNotice = null) }
    }

    fun onBankTileTapped(tile: WordTile) {
        val state = _uiState.value
        if (state.isSolved) return
        val emptyIdx = state.placedTiles.indexOfFirst { it == null }
        if (emptyIdx == -1) return
        soundManager.playTap()

        val newPlaced = state.placedTiles.toMutableList()
        newPlaced[emptyIdx] = tile
        val newBank = state.bankTiles.filterNot { it.tileId == tile.tileId }

        _uiState.update {
            it.copy(
                placedTiles = newPlaced,
                bankTiles = newBank,
                placementOrder = it.placementOrder + emptyIdx,
                isWrongAttempt = false,
                statusNotice = null,
            )
        }

        if (newPlaced.none { it == null }) {
            verifyAttempt(newPlaced)
        }
    }

    fun onPlacedSlotTapped(slotIndex: Int) {
        val state = _uiState.value
        if (state.isSolved) return
        val tile = state.placedTiles.getOrNull(slotIndex) ?: return
        if (tile.isHintLocked) return
        soundManager.playTap()

        val newPlaced = state.placedTiles.toMutableList()
        newPlaced[slotIndex] = null
        val newBank = state.bankTiles + tile
        _uiState.update {
            it.copy(
                placedTiles = newPlaced,
                bankTiles = newBank,
                placementOrder = it.placementOrder.filterNot { s -> s == slotIndex },
                isWrongAttempt = false,
                statusNotice = null,
            )
        }
    }

    fun undoLastTile() {
        val state = _uiState.value
        if (state.isSolved) return
        val lastSlot = state.placementOrder.lastOrNull { idx ->
            val t = state.placedTiles.getOrNull(idx)
            t != null && !t.isHintLocked
        } ?: state.placedTiles.indexOfLast { it != null && !it.isHintLocked }
        if (lastSlot < 0) return
        onPlacedSlotTapped(lastSlot)
    }

    fun shuffleBank() {
        val state = _uiState.value
        if (state.isSolved || state.bankTiles.size <= 1) return
        soundManager.playTap()
        _uiState.update { it.copy(bankTiles = it.bankTiles.shuffled(), statusNotice = null) }
    }

    fun clearUnlocked() {
        val state = _uiState.value
        if (state.isSolved) return
        soundManager.playTap()
        val returning = mutableListOf<WordTile>()
        val newPlaced = state.placedTiles.map { tile ->
            if (tile != null && !tile.isHintLocked) {
                returning.add(tile)
                null
            } else {
                tile
            }
        }
        _uiState.update {
            it.copy(
                placedTiles = newPlaced,
                bankTiles = (it.bankTiles + returning).shuffled(),
                placementOrder = emptyList(),
                isWrongAttempt = false,
                statusNotice = null,
            )
        }
    }

    fun useHintConfirmed() {
        val state = _uiState.value
        if (state.isSolved) return
        val targetSlot = state.placedTiles.indices.firstOrNull { idx ->
            val placed = state.placedTiles[idx]
            placed == null || placed.grapheme != state.targetClusters[idx]
        } ?: return

        viewModelScope.launch {
            val usedFree = hubRepository.consumeFreeWordHint()
            val paid = if (usedFree) {
                true
            } else {
                hubRepository.spendCoins(
                    amount = GameConstants.WORD_HINT_COST,
                    sourceBn = "শব্দ ধাঁধা হিন্ট",
                    sourceEn = "Word Puzzle Hint",
                )
            }
            if (!paid) {
                soundManager.playWrong()
                _uiState.update { it.copy(statusNotice = "পর্যাপ্ত কয়েন নেই (দরকার ${BanglaUtils.toBanglaDigits(GameConstants.WORD_HINT_COST)} কয়েন)") }
                return@launch
            }
            soundManager.playHint()

            val neededGrapheme = state.targetClusters[targetSlot]
            val newPlaced = state.placedTiles.toMutableList()
            val newBank = state.bankTiles.toMutableList()

            val existing = newPlaced[targetSlot]
            if (existing != null && !existing.isHintLocked) {
                newBank.add(existing)
                newPlaced[targetSlot] = null
            }

            val bankIdx = newBank.indexOfFirst { it.grapheme == neededGrapheme }
            val chosenTile = if (bankIdx >= 0) {
                newBank.removeAt(bankIdx).copy(isHintLocked = true)
            } else {
                val otherSlot = newPlaced.indices.firstOrNull { idx ->
                    idx != targetSlot && newPlaced[idx]?.isHintLocked == false && newPlaced[idx]?.grapheme == neededGrapheme
                }
                if (otherSlot != null) {
                    val moved = newPlaced[otherSlot]!!.copy(isHintLocked = true)
                    newPlaced[otherSlot] = null
                    moved
                } else {
                    return@launch
                }
            }

            newPlaced[targetSlot] = chosenTile
            _uiState.update {
                it.copy(
                    placedTiles = newPlaced,
                    bankTiles = newBank,
                    isWrongAttempt = false,
                    statusNotice = if (usedFree) "ফ্রি প্যাক থেকে একটি সঠিক অক্ষর বসানো হয়েছে!" else "হিন্ট: একটি সঠিক অক্ষর বসানো হয়েছে!",
                )
            }

            if (newPlaced.none { it == null }) {
                verifyAttempt(newPlaced)
            }
        }
    }

    private fun verifyAttempt(placed: List<WordTile?>) {
        val state = _uiState.value
        val level = state.currentLevel ?: return
        val guess = placed.joinToString("") { it?.grapheme.orEmpty() }
        if (guess == level.word) {
            timerJob?.cancel()
            soundManager.playVictory()
            val reward = when {
                state.isUnlimitedMode -> state.difficulty.wordCoinsPerLevel
                state.isDailyMode -> if (state.dailyCompletedToday) 0 else GameConstants.WORD_DAILY_REWARD
                level.id in state.completedIds -> 0
                else -> state.difficulty.wordCoinsPerLevel
            }
            val nextStreak = if (state.isUnlimitedMode) state.unlimitedStreak + 1 else state.unlimitedStreak
            val suggestion = when {
                state.isUnlimitedMode && nextStreak >= 3 && state.difficulty == GameDifficulty.EASY -> GameDifficulty.MEDIUM
                state.isUnlimitedMode && nextStreak >= 3 && state.difficulty == GameDifficulty.MEDIUM -> GameDifficulty.HARD
                else -> null
            }

            viewModelScope.launch {
                repository.clearSavedPuzzle()
                val unlockedNewClassic = !state.isUnlimitedMode && level.id !in state.completedIds
                when {
                    state.isUnlimitedMode -> repository.incrementUnlimitedSolved()
                    state.isDailyMode -> {
                        repository.markDailyCompletedToday()
                        repository.markLevelCompleted(level.id)
                    }
                    else -> repository.markLevelCompleted(level.id)
                }
                if (reward > 0) {
                    hubRepository.earnCoins(
                        amount = reward,
                        sourceBn = if (state.isDailyMode) "আজকের বিশেষ ধাঁধা" else "শব্দ ধাঁধা: ${level.word}",
                        sourceEn = if (state.isDailyMode) "Daily Word Puzzle" else "Word Puzzle: ${level.word}",
                    )
                    walletRepository.incrementGamesWon()
                }
                hubRepository.recordGameResult(
                    game = "WORD",
                    won = true,
                    scoreValue = reward,
                    summaryBn = "শব্দ ধাঁধা সমাধান: ${level.word}",
                    summaryEn = "Word Solved: ${level.word}",
                    wordSolvedDelta = 1,
                    levelsDelta = if (unlockedNewClassic) 1 else 0,
                )
                _uiState.update {
                    it.copy(
                        isSolved = true,
                        isWrongAttempt = false,
                        unlimitedStreak = nextStreak,
                        coinsRewarded = reward,
                        suggestedDifficulty = suggestion,
                        statusNotice = "শাবাশ! সঠিক শব্দ: ${level.word}",
                    )
                }
            }
        } else {
            soundManager.playWrong()
            _uiState.update {
                it.copy(
                    isWrongAttempt = true,
                    unlimitedStreak = if (it.isUnlimitedMode) 0 else it.unlimitedStreak,
                    statusNotice = "মিলছে না — আবার সাজিয়ে দেখুন!",
                )
            }
        }
    }

    private fun startTimerIfEnabled(startAt: Int) {
        timerJob?.cancel()
        if (!_uiState.value.timerEnabled) return
        timerJob = viewModelScope.launch {
            var sec = startAt
            while (true) {
                delay(1000L)
                val snap = _uiState.value
                if (snap.stage != WordStage.PLAYING || snap.isSolved) break
                sec++
                _uiState.update { it.copy(elapsedSeconds = sec) }
            }
        }
    }

    private fun ensureShuffled(tiles: List<WordTile>, target: List<String>): List<WordTile> {
        if (tiles.size <= 1) return tiles
        var attempt = tiles.shuffled()
        var tries = 0
        while (attempt.map { it.grapheme } == target && tries < 10) {
            attempt = tiles.shuffled()
            tries++
        }
        return attempt
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
