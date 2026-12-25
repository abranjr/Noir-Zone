package com.example.features.carrom.domain

enum class CarromCoinType(val points: Int) {
    WHITE(1),
    BLACK(1),
    QUEEN(3),
    STRIKER(0),
}

enum class CarromMode(val bnLabel: String, val enLabel: String, val playerCount: Int) {
    VS_BOT("কম্পিউটার", "vs Computer", 2),
    LOCAL_2P("২ জন", "2 Players", 2),
    LOCAL_4P("৪ জন", "4 Players", 4),
}

enum class CarromDifficulty(val bnLabel: String, val enLabel: String) {
    EASY("সহজ", "Easy"),
    MEDIUM("মাঝারি", "Medium"),
    HARD("কঠিন", "Hard"),
}

enum class CarromPhase {
    SETUP,
    AIMING,
    MOVING,
    FINISHED,
}

data class CarromCoin(
    val id: Int,
    val type: CarromCoinType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = CarromConstants.COIN_RADIUS,
    val pocketed: Boolean = false,
)

data class CarromPlayer(
    val index: Int,
    val nameBn: String,
    val nameEn: String,
    val isBot: Boolean = false,
    /** Team 0 plays from bottom (and top in 4P) chasing WHITE; Team 1 chases BLACK. */
    val teamIndex: Int,
    val assignedType: CarromCoinType,
    val baselineY: Float,
    val score: Int = 0,
    val pocketedOwnCount: Int = 0,
)

data class CarromShotCommand(
    val strikerX: Float,
    val dirX: Float,
    val dirY: Float,
    val power: Float, // 0..1
)

data class CarromStepResult(
    val state: CarromGameState,
    val newlyPocketed: List<CarromCoin> = emptyList(),
    val collisionIntensity: Float = 0f,
    val isSettled: Boolean = false,
)

data class CarromGameState(
    val mode: CarromMode = CarromMode.VS_BOT,
    val difficulty: CarromDifficulty = CarromDifficulty.MEDIUM,
    val phase: CarromPhase = CarromPhase.SETUP,
    val players: List<CarromPlayer> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val coins: List<CarromCoin> = emptyList(),
    val striker: CarromCoin = CarromCoin(
        id = -1,
        type = CarromCoinType.STRIKER,
        x = 0.5f,
        y = CarromConstants.BOTTOM_BASELINE_Y,
        radius = CarromConstants.STRIKER_RADIUS,
    ),
    /** Team index (0 or 1) that pocketed the queen and must cover it on this turn/shot. */
    val queenPendingCoverByTeam: Int? = null,
    val queenOwnerTeam: Int? = null,
    val turnPocketedOwn: Boolean = false,
    val turnPocketedQueen: Boolean = false,
    val turnStrikerFoul: Boolean = false,
    val statusBn: String = "স্ট্রাইকার টেনে শট দিন!",
    val statusEn: String = "Pull back & release to strike!",
    val winnerTeam: Int? = null,
    val winnerLabelBn: String = "",
    val winnerLabelEn: String = "",
    val shotCount: Int = 0,
) {
    val currentPlayer: CarromPlayer
        get() = players[currentPlayerIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0))]

    val whiteRemaining: Int
        get() = coins.count { !it.pocketed && it.type == CarromCoinType.WHITE }

    val blackRemaining: Int
        get() = coins.count { !it.pocketed && it.type == CarromCoinType.BLACK }

    val queenRemaining: Boolean
        get() = coins.any { !it.pocketed && it.type == CarromCoinType.QUEEN }

    fun teamScore(team: Int): Int = players.filter { it.teamIndex == team }.sumOf { it.score }
}

object CarromConstants {
    // Normalized [0..1] inner playing square
    const val WALL_MIN = 0.0f
    const val WALL_MAX = 1.0f
    const val COIN_RADIUS = 0.030f
    const val STRIKER_RADIUS = 0.038f
    const val POCKET_RADIUS = 0.056f
    const val POCKET_CAPTURE_RADIUS = 0.050f

    const val BOTTOM_BASELINE_Y = 0.805f
    const val TOP_BASELINE_Y = 0.195f
    const val BASELINE_MIN_X = 0.21f
    const val BASELINE_MAX_X = 0.79f

    const val MAX_SHOT_SPEED = 1.85f
    const val FRICTION_PER_SECOND = 0.90f // damping factor curve
    const val RESTITUTION_COIN = 0.90f
    const val RESTITUTION_WALL = 0.78f
    const val STOP_SPEED_THRESHOLD = 0.018f

    val pockets: List<Pair<Float, Float>> = listOf(
        0.040f to 0.040f,
        0.960f to 0.040f,
        0.040f to 0.960f,
        0.960f to 0.960f,
    )
}
