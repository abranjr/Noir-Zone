package com.example.features.word.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.quiz.ui.VsPlayerScore
import com.example.features.word.data.WordRepository
import com.example.features.word.domain.WordLevel
import com.example.shared.repository.HubRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class WordVsPhase { SETUP, PLAYING, ROUND_RESULT, FINISHED }

data class WordVsState(
    val phase: WordVsPhase = WordVsPhase.SETUP,
    val playerCount: Int = 2,
    val roundCount: Int = 6,
    val timerSeconds: Int = 25,
    val speedBonusEnabled: Boolean = true,
    val wrongPenalty: Int = 0,
    val riddles: List<WordLevel> = emptyList(),
    val currentRoundIndex: Int = 0,
    val activePlayerIndex: Int = 0,
    val remainingSeconds: Int = 25,
    val players: List<VsPlayerScore> = emptyList(),
    val inputText: String = "",
    val statusBn: String = "",
    val statusEn: String = "",
) {
    val currentRiddle: WordLevel?
        get() = riddles.getOrNull(currentRoundIndex)

    val activePlayer: VsPlayerScore?
        get() = players.getOrNull(activePlayerIndex)

    val sortedStandings: List<VsPlayerScore>
        get() = players.sortedByDescending { it.score }
}

class WordVsViewModel(
    private val wordRepository: WordRepository,
    private val hubRepository: HubRepository? = null,
    private val soundManager: SoundFeedbackManager? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(WordVsState())
    val state: StateFlow<WordVsState> = _state.asStateFlow()

    private var timerJob: Job? = null

    fun startMatch(
        playerCount: Int,
        roundCount: Int,
        timerSeconds: Int,
        speedBonusEnabled: Boolean,
        wrongPenalty: Int,
    ) {
        timerJob?.cancel()
        viewModelScope.launch {
            val pool = wordRepository.getUnlimitedPool().shuffled().take(roundCount.coerceIn(4, 12))
            val count = playerCount.coerceIn(2, 4)
            val players = List(count) { idx ->
                VsPlayerScore(idx, "খেলোয়াড় ${idx + 1}", "Player ${idx + 1}")
            }
            _state.value = WordVsState(
                phase = WordVsPhase.PLAYING,
                playerCount = count,
                roundCount = pool.size,
                timerSeconds = timerSeconds,
                speedBonusEnabled = speedBonusEnabled,
                wrongPenalty = wrongPenalty,
                riddles = pool,
                currentRoundIndex = 0,
                activePlayerIndex = 0,
                remainingSeconds = timerSeconds,
                players = players,
                inputText = "",
                statusBn = "${players.first().nameBn}-এর পালা!",
                statusEn = "${players.first().nameEn}'s turn!",
            )
            startTimer()
        }
    }

    fun updateInput(text: String) {
        _state.value = _state.value.copy(inputText = text)
    }

    fun rematch() {
        val s = _state.value
        startMatch(s.playerCount, s.roundCount, s.timerSeconds, s.speedBonusEnabled, s.wrongPenalty)
    }

    fun backToSetup() {
        timerJob?.cancel()
        _state.value = _state.value.copy(phase = WordVsPhase.SETUP)
    }

    fun submitAnswer() {
        val s = _state.value
        if (s.phase != WordVsPhase.PLAYING) return
        val riddle = s.currentRiddle ?: return
        timerJob?.cancel()

        val cleaned = s.inputText.trim()
        val isCorrect = cleaned.isNotEmpty() && cleaned == riddle.word.trim()
        val speedBonus = if (isCorrect && s.speedBonusEnabled) (s.remainingSeconds / 5).coerceIn(0, 5) else 0
        val delta = if (isCorrect) 15 + speedBonus else -s.wrongPenalty

        if (isCorrect) soundManager?.playCorrect() else soundManager?.playWrong()
        applyTurnResult(isCorrect, delta, riddle.word)
    }

    fun nextTurnOrRound() {
        val s = _state.value
        if (s.phase != WordVsPhase.ROUND_RESULT) return
        val nextP = s.activePlayerIndex + 1
        if (nextP < s.players.size) {
            _state.value = s.copy(
                phase = WordVsPhase.PLAYING,
                activePlayerIndex = nextP,
                inputText = "",
                remainingSeconds = s.timerSeconds,
                statusBn = "${s.players[nextP].nameBn}-এর পালা!",
                statusEn = "${s.players[nextP].nameEn}'s turn!",
            )
            startTimer()
        } else {
            val nextR = s.currentRoundIndex + 1
            if (nextR >= s.riddles.size) {
                soundManager?.playVictory()
                val winner = s.sortedStandings.firstOrNull()
                _state.value = s.copy(
                    phase = WordVsPhase.FINISHED,
                    statusBn = "বিজয়ী: ${winner?.nameBn ?: ""}!",
                    statusEn = "Winner: ${winner?.nameEn ?: ""}!",
                )
                viewModelScope.launch {
                    hubRepository?.recordGameResult(
                        game = "WORD",
                        won = true,
                        scoreValue = winner?.score ?: 0,
                        summaryBn = "শব্দ ধাঁধা VS: ${winner?.nameBn ?: ""}",
                        summaryEn = "Word Riddle VS: ${winner?.nameEn ?: ""}",
                        wordSolvedDelta = winner?.correctCount ?: 0,
                    )
                }
            } else {
                _state.value = s.copy(
                    phase = WordVsPhase.PLAYING,
                    currentRoundIndex = nextR,
                    activePlayerIndex = 0,
                    inputText = "",
                    remainingSeconds = s.timerSeconds,
                    statusBn = "${s.players.first().nameBn}-এর পালা!",
                    statusEn = "${s.players.first().nameEn}'s turn!",
                )
                startTimer()
            }
        }
    }

    private fun applyTurnResult(isCorrect: Boolean, delta: Int, answer: String) {
        val s = _state.value
        val updated = s.players.mapIndexed { idx, p ->
            if (idx == s.activePlayerIndex) {
                p.copy(
                    score = (p.score + delta).coerceAtLeast(0),
                    correctCount = p.correctCount + if (isCorrect) 1 else 0,
                    lastDelta = delta,
                    answeredThisRound = true,
                )
            } else {
                p
            }
        }
        val bn = if (isCorrect) "সঠিক উত্তর: $answer (+$delta)" else "উত্তর ছিল: $answer ($delta)"
        val en = if (isCorrect) "Correct: $answer (+$delta)" else "Answer: $answer ($delta)"
        _state.value = s.copy(
            phase = WordVsPhase.ROUND_RESULT,
            players = updated,
            statusBn = bn,
            statusEn = en,
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_state.value.phase == WordVsPhase.PLAYING && _state.value.remainingSeconds > 0) {
                delay(1000L)
                if (_state.value.phase != WordVsPhase.PLAYING) break
                val next = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                _state.value = _state.value.copy(remainingSeconds = next)
                if (next == 0) {
                    soundManager?.playWrong()
                    applyTurnResult(false, -_state.value.wrongPenalty, _state.value.currentRiddle?.word ?: "")
                    break
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
