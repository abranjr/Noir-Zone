package com.example.features.ludo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.util.BanglaUtils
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
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.ShortLudoLevel
import com.example.features.ludo.domain.ShortLudoLevels
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.model.GameConstants
import com.example.shared.model.LudoBoardTheme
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
import kotlinx.coroutines.launch

class LudoViewModel(
    private val repository: LudoRepository,
    private val walletRepository: WalletRepository,
    private val hubRepository: HubRepository,
    private val settingsRepository: SettingsRepository? = null,
    private val soundManager: SoundFeedbackManager,
    private val diceRoller: DiceRoller = FairRandomDiceRoller(),
) : ViewModel() {

    private val _config = MutableStateFlow(LudoConfig())
    val config: StateFlow<LudoConfig> = _config.asStateFlow()

    private val _gameState = MutableStateFlow<LudoGameState?>(null)
    val gameState: StateFlow<LudoGameState?> = _gameState.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    private val _displayDice = MutableStateFlow<Int?>(null)
    val displayDice: StateFlow<Int?> = _displayDice.asStateFlow()

    private val _isAnimatingMove = MutableStateFlow(false)
    val isAnimatingMove: StateFlow<Boolean> = _isAnimatingMove.asStateFlow()

    private val _lastCoinReward = MutableStateFlow(0)
    val lastCoinReward: StateFlow<Int> = _lastCoinReward.asStateFlow()

    private val _hopOverrides = MutableStateFlow<Map<Pair<LudoColor, Int>, Int>>(emptyMap())
    val hopOverrides: StateFlow<Map<Pair<LudoColor, Int>, Int>> = _hopOverrides.asStateFlow()

    val hasSavedGame: StateFlow<Boolean> = repository.hasSavedGame
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val completedShortLevels: StateFlow<Set<Int>> = repository.completedShortLevels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    private var botJob: Job? = null

    fun setMode(mode: LudoMode) {
        soundManager.playTap()
        _config.value = _config.value.copy(mode = mode, shortLevelNumber = null, targetFinishesOverride = null)
    }

    fun setPlayerCount(count: Int) {
        soundManager.playTap()
        _config.value = _config.value.copy(playerCount = count.coerceIn(2, 4), shortLevelNumber = null, targetFinishesOverride = null)
    }

    fun setQuickMode(quick: Boolean) {
        soundManager.playTap()
        _config.value = _config.value.copy(quickMode = quick, shortLevelNumber = null, targetFinishesOverride = null)
    }

    fun setBotDifficulty(difficulty: BotDifficulty) {
        soundManager.playTap()
        _config.value = _config.value.copy(botDifficulty = difficulty)
    }

    fun setBoardTheme(theme: LudoBoardTheme) {
        soundManager.playTap()
        viewModelScope.launch {
            settingsRepository?.setLudoBoardTheme(theme)
        }
    }

    fun startNewGame() {
        botJob?.cancel()
        soundManager.playTap()
        _lastCoinReward.value = 0
        val cleanCfg = _config.value.copy(shortLevelNumber = null, targetFinishesOverride = null)
        _config.value = cleanCfg
        val newState = LudoEngine.createNewGame(cleanCfg)
        _gameState.value = newState
        _displayDice.value = null
        _hopOverrides.value = emptyMap()
        viewModelScope.launch { repository.saveGame(newState) }
        scheduleBotIfNeeded()
    }

    fun startShortLevel(level: ShortLudoLevel) {
        botJob?.cancel()
        soundManager.playTap()
        _lastCoinReward.value = 0
        val cfg = LudoConfig(
            mode = LudoMode.VS_BOT,
            playerCount = level.playerCount,
            quickMode = true,
            botDifficulty = level.botDifficulty,
            shortLevelNumber = level.levelNumber,
            targetFinishesOverride = level.targetFinishes,
        )
        _config.value = cfg
        val newState = LudoEngine.createNewGame(cfg)
        _gameState.value = newState
        _displayDice.value = null
        _hopOverrides.value = emptyMap()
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
                _displayDice.value = if (saved.phase == TurnPhase.WAITING_FOR_MOVE) saved.diceValue else null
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
            repeat(7) {
                _displayDice.value = diceRoller.roll()
                delay(52L)
            }
            val finalValue = diceRoller.roll()
            _displayDice.value = finalValue
            _isRolling.value = false

            val prevPlayerIdx = current.currentPlayerIndex
            val next = LudoEngine.rollDice(current, finalValue)
            _gameState.value = next
            if (next.lastEvent.type == LudoEventType.TRIPLE_SIX_CANCELLED) {
                soundManager.playTripleSixCancel()
            }
            repository.saveGame(next)

            // Phase 1.3: Clear stale dice after a brief glance when turn passes directly without a move
            if (next.phase == TurnPhase.WAITING_FOR_ROLL && next.currentPlayerIndex != prevPlayerIdx) {
                delay(650L)
                val latest = _gameState.value
                if (latest != null && latest.phase == TurnPhase.WAITING_FOR_ROLL && latest.lastEvent.nonce == next.lastEvent.nonce) {
                    _displayDice.value = null
                }
                scheduleBotIfNeeded()
                return@launch
            }

            // Phase 1.1: Auto-move after 0.5s if only one legal move OR all movable tokens are in base
            val allMovableInBase = next.legalTokenIds.isNotEmpty() &&
                next.legalTokenIds.all { tid ->
                    next.currentPlayer.tokens.firstOrNull { it.id == tid }?.isInBase == true
                }
            val shouldAutoMove = next.phase == TurnPhase.WAITING_FOR_MOVE &&
                next.currentPlayer.kind == PlayerKind.HUMAN &&
                (next.legalTokenIds.size == 1 || allMovableInBase)

            if (shouldAutoMove) {
                val expectedNonce = next.lastEvent.nonce
                delay(500L)
                val latest = _gameState.value
                if (latest != null && latest.phase == TurnPhase.WAITING_FOR_MOVE && latest.lastEvent.nonce == expectedNonce) {
                    performMove(next.legalTokenIds.first())
                }
            } else {
                scheduleBotIfNeeded()
            }
        }
    }

    fun onTokenTapped(tokenId: Int, animateSteps: Boolean = true) {
        val current = _gameState.value ?: return
        if (current.currentPlayer.kind != PlayerKind.HUMAN) return
        if (current.phase != TurnPhase.WAITING_FOR_MOVE || _isRolling.value || _isAnimatingMove.value) return
        if (tokenId !in current.legalTokenIds) return
        performMove(tokenId, animateSteps = animateSteps)
    }

    private fun performMove(tokenId: Int, animateSteps: Boolean = true) {
        val current = _gameState.value ?: return
        if (current.phase != TurnPhase.WAITING_FOR_MOVE) return
        val movingPlayer = current.currentPlayer
        val movingToken = movingPlayer.tokens.firstOrNull { it.id == tokenId } ?: return
        val dice = current.diceValue ?: return

        viewModelScope.launch {
            _isAnimatingMove.value = true
            val oldSteps = movingToken.steps
            val targetSteps = if (movingToken.isInBase) 0 else (oldSteps + dice).coerceAtMost(LudoToken.FINISH_STEP)

            // Phase 2: Step-by-step square hop animation without mutating persisted game state
            if (animateSteps && targetSteps > oldSteps) {
                val key = movingToken.color to movingToken.id
                val stepDelay = if (dice >= 5) 75L else 95L
                if (movingToken.isInBase) {
                    _hopOverrides.value = mapOf(key to 0)
                    soundManager.playTokenStep()
                    delay(140L)
                } else {
                    for (step in (oldSteps + 1)..targetSteps) {
                        _hopOverrides.value = mapOf(key to step)
                        soundManager.playTokenStep()
                        delay(stepDelay)
                    }
                }
                _hopOverrides.value = emptyMap()
            } else {
                soundManager.playTokenStep()
                delay(90L)
            }

            val next = LudoEngine.moveToken(current, tokenId)
            _gameState.value = next
            when (next.lastEvent.type) {
                LudoEventType.CAPTURED -> soundManager.playCapture()
                LudoEventType.REACHED_HOME, LudoEventType.PLAYER_FINISHED -> soundManager.playCorrect()
                LudoEventType.GAME_WON -> {
                    soundManager.playVictory()
                    claimWinRewardAndStats(next)
                }
                else -> Unit
            }
            repository.saveGame(next)
            // Phase 1.3: Reset dice face to neutral when waiting for next roll (never leave stale dice)
            if (next.phase == TurnPhase.WAITING_FOR_ROLL && !next.isGameOver) {
                _displayDice.value = null
            }
            _isAnimatingMove.value = false
            scheduleBotIfNeeded()
        }
    }

    private suspend fun claimWinRewardAndStats(state: LudoGameState) {
        if (state.rewardClaimed) return
        val winnerColor = state.winnerOrder.firstOrNull() ?: return
        val winner = state.players.firstOrNull { it.color == winnerColor } ?: return
        val humanWon = state.config.mode == LudoMode.PASS_AND_PLAY || winner.kind == PlayerKind.HUMAN
        val shortLvl = state.config.shortLevelNumber?.let { num -> ShortLudoLevels.all.firstOrNull { it.levelNumber == num } }

        val reward = when {
            shortLvl != null && humanWon -> shortLvl.coinReward
            shortLvl != null -> 12
            humanWon && state.config.quickMode -> GameConstants.LUDO_WIN_REWARD_QUICK
            humanWon -> GameConstants.LUDO_WIN_REWARD_CLASSIC
            else -> 15
        }
        var unlockedShortLevel = false
        if (shortLvl != null && humanWon) {
            repository.markShortLevelCompleted(shortLvl.levelNumber)
            unlockedShortLevel = true
        }
        _lastCoinReward.value = reward
        val shortLvlNumBn = shortLvl?.let { BanglaUtils.toBanglaDigits(it.levelNumber) }
        val playerCountBn = BanglaUtils.toBanglaDigits(state.config.playerCount)
        hubRepository.earnCoins(
            amount = reward,
            sourceBn = if (shortLvlNumBn != null) "শর্ট লুডু লেভেল $shortLvlNumBn" else "লুডু ম্যাচ জয়",
            sourceEn = if (shortLvl != null) "Short Ludo Level ${shortLvl.levelNumber}" else "Ludo Match Reward",
        )
        if (humanWon) {
            walletRepository.incrementGamesWon()
        }
        hubRepository.recordGameResult(
            game = "LUDO",
            won = humanWon,
            scoreValue = reward,
            summaryBn = if (shortLvlNumBn != null) "শর্ট লুডু লেভেল $shortLvlNumBn — ${if (humanWon) "জয়" else "পরাজয়"}"
            else "লুডু ($playerCountBn জন) — ${if (humanWon) "জয়" else "পরাজয়"}",
            summaryEn = if (shortLvl != null) "Short Ludo Lv.${shortLvl.levelNumber} — ${if (humanWon) "Win" else "Loss"}"
            else "Ludo (${state.config.playerCount}P) — ${if (humanWon) "Win" else "Loss"}",
            levelsDelta = if (unlockedShortLevel) 1 else 0,
        )
        _gameState.value = state.copy(rewardClaimed = true)
    }

    private fun scheduleBotIfNeeded() {
        botJob?.cancel()
        val state = _gameState.value ?: return
        if (state.isGameOver || state.currentPlayer.kind != PlayerKind.BOT) return

        botJob = viewModelScope.launch {
            delay(540L)
            val latest = _gameState.value ?: return@launch
            if (latest.isGameOver || latest.currentPlayer.kind != PlayerKind.BOT) return@launch
            when (latest.phase) {
                TurnPhase.WAITING_FOR_ROLL -> performRoll()
                TurnPhase.WAITING_FOR_MOVE -> {
                    val chosen = LudoAi.chooseToken(latest)
                    delay(260L)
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
