package com.example.features.carrom.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.carrom.domain.CarromDifficulty
import com.example.features.carrom.domain.CarromGameState
import com.example.features.carrom.domain.CarromMode
import com.example.features.carrom.domain.CarromPhase
import com.example.features.carrom.domain.CarromPhysicsEngine
import com.example.features.carrom.domain.CarromShotCommand
import com.example.shared.repository.HubRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CarromViewModel(
    private val walletRepository: WalletRepository? = null,
    private val hubRepository: HubRepository? = null,
    private val soundManager: SoundFeedbackManager? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(CarromGameState())
    val state: StateFlow<CarromGameState> = _state.asStateFlow()

    private var simJob: Job? = null
    private var botJob: Job? = null
    private var rewardGrantedForMatch = false

    fun startMatch(mode: CarromMode, difficulty: CarromDifficulty) {
        stopLoops()
        rewardGrantedForMatch = false
        _state.value = CarromPhysicsEngine.createNewMatch(mode, difficulty)
        soundManager?.playTap()
    }

    fun returnToSetup() {
        stopLoops()
        _state.value = _state.value.copy(phase = CarromPhase.SETUP)
    }

    fun rematch() {
        val current = _state.value
        startMatch(current.mode, current.difficulty)
    }

    fun moveStriker(x: Float) {
        val s = _state.value
        if (s.phase != CarromPhase.AIMING || s.currentPlayer.isBot) return
        _state.value = CarromPhysicsEngine.positionStriker(s, x)
    }

    fun shootFromUser(cmd: CarromShotCommand) {
        val s = _state.value
        if (s.phase != CarromPhase.AIMING || s.currentPlayer.isBot) return
        executeShot(cmd)
    }

    private fun executeShot(cmd: CarromShotCommand) {
        val launched = CarromPhysicsEngine.launchShot(_state.value, cmd)
        _state.value = launched
        soundManager?.playCarromStrike()
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            var lastHitSoundMs = 0L
            while (_state.value.phase == CarromPhase.MOVING) {
                val res = CarromPhysicsEngine.stepSimulation(_state.value, 0.016f)
                _state.value = res.state
                if (res.newlyPocketed.isNotEmpty()) {
                    soundManager?.playCarromPocket()
                }
                val now = System.currentTimeMillis()
                if (res.collisionIntensity > 0.25f && now - lastHitSoundMs > 75L) {
                    soundManager?.playCarromCoinHit(res.collisionIntensity)
                    lastHitSoundMs = now
                }
                if (res.isSettled) {
                    onTurnSettled(res.state)
                    break
                }
                delay(16L)
            }
        }
    }

    private fun onTurnSettled(settled: CarromGameState) {
        if (settled.phase == CarromPhase.FINISHED) {
            soundManager?.playVictory()
            if (!rewardGrantedForMatch) {
                rewardGrantedForMatch = true
                val userWon = settled.mode == CarromMode.VS_BOT && settled.winnerTeam == 0
                val reward = if (userWon) 45 else 20
                viewModelScope.launch {
                    walletRepository?.addCoins(reward)
                    hubRepository?.recordGameResult(
                        game = "CARROM",
                        won = userWon || settled.mode != CarromMode.VS_BOT,
                        scoreValue = settled.teamScore(0),
                        summaryBn = "ক্যারম: ${settled.winnerLabelBn}",
                        summaryEn = "Carrom: ${settled.winnerLabelEn}",
                    )
                }
            }
            return
        }
        if (settled.currentPlayer.isBot) {
            botJob?.cancel()
            botJob = viewModelScope.launch {
                delay(650L)
                val current = _state.value
                if (current.phase == CarromPhase.AIMING && current.currentPlayer.isBot) {
                    val cmd = CarromPhysicsEngine.planBotShot(current)
                    _state.value = CarromPhysicsEngine.positionStriker(current, cmd.strikerX)
                    delay(280L)
                    executeShot(cmd)
                }
            }
        }
    }

    private fun stopLoops() {
        simJob?.cancel()
        botJob?.cancel()
        simJob = null
        botJob = null
    }

    override fun onCleared() {
        stopLoops()
        super.onCleared()
    }
}
