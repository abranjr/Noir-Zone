package com.example.features.quiz.domain

import com.example.shared.model.GameDifficulty

enum class QuizCategory(
    val title: String,
    val subtitle: String,
    val englishTitle: String,
    val englishSubtitle: String,
) {
    BANGLADESH("বাংলাদেশ", "দেশ, ভাষা ও সংস্কৃতি", "Bangladesh", "Heritage, language & culture"),
    GENERAL("সাধারণ জ্ঞান", "বিশ্ব ও দৈনন্দিন তথ্য", "General Knowledge", "World & everyday facts"),
    SCIENCE("বিজ্ঞান", "প্রকৃতি ও মহাবিশ্ব", "Science", "Nature & the universe"),
    SPORTS("খেলাধুলা", "ক্রিকেট, ফুটবল ও আরও", "Sports", "Cricket, football & more"),
}

data class QuizQuestion(
    val id: String,
    val category: QuizCategory,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val clueBn: String = "",
    val clueEn: String = "",
)

data class QuizLevelDef(
    val levelNumber: Int,
    val category: QuizCategory,
    val difficulty: GameDifficulty,
    val questionCount: Int,
    val requiredCorrect: Int,
    val coinReward: Int,
)

object QuizLevels {
    val all: List<QuizLevelDef> = listOf(
        QuizLevelDef(1, QuizCategory.BANGLADESH, GameDifficulty.EASY, 5, 3, 25),
        QuizLevelDef(2, QuizCategory.GENERAL, GameDifficulty.EASY, 5, 3, 30),
        QuizLevelDef(3, QuizCategory.SCIENCE, GameDifficulty.EASY, 6, 4, 35),
        QuizLevelDef(4, QuizCategory.SPORTS, GameDifficulty.EASY, 6, 4, 35),
        QuizLevelDef(5, QuizCategory.BANGLADESH, GameDifficulty.MEDIUM, 7, 5, 45),
        QuizLevelDef(6, QuizCategory.GENERAL, GameDifficulty.MEDIUM, 7, 5, 50),
        QuizLevelDef(7, QuizCategory.SCIENCE, GameDifficulty.MEDIUM, 8, 6, 60),
        QuizLevelDef(8, QuizCategory.SPORTS, GameDifficulty.MEDIUM, 8, 6, 60),
        QuizLevelDef(9, QuizCategory.BANGLADESH, GameDifficulty.HARD, 10, 7, 80),
        QuizLevelDef(10, QuizCategory.SCIENCE, GameDifficulty.HARD, 10, 8, 100),
    )
}

enum class QuizStage {
    CATEGORY_PICKER,
    PLAYING,
    SUMMARY,
}

data class QuizUiState(
    val stage: QuizStage = QuizStage.CATEGORY_PICKER,
    val selectedCategory: QuizCategory? = null,
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val suggestedDifficulty: GameDifficulty? = null,
    val activeLevelNumber: Int? = null,
    val levelPassed: Boolean = false,
    val completedLevels: Set<Int> = emptySet(),
    val isUnlimitedMode: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionOverride: QuizQuestion? = null,
    val currentIndex: Int = 0,
    val answeredCount: Int = 0,
    val currentStreak: Int = 0,
    val bestUnlimitedStreak: Int = 0,
    val remainingSeconds: Int = QUESTION_TIME_SECONDS,
    val timerEnabled: Boolean = true,
    val configuredQuestionCount: Int = QUESTIONS_PER_ROUND,
    val selectedOptionIndex: Int? = null,
    val isAnswerRevealed: Boolean = false,
    val timedOut: Boolean = false,
    val eliminatedOptions: Set<Int> = emptySet(),
    val usedFiftyFifty: Boolean = false,
    val usedClueHint: Boolean = false,
    val clueText: String? = null,
    val freeQuizHints: Int = 0,
    val correctCount: Int = 0,
    val coinsEarned: Int = 0,
    val bestScores: Map<QuizCategory, Int> = emptyMap(),
    val statusNotice: String? = null,
    val hasSavedRound: Boolean = false,
    val loadError: String? = null,
) {
    val currentQuestion: QuizQuestion?
        get() = if (isUnlimitedMode) currentQuestionOverride else questions.getOrNull(currentIndex)

    companion object {
        const val QUESTION_TIME_SECONDS = 15
        const val QUESTIONS_PER_ROUND = 10
    }
}
