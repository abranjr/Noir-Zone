package com.example.features.quiz.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.features.quiz.data.QuizRepository
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizStage
import com.example.features.quiz.domain.QuizUiState
import com.example.shared.model.GameConstants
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

class QuizViewModel(
    private val repository: QuizRepository,
    private val walletRepository: WalletRepository,
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    private var timerJob: Job? = null
    private val recentUnlimitedIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.observeBestScores().collect { scores ->
                _uiState.update { it.copy(bestScores = scores) }
            }
        }
        viewModelScope.launch {
            repository.observeBestUnlimitedStreak().collect { best ->
                _uiState.update { it.copy(bestUnlimitedStreak = best) }
            }
        }
    }

    fun startCategory(category: QuizCategory) {
        soundManager.playTap()
        viewModelScope.launch {
            val questions = repository.getQuestionsForCategory(category, QuizUiState.QUESTIONS_PER_ROUND)
            _uiState.update {
                it.copy(
                    stage = QuizStage.PLAYING,
                    selectedCategory = category,
                    isUnlimitedMode = false,
                    questions = questions,
                    currentQuestionOverride = null,
                    currentIndex = 0,
                    answeredCount = 0,
                    currentStreak = 0,
                    remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                    selectedOptionIndex = null,
                    isAnswerRevealed = false,
                    timedOut = false,
                    eliminatedOptions = emptySet(),
                    usedFiftyFifty = false,
                    correctCount = 0,
                    coinsEarned = 0,
                    statusNotice = null,
                )
            }
            startTimer()
        }
    }

    fun startUnlimited(category: QuizCategory? = null) {
        soundManager.playTap()
        recentUnlimitedIds.clear()
        viewModelScope.launch {
            val first = repository.getNextUnlimitedQuestion(category, recentUnlimitedIds)
            rememberRecent(first.id, first.question)
            _uiState.update {
                it.copy(
                    stage = QuizStage.PLAYING,
                    selectedCategory = category,
                    isUnlimitedMode = true,
                    questions = emptyList(),
                    currentQuestionOverride = first,
                    currentIndex = 0,
                    answeredCount = 0,
                    currentStreak = 0,
                    remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                    selectedOptionIndex = null,
                    isAnswerRevealed = false,
                    timedOut = false,
                    eliminatedOptions = emptySet(),
                    usedFiftyFifty = false,
                    correctCount = 0,
                    coinsEarned = 0,
                    statusNotice = null,
                )
            }
            startTimer()
        }
    }

    fun endUnlimitedAndShowSummary() {
        timerJob?.cancel()
        soundManager.playVictory()
        _uiState.update {
            it.copy(stage = QuizStage.SUMMARY, statusNotice = null)
        }
    }

    fun backToCategories() {
        timerJob?.cancel()
        soundManager.playTap()
        _uiState.update {
            it.copy(stage = QuizStage.CATEGORY_PICKER, statusNotice = null)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = QuizUiState.QUESTION_TIME_SECONDS
            _uiState.update { it.copy(remainingSeconds = remaining) }
            while (remaining > 0) {
                delay(1000L)
                remaining--
                val snapshot = _uiState.value
                if (snapshot.stage != QuizStage.PLAYING || snapshot.isAnswerRevealed) break
                _uiState.update { it.copy(remainingSeconds = remaining) }
            }
            val current = _uiState.value
            if (current.stage == QuizStage.PLAYING && !current.isAnswerRevealed) {
                soundManager.playWrong()
                _uiState.update {
                    it.copy(
                        isAnswerRevealed = true,
                        timedOut = true,
                        answeredCount = it.answeredCount + 1,
                        currentStreak = 0,
                        statusNotice = "সময় শেষ! সঠিক উত্তরটি চিহ্নিত হয়েছে।",
                    )
                }
            }
        }
    }

    fun selectOption(index: Int) {
        val current = _uiState.value
        if (current.stage != QuizStage.PLAYING || current.isAnswerRevealed) return
        if (index in current.eliminatedOptions) return
        val q = current.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = index == q.answerIndex
        if (isCorrect) soundManager.playCorrect() else soundManager.playWrong()

        val newStreak = if (isCorrect) current.currentStreak + 1 else 0
        val instantCoins = if (current.isUnlimitedMode && isCorrect) GameConstants.QUIZ_REWARD_PER_CORRECT else 0

        if (instantCoins > 0) {
            viewModelScope.launch {
                walletRepository.addCoins(instantCoins)
                repository.recordUnlimitedStreak(newStreak)
            }
        }

        _uiState.update {
            it.copy(
                selectedOptionIndex = index,
                isAnswerRevealed = true,
                answeredCount = it.answeredCount + 1,
                currentStreak = newStreak,
                bestUnlimitedStreak = maxOf(it.bestUnlimitedStreak, newStreak),
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                coinsEarned = it.coinsEarned + instantCoins,
                statusNotice = if (isCorrect) {
                    if (it.isUnlimitedMode) "সঠিক উত্তর! +১০ কয়েন" else "চমৎকার! সঠিক উত্তর!"
                } else {
                    "ভুল হয়েছে! সঠিক উত্তরটি দেখুন।"
                },
            )
        }
    }

    fun useFiftyFifty() {
        val current = _uiState.value
        if (current.stage != QuizStage.PLAYING || current.isAnswerRevealed || current.usedFiftyFifty) return
        val q = current.currentQuestion ?: return

        viewModelScope.launch {
            val paid = walletRepository.spendCoins(GameConstants.QUIZ_FIFTY_FIFTY_COST)
            if (!paid) {
                soundManager.playWrong()
                _uiState.update { it.copy(statusNotice = "পর্যাপ্ত কয়েন নেই (দরকার ২০ কয়েন)") }
                return@launch
            }
            soundManager.playHint()
            val wrongIndices = q.options.indices.filter { it != q.answerIndex }.shuffled().take(2).toSet()
            _uiState.update {
                it.copy(
                    eliminatedOptions = wrongIndices,
                    usedFiftyFifty = true,
                    statusNotice = "৫০:৫০ ব্যবহার হয়েছে — দুটি ভুল উত্তর বাদ!",
                )
            }
        }
    }

    fun nextQuestion() {
        val current = _uiState.value
        if (current.stage != QuizStage.PLAYING || !current.isAnswerRevealed) return
        soundManager.playTap()

        if (current.isUnlimitedMode) {
            viewModelScope.launch {
                val nextQ = repository.getNextUnlimitedQuestion(current.selectedCategory, recentUnlimitedIds)
                rememberRecent(nextQ.id, nextQ.question)
                _uiState.update {
                    it.copy(
                        currentIndex = it.currentIndex + 1,
                        currentQuestionOverride = nextQ,
                        remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                        selectedOptionIndex = null,
                        isAnswerRevealed = false,
                        timedOut = false,
                        eliminatedOptions = emptySet(),
                        usedFiftyFifty = false,
                        statusNotice = null,
                    )
                }
                startTimer()
            }
        } else {
            val nextIdx = current.currentIndex + 1
            if (nextIdx >= current.questions.size) {
                finishRound()
            } else {
                _uiState.update {
                    it.copy(
                        currentIndex = nextIdx,
                        remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                        selectedOptionIndex = null,
                        isAnswerRevealed = false,
                        timedOut = false,
                        eliminatedOptions = emptySet(),
                        usedFiftyFifty = false,
                        statusNotice = null,
                    )
                }
                startTimer()
            }
        }
    }

    private fun finishRound() {
        timerJob?.cancel()
        val current = _uiState.value
        val category = current.selectedCategory ?: return
        val baseCoins = current.correctCount * GameConstants.QUIZ_REWARD_PER_CORRECT
        val bonus = if (current.correctCount == current.questions.size && current.questions.isNotEmpty()) {
            GameConstants.QUIZ_PERFECT_BONUS
        } else {
            0
        }
        val totalReward = baseCoins + bonus

        viewModelScope.launch {
            repository.recordScore(category, current.correctCount)
            if (totalReward > 0) {
                walletRepository.addCoins(totalReward)
            }
            if (current.correctCount >= 6) {
                walletRepository.incrementGamesWon()
                soundManager.playVictory()
            } else {
                soundManager.playCorrect()
            }
            _uiState.update {
                it.copy(
                    stage = QuizStage.SUMMARY,
                    coinsEarned = totalReward,
                    statusNotice = null,
                )
            }
        }
    }

    private fun rememberRecent(id: String, questionText: String) {
        recentUnlimitedIds.add(id)
        recentUnlimitedIds.add(questionText)
        if (recentUnlimitedIds.size > 160) {
            val iter = recentUnlimitedIds.iterator()
            repeat(40) {
                if (iter.hasNext()) {
                    iter.next()
                    iter.remove()
                }
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
