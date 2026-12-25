package com.example.features.carrom.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin deterministic 2D rigid-body Carrom physics & rules engine.
 * Sub-stepped collision solver prevents tunneling at high striker velocities.
 */
object CarromPhysicsEngine {

    fun createNewMatch(
        mode: CarromMode,
        difficulty: CarromDifficulty,
        playerNames: List<String> = emptyList(),
    ): CarromGameState {
        val players = when (mode) {
            CarromMode.VS_BOT -> listOf(
                CarromPlayer(0, playerNames.getOrNull(0) ?: "আপনি", playerNames.getOrNull(0) ?: "You", false, 0, CarromCoinType.WHITE, CarromConstants.BOTTOM_BASELINE_Y),
                CarromPlayer(1, "কম্পিউটার", "Bot", true, 1, CarromCoinType.BLACK, CarromConstants.TOP_BASELINE_Y),
            )
            CarromMode.LOCAL_2P -> listOf(
                CarromPlayer(0, playerNames.getOrNull(0) ?: "খেলোয়াড় ১", playerNames.getOrNull(0) ?: "Player 1", false, 0, CarromCoinType.WHITE, CarromConstants.BOTTOM_BASELINE_Y),
                CarromPlayer(1, playerNames.getOrNull(1) ?: "খেলোয়াড় ২", playerNames.getOrNull(1) ?: "Player 2", false, 1, CarromCoinType.BLACK, CarromConstants.TOP_BASELINE_Y),
            )
            CarromMode.LOCAL_4P -> listOf(
                CarromPlayer(0, playerNames.getOrNull(0) ?: "দল ১ (ক)", playerNames.getOrNull(0) ?: "Team 1 (A)", false, 0, CarromCoinType.WHITE, CarromConstants.BOTTOM_BASELINE_Y),
                CarromPlayer(1, playerNames.getOrNull(1) ?: "দল ২ (ক)", playerNames.getOrNull(1) ?: "Team 2 (A)", false, 1, CarromCoinType.BLACK, CarromConstants.TOP_BASELINE_Y),
                CarromPlayer(2, playerNames.getOrNull(2) ?: "দল ১ (খ)", playerNames.getOrNull(2) ?: "Team 1 (B)", false, 0, CarromCoinType.WHITE, CarromConstants.BOTTOM_BASELINE_Y),
                CarromPlayer(3, playerNames.getOrNull(3) ?: "দল ২ (খ)", playerNames.getOrNull(3) ?: "Team 2 (B)", false, 1, CarromCoinType.BLACK, CarromConstants.TOP_BASELINE_Y),
            )
        }
        return CarromGameState(
            mode = mode,
            difficulty = difficulty,
            phase = CarromPhase.AIMING,
            players = players,
            currentPlayerIndex = 0,
            coins = buildInitialCoins(),
            striker = CarromCoin(
                id = -1,
                type = CarromCoinType.STRIKER,
                x = 0.5f,
                y = players.first().baselineY,
                radius = CarromConstants.STRIKER_RADIUS,
            ),
            statusBn = "${players.first().nameBn}-এর পালা • স্ট্রাইকার টেনে শট দিন!",
            statusEn = "${players.first().nameEn}'s turn • Pull back to strike!",
        )
    }

    fun buildInitialCoins(): List<CarromCoin> {
        val list = mutableListOf<CarromCoin>()
        var nextId = 1
        val cx = 0.5f
        val cy = 0.5f
        val r = CarromConstants.COIN_RADIUS

        // Red Queen at exact center
        list += CarromCoin(nextId++, CarromCoinType.QUEEN, cx, cy, radius = r)

        // Inner ring: 6 alternating coins
        val innerDist = r * 2.12f
        for (i in 0 until 6) {
            val angle = i * (PI / 3.0)
            val type = if (i % 2 == 0) CarromCoinType.WHITE else CarromCoinType.BLACK
            list += CarromCoin(
                id = nextId++,
                type = type,
                x = cx + (cos(angle) * innerDist).toFloat(),
                y = cy + (sin(angle) * innerDist).toFloat(),
                radius = r,
            )
        }

        // Outer ring: 12 alternating coins (6 white, 6 black) -> total 9 white + 9 black + 1 queen = 19 coins
        val outerDist = r * 4.18f
        for (i in 0 until 12) {
            val angle = i * (PI / 6.0)
            val type = if (i % 2 == 0) CarromCoinType.WHITE else CarromCoinType.BLACK
            list += CarromCoin(
                id = nextId++,
                type = type,
                x = cx + (cos(angle) * outerDist).toFloat(),
                y = cy + (sin(angle) * outerDist).toFloat(),
                radius = r,
            )
        }
        return list
    }

    fun positionStriker(state: CarromGameState, requestedX: Float): CarromGameState {
        if (state.phase != CarromPhase.AIMING) return state
        val clamped = requestedX.coerceIn(CarromConstants.BASELINE_MIN_X, CarromConstants.BASELINE_MAX_X)
        return state.copy(
            striker = state.striker.copy(
                x = clamped,
                y = state.currentPlayer.baselineY,
                vx = 0f,
                vy = 0f,
                pocketed = false,
            ),
        )
    }

    fun launchShot(state: CarromGameState, cmd: CarromShotCommand): CarromGameState {
        if (state.phase != CarromPhase.AIMING) return state
        val mag = hypot(cmd.dirX, cmd.dirY)
        if (mag < 0.001f || cmd.power <= 0.02f) return state
        val speed = cmd.power.coerceIn(0.12f, 1.0f) * CarromConstants.MAX_SHOT_SPEED
        val sx = cmd.strikerX.coerceIn(CarromConstants.BASELINE_MIN_X, CarromConstants.BASELINE_MAX_X)
        val sy = state.currentPlayer.baselineY
        return state.copy(
            phase = CarromPhase.MOVING,
            striker = state.striker.copy(
                x = sx,
                y = sy,
                vx = (cmd.dirX / mag) * speed,
                vy = (cmd.dirY / mag) * speed,
                pocketed = false,
            ),
            turnPocketedOwn = false,
            turnPocketedQueen = false,
            turnStrikerFoul = false,
            shotCount = state.shotCount + 1,
            statusBn = "শট চলছে...",
            statusEn = "Shot in motion...",
        )
    }

    fun stepSimulation(state: CarromGameState, dtSec: Float): CarromStepResult {
        if (state.phase != CarromPhase.MOVING) {
            return CarromStepResult(state = state, isSettled = true)
        }
        val clampedDt = dtSec.coerceIn(0.001f, 0.035f)
        val subSteps = 4
        val h = clampedDt / subSteps

        val bodies = ArrayList<CarromCoin>(state.coins.size + 1)
        bodies.addAll(state.coins)
        bodies.add(state.striker)

        val newlyPocketed = mutableListOf<CarromCoin>()
        var maxHit = 0f

        repeat(subSteps) {
            // 1. Integrate position & apply table friction
            val drag = Math.pow((1.0 - CarromConstants.FRICTION_PER_SECOND).coerceAtLeast(0.01), h.toDouble()).toFloat()
            for (i in bodies.indices) {
                val b = bodies[i]
                if (b.pocketed) continue
                var nx = b.x + b.vx * h
                var ny = b.y + b.vy * h
                var nvx = b.vx * drag
                var nvy = b.vy * drag

                // 2. Wall cushion collisions
                val minX = CarromConstants.WALL_MIN + b.radius
                val maxX = CarromConstants.WALL_MAX - b.radius
                val minY = CarromConstants.WALL_MIN + b.radius
                val maxY = CarromConstants.WALL_MAX - b.radius
                if (nx < minX) {
                    nx = minX
                    nvx = -nvx * CarromConstants.RESTITUTION_WALL
                    maxHit = max(maxHit, kotlin.math.abs(nvx))
                } else if (nx > maxX) {
                    nx = maxX
                    nvx = -nvx * CarromConstants.RESTITUTION_WALL
                    maxHit = max(maxHit, kotlin.math.abs(nvx))
                }
                if (ny < minY) {
                    ny = minY
                    nvy = -nvy * CarromConstants.RESTITUTION_WALL
                    maxHit = max(maxHit, kotlin.math.abs(nvy))
                } else if (ny > maxY) {
                    ny = maxY
                    nvy = -nvy * CarromConstants.RESTITUTION_WALL
                    maxHit = max(maxHit, kotlin.math.abs(nvy))
                }

                if (hypot(nvx, nvy) < CarromConstants.STOP_SPEED_THRESHOLD) {
                    nvx = 0f
                    nvy = 0f
                }

                bodies[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }

            // 3. Pairwise elastic circle-circle collisions
            for (i in 0 until bodies.size) {
                val a = bodies[i]
                if (a.pocketed) continue
                for (j in i + 1 until bodies.size) {
                    val b = bodies[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = minDist - dist

                        // Slightly heavier striker mass for satisfying Carrom breaks
                        val invMassA = if (a.type == CarromCoinType.STRIKER) 0.55f else 1.0f
                        val invMassB = if (b.type == CarromCoinType.STRIKER) 0.55f else 1.0f
                        val totalInv = invMassA + invMassB

                        val aShift = overlap * (invMassA / totalInv)
                        val bShift = overlap * (invMassB / totalInv)
                        var ax = a.x - nx * aShift
                        var ay = a.y - ny * aShift
                        var bx = b.x + nx * bShift
                        var by = b.y + ny * bShift

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny
                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy

                        if (velAlongNormal < 0f) {
                            val impulse = -(1f + CarromConstants.RESTITUTION_COIN) * velAlongNormal / totalInv
                            avx -= impulse * invMassA * nx
                            avy -= impulse * invMassA * ny
                            bvx += impulse * invMassB * nx
                            bvy += impulse * invMassB * ny
                            maxHit = max(maxHit, kotlin.math.abs(velAlongNormal))
                        }

                        bodies[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        bodies[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }

            // 4. Corner pocket detection
            for (i in bodies.indices) {
                val b = bodies[i]
                if (b.pocketed) continue
                val inPocket = CarromConstants.pockets.any { (px, py) ->
                    hypot(b.x - px, b.y - py) <= CarromConstants.POCKET_CAPTURE_RADIUS
                }
                if (inPocket) {
                    val sunk = b.copy(vx = 0f, vy = 0f, pocketed = true)
                    bodies[i] = sunk
                    newlyPocketed += sunk
                }
            }
        }

        val updatedCoins = bodies.subList(0, bodies.size - 1).toList()
        val updatedStriker = bodies.last()
        val anyMoving = bodies.any { !it.pocketed && (it.vx != 0f || it.vy != 0f) }

        var nextState = state.copy(coins = updatedCoins, striker = updatedStriker)
        if (newlyPocketed.isNotEmpty()) {
            nextState = applyPocketedCoins(nextState, newlyPocketed)
        }

        return if (!anyMoving) {
            CarromStepResult(
                state = finalizeTurn(nextState),
                newlyPocketed = newlyPocketed,
                collisionIntensity = (maxHit / 1.4f).coerceIn(0f, 1f),
                isSettled = true,
            )
        } else {
            CarromStepResult(
                state = nextState,
                newlyPocketed = newlyPocketed,
                collisionIntensity = (maxHit / 1.4f).coerceIn(0f, 1f),
                isSettled = false,
            )
        }
    }

    private fun applyPocketedCoins(state: CarromGameState, pocketed: List<CarromCoin>): CarromGameState {
        val current = state.currentPlayer
        val players = state.players.toMutableList()
        var turnOwn = state.turnPocketedOwn
        var turnQueen = state.turnPocketedQueen
        var foul = state.turnStrikerFoul
        var pendingQueenTeam = state.queenPendingCoverByTeam
        var queenOwner = state.queenOwnerTeam

        pocketed.forEach { coin ->
            when (coin.type) {
                CarromCoinType.STRIKER -> foul = true
                CarromCoinType.QUEEN -> {
                    turnQueen = true
                    pendingQueenTeam = current.teamIndex
                }
                CarromCoinType.WHITE, CarromCoinType.BLACK -> {
                    if (coin.type == current.assignedType) {
                        turnOwn = true
                        val p = players[current.index]
                        players[current.index] = p.copy(score = p.score + coin.type.points, pocketedOwnCount = p.pocketedOwnCount + 1)
                    } else {
                        // Opponent coin pocketed — awards point to the owning team
                        val ownerIdx = players.indexOfFirst { it.assignedType == coin.type }
                        if (ownerIdx >= 0) {
                            val p = players[ownerIdx]
                            players[ownerIdx] = p.copy(score = p.score + coin.type.points, pocketedOwnCount = p.pocketedOwnCount + 1)
                        }
                    }
                }
            }
        }

        // Cover queen if current team pocketed their own coin on the same or following turn
        if (pendingQueenTeam == current.teamIndex && turnOwn && !foul && queenOwner == null) {
            queenOwner = current.teamIndex
            pendingQueenTeam = null
            val p = players[current.index]
            players[current.index] = p.copy(score = p.score + CarromCoinType.QUEEN.points)
        }

        return state.copy(
            players = players,
            turnPocketedOwn = turnOwn,
            turnPocketedQueen = turnQueen,
            turnStrikerFoul = foul,
            queenPendingCoverByTeam = pendingQueenTeam,
            queenOwnerTeam = queenOwner,
        )
    }

    private fun finalizeTurn(state: CarromGameState): CarromGameState {
        var coins = state.coins.toMutableList()
        val players = state.players.toMutableList()
        val current = players[state.currentPlayerIndex]
        var pendingQueenTeam = state.queenPendingCoverByTeam
        var queenOwner = state.queenOwnerTeam

        var statusBn = ""
        var statusEn = ""

        // Handle foul: return one pocketed coin of current player (if any) & lose turn
        if (state.turnStrikerFoul) {
            val returnIdx = coins.indexOfFirst { it.pocketed && it.type == current.assignedType }
            if (returnIdx >= 0) {
                coins[returnIdx] = coins[returnIdx].copy(pocketed = false, x = 0.5f, y = 0.5f, vx = 0f, vy = 0f)
                players[current.index] = current.copy(score = (current.score - 1).coerceAtLeast(0))
            }
            statusBn = "ফাউল! স্ট্রাইকার পকেটে পড়েছে — পালা বদল!"
            statusEn = "Foul! Striker pocketed — next player's turn!"
        }

        // If queen was pocketed by this team and NOT covered, return queen to center
        if (pendingQueenTeam == current.teamIndex && queenOwner == null && !state.turnOwnWithoutQueenFail()) {
            if (!state.turnPocketedQueen) {
                // Failed to cover on the follow-up turn
                val qIdx = coins.indexOfFirst { it.type == CarromCoinType.QUEEN && it.pocketed }
                if (qIdx >= 0) {
                    coins[qIdx] = coins[qIdx].copy(pocketed = false, x = 0.5f, y = 0.5f, vx = 0f, vy = 0f)
                }
                pendingQueenTeam = null
                statusBn = "কুইন কভার হয়নি! কুইন মাঝে ফিরল।"
                statusEn = "Queen wasn't covered — returned to center."
            }
        }

        // Check victory: one team clears all 9 of its coins
        val whiteLeft = coins.count { !it.pocketed && it.type == CarromCoinType.WHITE }
        val blackLeft = coins.count { !it.pocketed && it.type == CarromCoinType.BLACK }
        if (whiteLeft == 0 || blackLeft == 0) {
            val winTeam = if (whiteLeft == 0) 0 else 1
            // Remaining opponent coins add bonus points to winner
            val bonus = if (winTeam == 0) blackLeft else whiteLeft
            val winPlayerIdx = players.indexOfFirst { it.teamIndex == winTeam }
            if (winPlayerIdx >= 0) {
                val wp = players[winPlayerIdx]
                players[winPlayerIdx] = wp.copy(score = wp.score + bonus)
            }
            val labelBn = if (state.mode == CarromMode.LOCAL_4P) {
                if (winTeam == 0) "দল ১ (সাদা)" else "দল ২ (কালো)"
            } else {
                players.firstOrNull { it.teamIndex == winTeam }?.nameBn ?: "বিজয়ী"
            }
            val labelEn = if (state.mode == CarromMode.LOCAL_4P) {
                if (winTeam == 0) "Team 1 (White)" else "Team 2 (Black)"
            } else {
                players.firstOrNull { it.teamIndex == winTeam }?.nameEn ?: "Winner"
            }
            return state.copy(
                phase = CarromPhase.FINISHED,
                players = players,
                coins = coins,
                winnerTeam = winTeam,
                winnerLabelBn = labelBn,
                winnerLabelEn = labelEn,
                queenPendingCoverByTeam = null,
                queenOwnerTeam = queenOwner,
                statusBn = "সাবাশ! $labelBn জিতেছে!",
                statusEn = "$labelEn wins the match!",
            )
        }

        val keepsTurn = !state.turnStrikerFoul && (state.turnPocketedOwn || state.turnPocketedQueen)
        val nextIndex = if (keepsTurn) state.currentPlayerIndex else (state.currentPlayerIndex + 1) % players.size
        val nextPlayer = players[nextIndex]

        if (statusBn.isEmpty()) {
            when {
                state.turnPocketedQueen && queenOwner == null -> {
                    statusBn = "বাহ! কুইন পড়েছে — পরের শটে কভার করুন!"
                    statusEn = "Queen pocketed! Cover it on your next shot!"
                }
                keepsTurn -> {
                    statusBn = "দারুণ শট! ${nextPlayer.nameBn} আবার খেলবেন!"
                    statusEn = "Nice pocket! ${nextPlayer.nameEn} shoots again!"
                }
                else -> {
                    statusBn = "${nextPlayer.nameBn}-এর পালা • স্ট্রাইকার টেনে শট দিন!"
                    statusEn = "${nextPlayer.nameEn}'s turn • Pull back to strike!"
                }
            }
        }

        return state.copy(
            phase = CarromPhase.AIMING,
            players = players,
            currentPlayerIndex = nextIndex,
            coins = coins,
            striker = state.striker.copy(
                x = 0.5f,
                y = nextPlayer.baselineY,
                vx = 0f,
                vy = 0f,
                pocketed = false,
            ),
            queenPendingCoverByTeam = pendingQueenTeam,
            queenOwnerTeam = queenOwner,
            turnPocketedOwn = false,
            turnPocketedQueen = false,
            turnStrikerFoul = false,
            statusBn = statusBn,
            statusEn = statusEn,
        )
    }

    private fun CarromGameState.turnOwnWithoutQueenFail(): Boolean = turnPocketedOwn && !turnStrikerFoul

    /**
     * Functional AI shot planner evaluating target-to-pocket geometry (Easy/Medium/Hard).
     */
    fun planBotShot(state: CarromGameState, random: Random = Random.Default): CarromShotCommand {
        val bot = state.currentPlayer
        val sy = bot.baselineY
        val targetCoins = state.coins.filter { coin ->
            !coin.pocketed && (coin.type == bot.assignedType || (state.queenOwnerTeam == null && coin.type == CarromCoinType.QUEEN))
        }
        if (targetCoins.isEmpty()) {
            return CarromShotCommand(0.5f, 0f, if (sy < 0.5f) 1f else -1f, 0.72f)
        }

        var bestCmd: CarromShotCommand? = null
        var bestScore = Float.NEGATIVE_INFINITY

        val candidateXs = listOf(0.24f, 0.36f, 0.50f, 0.64f, 0.76f)
        for (coin in targetCoins) {
            for ((px, py) in CarromConstants.pockets) {
                val pDx = px - coin.x
                val pDy = py - coin.y
                val pDist = hypot(pDx, pDy)
                if (pDist < 0.04f) continue
                val ux = pDx / pDist
                val uy = pDy / pDist
                // Ghost ball point behind target coin along pocket vector
                val ghostX = coin.x - ux * (coin.radius + CarromConstants.STRIKER_RADIUS)
                val ghostY = coin.y - uy * (coin.radius + CarromConstants.STRIKER_RADIUS)

                for (sx in candidateXs) {
                    val sDx = ghostX - sx
                    val sDy = ghostY - sy
                    val sDist = hypot(sDx, sDy)
                    if (sDist < 0.06f) continue
                    val svx = sDx / sDist
                    val svy = sDy / sDist
                    // Alignment between striker line and coin-to-pocket line
                    val dot = svx * ux + svy * uy
                    if (dot < 0.25f) continue
                    val score = dot * 2.2f - sDist * 0.8f - pDist * 0.7f + if (coin.type == CarromCoinType.QUEEN) 0.25f else 0f
                    if (score > bestScore) {
                        bestScore = score
                        val power = (0.58f + min(0.38f, (sDist + pDist) * 0.32f)).coerceIn(0.55f, 0.96f)
                        bestCmd = CarromShotCommand(sx, svx, svy, power)
                    }
                }
            }
        }

        val fallbackCoin = targetCoins.minByOrNull { hypot(it.x - 0.5f, it.y - sy) } ?: targetCoins.first()
        val chosen = bestCmd ?: CarromShotCommand(
            strikerX = 0.5f,
            dirX = fallbackCoin.x - 0.5f,
            dirY = fallbackCoin.y - sy,
            power = 0.78f,
        )

        val jitterAngle = when (state.difficulty) {
            CarromDifficulty.EASY -> (random.nextFloat() - 0.5f) * 0.28f
            CarromDifficulty.MEDIUM -> (random.nextFloat() - 0.5f) * 0.12f
            CarromDifficulty.HARD -> (random.nextFloat() - 0.5f) * 0.04f
        }
        val c = cos(jitterAngle)
        val s = sin(jitterAngle)
        val rx = chosen.dirX * c - chosen.dirY * s
        val ry = chosen.dirX * s + chosen.dirY * c
        return chosen.copy(dirX = rx, dirY = ry)
    }
}
