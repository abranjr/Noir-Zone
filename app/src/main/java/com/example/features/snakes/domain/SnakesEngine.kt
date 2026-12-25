package com.example.features.snakes.domain

import com.example.features.ludo.domain.LudoColor

data class SnakesRollOutcome(
    val nextState: SnakesGameState,
    val pathSteps: List<Int>,
    val jumpFrom: Int? = null,
    val jumpTo: Int? = null,
    val eventType: SnakesEventType,
    val rolledValue: Int,
)

/**
 * Pure Kotlin Snakes & Ladders game engine with exact 100 rule, extra turn on 6,
 * balanced snakes/ladders, and deterministic testability.
 */
object SnakesEngine {

    private val colors = listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.BLUE, LudoColor.YELLOW)

    fun createMatch(
        mode: SnakesMode,
        difficulty: SnakesDifficulty,
        playerCount: Int,
        humanName: String = "আপনি",
    ): SnakesGameState {
        val count = playerCount.coerceIn(2, 4)
        val players = List(count) { idx ->
            val isBot = mode == SnakesMode.VS_BOT && idx > 0
            val nameBn = when {
                mode == SnakesMode.VS_BOT && idx == 0 -> humanName
                isBot -> "কম্পিউটার $idx"
                else -> "খেলোয়াড় ${idx + 1}"
            }
            val nameEn = when {
                mode == SnakesMode.VS_BOT && idx == 0 -> humanName
                isBot -> "Bot $idx"
                else -> "Player ${idx + 1}"
            }
            SnakesPlayer(index = idx, nameBn = nameBn, nameEn = nameEn, color = colors[idx], position = 1, isBot = isBot)
        }
        return SnakesGameState(
            mode = mode,
            difficulty = difficulty,
            phase = SnakesPhase.WAITING_ROLL,
            players = players,
            currentPlayerIndex = 0,
            diceValue = null,
            lastEvent = SnakesEventType.NONE,
            statusBn = "${players.first().nameBn}-এর পালা • চাল দিন!",
            statusEn = "${players.first().nameEn}'s turn • Roll the dice!",
        )
    }

    fun applyRoll(state: SnakesGameState, roll: Int): SnakesRollOutcome {
        val r = roll.coerceIn(1, 6)
        val players = state.players.toMutableList()
        val cur = players[state.currentPlayerIndex]
        val targetRaw = cur.position + r

        // Exact 100 rule
        if (targetRaw > 100) {
            val keepsTurn = r == 6
            val nextIdx = if (keepsTurn) state.currentPlayerIndex else (state.currentPlayerIndex + 1) % players.size
            val nextP = players[nextIdx]
            return SnakesRollOutcome(
                nextState = state.copy(
                    phase = SnakesPhase.WAITING_ROLL,
                    currentPlayerIndex = nextIdx,
                    diceValue = r,
                    lastEvent = SnakesEventType.EXACT_BLOCKED,
                    statusBn = "১০০ মেলাতে ঠিক ${100 - cur.position} লাগবে! ${nextP.nameBn}-এর পালা।",
                    statusEn = "Need exact ${100 - cur.position} to finish! ${nextP.nameEn}'s turn.",
                ),
                pathSteps = emptyList(),
                eventType = SnakesEventType.EXACT_BLOCKED,
                rolledValue = r,
            )
        }

        val steps = ((cur.position + 1)..targetRaw).toList()
        var finalPos = targetRaw
        var eventType = SnakesEventType.MOVED
        var jumpFrom: Int? = null
        var jumpTo: Int? = null

        val ladderEnd = SnakesBoardLayout.ladders[targetRaw]
        val snakeEnd = SnakesBoardLayout.snakes[targetRaw]
        when {
            ladderEnd != null -> {
                jumpFrom = targetRaw
                jumpTo = ladderEnd
                finalPos = ladderEnd
                eventType = SnakesEventType.LADDER
            }
            snakeEnd != null -> {
                jumpFrom = targetRaw
                jumpTo = snakeEnd
                finalPos = snakeEnd
                eventType = SnakesEventType.SNAKE
            }
        }

        players[state.currentPlayerIndex] = cur.copy(position = finalPos)

        if (finalPos == 100) {
            return SnakesRollOutcome(
                nextState = state.copy(
                    phase = SnakesPhase.FINISHED,
                    players = players,
                    diceValue = r,
                    lastEvent = SnakesEventType.WIN,
                    winnerIndex = state.currentPlayerIndex,
                    statusBn = "সাবাশ! ${cur.nameBn} জিতেছেন!",
                    statusEn = "${cur.nameEn} wins!",
                ),
                pathSteps = steps,
                jumpFrom = jumpFrom,
                jumpTo = jumpTo,
                eventType = SnakesEventType.WIN,
                rolledValue = r,
            )
        }

        val extraTurn = r == 6
        val nextIdx = if (extraTurn) state.currentPlayerIndex else (state.currentPlayerIndex + 1) % players.size
        val nextP = players[nextIdx]

        val (bn, en) = when {
            eventType == SnakesEventType.LADDER ->
                "দারুণ! মই বেয়ে $jumpFrom → $jumpTo! ${if (extraTurn) "আবার চাল দিন!" else "${nextP.nameBn}-এর পালা।"}" to
                    "Ladder! $jumpFrom → $jumpTo! ${if (extraTurn) "Roll again!" else "${nextP.nameEn}'s turn."}"
            eventType == SnakesEventType.SNAKE ->
                "ওহ্! সাপ $jumpFrom → $jumpTo! ${if (extraTurn) "তবুও ছক্কার চাল!" else "${nextP.nameBn}-এর পালা।"}" to
                    "Snake! $jumpFrom → $jumpTo! ${if (extraTurn) "Bonus roll for 6!" else "${nextP.nameEn}'s turn."}"
            extraTurn ->
                "বাহ, ছক্কা! ${cur.nameBn} আবার চাল দিন!" to
                    "Rolled a 6! ${cur.nameEn} rolls again!"
            else ->
                "${nextP.nameBn}-এর পালা • চাল দিন!" to
                    "${nextP.nameEn}'s turn • Roll!"
        }

        return SnakesRollOutcome(
            nextState = state.copy(
                phase = SnakesPhase.WAITING_ROLL,
                players = players,
                currentPlayerIndex = nextIdx,
                diceValue = r,
                lastEvent = if (extraTurn && eventType == SnakesEventType.MOVED) SnakesEventType.EXTRA_SIX else eventType,
                statusBn = bn,
                statusEn = en,
            ),
            pathSteps = steps,
            jumpFrom = jumpFrom,
            jumpTo = jumpTo,
            eventType = eventType,
            rolledValue = r,
        )
    }
}
