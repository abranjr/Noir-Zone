package com.example.features.quiz.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.quiz.data.QuizRepository
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizQuestion
import com.example.shared.model.GameDifficulty
import com.example.shared.repository.HubRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class QuizVsPhase { SETUP, PLAYING, ROUND_RESULT, FINISHED }

data class VsPlayerScore(
    val index: Int,
    val nameBn: String,
    val nameEn: String,
    val score: Int = 0,
    val correctCount: Int = 0,
    val lastDelta: Int = 0,
    val answeredThisRound: Boolean = false,
)

data class QuizVsState(
    val phase: QuizVsPhase = QuizVsPhase.SETUP,
    val category: QuizCategory = QuizCategory.BANGLADESH,
    val playerCount: Int = 2,
    val roundCount: Int = 8,
    val timerSeconds: Int = 15,
    val speedBonusEnabled: Boolean = true,
    val wrongPenalty: Int = 0, // 0, 2, or 3
    val questions: List<QuizQuestion> = emptyList(),
    val currentRoundIndex: Int = 0,
    val activePlayerIndex: Int = 0,
    val remainingSeconds: Int = 15,
    val players: List<VsPlayerScore> = emptyList(),
    val selectedOption: Int? = null,
    val statusBn: String = "",
    val statusEn: String = "",
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentRoundIndex)

    val activePlayer: VsPlayerScore?
        get() = players.getOrNull(activePlayerIndex)

    val sortedStandings: List<VsPlayerScore>
        get() = players.sortedByDescending { it.score }
}

class QuizVsViewModel(
    private val quizRepository: QuizRepository,
    private val hubRepository: HubRepository? = null,
    private val soundManager: SoundFeedbackManager? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(QuizVsState())
    val state: StateFlow<QuizVsState> = _state.asStateFlow()

    private var timerJob: Job? = null

    fun startMatch(
        category: QuizCategory,
        playerCount: Int,
        roundCount: Int,
        timerSeconds: Int,
        speedBonusEnabled: Boolean,
        wrongPenalty: Int,
    ) {
        timerJob?.cancel()
        viewModelScope.launch {
            val loaded = quizRepository.getQuestionsForCategory(
                category = category,
                limit = roundCount.coerceIn(5, 15),
                difficulty = GameDifficulty.MEDIUM,
            )
            val count = playerCount.coerceIn(2, 4)
            val players = List(count) { idx ->
                VsPlayerScore(idx, "খেলোয়াড় ${idx + 1}", "Player ${idx + 1}")
            }
            _state.value = QuizVsState(
                phase = QuizVsPhase.PLAYING,
                category = category,
                playerCount = count,
                roundCount = loaded.size,
                timerSeconds = timerSeconds,
                speedBonusEnabled = speedBonusEnabled,
                wrongPenalty = wrongPenalty,
                questions = loaded,
                currentRoundIndex = 0,
                activePlayerIndex = 0,
                remainingSeconds = timerSeconds,
                players = players,
                statusBn = "${players.first().nameBn}-এর পালা!",
                statusEn = "${players.first().nameEn}'s turn!",
            )
            startTimer()
        }
    }

    fun rematch() {
        val s = _state.value
        startMatch(s.category, s.playerCount, s.roundCount, s.timerSeconds, s.speedBonusEnabled, s.wrongPenalty)
    }

    fun backToSetup() {
        timerJob?.cancel()
        _state.value = _state.value.copy(phase = QuizVsPhase.SETUP)
    }

    fun submitAnswer(optionIndex: Int) {
        val s = _state.value
        if (s.phase != QuizVsPhase.PLAYING) return
        val q = s.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = optionIndex == q.answerIndex
        val speedBonus = if (isCorrect && s.speedBonusEnabled) (s.remainingSeconds / 3).coerceIn(0, 5) else 0
        val delta = if (isCorrect) 10 + speedBonus else -s.wrongPenalty

        if (isCorrect) soundManager?.playCorrect() else soundManager?.playWrong()
        applyPlayerTurnResult(delta, isCorrect, optionIndex)
    }

    fun nextTurnOrRound() {
        val s = _state.value
        if (s.phase != QuizVsPhase.ROUND_RESULT) return
        val nextPlayerIdx = s.activePlayerIndex + 1
        if (nextPlayerIdx < s.players.size) {
            _state.value = s.copy(
                phase = QuizVsPhase.PLAYING,
                activePlayerIndex = nextPlayerIdx,
                selectedOption = null,
                remainingSeconds = s.timerSeconds,
                statusBn = "${s.players[nextPlayerIdx].nameBn}-এর পালা!",
                statusEn = "${s.players[nextPlayerIdx].nameEn}'s turn!",
            )
            startTimer()
        } else {
            val nextRound = s.currentRoundIndex + 1
            if (nextRound >= s.questions.size) {
                soundManager?.playVictory()
                val winner = s.sortedStandings.firstOrNull()
                _state.value = s.copy(
                    phase = QuizVsPhase.FINISHED,
                    statusBn = "বিজয়ী: ${winner?.nameBn ?: "সমান"}!",
                    statusEn = "Winner: ${winner?.nameEn ?: "Tie"}!",
                )
                viewModelScope.launch {
                    hubRepository?.recordGameResult(
                        game = "QUIZ",
                        won = true,
                        scoreValue = winner?.score ?: 0,
                        summaryBn = "কুইজ VS: ${winner?.nameBn ?: "সমান"}",
                        summaryEn = "Quiz VS: ${winner?.nameEn ?: "Tie"}",
                        quizAnsweredDelta = s.questions.size,
                        quizCorrectDelta = winner?.correctCount ?: 0,
                    )
                }
            } else {
                _state.value = s.copy(
                    phase = QuizVsPhase.PLAYING,
                    currentRoundIndex = nextRound,
                    activePlayerIndex = 0,
                    selectedOption = null,
                    remainingSeconds = s.timerSeconds,
                    players = s.players.map { it.copy(answeredThisRound = false, lastDelta = 0) },
                    statusBn = "${s.players.first().nameBn}-এর পালা!",
                    statusEn = "${s.players.first().nameEn}'s turn!",
                )
                startTimer()
            }
        }
    }

    private fun applyPlayerTurnResult(delta: Int, isCorrect: Boolean, selectedIdx: Int?) {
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
        val activeNameBn = s.activePlayer?.nameBn ?: ""
        val activeNameEn = s.activePlayer?.nameEn ?: ""
        _state.value = s.copy(
            phase = QuizVsPhase.ROUND_RESULT,
            players = updated,
            selectedOption = selectedIdx,
            statusBn = if (isCorrect) "সঠিক! $activeNameBn +$delta" else "ভুল! $activeNameBn ($delta)",
            statusEn = if (isCorrect) "Correct! $activeNameEn +$delta" else "Wrong! $activeNameEn ($delta)",
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_state.value.phase == QuizVsPhase.PLAYING && _state.value.remainingSeconds > 0) {
                delay(1000L)
                if (_state.value.phase != QuizVsPhase.PLAYING) break
                val nextSec = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                _state.value = _state.value.copy(remainingSeconds = nextSec)
                if (nextSec == 0) {
                    soundManager?.playWrong()
                    applyPlayerTurnResult(-_state.value.wrongPenalty, false, null)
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
