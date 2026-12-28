package com.example.nz.games.carrom

import com.example.nz.core.Difficulty
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class DiscType { WHITE, BLACK, QUEEN, STRIKER }

data class CarromDisc(
    val id: String,
    val type: DiscType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val radius: Float = 24f,
    val pocketed: Boolean = false,
)

enum class CarromPhase { AIMING, MOVING, FINISHED }

data class CarromState(
    val discs: List<CarromDisc>,
    val strikerX: Float = 500f,
    val currentPlayer: Int = 0, // 0 = bottom (White/Human), 1 = top (Black/AI or P2)
    val scores: List<Int> = listOf(0, 0),
    val fouls: List<Int> = listOf(0, 0),
    val queenOwner: Int? = null,
    val queenPendingCover: Int? = null,
    val phase: CarromPhase = CarromPhase.AIMING,
    val winnerPlayer: Int? = null,
    val level: Int = 1,
    val difficulty: Difficulty = Difficulty.EASY,
    val vsAi: Boolean = true,
    val turnsTaken: Int = 0,
    val pocketedWhiteThisTurn: Boolean = false,
    val pocketedBlackThisTurn: Boolean = false,
    val pocketedQueenThisTurn: Boolean = false,
    val fouledThisTurn: Boolean = false,
    val statusEn: String = "Slide & drag striker to shoot",
    val statusBn: String = "স্ট্রাইকার টেনে লক্ষ্য করুন",
)

object CarromEngine {
    const val BOARD = 1000f
    const val WALL_MARGIN = 48f
    const val POCKET_RADIUS = 50f
    const val STRIKER_RADIUS = 31f
    const val COIN_RADIUS = 23f
    const val BASE_Y_P0 = 835f
    const val BASE_Y_P1 = 165f
    const val MIN_STRIKER_X = 195f
    const val MAX_STRIKER_X = 805f

    val pockets: List<Pair<Float, Float>> = listOf(
        WALL_MARGIN + 22f to WALL_MARGIN + 22f,
        BOARD - WALL_MARGIN - 22f to WALL_MARGIN + 22f,
        WALL_MARGIN + 22f to BOARD - WALL_MARGIN - 22f,
        BOARD - WALL_MARGIN - 22f to BOARD - WALL_MARGIN - 22f,
    )

    fun createGame(
        level: Int = 1,
        vsAi: Boolean = true,
        difficulty: Difficulty = Difficulty.EASY,
    ): CarromState {
        val cx = BOARD / 2f
        val cy = BOARD / 2f
        val discs = mutableListOf<CarromDisc>()
        discs.add(CarromDisc("q", DiscType.QUEEN, cx, cy, radius = COIN_RADIUS))

        // Scale coin ring cleanly by level (3..6 each on higher levels)
        val perSide = when {
            level <= 2 -> 3
            level <= 5 -> 4
            level <= 8 -> 5
            else -> 6
        }
        val ringR = COIN_RADIUS * 2.25f
        for (i in 0 until perSide * 2) {
            val ang = Math.toRadians((i * 360.0 / (perSide * 2)))
            val type = if (i % 2 == 0) DiscType.WHITE else DiscType.BLACK
            discs.add(
                CarromDisc(
                    id = "${type.name.lowercase()}_$i",
                    type = type,
                    x = cx + (ringR * cos(ang)).toFloat(),
                    y = cy + (ringR * sin(ang)).toFloat(),
                    radius = COIN_RADIUS,
                ),
            )
        }
        discs.add(CarromDisc("striker", DiscType.STRIKER, cx, BASE_Y_P0, radius = STRIKER_RADIUS))
        return CarromState(
            discs = discs,
            strikerX = cx,
            level = level,
            difficulty = difficulty,
            vsAi = vsAi,
            statusEn = "Slide striker & pull back to shoot",
            statusBn = "স্ট্রাইকার বসিয়ে পিছনে টেনে শট নিন",
        )
    }

    fun moveStrikerX(state: CarromState, rawX: Float): CarromState {
        if (state.phase != CarromPhase.AIMING) return state
        val x = rawX.coerceIn(MIN_STRIKER_X, MAX_STRIKER_X)
        val y = if (state.currentPlayer == 0) BASE_Y_P0 else BASE_Y_P1
        val next = state.discs.map {
            if (it.type == DiscType.STRIKER) it.copy(x = x, y = y, vx = 0f, vy = 0f, pocketed = false) else it
        }
        return state.copy(strikerX = x, discs = next)
    }

    fun shootStriker(state: CarromState, velX: Float, velY: Float): CarromState {
        if (state.phase != CarromPhase.AIMING) return state
        val mag = hypot(velX, velY).coerceAtMost(1350f)
        if (mag < 120f) return state
        val scale = mag / hypot(velX, velY)
        val sx = velX * scale
        val sy = velY * scale
        val next = state.discs.map {
            if (it.type == DiscType.STRIKER) it.copy(vx = sx, vy = sy, pocketed = false) else it
        }
        return state.copy(
            discs = next,
            phase = CarromPhase.MOVING,
            turnsTaken = state.turnsTaken + 1,
            pocketedWhiteThisTurn = false,
            pocketedBlackThisTurn = false,
            pocketedQueenThisTurn = false,
            fouledThisTurn = false,
            statusEn = "Shot in play...",
            statusBn = "শট চলছে...",
        )
    }

    /**
     * Advances 2D elastic physics by [dt] seconds and returns updated state + whether collisions occurred.
     */
    fun stepPhysics(state: CarromState, dt: Float): Pair<CarromState, Boolean> {
        if (state.phase != CarromPhase.MOVING) return state to false
        val clampedDt = dt.coerceIn(0.002f, 0.032f)
        val discs = state.discs.map { it.copy() }.toMutableList()
        var collided = false

        val minWall = WALL_MARGIN
        val maxWall = BOARD - WALL_MARGIN

        // Integrate & wall bounce with realistic cushion restitution
        val damping = Math.pow(0.24, clampedDt.toDouble()).toFloat()
        for (i in discs.indices) {
            val d = discs[i]
            if (d.pocketed) continue
            var nx = d.x + d.vx * clampedDt
            var ny = d.y + d.vy * clampedDt
            var nvx = d.vx * damping
            var nvy = d.vy * damping

            if (nx - d.radius < minWall) {
                nx = minWall + d.radius
                nvx = -nvx * 0.80f
                collided = true
            } else if (nx + d.radius > maxWall) {
                nx = maxWall - d.radius
                nvx = -nvx * 0.80f
                collided = true
            }
            if (ny - d.radius < minWall) {
                ny = minWall + d.radius
                nvy = -nvy * 0.80f
                collided = true
            } else if (ny + d.radius > maxWall) {
                ny = maxWall - d.radius
                nvy = -nvy * 0.80f
                collided = true
            }

            if (hypot(nvx, nvy) < 16f) {
                nvx = 0f
                nvy = 0f
            }
            discs[i] = d.copy(x = nx, y = ny, vx = nvx, vy = nvy)
        }

        // Pairwise elastic collisions
        for (i in 0 until discs.size) {
            val a = discs[i]
            if (a.pocketed) continue
            for (j in i + 1 until discs.size) {
                val b = discs[j]
                if (b.pocketed) continue
                val dx = b.x - a.x
                val dy = b.y - a.y
                val dist = hypot(dx, dy)
                val minDist = a.radius + b.radius
                if (dist > 0.001f && dist < minDist) {
                    val nx = dx / dist
                    val ny = dy / dist
                    val overlap = (minDist - dist) * 0.5f
                    val ma = if (a.type == DiscType.STRIKER) 1.55f else 1.0f
                    val mb = if (b.type == DiscType.STRIKER) 1.55f else 1.0f

                    val rvx = b.vx - a.vx
                    val rvy = b.vy - a.vy
                    val relNormal = rvx * nx + rvy * ny
                    val impulse = if (relNormal < 0f) -(1f + 0.86f) * relNormal / (1f / ma + 1f / mb) else 0f

                    discs[i] = a.copy(
                        x = a.x - nx * overlap,
                        y = a.y - ny * overlap,
                        vx = a.vx - (impulse / ma) * nx,
                        vy = a.vy - (impulse / ma) * ny,
                    )
                    discs[j] = b.copy(
                        x = b.x + nx * overlap,
                        y = b.y + ny * overlap,
                        vx = b.vx + (impulse / mb) * nx,
                        vy = b.vy + (impulse / mb) * ny,
                    )
                    collided = true
                }
            }
        }

        // Pocket detection
        var pWhite = state.pocketedWhiteThisTurn
        var pBlack = state.pocketedBlackThisTurn
        var pQueen = state.pocketedQueenThisTurn
        var foul = state.fouledThisTurn

        for (i in discs.indices) {
            val d = discs[i]
            if (d.pocketed) continue
            val inPocket = pockets.any { (px, py) -> hypot(d.x - px, d.y - py) < POCKET_RADIUS * 0.92f }
            if (inPocket) {
                discs[i] = d.copy(pocketed = true, vx = 0f, vy = 0f)
                collided = true
                when (d.type) {
                    DiscType.WHITE -> pWhite = true
                    DiscType.BLACK -> pBlack = true
                    DiscType.QUEEN -> pQueen = true
                    DiscType.STRIKER -> foul = true
                }
            }
        }

        val stillMoving = discs.any { !it.pocketed && (it.vx != 0f || it.vy != 0f) }
        val intermediate = state.copy(
            discs = discs,
            pocketedWhiteThisTurn = pWhite,
            pocketedBlackThisTurn = pBlack,
            pocketedQueenThisTurn = pQueen,
            fouledThisTurn = foul,
        )
        return (if (stillMoving) intermediate else resolveTurnEnd(intermediate)) to collided
    }

    private fun resolveTurnEnd(state: CarromState): CarromState {
        val scores = state.scores.toMutableList()
        val fouls = state.fouls.toMutableList()
        val cur = state.currentPlayer
        var queenOwner = state.queenOwner
        var pendingCover = state.queenPendingCover
        val discs = state.discs.toMutableList()

        // Award pocketed points
        if (state.pocketedWhiteThisTurn) scores[0] += 10
        if (state.pocketedBlackThisTurn) scores[1] += 10

        var ownPocketed = (cur == 0 && state.pocketedWhiteThisTurn) || (cur == 1 && state.pocketedBlackThisTurn)

        if (state.pocketedQueenThisTurn) {
            if (ownPocketed) {
                queenOwner = cur
                pendingCover = null
                scores[cur] += 25
            } else {
                pendingCover = cur
                ownPocketed = true // gets cover attempt
            }
        } else if (pendingCover == cur) {
            if (ownPocketed) {
                queenOwner = cur
                pendingCover = null
                scores[cur] += 25
            } else {
                // Failed to cover queen: return queen to center
                pendingCover = null
                val qi = discs.indexOfFirst { it.type == DiscType.QUEEN }
                if (qi >= 0) discs[qi] = discs[qi].copy(x = BOARD / 2f, y = BOARD / 2f, vx = 0f, vy = 0f, pocketed = false)
            }
        }

        if (state.fouledThisTurn) {
            fouls[cur] += 1
            scores[cur] = (scores[cur] - 5).coerceAtLeast(0)
            ownPocketed = false
        }

        // Check match completion: all white or all black coins cleared
        val whiteLeft = discs.count { it.type == DiscType.WHITE && !it.pocketed }
        val blackLeft = discs.count { it.type == DiscType.BLACK && !it.pocketed }
        if (whiteLeft == 0 || blackLeft == 0) {
            val winner = when {
                scores[0] > scores[1] -> 0
                scores[1] > scores[0] -> 1
                whiteLeft == 0 -> 0
                else -> 1
            }
            return state.copy(
                discs = discs,
                scores = scores,
                fouls = fouls,
                queenOwner = queenOwner,
                queenPendingCover = pendingCover,
                phase = CarromPhase.FINISHED,
                winnerPlayer = winner,
                statusEn = if (winner == 0) "Victory! Board cleared" else "Match finished",
                statusBn = if (winner == 0) "বিজয়! বোর্ড পরিষ্কার" else "ম্যাচ শেষ",
            )
        }

        val nextPlayer = if (ownPocketed) cur else 1 - cur
        val baseY = if (nextPlayer == 0) BASE_Y_P0 else BASE_Y_P1
        val strikerIdx = discs.indexOfFirst { it.type == DiscType.STRIKER }
        if (strikerIdx >= 0) {
            discs[strikerIdx] = discs[strikerIdx].copy(x = BOARD / 2f, y = baseY, vx = 0f, vy = 0f, pocketed = false)
        }

        val msgEn = when {
            state.fouledThisTurn -> "Foul! -5 pts → P${nextPlayer + 1}'s turn"
            state.pocketedQueenThisTurn && pendingCover != null -> "Queen! Cover it on this turn"
            ownPocketed -> "Great pocket! Shoot again"
            else -> "Player ${nextPlayer + 1}'s turn"
        }
        val msgBn = when {
            state.fouledThisTurn -> "ফাউল! -৫ → খেলোয়াড় ${nextPlayer + 1}-এর পালা"
            state.pocketedQueenThisTurn && pendingCover != null -> "রানী পড়েছে! কভার করুন"
            ownPocketed -> "দারুণ শট! আবার খেলুন"
            else -> "খেলোয়াড় ${nextPlayer + 1}-এর পালা"
        }

        return state.copy(
            discs = discs,
            strikerX = BOARD / 2f,
            currentPlayer = nextPlayer,
            scores = scores,
            fouls = fouls,
            queenOwner = queenOwner,
            queenPendingCover = pendingCover,
            phase = CarromPhase.AIMING,
            statusEn = msgEn,
            statusBn = msgBn,
        )
    }

    /**
     * AI computes a realistic striker placement & velocity toward a black coin or queen.
     */
    fun computeAiShot(state: CarromState): Pair<Float, Pair<Float, Float>> {
        val target = state.discs.firstOrNull { !it.pocketed && it.type == DiscType.BLACK }
            ?: state.discs.firstOrNull { !it.pocketed && it.type == DiscType.QUEEN }
            ?: return 500f to (0f to 850f)

        val sx = (target.x + Random.nextFloat() * 60f - 30f).coerceIn(MIN_STRIKER_X, MAX_STRIKER_X)
        val dx = target.x - sx
        val dy = target.y - BASE_Y_P1
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val jitter = when (state.difficulty) {
            Difficulty.EASY -> Random.nextFloat() * 0.24f - 0.12f
            Difficulty.MEDIUM -> Random.nextFloat() * 0.11f - 0.055f
            Difficulty.HARD -> Random.nextFloat() * 0.04f - 0.02f
        }
        val angle = kotlin.math.atan2(dy, dx) + jitter
        val power = when (state.difficulty) {
            Difficulty.EASY -> 820f + Random.nextFloat() * 200f
            Difficulty.MEDIUM -> 960f + Random.nextFloat() * 180f
            Difficulty.HARD -> 1080f + Random.nextFloat() * 180f
        }
        return sx to ((cos(angle) * power).toFloat() to (sin(angle) * power).toFloat())
    }
}
