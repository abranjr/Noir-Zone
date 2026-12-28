package com.example.nz.games.snakes

import com.example.nz.core.Difficulty
import kotlin.random.Random

data class SnakePlayer(
    val seat: Int,
    val nameEn: String,
    val nameBn: String,
    val colorHex: Long,
    val isAi: Boolean,
    val pos: Int = 1,
)

data class SnakesState(
    val players: List<SnakePlayer>,
    val currentTurn: Int = 0,
    val diceValue: Int = 0,
    val snakes: Map<Int, Int>,
    val ladders: Map<Int, Int>,
    val winnerSeat: Int? = null,
    val turnCount: Int = 0,
    val level: Int = 1,
    val difficulty: Difficulty = Difficulty.EASY,
    val statusEn: String = "Roll the die to climb to 100",
    val statusBn: String = "১০০-তে উঠতে ছক্কা চালুন",
) {
    val activePlayer: SnakePlayer get() = players[currentTurn]
    val finished: Boolean get() = winnerSeat != null
}

object SnakesEngine {
    private val colors = listOf(0xFF2CB9FF, 0xFFFF5E6C, 0xFF22C58B, 0xFFFFAE42)

    fun snakesForLevel(level: Int, extraSnakes: Int = 0): Map<Int, Int> {
        val base = linkedMapOf(
            98 to 78,
            95 to 75,
            92 to 68,
            87 to 24,
            64 to 60,
            62 to 19,
            54 to 34,
            49 to 11,
            16 to 6,
        )
        val bonusPool = listOf(74 to 52, 82 to 43, 94 to 48, 79 to 37)
        val totalExtra = maxOf(
            extraSnakes,
            (if (level >= 5) 1 else 0) + (if (level >= 8) 1 else 0),
        ).coerceIn(0, bonusPool.size)
        for (i in 0 until totalExtra) {
            base[bonusPool[i].first] = bonusPool[i].second
        }
        return base
    }

    fun laddersForLevel(level: Int, removeLadders: Int = 0): Map<Int, Int> {
        val base = linkedMapOf(
            2 to 38,
            7 to 14,
            8 to 31,
            15 to 26,
            21 to 42,
            28 to 84,
            36 to 44,
            51 to 67,
            71 to 91,
            78 to 97,
        )
        val removable = listOf(28, 21, 51)
        val toRemove = maxOf(removeLadders, if (level >= 6) 1 else 0).coerceIn(0, removable.size)
        for (i in 0 until toRemove) {
            base.remove(removable[i])
        }
        return base
    }

    /**
     * Exact serpentine 10×10 board coordinate conversion (1 = bottom-left, 100 = top-left).
     * Returns (col 0..9, rowFromTop 0..9).
     */
    fun squareToGrid(square: Int): Pair<Int, Int> {
        val s = square.coerceIn(1, 100) - 1
        val rowFromBottom = s / 10
        val rawCol = s % 10
        val col = if (rowFromBottom % 2 == 0) rawCol else 9 - rawCol
        val rowFromTop = 9 - rowFromBottom
        return col to rowFromTop
    }

    fun createGame(
        playerCount: Int = 2,
        vsAi: Boolean = true,
        level: Int = 1,
        difficulty: Difficulty = Difficulty.EASY,
        humanName: String = "You",
        extraSnakes: Int = 0,
        removeLadders: Int = 0,
    ): SnakesState {
        val count = playerCount.coerceIn(2, 4)
        val players = (0 until count).map { idx ->
            val ai = vsAi && idx > 0
            SnakePlayer(
                seat = idx,
                nameEn = when {
                    idx == 0 -> humanName.ifBlank { "You" }
                    ai -> "AI Bot $idx"
                    else -> "Player ${idx + 1}"
                },
                nameBn = when {
                    idx == 0 -> humanName.ifBlank { "আপনি" }
                    ai -> "এআই $idx"
                    else -> "খেলোয়াড় ${idx + 1}"
                },
                colorHex = colors[idx % colors.size],
                isAi = ai,
            )
        }
        return SnakesState(
            players = players,
            snakes = snakesForLevel(level, extraSnakes),
            ladders = laddersForLevel(level, removeLadders),
            level = level,
            difficulty = difficulty,
            statusEn = "${players[0].nameEn}'s turn — roll dice",
            statusBn = "${players[0].nameBn}-এর পালা — ছক্কা চালুন",
        )
    }

    fun rollAndMove(state: SnakesState, forcedDice: Int? = null): Pair<SnakesState, String> {
        if (state.finished) return state to "none"
        val dice = (forcedDice ?: Random.nextInt(1, 7)).coerceIn(1, 6)
        val players = state.players.toMutableList()
        val p = players[state.currentTurn]
        val rawDest = p.pos + dice
        var event = "move"

        val finalPos = when {
            rawDest > 100 -> {
                event = "bounce"
                p.pos
            }
            state.ladders.containsKey(rawDest) -> {
                event = "ladder"
                state.ladders.getValue(rawDest)
            }
            state.snakes.containsKey(rawDest) -> {
                event = "snake"
                state.snakes.getValue(rawDest)
            }
            else -> rawDest
        }

        players[state.currentTurn] = p.copy(pos = finalPos)
        if (finalPos == 100) {
            return state.copy(
                players = players,
                diceValue = dice,
                winnerSeat = p.seat,
                turnCount = state.turnCount + 1,
                statusEn = "${p.nameEn} reached 100!",
                statusBn = "${p.nameBn} ১০০-তে পৌঁছেছেন!",
            ) to "win"
        }

        val bonus = dice == 6
        val nextSeat = if (bonus) state.currentTurn else (state.currentTurn + 1) % players.size
        val nextP = players[nextSeat]
        val msgEn = when (event) {
            "ladder" -> "Ladder! ${p.nameEn} climbed to $finalPos"
            "snake" -> "Snake! ${p.nameEn} slid to $finalPos"
            "bounce" -> "Need exact 100! ${nextP.nameEn}'s turn"
            else -> if (bonus) "${p.nameEn} rolled 6 — bonus turn!" else "${nextP.nameEn}'s turn"
        }
        val msgBn = when (event) {
            "ladder" -> "মই! ${p.nameBn} উঠেছেন $finalPos-এ"
            "snake" -> "সাপ! ${p.nameBn} নেমেছেন $finalPos-এ"
            "bounce" -> "সঠিক ১০০ চাই! ${nextP.nameBn}-এর পালা"
            else -> if (bonus) "${p.nameBn} পেয়েছেন ৬ — আবার চালুন!" else "${nextP.nameBn}-এর পালা"
        }

        return state.copy(
            players = players,
            currentTurn = nextSeat,
            diceValue = dice,
            turnCount = state.turnCount + 1,
            statusEn = msgEn,
            statusBn = msgBn,
        ) to event
    }
}
