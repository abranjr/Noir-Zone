package com.example.features.word.domain

import com.example.shared.model.GameDifficulty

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
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val suggestedDifficulty: GameDifficulty? = null,
    val dailyLevel: WordLevel? = null,
    val dailyCompletedToday: Boolean = false,
    val currentLevel: WordLevel? = null,
    val isDailyMode: Boolean = false,
    val isUnlimitedMode: Boolean = false,
    val targetClusters: List<String> = emptyList(),
    val placedTiles: List<WordTile?> = emptyList(),
    val bankTiles: List<WordTile> = emptyList(),
    val placementOrder: List<Int> = emptyList(), // slot indices for Undo
    val isSolved: Boolean = false,
    val isWrongAttempt: Boolean = false,
    val coinsRewarded: Int = 0,
    val freeWordHints: Int = 0,
    val timerEnabled: Boolean = false,
    val elapsedSeconds: Int = 0,
    val hasSavedPuzzle: Boolean = false,
    val statusNotice: String? = null,
    val loadError: String? = null,
)
