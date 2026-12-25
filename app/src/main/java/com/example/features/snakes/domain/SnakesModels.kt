package com.example.features.snakes.domain

import com.example.features.ludo.domain.LudoColor

enum class SnakesMode(val bnLabel: String, val enLabel: String) {
    VS_BOT("কম্পিউটার", "vs Bot"),
    LOCAL("পাস-অ্যান্ড-প্লে", "Pass & Play"),
}

enum class SnakesDifficulty(val bnLabel: String, val enLabel: String) {
    EASY("সহজ", "Easy"),
    MEDIUM("মাঝারি", "Medium"),
    HARD("কঠিন", "Hard"),
}

enum class SnakesPhase {
    SETUP,
    WAITING_ROLL,
    ANIMATING,
    FINISHED,
}

data class SnakesPlayer(
    val index: Int,
    val nameBn: String,
    val nameEn: String,
    val color: LudoColor,
    val position: Int = 1, // 1..100
    val isBot: Boolean = false,
)

enum class SnakesEventType { NONE, MOVED, LADDER, SNAKE, EXACT_BLOCKED, EXTRA_SIX, WIN }

data class SnakesGameState(
    val mode: SnakesMode = SnakesMode.VS_BOT,
    val difficulty: SnakesDifficulty = SnakesDifficulty.MEDIUM,
    val phase: SnakesPhase = SnakesPhase.SETUP,
    val players: List<SnakesPlayer> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val lastEvent: SnakesEventType = SnakesEventType.NONE,
    val winnerIndex: Int? = null,
    val statusBn: String = "চাল দিন!",
    val statusEn: String = "Roll the dice!",
) {
    val currentPlayer: SnakesPlayer
        get() = players[currentPlayerIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0))]
}

object SnakesBoardLayout {
    val ladders: Map<Int, Int> = mapOf(
        2 to 38,
        4 to 14,
        9 to 31,
        21 to 42,
        28 to 84,
        36 to 44,
        51 to 67,
        71 to 91,
        80 to 100,
    )

    val snakes: Map<Int, Int> = mapOf(
        16 to 6,
        47 to 26,
        49 to 11,
        54 to 34,
        62 to 19,
        64 to 60,
        87 to 24,
        92 to 68,
        95 to 75,
        98 to 78,
    )

    /** Converts square 1..100 to (row 0..9 from top, col 0..9 from left) in exact zigzag order. */
    fun cellToRowCol(cell: Int): Pair<Int, Int> {
        val clamped = cell.coerceIn(1, 100) - 1
        val rowFromBottom = clamped / 10
        val indexInRow = clamped % 10
        val col = if (rowFromBottom % 2 == 0) indexInRow else 9 - indexInRow
        val rowFromTop = 9 - rowFromBottom
        return rowFromTop to col
    }
}
