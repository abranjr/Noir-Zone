package com.example.features.word.domain

data class WordLevel(
    val id: String,
    val levelNumber: Int,
    val word: String,
    val category: String,
    val hint: String,
)

data class WordTile(
    val tileId: Int,
    val grapheme: String,
    val isHintLocked: Boolean = false,
)

enum class WordStage {
    LEVEL_PICKER,
    PLAYING,
}

data class WordUiState(
    val stage: WordStage = WordStage.LEVEL_PICKER,
    val allLevels: List<WordLevel> = emptyList(),
    val completedIds: Set<String> = emptySet(),
    val totalPoolCount: Int = 0,
    val unlimitedSolvedCount: Int = 0,
    val unlimitedStreak: Int = 0,
    val dailyLevel: WordLevel? = null,
    val dailyCompletedToday: Boolean = false,
    val currentLevel: WordLevel? = null,
    val isDailyMode: Boolean = false,
    val isUnlimitedMode: Boolean = false,
    val targetClusters: List<String> = emptyList(),
    val placedTiles: List<WordTile?> = emptyList(),
    val bankTiles: List<WordTile> = emptyList(),
    val isSolved: Boolean = false,
    val isWrongAttempt: Boolean = false,
    val coinsRewarded: Int = 0,
    val statusNotice: String? = null,
)
