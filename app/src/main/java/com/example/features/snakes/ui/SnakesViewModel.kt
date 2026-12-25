package com.example.features.snakes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.snakes.domain.SnakesDifficulty
import com.example.features.snakes.domain.SnakesEngine
import com.example.features.snakes.domain.SnakesEventType
import com.example.features.snakes.domain.SnakesGameState
import com.example.features.snakes.domain.SnakesMode
import com.example.features.snakes.domain.SnakesPhase
import com.example.shared.repository.HubRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.SecureRandom

class SnakesViewModel(
    private val walletRepository: WalletRepository? = null,
    private val hubRepository: HubRepository? = null,
    private val soundManager: SoundFeedbackManager? = null,
) : ViewModel() {

    private val rng = SecureRandom()
    private val _state = MutableStateFlow(SnakesGameState())
    val state: StateFlow<SnakesGameState> = _state.asStateFlow()

    private val _visualOverrides = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val visualOverrides: StateFlow<Map<Int, Int>> = _visualOverrides.asStateFlow()

    private var turnJob: Job? = null
    private var rewardGranted = false

    fun startMatch(mode: SnakesMode, difficulty: SnakesDifficulty, playerCount: Int) {
        turnJob?.cancel()
        rewardGranted = false
        _visualOverrides.value = emptyMap()
        _state.value = SnakesEngine.createMatch(mode, difficulty, playerCount)
        soundManager?.playTap()
    }

    fun returnToSetup() {
        turnJob?.cancel()
        _visualOverrides.value = emptyMap()
        _state.value = _state.value.copy(phase = SnakesPhase.SETUP)
    }

    fun rematch() {
        val s = _state.value
        startMatch(s.mode, s.difficulty, s.players.size.coerceIn(2, 4))
    }

    fun rollDice() {
        val s = _state.value
        if (s.phase != SnakesPhase.WAITING_ROLL || s.currentPlayer.isBot) return
        executeRoll()
    }

    private fun executeRoll() {
        val current = _state.value
        if (current.phase != SnakesPhase.WAITING_ROLL) return
        val moverIdx = current.currentPlayerIndex
        val roll = 1 + rng.nextInt(6)
        soundManager?.playDiceRoll()

        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            // Brief dice tumble animation
            _state.value = current.copy(phase = SnakesPhase.ANIMATING)
            repeat(5) {
                _state.value = _state.value.copy(diceValue = 1 + rng.nextInt(6))
                delay(65L)
            }
            val outcome = SnakesEngine.applyRoll(current, roll)
            _state.value = current.copy(phase = SnakesPhase.ANIMATING, diceValue = roll)

            // Smooth square-by-square wooden pawn hop
            for (stepSq in outcome.pathSteps) {
                _visualOverrides.value = mapOf(moverIdx to stepSq)
                soundManager?.playTokenStep()
                delay(95L)
            }
            if (outcome.jumpFrom != null && outcome.jumpTo != null) {
                delay(180L)
                when (outcome.eventType) {
                    SnakesEventType.LADDER -> soundManager?.playLadderClimb()
                    SnakesEventType.SNAKE -> soundManager?.playSnakeBite()
                    else -> Unit
                }
                _visualOverrides.value = mapOf(moverIdx to outcome.jumpTo)
                delay(240L)
            }
            _visualOverrides.value = emptyMap()
            _state.value = outcome.nextState

            if (outcome.nextState.phase == SnakesPhase.FINISHED) {
                soundManager?.playVictory()
                if (!rewardGranted) {
                    rewardGranted = true
                    val wonByHuman = outcome.nextState.mode == SnakesMode.VS_BOT && outcome.nextState.winnerIndex == 0
                    val reward = if (wonByHuman) 40 else 18
                    walletRepository?.addCoins(reward)
                    val winnerName = outcome.nextState.players.getOrNull(outcome.nextState.winnerIndex ?: 0)
                    hubRepository?.recordGameResult(
                        game = "SNAKES",
                        won = wonByHuman || outcome.nextState.mode == SnakesMode.LOCAL,
                        scoreValue = 100,
                        summaryBn = "সাপ-মই: ${winnerName?.nameBn ?: "বিজয়ী"}",
                        summaryEn = "Snakes & Ladders: ${winnerName?.nameEn ?: "Winner"}",
                    )
                }
                return@launch
            }

            if (outcome.nextState.currentPlayer.isBot) {
                delay(650L)
                executeRoll()
            }
        }
    }

    override fun onCleared() {
        turnJob?.cancel()
        super.onCleared()
    }
}
