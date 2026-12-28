package com.example.nz.games.ludo

import com.example.nz.core.Difficulty
import kotlin.random.Random

/**
 * Pure Kotlin Ludo rules engine for NOIR ZONE.
 * Board coordinates use a standard 15×15 grid:
 *  - RED    (top-left base,     start track idx 0)
 *  - GREEN  (top-right base,    start track idx 13)
 *  - YELLOW (bottom-right base, start track idx 26)
 *  - BLUE   (bottom-left base,  start track idx 39)
 *
 * Token step encoding:
 *  -1     = inside home base
 *  0..50  = on shared 52-cell outer loop (relative steps from player's start square)
 *  51..55 = on player's private 5-cell home stretch
 *  56     = reached center home finish
 */
enum class LudoColor(
    val startIndex: Int,
    val titleEn: String,
    val titleBn: String,
    val mainHex: Long,
    val glowHex: Long,
    val deepHex: Long,
) {
    RED(0, "Crimson", "লাল", 0xFFE53945, 0xFFFF7A84, 0xFF7D141D),
    GREEN(13, "Emerald", "সবুজ", 0xFF22B573, 0xFF6EF0B4, 0xFF0D5937),
    YELLOW(26, "Gold", "হলুদ", 0xFFF2B632, 0xFFFFE082, 0xFF8C5D00),
    BLUE(39, "Cobalt", "নীল", 0xFF2E8BF2, 0xFF7AC2FF, 0xFF0F4485),
}

enum class LudoPhase {
    NEED_ROLL,
    CHOOSE_TOKEN,
    FINISHED,
}

data class LudoCell(val col: Int, val row: Int)

data class LudoPlayer(
    val seat: Int,
    val color: LudoColor,
    val nameEn: String,
    val nameBn: String,
    val isAi: Boolean,
    val tokens: List<Int> = List(4) { -1 },
    val captures: Int = 0,
    val finishedRank: Int = 0,
) {
    val finishedCount: Int get() = tokens.count { it == 56 }
    val allFinished: Boolean get() = finishedCount == 4
    val baseCount: Int get() = tokens.count { it == -1 }
}

data class LudoMoveResult(
    val state: LudoState,
    val movedColor: LudoColor,
    val tokenIndex: Int,
    val captured: Boolean,
    val reachedHome: Boolean,
    val enteredBoard: Boolean,
    val bonusTurn: Boolean,
)

data class LudoState(
    val players: List<LudoPlayer>,
    val currentTurn: Int = 0,
    val diceValue: Int = 0,
    val consecutiveSixes: Int = 0,
    val phase: LudoPhase = LudoPhase.NEED_ROLL,
    val legalMoves: List<Int> = emptyList(), // token indices 0..3 for currentTurn
    val winnerSeat: Int? = null,
    val turnNumber: Int = 1,
    val statusEn: String = "Roll the die to begin",
    val statusBn: String = "শুরু করতে ছক্কা চালুন",
    val difficulty: Difficulty = Difficulty.EASY,
    val level: Int = 1,
) {
    val activePlayer: LudoPlayer get() = players[currentTurn]
}

object LudoGeometry {
    /**
     * Exact 52-cell clockwise outer loop starting at Red's entry cell (col=1, row=6).
     */
    val mainTrack: List<LudoCell> = listOf(
        // Red arm top (heading right)
        LudoCell(1, 6), LudoCell(2, 6), LudoCell(3, 6), LudoCell(4, 6), LudoCell(5, 6),
        // Green arm left (heading up)
        LudoCell(6, 5), LudoCell(6, 4), LudoCell(6, 3), LudoCell(6, 2), LudoCell(6, 1), LudoCell(6, 0),
        // Top middle turn
        LudoCell(7, 0),
        // Green arm right (heading down)
        LudoCell(8, 0), LudoCell(8, 1), LudoCell(8, 2), LudoCell(8, 3), LudoCell(8, 4), LudoCell(8, 5),
        // Yellow arm top (heading right)
        LudoCell(9, 6), LudoCell(10, 6), LudoCell(11, 6), LudoCell(12, 6), LudoCell(13, 6), LudoCell(14, 6),
        // Right middle turn
        LudoCell(14, 7),
        // Yellow arm bottom (heading left)
        LudoCell(14, 8), LudoCell(13, 8), LudoCell(12, 8), LudoCell(11, 8), LudoCell(10, 8), LudoCell(9, 8),
        // Blue arm right (heading down)
        LudoCell(8, 9), LudoCell(8, 10), LudoCell(8, 11), LudoCell(8, 12), LudoCell(8, 13), LudoCell(8, 14),
        // Bottom middle turn
        LudoCell(7, 14),
        // Blue arm left (heading up)
        LudoCell(6, 14), LudoCell(6, 13), LudoCell(6, 12), LudoCell(6, 11), LudoCell(6, 10), LudoCell(6, 9),
        // Red arm bottom (heading left)
        LudoCell(5, 8), LudoCell(4, 8), LudoCell(3, 8), LudoCell(2, 8), LudoCell(1, 8), LudoCell(0, 8),
        // Left middle turn
        LudoCell(0, 7),
        // Red arm entry connector
        LudoCell(0, 6),
    )

    val safeIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val homeStretches: Map<LudoColor, List<LudoCell>> = mapOf(
        LudoColor.RED to listOf(LudoCell(1, 7), LudoCell(2, 7), LudoCell(3, 7), LudoCell(4, 7), LudoCell(5, 7)),
        LudoColor.GREEN to listOf(LudoCell(7, 1), LudoCell(7, 2), LudoCell(7, 3), LudoCell(7, 4), LudoCell(7, 5)),
        LudoColor.YELLOW to listOf(LudoCell(13, 7), LudoCell(12, 7), LudoCell(11, 7), LudoCell(10, 7), LudoCell(9, 7)),
        LudoColor.BLUE to listOf(LudoCell(7, 13), LudoCell(7, 12), LudoCell(7, 11), LudoCell(7, 10), LudoCell(7, 9)),
    )

    /**
     * Exact normalized base slot centers (in grid units 0..15) inside each 6×6 corner yard.
     */
    fun baseSlots(color: LudoColor): List<Pair<Float, Float>> = when (color) {
        LudoColor.RED -> listOf(1.9f to 1.9f, 4.1f to 1.9f, 1.9f to 4.1f, 4.1f to 4.1f)
        LudoColor.GREEN -> listOf(10.9f to 1.9f, 13.1f to 1.9f, 10.9f to 4.1f, 13.1f to 4.1f)
        LudoColor.BLUE -> listOf(1.9f to 10.9f, 4.1f to 10.9f, 1.9f to 13.1f, 4.1f to 13.1f)
        LudoColor.YELLOW -> listOf(10.9f to 10.9f, 13.1f to 10.9f, 10.9f to 13.1f, 13.1f to 13.1f)
    }

    fun globalTrackIndex(color: LudoColor, step: Int): Int? {
        if (step !in 0..50) return null
        return (color.startIndex + step) % mainTrack.size
    }

    fun tokenBoardPos(color: LudoColor, tokenIndex: Int, step: Int): Pair<Float, Float> {
        return when {
            step < 0 -> baseSlots(color)[tokenIndex.coerceIn(0, 3)]
            step in 0..50 -> {
                val cell = mainTrack[(color.startIndex + step) % mainTrack.size]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            step in 51..55 -> {
                val cell = homeStretches.getValue(color)[step - 51]
                (cell.col + 0.5f) to (cell.row + 0.5f)
            }
            else -> when (color) {
                LudoColor.RED -> 6.6f to 7.5f
                LudoColor.GREEN -> 7.5f to 6.6f
                LudoColor.YELLOW -> 8.4f to 7.5f
                LudoColor.BLUE -> 7.5f to 8.4f
            }
        }
    }
}

object LudoEngine {
    const val FINISH_STEP = 56

    fun createGame(
        playerCount: Int = 2,
        vsAi: Boolean = true,
        difficulty: Difficulty = Difficulty.EASY,
        level: Int = 1,
        humanName: String = "You",
    ): LudoState {
        val count = playerCount.coerceIn(2, 4)
        val colors = when (count) {
            2 -> listOf(LudoColor.RED, LudoColor.YELLOW)
            3 -> listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.YELLOW)
            else -> listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.YELLOW, LudoColor.BLUE)
        }
        val players = colors.mapIndexed { idx, color ->
            val ai = vsAi && idx > 0
            LudoPlayer(
                seat = idx,
                color = color,
                nameEn = when {
                    idx == 0 -> humanName.ifBlank { "You" }
                    ai -> "AI ${color.titleEn}"
                    else -> "Player ${idx + 1}"
                },
                nameBn = when {
                    idx == 0 -> humanName.ifBlank { "আপনি" }
                    ai -> "এআই ${color.titleBn}"
                    else -> "খেলোয়াড় ${idx + 1}"
                },
                isAi = ai,
            )
        }
        return LudoState(
            players = players,
            currentTurn = 0,
            difficulty = difficulty,
            level = level,
            statusEn = "${players[0].nameEn}'s turn — tap dice",
            statusBn = "${players[0].nameBn}-এর পালা — ছক্কা চালুন",
        )
    }

    /**
     * Computes legal token indices for [player] given [diceValue].
     * Follows the compulsory base-entry rule: rolling a 6 with tokens still at home base
     * always includes base tokens as selectable (never auto-exiting them!).
     */
    fun computeLegalMoves(player: LudoPlayer, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        val movable = player.tokens.mapIndexedNotNull { idx, step ->
            when {
                step == -1 -> if (diceValue == 6) idx else null
                step == FINISH_STEP -> null
                step + diceValue <= FINISH_STEP -> idx
                else -> null
            }
        }
        // If rolling a 6 and player has base tokens, prioritize offering base entry manually
        return if (diceValue == 6 && player.baseCount > 0) {
            val baseTokens = player.tokens.indices.filter { player.tokens[it] == -1 }
            // Keep both base tokens and board tokens when moving is meaningful,
            // guaranteeing player manually chooses their token.
            (baseTokens + movable).distinct()
        } else {
            movable
        }
    }

    fun rollDice(state: LudoState, forcedValue: Int? = null): LudoState {
        if (state.phase != LudoPhase.NEED_ROLL) return state
        val value = (forcedValue ?: Random.nextInt(1, 7)).coerceIn(1, 6)
        val sixStreak = if (value == 6) state.consecutiveSixes + 1 else 0

        // Triple-6 penalty: cancel turn cleanly
        if (sixStreak >= 3) {
            val nextSeat = nextActiveSeat(state.players, state.currentTurn)
            val nextPlayer = state.players[nextSeat]
            return state.copy(
                diceValue = value,
                consecutiveSixes = 0,
                currentTurn = nextSeat,
                phase = LudoPhase.NEED_ROLL,
                legalMoves = emptyList(),
                turnNumber = state.turnNumber + 1,
                statusEn = "Three 6s! Turn cancelled → ${nextPlayer.nameEn}",
                statusBn = "তিনটি ৬! চাল বাতিল → ${nextPlayer.nameBn}",
            )
        }

        val player = state.activePlayer
        val legal = computeLegalMoves(player, value)
        if (legal.isEmpty()) {
            val nextSeat = nextActiveSeat(state.players, state.currentTurn)
            val nextPlayer = state.players[nextSeat]
            return state.copy(
                diceValue = value,
                consecutiveSixes = 0,
                currentTurn = nextSeat,
                phase = LudoPhase.NEED_ROLL,
                legalMoves = emptyList(),
                turnNumber = state.turnNumber + 1,
                statusEn = "No move for $value → ${nextPlayer.nameEn}",
                statusBn = "$value-এ কোনো চাল নেই → ${nextPlayer.nameBn}",
            )
        }

        return state.copy(
            diceValue = value,
            consecutiveSixes = sixStreak,
            phase = LudoPhase.CHOOSE_TOKEN,
            legalMoves = legal,
            statusEn = "${player.nameEn} rolled $value — choose a token",
            statusBn = "${player.nameBn} পেয়েছেন $value — গুটি নির্বাচন করুন",
        )
    }

    fun moveToken(state: LudoState, tokenIndex: Int): LudoMoveResult {
        if (state.phase != LudoPhase.CHOOSE_TOKEN || tokenIndex !in state.legalMoves) {
            return LudoMoveResult(state, state.activePlayer.color, tokenIndex, false, false, false, false)
        }

        val updatedPlayers = state.players.toMutableList()
        val active = updatedPlayers[state.currentTurn]
        val tokens = active.tokens.toMutableList()
        val oldStep = tokens[tokenIndex]
        val entered = oldStep == -1
        val newStep = if (entered) 0 else (oldStep + state.diceValue).coerceAtMost(FINISH_STEP)
        tokens[tokenIndex] = newStep

        val reachedHome = newStep == FINISH_STEP && oldStep != FINISH_STEP
        var capturedAny = false
        var newCaptures = active.captures

        // Check capture on shared outer loop (safe zones protect tokens)
        if (newStep in 0..50) {
            val destGlobal = LudoGeometry.globalTrackIndex(active.color, newStep)
            if (destGlobal != null && destGlobal !in LudoGeometry.safeIndices) {
                for (i in updatedPlayers.indices) {
                    if (i == state.currentTurn) continue
                    val opp = updatedPlayers[i]
                    val oppTokens = opp.tokens.toMutableList()
                    var changed = false
                    for (t in oppTokens.indices) {
                        val oStep = oppTokens[t]
                        if (oStep in 0..50 && LudoGeometry.globalTrackIndex(opp.color, oStep) == destGlobal) {
                            oppTokens[t] = -1
                            changed = true
                            capturedAny = true
                            newCaptures++
                        }
                    }
                    if (changed) updatedPlayers[i] = opp.copy(tokens = oppTokens)
                }
            }
        }

        val rankAssign = if (tokens.all { it == FINISH_STEP } && active.finishedRank == 0) {
            updatedPlayers.count { it.finishedRank > 0 } + 1
        } else {
            active.finishedRank
        }
        updatedPlayers[state.currentTurn] = active.copy(
            tokens = tokens,
            captures = newCaptures,
            finishedRank = rankAssign,
        )

        // Check game finish (winner declared as soon as first player finishes all 4)
        if (updatedPlayers[state.currentTurn].allFinished) {
            val winner = updatedPlayers[state.currentTurn]
            return LudoMoveResult(
                state = state.copy(
                    players = updatedPlayers,
                    phase = LudoPhase.FINISHED,
                    winnerSeat = winner.seat,
                    legalMoves = emptyList(),
                    statusEn = "${winner.nameEn} wins the match!",
                    statusBn = "${winner.nameBn} ম্যাচ জিতেছেন!",
                ),
                movedColor = active.color,
                tokenIndex = tokenIndex,
                captured = capturedAny,
                reachedHome = reachedHome,
                enteredBoard = entered,
                bonusTurn = false,
            )
        }

        val bonus = state.diceValue == 6 || capturedAny || reachedHome
        val nextSeat = if (bonus) state.currentTurn else nextActiveSeat(updatedPlayers, state.currentTurn)
        val nextPlayer = updatedPlayers[nextSeat]
        val statusEn = when {
            capturedAny -> "Captured! ${nextPlayer.nameEn} rolls again"
            reachedHome -> "Home! ${nextPlayer.nameEn} rolls again"
            bonus -> "Bonus roll for ${nextPlayer.nameEn}"
            else -> "${nextPlayer.nameEn}'s turn"
        }
        val statusBn = when {
            capturedAny -> "কাটা! ${nextPlayer.nameBn} আবার চালবেন"
            reachedHome -> "ঘরে পৌঁছেছে! ${nextPlayer.nameBn} আবার চালবেন"
            bonus -> "বোনাস চাল: ${nextPlayer.nameBn}"
            else -> "${nextPlayer.nameBn}-এর পালা"
        }

        return LudoMoveResult(
            state = state.copy(
                players = updatedPlayers,
                currentTurn = nextSeat,
                consecutiveSixes = if (state.diceValue == 6 && bonus) state.consecutiveSixes else 0,
                phase = LudoPhase.NEED_ROLL,
                legalMoves = emptyList(),
                turnNumber = state.turnNumber + 1,
                statusEn = statusEn,
                statusBn = statusBn,
            ),
            movedColor = active.color,
            tokenIndex = tokenIndex,
            captured = capturedAny,
            reachedHome = reachedHome,
            enteredBoard = entered,
            bonusTurn = bonus,
        )
    }

    /**
     * Difficulty-aware AI token chooser.
     */
    fun chooseAiToken(state: LudoState): Int {
        val legal = state.legalMoves
        if (legal.isEmpty()) return -1
        if (legal.size == 1 || state.difficulty == Difficulty.EASY) {
            // Easy: slight preference to bring out base token on 6, otherwise random
            val base = legal.firstOrNull { state.activePlayer.tokens[it] == -1 }
            return base ?: legal.random()
        }

        val active = state.activePlayer
        return legal.maxByOrNull { idx ->
            val oldStep = active.tokens[idx]
            val target = if (oldStep == -1) 0 else oldStep + state.diceValue
            var score = target * 2.0
            if (oldStep == -1) score += if (state.difficulty == Difficulty.HARD) 42.0 else 32.0
            if (target == FINISH_STEP) score += 120.0
            if (target in 51..55) score += 45.0

            if (target in 0..50) {
                val destGlobal = LudoGeometry.globalTrackIndex(active.color, target)
                if (destGlobal != null) {
                    if (destGlobal in LudoGeometry.safeIndices) score += 26.0
                    val hitsOpponent = state.players.any { p ->
                        p.seat != active.seat && p.tokens.any { oStep ->
                            oStep in 0..50 && LudoGeometry.globalTrackIndex(p.color, oStep) == destGlobal
                        }
                    }
                    if (hitsOpponent && destGlobal !in LudoGeometry.safeIndices) score += 140.0

                    // Hard AI avoids squares within 1..6 steps ahead of an opponent
                    if (state.difficulty == Difficulty.HARD && destGlobal !in LudoGeometry.safeIndices) {
                        val danger = state.players.any { p ->
                            p.seat != active.seat && p.tokens.any { oStep ->
                                if (oStep !in 0..50) return@any false
                                val og = LudoGeometry.globalTrackIndex(p.color, oStep) ?: return@any false
                                val dist = (destGlobal - og + 52) % 52
                                dist in 1..6
                            }
                        }
                        if (danger) score -= 24.0
                    }
                }
            }
            score
        } ?: legal.first()
    }

    fun calculateStars(won: Boolean, captures: Int, turns: Int): Int {
        if (!won) return 0
        return when {
            captures >= 2 || turns <= 45 -> 3
            captures >= 1 || turns <= 65 -> 2
            else -> 1
        }
    }

    private fun nextActiveSeat(players: List<LudoPlayer>, current: Int): Int {
        var next = (current + 1) % players.size
        var guard = 0
        while (players[next].allFinished && guard < players.size) {
            next = (next + 1) % players.size
            guard++
        }
        return next
    }
}
