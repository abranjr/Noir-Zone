package com.example.features.ludo.domain

enum class LudoColor(
    val displayName: String,
    val englishName: String,
    val startIndex: Int,
) {
    RED("লাল", "Red", 0),
    GREEN("সবুজ", "Green", 13),
    YELLOW("হলুদ", "Yellow", 26),
    BLUE("নীল", "Blue", 39),
}

enum class PlayerKind {
    HUMAN,
    BOT,
}

enum class BotDifficulty(val label: String, val englishLabel: String) {
    EASY("সহজ", "Easy"),
    MEDIUM("মাঝারি", "Medium"),
    HARD("কঠিন", "Hard"),
}

enum class LudoMode(val label: String, val englishLabel: String) {
    VS_BOT("কম্পিউটারের সাথে", "Vs Computer"),
    PASS_AND_PLAY("পাস-অ্যান্ড-প্লে", "Pass & Play"),
}

data class ShortLudoLevel(
    val levelNumber: Int,
    val titleBn: String,
    val titleEn: String,
    val objectiveBn: String,
    val objectiveEn: String,
    val playerCount: Int,
    val tokensPerPlayer: Int,
    val botDifficulty: BotDifficulty,
    val coinReward: Int,
    val targetFinishes: Int,
)

object ShortLudoLevels {
    val all: List<ShortLudoLevel> = listOf(
        ShortLudoLevel(1, "প্রথম যাত্রা", "First Journey", "১টি গুটি আগে ঘরে তুলুন (সহজ বট)", "Finish 1 token first (Easy bot)", 2, 2, BotDifficulty.EASY, 30, 1),
        ShortLudoLevel(2, "দ্রুত দৌড়", "Quick Sprint", "২টি গুটি ঘরে তুলুন (সহজ বট)", "Finish 2 tokens (Easy bot)", 2, 2, BotDifficulty.EASY, 40, 2),
        ShortLudoLevel(3, "মাঠের চ্যালেঞ্জ", "Courtyard Duel", "২টি গুটি ঘরে তুলুন (মাঝারি বট)", "Finish 2 tokens (Medium bot)", 2, 2, BotDifficulty.MEDIUM, 55, 2),
        ShortLudoLevel(4, "ত্রিমুখী লড়াই", "Triple Clash", "৩ জনের খেলায় জয়ী হন (মাঝারি বট)", "Win a 3-player match (Medium bots)", 3, 2, BotDifficulty.MEDIUM, 70, 2),
        ShortLudoLevel(5, "চতুর্মুখী উৎসব", "Village Fest", "৪ জনের খেলায় জয়ী হন (মাঝারি বট)", "Win a 4-player match (Medium bots)", 4, 2, BotDifficulty.MEDIUM, 90, 2),
        ShortLudoLevel(6, "সেরা চ্যাম্পিয়ন", "Grand Champion", "৪ জনের খেলায় কঠিন বটকে হারান", "Beat Hard bots in a 4-player match", 4, 2, BotDifficulty.HARD, 120, 2),
    )
}

data class LudoConfig(
    val mode: LudoMode = LudoMode.VS_BOT,
    val playerCount: Int = 4,
    val quickMode: Boolean = false,
    val botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val shortLevelNumber: Int? = null,
    val targetFinishesOverride: Int? = null,
) {
    val tokensPerPlayer: Int get() = if (quickMode || shortLevelNumber != null) 2 else 4
    val isShortLevel: Boolean get() = shortLevelNumber != null
}

/**
 * steps: -1 = in base yard, 0..50 = main shared track, 51..55 = home stretch, 56 = finished home!
 */
data class LudoToken(
    val id: Int,
    val color: LudoColor,
    val steps: Int = BASE_STEP,
) {
    val isInBase: Boolean get() = steps == BASE_STEP
    val isFinished: Boolean get() = steps == FINISH_STEP
    val isOnMainTrack: Boolean get() = steps in 0..MAIN_TRACK_END_STEP
    val isOnHomeStretch: Boolean get() = steps in HOME_STRETCH_START_STEP until FINISH_STEP

    fun globalTrackIndex(): Int? {
        if (!isOnMainTrack) return null
        return (color.startIndex + steps) % LudoBoardGeometry.TRACK_LENGTH
    }

    companion object {
        const val BASE_STEP = -1
        const val MAIN_TRACK_END_STEP = 50
        const val HOME_STRETCH_START_STEP = 51
        const val FINISH_STEP = 56
    }
}

data class LudoPlayer(
    val color: LudoColor,
    val name: String,
    val kind: PlayerKind,
    val tokens: List<LudoToken>,
    val finishRank: Int? = null,
) {
    val hasWon: Boolean get() = tokens.all { it.isFinished }
    val finishedCount: Int get() = tokens.count { it.isFinished }
    val baseCount: Int get() = tokens.count { it.isInBase }
}

enum class TurnPhase {
    WAITING_FOR_ROLL,
    WAITING_FOR_MOVE,
    GAME_OVER,
}

enum class LudoEventType {
    NONE,
    NEED_SIX,
    EXTRA_TURN_SIX,
    COMPULSORY_ENTRY,
    TRIPLE_SIX_CANCELLED,
    LEFT_BASE,
    MOVED,
    CAPTURED,
    REACHED_HOME,
    PLAYER_FINISHED,
    NO_LEGAL_MOVE,
    GAME_WON,
}

data class LudoEvent(
    val type: LudoEventType = LudoEventType.NONE,
    val message: String = "",
    val actor: LudoColor? = null,
    val capturedColor: LudoColor? = null,
    val capturedGlobalIndex: Int? = null,
    val movedGlobalIndex: Int? = null,
    val nonce: Long = 0L,
)

data class LudoGameState(
    val config: LudoConfig,
    val players: List<LudoPlayer>,
    val currentPlayerIndex: Int = 0,
    val diceValue: Int? = null,
    val consecutiveSixes: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val legalTokenIds: List<Int> = emptyList(),
    val compulsoryEntryRequired: Boolean = false,
    val winnerOrder: List<LudoColor> = emptyList(),
    val lastEvent: LudoEvent = LudoEvent(),
    val turnNumber: Int = 1,
    val rewardClaimed: Boolean = false,
) {
    val currentPlayer: LudoPlayer get() = players[currentPlayerIndex]
    val isGameOver: Boolean get() = phase == TurnPhase.GAME_OVER
}

data class GridPos(val row: Int, val col: Int)

/**
 * Exact 15x15 classic Ludo board geometry with 52 main track squares,
 * 8 safe squares (4 start + 4 star), 5-square home stretches, and 4 base yards.
 */
object LudoBoardGeometry {
    const val BOARD_SIZE = 15
    const val TRACK_LENGTH = 52

    val starSafeIndices: Set<Int> = setOf(8, 21, 34, 47)
    val startSafeIndices: Set<Int> = setOf(0, 13, 26, 39)
    val safeIndices: Set<Int> = starSafeIndices + startSafeIndices

    val mainTrack: List<GridPos> = listOf(
        GridPos(6, 1), GridPos(6, 2), GridPos(6, 3), GridPos(6, 4), GridPos(6, 5),
        GridPos(5, 6), GridPos(4, 6), GridPos(3, 6), GridPos(2, 6), GridPos(1, 6), GridPos(0, 6),
        GridPos(0, 7), GridPos(0, 8),
        GridPos(1, 8), GridPos(2, 8), GridPos(3, 8), GridPos(4, 8), GridPos(5, 8),
        GridPos(6, 9), GridPos(6, 10), GridPos(6, 11), GridPos(6, 12), GridPos(6, 13), GridPos(6, 14),
        GridPos(7, 14), GridPos(8, 14),
        GridPos(8, 13), GridPos(8, 12), GridPos(8, 11), GridPos(8, 10), GridPos(8, 9),
        GridPos(9, 8), GridPos(10, 8), GridPos(11, 8), GridPos(12, 8), GridPos(13, 8), GridPos(14, 8),
        GridPos(14, 7), GridPos(14, 6),
        GridPos(13, 6), GridPos(12, 6), GridPos(11, 6), GridPos(10, 6), GridPos(9, 6),
        GridPos(8, 5), GridPos(8, 4), GridPos(8, 3), GridPos(8, 2), GridPos(8, 1), GridPos(8, 0),
        GridPos(7, 0), GridPos(6, 0),
    )

    val homeStretches: Map<LudoColor, List<GridPos>> = mapOf(
        LudoColor.RED to listOf(GridPos(7, 1), GridPos(7, 2), GridPos(7, 3), GridPos(7, 4), GridPos(7, 5)),
        LudoColor.GREEN to listOf(GridPos(1, 7), GridPos(2, 7), GridPos(3, 7), GridPos(4, 7), GridPos(5, 7)),
        LudoColor.YELLOW to listOf(GridPos(7, 13), GridPos(7, 12), GridPos(7, 11), GridPos(7, 10), GridPos(7, 9)),
        LudoColor.BLUE to listOf(GridPos(13, 7), GridPos(12, 7), GridPos(11, 7), GridPos(10, 7), GridPos(9, 7)),
    )

    val basePositions: Map<LudoColor, List<GridPos>> = mapOf(
        LudoColor.RED to listOf(GridPos(1, 1), GridPos(1, 4), GridPos(4, 1), GridPos(4, 4)),
        LudoColor.GREEN to listOf(GridPos(1, 10), GridPos(1, 13), GridPos(4, 10), GridPos(4, 13)),
        LudoColor.YELLOW to listOf(GridPos(10, 10), GridPos(10, 13), GridPos(13, 10), GridPos(13, 13)),
        LudoColor.BLUE to listOf(GridPos(10, 1), GridPos(10, 4), GridPos(13, 1), GridPos(13, 4)),
    )

    val homeCenterPositions: Map<LudoColor, List<Pair<Float, Float>>> = mapOf(
        LudoColor.RED to listOf(6.6f to 7.1f, 6.6f to 7.9f, 6.35f to 7.5f, 6.95f to 7.5f),
        LudoColor.GREEN to listOf(7.1f to 6.6f, 7.9f to 6.6f, 7.5f to 6.35f, 7.5f to 6.95f),
        LudoColor.YELLOW to listOf(8.4f to 7.1f, 8.4f to 7.9f, 8.65f to 7.5f, 8.05f to 7.5f),
        LudoColor.BLUE to listOf(7.1f to 8.4f, 7.9f to 8.4f, 7.5f to 8.65f, 7.5f to 8.05f),
    )

    fun isSafeGlobalIndex(globalIndex: Int): Boolean = globalIndex in safeIndices

    fun tokenCoordinates(token: LudoToken): Pair<Float, Float> {
        return when {
            token.isInBase -> {
                val baseList = basePositions.getValue(token.color)
                val pos = baseList[token.id.coerceIn(0, baseList.lastIndex)]
                (pos.col + 0.5f) to (pos.row + 0.5f)
            }
            token.isOnMainTrack -> {
                val pos = mainTrack[token.globalTrackIndex()!!]
                (pos.col + 0.5f) to (pos.row + 0.5f)
            }
            token.isOnHomeStretch -> {
                val stretch = homeStretches.getValue(token.color)
                val idx = (token.steps - LudoToken.HOME_STRETCH_START_STEP).coerceIn(0, stretch.lastIndex)
                val pos = stretch[idx]
                (pos.col + 0.5f) to (pos.row + 0.5f)
            }
            else -> {
                val slots = homeCenterPositions.getValue(token.color)
                slots[token.id.coerceIn(0, slots.lastIndex)]
            }
        }
    }
}
