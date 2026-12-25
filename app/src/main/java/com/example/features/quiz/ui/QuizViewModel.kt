package com.example.features.quiz.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.util.BanglaUtils
import com.example.features.quiz.data.QuizRepository
import com.example.features.quiz.data.SavedQuizRound
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizLevelDef
import com.example.features.quiz.domain.QuizLevels
import com.example.features.quiz.domain.QuizStage
import com.example.features.quiz.domain.QuizUiState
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

class QuizViewModel(
    private val repository: QuizRepository,
    private val walletRepository: WalletRepository,
    private val hubRepository: HubRepository,
    private val settingsRepository: SettingsRepository,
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
        viewModelScope.launch {
            repository.observeCompletedLevels().collect { lvls ->
                _uiState.update { it.copy(completedLevels = lvls) }
            }
        }
        viewModelScope.launch {
            repository.observeHasSavedRound().collect { saved ->
                _uiState.update { it.copy(hasSavedRound = saved) }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { prefs ->
                _uiState.update {
                    it.copy(
                        timerEnabled = prefs.quizTimerEnabled,
                        configuredQuestionCount = prefs.quizQuestionCount.coerceIn(5, 15),
                    )
                }
            }
        }
        viewModelScope.launch {
            hubRepository.snapshot.collect { snap ->
                _uiState.update { it.copy(freeQuizHints = snap.freeQuizHints) }
            }
        }
    }

    fun setDifficulty(difficulty: GameDifficulty) {
        soundManager.playTap()
        _uiState.update { it.copy(difficulty = difficulty, suggestedDifficulty = null) }
    }

    fun dismissSuggestion() {
        _uiState.update { it.copy(suggestedDifficulty = null) }
    }

    fun startCategory(category: QuizCategory) {
        soundManager.playTap()
        val state = _uiState.value
        val limit = state.configuredQuestionCount
        val diff = state.difficulty
        viewModelScope.launch {
            runCatching {
                repository.getQuestionsForCategory(category, limit, diff)
            }.onSuccess { questions ->
                val round = SavedQuizRound(category, diff, null, questions, 0, 0, 0)
                repository.saveRound(round)
                _uiState.update {
                    it.copy(
                        stage = QuizStage.PLAYING,
                        selectedCategory = category,
                        activeLevelNumber = null,
                        levelPassed = false,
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
                        usedClueHint = false,
                        clueText = null,
                        correctCount = 0,
                        coinsEarned = 0,
                        statusNotice = null,
                        loadError = null,
                    )
                }
                startTimerIfEnabled()
            }.onFailure {
                _uiState.update { it.copy(loadError = "প্রশ্ন লোড করতে সমস্যা হয়েছে। আবার চেষ্টা করুন।") }
            }
        }
    }

    fun startLevel(level: QuizLevelDef) {
        soundManager.playTap()
        viewModelScope.launch {
            runCatching {
                repository.getQuestionsForCategory(level.category, level.questionCount, level.difficulty)
            }.onSuccess { questions ->
                val round = SavedQuizRound(level.category, level.difficulty, level.levelNumber, questions, 0, 0, 0)
                repository.saveRound(round)
                _uiState.update {
                    it.copy(
                        stage = QuizStage.PLAYING,
                        selectedCategory = level.category,
                        difficulty = level.difficulty,
                        activeLevelNumber = level.levelNumber,
                        levelPassed = false,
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
                        usedClueHint = false,
                        clueText = null,
                        correctCount = 0,
                        coinsEarned = 0,
                        statusNotice = null,
                        loadError = null,
                    )
                }
                startTimerIfEnabled()
            }.onFailure {
                _uiState.update { it.copy(loadError = "লেভেল লোড করতে সমস্যা হয়েছে।") }
            }
        }
    }

    fun resumeSavedRound() {
        soundManager.playTap()
        viewModelScope.launch {
            val saved = repository.loadSavedRound() ?: return@launch
            _uiState.update {
                it.copy(
                    stage = QuizStage.PLAYING,
                    selectedCategory = saved.category,
                    difficulty = saved.difficulty,
                    activeLevelNumber = saved.levelNumber,
                    levelPassed = false,
                    isUnlimitedMode = false,
                    questions = saved.questions,
                    currentQuestionOverride = null,
                    currentIndex = saved.currentIndex.coerceIn(0, (saved.questions.size - 1).coerceAtLeast(0)),
                    answeredCount = saved.answeredCount,
                    correctCount = saved.correctCount,
                    remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                    selectedOptionIndex = null,
                    isAnswerRevealed = false,
                    timedOut = false,
                    eliminatedOptions = emptySet(),
                    usedFiftyFifty = false,
                    usedClueHint = false,
                    clueText = null,
                    statusNotice = null,
                    loadError = null,
                )
            }
            startTimerIfEnabled()
        }
    }

    fun startUnlimited(category: QuizCategory? = null) {
        soundManager.playTap()
        recentUnlimitedIds.clear()
        val diff = _uiState.value.difficulty
        viewModelScope.launch {
            runCatching {
                repository.getNextUnlimitedQuestion(category, recentUnlimitedIds, diff)
            }.onSuccess { first ->
                rememberRecent(first.id, first.question)
                _uiState.update {
                    it.copy(
                        stage = QuizStage.PLAYING,
                        selectedCategory = category,
                        activeLevelNumber = null,
                        levelPassed = false,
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
                        usedClueHint = false,
                        clueText = null,
                        correctCount = 0,
                        coinsEarned = 0,
                        statusNotice = null,
                        loadError = null,
                    )
                }
                startTimerIfEnabled()
            }.onFailure {
                _uiState.update { it.copy(loadError = "প্রশ্ন তৈরি করতে সমস্যা হয়েছে।") }
            }
        }
    }

    fun endUnlimitedAndShowSummary() {
        timerJob?.cancel()
        val snap = _uiState.value
        soundManager.playVictory()
        val suggestion = computeSuggestedDifficulty(snap.difficulty, snap.correctCount, snap.answeredCount)
        viewModelScope.launch {
            if (snap.answeredCount > 0) {
                hubRepository.recordGameResult(
                    game = "QUIZ",
                    won = snap.correctCount * 2 >= snap.answeredCount,
                    scoreValue = snap.correctCount,
                    summaryBn = "আনলিমিটেড কুইজ (${BanglaUtils.toBanglaDigits(snap.correctCount)}/${BanglaUtils.toBanglaDigits(snap.answeredCount)})",
                    summaryEn = "Unlimited Quiz (${snap.correctCount}/${snap.answeredCount})",
                    quizAnsweredDelta = snap.answeredCount,
                    quizCorrectDelta = snap.correctCount,
                )
            }
        }
        _uiState.update {
            it.copy(stage = QuizStage.SUMMARY, suggestedDifficulty = suggestion, statusNotice = null)
        }
    }

    fun backToCategories() {
        timerJob?.cancel()
        soundManager.playTap()
        _uiState.update {
            it.copy(stage = QuizStage.CATEGORY_PICKER, statusNotice = null, clueText = null)
        }
    }

    private fun startTimerIfEnabled() {
        timerJob?.cancel()
        if (!_uiState.value.timerEnabled) {
            _uiState.update { it.copy(remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS) }
            return
        }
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
        val instantCoins = if (current.isUnlimitedMode && isCorrect) current.difficulty.quizCoinsPerCorrect else 0

        if (instantCoins > 0) {
            viewModelScope.launch {
                hubRepository.earnCoins(
                    amount = instantCoins,
                    sourceBn = "আনলিমিটেড কুইজ সঠিক উত্তর",
                    sourceEn = "Unlimited Quiz Correct",
                )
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
                    if (it.isUnlimitedMode) "সঠিক উত্তর! +${BanglaUtils.toBanglaDigits(instantCoins)} কয়েন" else "চমৎকার! সঠিক উত্তর!"
                } else {
                    "ভুল হয়েছে! সঠিক উত্তরটি দেখুন।"
                },
            )
        }
    }

    fun useFiftyFiftyConfirmed() {
        val current = _uiState.value
        if (current.stage != QuizStage.PLAYING || current.isAnswerRevealed || current.usedFiftyFifty) return
        val q = current.currentQuestion ?: return

        viewModelScope.launch {
            val usedFree = hubRepository.consumeFreeQuizHint()
            val paid = if (usedFree) {
                true
            } else {
                hubRepository.spendCoins(
                    amount = GameConstants.QUIZ_FIFTY_FIFTY_COST,
                    sourceBn = "কুইজ ৫০:৫০ হিন্ট",
                    sourceEn = "Quiz 50:50 Hint",
                )
            }
            if (!paid) {
                soundManager.playWrong()
                _uiState.update { it.copy(statusNotice = "পর্যাপ্ত কয়েন নেই (দরকার ${BanglaUtils.toBanglaDigits(GameConstants.QUIZ_FIFTY_FIFTY_COST)} কয়েন)") }
                return@launch
            }
            soundManager.playHint()
            val wrongIndices = q.options.indices.filter { it != q.answerIndex }.shuffled().take(2).toSet()
            _uiState.update {
                it.copy(
                    eliminatedOptions = wrongIndices,
                    usedFiftyFifty = true,
                    statusNotice = if (usedFree) "ফ্রি প্যাক থেকে ৫০:৫০ ব্যবহার হয়েছে!" else "৫০:৫০ ব্যবহার হয়েছে — দুটি ভুল উত্তর বাদ!",
                )
            }
        }
    }

    fun useClueHintConfirmed() {
        val current = _uiState.value
        if (current.stage != QuizStage.PLAYING || current.isAnswerRevealed || current.usedClueHint) return
        val q = current.currentQuestion ?: return

        viewModelScope.launch {
            val paid = hubRepository.spendCoins(
                amount = GameConstants.QUIZ_CLUE_COST,
                sourceBn = "কুইজ ক্লু হিন্ট",
                sourceEn = "Quiz Clue Hint",
            )
            if (!paid) {
                soundManager.playWrong()
                _uiState.update { it.copy(statusNotice = "পর্যাপ্ত কয়েন নেই (দরকার ${BanglaUtils.toBanglaDigits(GameConstants.QUIZ_CLUE_COST)} কয়েন)") }
                return@launch
            }
            soundManager.playHint()
            val correctText = q.options.getOrNull(q.answerIndex).orEmpty()
            val firstChar = correctText.firstOrNull()?.toString() ?: ""
            val fallbackClue = "ইঙ্গিত: সঠিক উত্তরটি '$firstChar' দিয়ে শুরু হয়েছে (${BanglaUtils.toBanglaDigits(correctText.length)} অক্ষর)।"
            _uiState.update {
                it.copy(
                    usedClueHint = true,
                    clueText = q.clueBn.ifBlank { fallbackClue },
                    statusNotice = "ক্লু হিন্ট সক্রিয় হয়েছে!",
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
                val nextQ = repository.getNextUnlimitedQuestion(current.selectedCategory, recentUnlimitedIds, current.difficulty)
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
                        usedClueHint = false,
                        clueText = null,
                        statusNotice = null,
                    )
                }
                startTimerIfEnabled()
            }
        } else {
            val nextIdx = current.currentIndex + 1
            if (nextIdx >= current.questions.size) {
                finishRound()
            } else {
                val cat = current.selectedCategory
                if (cat != null) {
                    viewModelScope.launch {
                        repository.saveRound(
                            SavedQuizRound(
                                category = cat,
                                difficulty = current.difficulty,
                                levelNumber = current.activeLevelNumber,
                                questions = current.questions,
                                currentIndex = nextIdx,
                                correctCount = current.correctCount,
                                answeredCount = current.answeredCount,
                            ),
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        currentIndex = nextIdx,
                        remainingSeconds = QuizUiState.QUESTION_TIME_SECONDS,
                        selectedOptionIndex = null,
                        isAnswerRevealed = false,
                        timedOut = false,
                        eliminatedOptions = emptySet(),
                        usedFiftyFifty = false,
                        usedClueHint = false,
                        clueText = null,
                        statusNotice = null,
                    )
                }
                startTimerIfEnabled()
            }
        }
    }

    private fun finishRound() {
        timerJob?.cancel()
        val current = _uiState.value
        val category = current.selectedCategory ?: return
        val levelDef = current.activeLevelNumber?.let { num -> QuizLevels.all.firstOrNull { it.levelNumber == num } }
        val baseCoins = current.correctCount * current.difficulty.quizCoinsPerCorrect
        val bonus = if (current.correctCount == current.questions.size && current.questions.isNotEmpty()) {
            GameConstants.QUIZ_PERFECT_BONUS
        } else {
            0
        }
        val passedLevel = levelDef != null && current.correctCount >= levelDef.requiredCorrect
        val levelBonus = if (passedLevel) levelDef.coinReward else 0
        val totalReward = baseCoins + bonus + levelBonus
        val won = if (levelDef != null) passedLevel else current.correctCount * 2 >= current.questions.size
        val suggestion = computeSuggestedDifficulty(current.difficulty, current.correctCount, current.questions.size)

        viewModelScope.launch {
            repository.clearSavedRound()
            repository.recordScore(category, current.correctCount)
            var unlockedNewLevel = false
            if (passedLevel && levelDef != null) {
                unlockedNewLevel = levelDef.levelNumber !in current.completedLevels
                repository.markLevelCompleted(levelDef.levelNumber)
            }
            if (totalReward > 0) {
                hubRepository.earnCoins(
                    amount = totalReward,
                    sourceBn = if (levelDef != null) "কুইজ লেভেল ${BanglaUtils.toBanglaDigits(levelDef.levelNumber)}" else "কুইজ রাউন্ড (${category.title})",
                    sourceEn = if (levelDef != null) "Quiz Level ${levelDef.levelNumber}" else "Quiz Round (${category.englishTitle})",
                )
            }
            if (won) {
                walletRepository.incrementGamesWon()
                soundManager.playVictory()
            } else {
                soundManager.playCorrect()
            }
            hubRepository.recordGameResult(
                game = "QUIZ",
                won = won,
                scoreValue = current.correctCount,
                summaryBn = if (levelDef != null) "কুইজ লেভেল ${BanglaUtils.toBanglaDigits(levelDef.levelNumber)}: ${BanglaUtils.toBanglaDigits(current.correctCount)}/${BanglaUtils.toBanglaDigits(current.questions.size)}"
                else "${category.title} (${BanglaUtils.toBanglaDigits(current.correctCount)}/${BanglaUtils.toBanglaDigits(current.questions.size)})",
                summaryEn = if (levelDef != null) "Quiz Lv.${levelDef.levelNumber}: ${current.correctCount}/${current.questions.size}"
                else "${category.englishTitle} (${current.correctCount}/${current.questions.size})",
                quizAnsweredDelta = current.questions.size,
                quizCorrectDelta = current.correctCount,
                levelsDelta = if (unlockedNewLevel) 1 else 0,
            )
            _uiState.update {
                it.copy(
                    stage = QuizStage.SUMMARY,
                    levelPassed = passedLevel,
                    coinsEarned = totalReward,
                    suggestedDifficulty = suggestion,
                    statusNotice = null,
                )
            }
        }
    }

    private fun computeSuggestedDifficulty(
        current: GameDifficulty,
        correct: Int,
        total: Int,
    ): GameDifficulty? {
        if (total < 4) return null
        val ratio = correct.toFloat() / total.toFloat()
        return when {
            ratio >= 0.8f && current == GameDifficulty.EASY -> GameDifficulty.MEDIUM
            ratio >= 0.8f && current == GameDifficulty.MEDIUM -> GameDifficulty.HARD
            ratio < 0.4f && current == GameDifficulty.HARD -> GameDifficulty.MEDIUM
            ratio < 0.4f && current == GameDifficulty.MEDIUM -> GameDifficulty.EASY
            else -> null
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
