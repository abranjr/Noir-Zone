package com.example.features.quiz.domain

enum class QuizCategory(
    val title: String,
    val subtitle: String,
) {
    BANGLADESH("বাংলাদেশ", "দেশ, ভাষা ও সংস্কৃতি"),
    GENERAL("সাধারণ জ্ঞান", "বিশ্ব ও দৈনন্দিন তথ্য"),
    SCIENCE("বিজ্ঞান", "প্রকৃতি ও মহাবিশ্ব"),
    SPORTS("খেলাধুলা", "ক্রিকেট, ফুটবল ও আরও"),
}

data class QuizQuestion(
    val id: String,
    val category: QuizCategory,
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
)

enum class QuizStage {
    CATEGORY_PICKER,
    PLAYING,
    SUMMARY,
}

data class QuizUiState(
    val stage: QuizStage = QuizStage.CATEGORY_PICKER,
    val selectedCategory: QuizCategory? = null,
    val isUnlimitedMode: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionOverride: QuizQuestion? = null,
    val currentIndex: Int = 0,
    val answeredCount: Int = 0,
    val currentStreak: Int = 0,
    val bestUnlimitedStreak: Int = 0,
    val remainingSeconds: Int = QUESTION_TIME_SECONDS,
    val selectedOptionIndex: Int? = null,
    val isAnswerRevealed: Boolean = false,
    val timedOut: Boolean = false,
    val eliminatedOptions: Set<Int> = emptySet(),
    val usedFiftyFifty: Boolean = false,
    val correctCount: Int = 0,
    val coinsEarned: Int = 0,
    val bestScores: Map<QuizCategory, Int> = emptyMap(),
    val statusNotice: String? = null,
) {
    val currentQuestion: QuizQuestion?
        get() = if (isUnlimitedMode) currentQuestionOverride else questions.getOrNull(currentIndex)

    companion object {
        const val QUESTION_TIME_SECONDS = 15
        const val QUESTIONS_PER_ROUND = 10
    }
}
