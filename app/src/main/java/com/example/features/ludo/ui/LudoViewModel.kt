package com.example.features.ludo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.ludo.data.LudoRepository
import com.example.features.ludo.domain.BotDifficulty
import com.example.features.ludo.domain.DiceRoller
import com.example.features.ludo.domain.FairRandomDiceRoller
import com.example.features.ludo.domain.LudoAi
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoConfig
import com.example.features.ludo.domain.LudoEngine
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoMode
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.model.GameConstants
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LudoViewModel(
    private val repository: LudoRepository,
    private val walletRepository: WalletRepository,
    private val soundManager: SoundFeedbackManager,
    private val diceRoller: DiceRoller = FairRandomDiceRoller(),
) : ViewModel() {

    private val _config = MutableStateFlow(LudoConfig())
    val config: StateFlow<LudoConfig> = _config.asStateFlow()

    private val _gameState = MutableStateFlow<LudoGameState?>(null)
    val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    private val _displayDice = MutableStateFlow(1)
    val displayDice: StateFlow<Int> = _displayDice.asStateFlow()

    private val _isAnimatingMove = MutableStateFlow(false)
    val isAnimatingMove: StateFlow<Boolean> = _isAnimatingMove.asStateFlow()

    private val _lastCoinReward = MutableStateFlow(0)
    val lastCoinReward: StateFlow<Int> = _lastCoinReward.asStateFlow()

    val hasSavedGame: StateFlow<Boolean> = repository.hasSavedGame
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    private var botJob: Job? = null

    fun setMode(mode: LudoMode) {
        soundManager.playTap()
        _config.value = _config.value.copy(mode = mode)
    }

    fun setPlayerCount(count: Int) {
        soundManager.playTap()
        _config.value = _config.value.copy(playerCount = count.coerceIn(2, 4))
    }

    fun setQuickMode(quick: Boolean) {
        soundManager.playTap()
        _config.value = _config.value.copy(quickMode = quick)
    }

    fun setBotDifficulty(difficulty: BotDifficulty) {
        soundManager.playTap()
        _config.value = _config.value.copy(botDifficulty = difficulty)
    }

    fun startNewGame() {
        botJob?.cancel()
        soundManager.playTap()
        _lastCoinReward.value = 0
        val newState = LudoEngine.createNewGame(_config.value)
        _gameState.value = newState
        _displayDice.value = 1
        viewModelScope.launch { repository.saveGame(newState) }
        scheduleBotIfNeeded()
    }

    fun resumeSavedGame(onLoaded: () -> Unit) {
        botJob?.cancel()
        soundManager.playTap()
        viewModelScope.launch {
            val saved = repository.loadSavedGame()
            if (saved != null) {
                _lastCoinReward.value = 0
                _config.value = saved.config
                _gameState.value = saved
                _displayDice.value = saved.diceValue ?: 1
                onLoaded()
                scheduleBotIfNeeded()
            } else {
                startNewGame()
                onLoaded()
            }
        }
    }

    fun onRollPressed() {
        val current = _gameState.value ?: return
        if (current.currentPlayer.kind != PlayerKind.HUMAN) return
        if (current.phase != TurnPhase.WAITING_FOR_ROLL || _isRolling.value || _isAnimatingMove.value) return
        performRoll()
    }

    private fun performRoll() {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.WAITING_FOR_ROLL) return

        viewModelScope.launch {
            _isRolling.value = true
            soundManager.playDiceRoll()
            // Animated tumbling dice frames before settling on fair random roll
            repeat(7) {
                _displayDice.value = diceRoller.roll()
                delay(55L)
            }
            val finalValue = diceRoller.roll()
            _displayDice.value = finalValue
            _isRolling.value = false

            val next = LudoEngine.rollDice(current, finalValue)
            _gameState.value = next
            if (next.lastEvent.type == LudoEventType.TRIPLE_SIX_CANCELLED) {
                soundManager.playTripleSixCancel()
            }
            repository.saveGame(next)

            // Auto-move if only ONE legal move exists (for both human & bot!)
            if (next.phase == TurnPhase.WAITING_FOR_MOVE && next.legalTokenIds.size == 1) {
                delay(320L)
                performMove(next.legalTokenIds.first())
            } else {
                scheduleBotIfNeeded()
            }
        }
    }

    fun onTokenTapped(tokenId: Int) {
        val current = _gameState.value ?: return
        if (current.currentPlayer.kind != PlayerKind.HUMAN) return
        if (current.phase != TurnPhase.WAITING_FOR_MOVE || _isRolling.value || _isAnimatingMove.value) return
        if (tokenId !in current.legalTokenIds) return
        performMove(tokenId)
    }

    private fun performMove(tokenId: Int) {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.WAITING_FOR_MOVE) return
        viewModelScope.launch {
            _isAnimatingMove.value = true
            soundManager.playTokenStep()
            delay(180L)
            val next = LudoEngine.moveToken(current, tokenId)
            _gameState.value = next
            when (next.lastEvent.type) {
                LudoEventType.CAPTURED -> soundManager.playCapture()
                LudoEventType.REACHED_HOME, LudoEventType.PLAYER_FINISHED -> soundManager.playCorrect()
                LudoEventType.GAME_WON -> {
                    soundManager.playVictory()
                    claimWinRewardIfEligible(next)
                }
                else -> Unit
            }
            repository.saveGame(next)
            _isAnimatingMove.value = false
            scheduleBotIfNeeded()
        }
    }

    private suspend fun claimWinRewardIfEligible(state: LudoGameState) {
        if (state.rewardClaimed) return
        val winnerColor = state.winnerOrder.firstOrNull() ?: return
        val winner = state.players.firstOrNull { it.color == winnerColor } ?: return
        val shouldReward = state.config.mode == LudoMode.PASS_AND_PLAY || winner.kind == PlayerKind.HUMAN
        val reward = if (shouldReward) {
            if (state.config.quickMode) GameConstants.LUDO_WIN_REWARD_QUICK else GameConstants.LUDO_WIN_REWARD_CLASSIC
        } else {
            15 // Small participation bonus in vs-bot mode
        }
        _lastCoinReward.value = reward
        walletRepository.addCoins(reward)
        if (shouldReward) {
            walletRepository.incrementGamesWon()
        }
        _gameState.value = state.copy(rewardClaimed = true)
    }

    private fun scheduleBotIfNeeded() {
        botJob?.cancel()
        val state = _gameState.value ?: return
        if (state.isGameOver || state.currentPlayer.kind != PlayerKind.BOT) return

        botJob = viewModelScope.launch {
            delay(560L)
            val latest = _gameState.value ?: return@launch
            if (latest.isGameOver || latest.currentPlayer.kind != PlayerKind.BOT) return@launch
            when (latest.phase) {
                TurnPhase.WAITING_FOR_ROLL -> performRoll()
                TurnPhase.WAITING_FOR_MOVE -> {
                    val chosen = LudoAi.chooseToken(latest)
                    delay(280L)
                    performMove(chosen)
                }
                TurnPhase.GAME_OVER -> Unit
            }
        }
    }

    fun discardSavedAndReset() {
        botJob?.cancel()
        viewModelScope.launch {
            repository.clearSavedGame()
            _gameState.value = null
        }
    }

    override fun onCleared() {
        botJob?.cancel()
        super.onCleared()
    }
}
