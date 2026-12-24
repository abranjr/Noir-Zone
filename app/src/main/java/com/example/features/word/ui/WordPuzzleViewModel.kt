package com.example.features.word.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.util.BanglaUtils
import com.example.features.word.data.WordRepository
import com.example.features.word.domain.WordLevel
import com.example.features.word.domain.WordStage
import com.example.features.word.domain.WordTile
import com.example.features.word.domain.WordUiState
import com.example.shared.model.GameConstants
import com.example.shared.repository.WalletRepository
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
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordUiState())
    val uiState: StateFlow<WordUiState> = _uiState.asStateFlow()

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    private val recentUnlimitedIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val levels = repository.getAllLevels()
            val pool = repository.getUnlimitedPool()
            val daily = repository.getDailyLevel()
            _uiState.update {
                it.copy(
                    allLevels = levels,
                    totalPoolCount = pool.size,
                    dailyLevel = daily,
                )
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
    }

    fun openLevel(level: WordLevel, isDaily: Boolean = false, isUnlimited: Boolean = false) {
        soundManager.playTap()
        val clusters = BanglaUtils.splitGraphemeClusters(level.word)
        val initialTiles = clusters.mapIndexed { idx, grapheme ->
            WordTile(tileId = idx, grapheme = grapheme)
        }
        val shuffled = ensureShuffled(initialTiles, clusters)
        _uiState.update {
            it.copy(
                stage = WordStage.PLAYING,
                currentLevel = level,
                isDailyMode = isDaily,
                isUnlimitedMode = isUnlimited,
                targetClusters = clusters,
                placedTiles = List(clusters.size) { null },
                bankTiles = shuffled,
                isSolved = false,
                isWrongAttempt = false,
                coinsRewarded = 0,
                statusNotice = null,
            )
        }
    }

    fun openUnlimitedPuzzle() {
        viewModelScope.launch {
            val next = repository.getNextUnlimitedLevel(recentUnlimitedIds)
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
            // Seamlessly continue into Unlimited Mode after finishing level 50!
            openUnlimitedPuzzle()
        }
    }

    fun backToLevels() {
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
                isWrongAttempt = false,
                statusNotice = null,
            )
        }
    }

    fun shuffleBank() {
        val state = _uiState.value
        if (state.isSolved || state.bankTiles.size <= 1) return
        soundManager.playTap()
        _uiState.update {
            it.copy(bankTiles = it.bankTiles.shuffled(), statusNotice = null)
        }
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
                isWrongAttempt = false,
                statusNotice = null,
            )
        }
    }

    fun useHint() {
        val state = _uiState.value
        if (state.isSolved) return
        val targetSlot = state.placedTiles.indices.firstOrNull { idx ->
            val placed = state.placedTiles[idx]
            placed == null || placed.grapheme != state.targetClusters[idx]
        } ?: return

        viewModelScope.launch {
            val paid = walletRepository.spendCoins(GameConstants.WORD_HINT_COST)
            if (!paid) {
                soundManager.playWrong()
                _uiState.update { it.copy(statusNotice = "পর্যাপ্ত কয়েন নেই (দরকার ২৫ কয়েন)") }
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
                    statusNotice = "হিন্ট: একটি সঠিক অক্ষর বসানো হয়েছে!",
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
            soundManager.playVictory()
            val reward = when {
                state.isUnlimitedMode -> UNLIMITED_WORD_REWARD
                state.isDailyMode -> if (state.dailyCompletedToday) 0 else GameConstants.WORD_DAILY_REWARD
                level.id in state.completedIds -> 0
                else -> GameConstants.WORD_LEVEL_REWARD
            }
            viewModelScope.launch {
                when {
                    state.isUnlimitedMode -> repository.incrementUnlimitedSolved()
                    state.isDailyMode -> {
                        repository.markDailyCompletedToday()
                        repository.markLevelCompleted(level.id)
                    }
                    else -> repository.markLevelCompleted(level.id)
                }
                if (reward > 0) {
                    walletRepository.addCoins(reward)
                    walletRepository.incrementGamesWon()
                }
                _uiState.update {
                    it.copy(
                        isSolved = true,
                        isWrongAttempt = false,
                        unlimitedStreak = if (it.isUnlimitedMode) it.unlimitedStreak + 1 else it.unlimitedStreak,
                        coinsRewarded = reward,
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

    companion object {
        private const val UNLIMITED_WORD_REWARD = 20
    }
}
