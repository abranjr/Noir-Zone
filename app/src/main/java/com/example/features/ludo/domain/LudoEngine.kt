package com.example.features.ludo.domain

import kotlin.random.Random

fun interface DiceRoller {
    fun roll(): Int
}

class FairRandomDiceRoller(
    private val random: Random = Random.Default,
) : DiceRoller {
    override fun roll(): Int = random.nextInt(1, 7)
}

/**
 * Pure, stateless, deterministic Ludo rules engine.
 * Implements all requested rules:
 * - 2-4 players (pass-and-play or vs computer)
 * - Quick mode (2 tokens) or Classic (4 tokens)
 * - Need 6 to leave base; rolling 6 gives extra turn
 * - Three consecutive 6s cancel the third roll and pass the turn
 * - Exact number required to reach home center (56); reaching home grants extra turn
 * - Capturing an opponent token outside safe squares sends it back to base and grants extra turn
 * - Highlighting legal movable tokens
 * - Fair random dice for all players
 */
object LudoEngine {

    fun createNewGame(config: LudoConfig): LudoGameState {
        val count = config.playerCount.coerceIn(2, 4)
        val activeColors = when (count) {
            2 -> listOf(LudoColor.RED, LudoColor.YELLOW)
            3 -> listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.YELLOW)
            else -> listOf(LudoColor.RED, LudoColor.GREEN, LudoColor.YELLOW, LudoColor.BLUE)
        }
        val tokenIds = (0 until config.tokensPerPlayer).toList()
        val players = activeColors.mapIndexed { idx, color ->
            val isHuman = when (config.mode) {
                LudoMode.PASS_AND_PLAY -> true
                LudoMode.VS_BOT -> idx == 0
            }
            val kind = if (isHuman) PlayerKind.HUMAN else PlayerKind.BOT
            val name = if (isHuman) {
                if (config.mode == LudoMode.VS_BOT) "আপনি (${color.displayName})" else color.displayName
            } else {
                "কম্পিউটার (${color.displayName})"
            }
            LudoPlayer(
                color = color,
                name = name,
                kind = kind,
                tokens = tokenIds.map { id -> LudoToken(id = id, color = color) },
            )
        }
        return LudoGameState(
            config = config.copy(playerCount = count),
            players = players,
            currentPlayerIndex = 0,
            lastEvent = LudoEvent(
                type = LudoEventType.NONE,
                message = "${players.first().name}-এর পালা — পাশা ঘোরান!",
                actor = players.first().color,
                nonce = 1L,
            ),
        )
    }

    fun getLegalTokenIds(player: LudoPlayer, dice: Int): List<Int> {
        if (dice !in 1..6) return emptyList()
        return player.tokens.filter { token ->
            when {
                token.isFinished -> false
                token.isInBase -> dice == 6
                else -> token.steps + dice <= LudoToken.FINISH_STEP
            }
        }.map { it.id }
    }

    fun rollDice(state: LudoGameState, rolledValue: Int): LudoGameState {
        if (state.phase != TurnPhase.WAITING_FOR_ROLL) return state
        require(rolledValue in 1..6) { "Dice value must be 1..6" }

        val player = state.currentPlayer
        val nonce = state.lastEvent.nonce + 1

        // Rule: Three 6s in a row cancels the third and ends the turn immediately!
        if (rolledValue == 6 && state.consecutiveSixes >= 2) {
            val nextIdx = findNextActivePlayerIndex(state.players, state.currentPlayerIndex)
            val nextPlayer = state.players[nextIdx]
            return state.copy(
                diceValue = 6,
                consecutiveSixes = 0,
                currentPlayerIndex = nextIdx,
                phase = TurnPhase.WAITING_FOR_ROLL,
                legalTokenIds = emptyList(),
                turnNumber = state.turnNumber + 1,
                lastEvent = LudoEvent(
                    type = LudoEventType.TRIPLE_SIX_CANCELLED,
                    message = "পরপর তিনবার ৬! তৃতীয়টি বাতিল — ${nextPlayer.name}-এর পালা",
                    actor = player.color,
                    nonce = nonce,
                ),
            )
        }

        val newSixStreak = if (rolledValue == 6) state.consecutiveSixes + 1 else 0
        val legalIds = getLegalTokenIds(player, rolledValue)

        if (legalIds.isEmpty()) {
            // If player rolled a 1st/2nd 6 with no legal move, grant extra turn; otherwise pass turn.
            return if (rolledValue == 6) {
                state.copy(
                    diceValue = rolledValue,
                    consecutiveSixes = newSixStreak,
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    legalTokenIds = emptyList(),
                    lastEvent = LudoEvent(
                        type = LudoEventType.EXTRA_TURN_SIX,
                        message = "${player.name} ৬ পেয়েছেন, চাল নেই — আবার ঘোরান!",
                        actor = player.color,
                        nonce = nonce,
                    ),
                )
            } else {
                val nextIdx = findNextActivePlayerIndex(state.players, state.currentPlayerIndex)
                val nextPlayer = state.players[nextIdx]
                val msg = if (player.tokens.all { it.isInBase || it.isFinished }) {
                    "${player.name}: বের হতে ৬ দরকার — ${nextPlayer.name}-এর পালা"
                } else {
                    "${player.name}: বৈধ চাল নেই — ${nextPlayer.name}-এর পালা"
                }
                state.copy(
                    diceValue = rolledValue,
                    consecutiveSixes = 0,
                    currentPlayerIndex = nextIdx,
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    legalTokenIds = emptyList(),
                    turnNumber = state.turnNumber + 1,
                    lastEvent = LudoEvent(
                        type = if (player.tokens.all { it.isInBase || it.isFinished }) {
                            LudoEventType.NEED_SIX
                        } else {
                            LudoEventType.NO_LEGAL_MOVE
                        },
                        message = msg,
                        actor = player.color,
                        nonce = nonce,
                    ),
                )
            }
        }

        return state.copy(
            diceValue = rolledValue,
            consecutiveSixes = newSixStreak,
            phase = TurnPhase.WAITING_FOR_MOVE,
            legalTokenIds = legalIds,
            lastEvent = LudoEvent(
                type = if (rolledValue == 6) LudoEventType.EXTRA_TURN_SIX else LudoEventType.NONE,
                message = if (legalIds.size == 1) {
                    "${player.name} ${toBanglaDigit(rolledValue)} পেয়েছেন"
                } else {
                    "${player.name} ${toBanglaDigit(rolledValue)} পেয়েছেন — একটি গুটি বেছে নিন"
                },
                actor = player.color,
                nonce = nonce,
            ),
        )
    }

    fun moveToken(state: LudoGameState, tokenId: Int): LudoGameState {
        if (state.phase != TurnPhase.WAITING_FOR_MOVE) return state
        val dice = state.diceValue ?: return state
        if (tokenId !in state.legalTokenIds) return state

        val playerIndex = state.currentPlayerIndex
        val player = state.players[playerIndex]
        val token = player.tokens.firstOrNull { it.id == tokenId } ?: return state

        val oldSteps = token.steps
        val newSteps = if (token.isInBase) 0 else token.steps + dice
        val movedToken = token.copy(steps = newSteps)

        val updatedPlayers = state.players.toMutableList()
        var capturedColor: LudoColor? = null

        // Check capture on main track if NOT a safe square
        val newGlobalIdx = movedToken.globalTrackIndex()
        if (newGlobalIdx != null && !LudoBoardGeometry.isSafeGlobalIndex(newGlobalIdx)) {
            for (i in updatedPlayers.indices) {
                if (i == playerIndex) continue
                val opp = updatedPlayers[i]
                val oppTokens = opp.tokens.map { oppToken ->
                    if (oppToken.globalTrackIndex() == newGlobalIdx) {
                        capturedColor = opp.color
                        oppToken.copy(steps = LudoToken.BASE_STEP)
                    } else {
                        oppToken
                    }
                }
                if (oppTokens != opp.tokens) {
                    updatedPlayers[i] = opp.copy(tokens = oppTokens)
                }
            }
        }

        // Update current player's moved token
        var updatedCurrentTokens = player.tokens.map { if (it.id == tokenId) movedToken else it }
        val reachedHome = movedToken.isFinished
        val newWinnerOrder = state.winnerOrder.toMutableList()
        var updatedCurrent = player.copy(tokens = updatedCurrentTokens)
        var justFinishedAll = false

        if (updatedCurrent.hasWon && updatedCurrent.color !in newWinnerOrder) {
            newWinnerOrder.add(updatedCurrent.color)
            updatedCurrent = updatedCurrent.copy(finishRank = newWinnerOrder.size)
            justFinishedAll = true
        }
        updatedPlayers[playerIndex] = updatedCurrent

        val nonce = state.lastEvent.nonce + 1

        // Check game over (only 1 player left unfinished)
        val remainingPlayers = updatedPlayers.count { !it.hasWon }
        if (remainingPlayers <= 1) {
            updatedPlayers.forEachIndexed { idx, p ->
                if (!p.hasWon && p.color !in newWinnerOrder) {
                    newWinnerOrder.add(p.color)
                    updatedPlayers[idx] = p.copy(finishRank = newWinnerOrder.size)
                }
            }
            val winner = updatedPlayers.first { it.color == newWinnerOrder.first() }
            return state.copy(
                players = updatedPlayers,
                phase = TurnPhase.GAME_OVER,
                legalTokenIds = emptyList(),
                winnerOrder = newWinnerOrder,
                consecutiveSixes = 0,
                lastEvent = LudoEvent(
                    type = LudoEventType.GAME_WON,
                    message = "অভিনন্দন! ${winner.name} বিজয়ী হয়েছেন!",
                    actor = winner.color,
                    nonce = nonce,
                ),
            )
        }

        val rolledSix = dice == 6
        val gotExtraTurn = !justFinishedAll && (rolledSix || capturedColor != null || reachedHome)

        val nextIdx = if (gotExtraTurn) {
            playerIndex
        } else {
            findNextActivePlayerIndex(updatedPlayers, playerIndex)
        }
        val nextPlayer = updatedPlayers[nextIdx]

        val (eventType, eventMessage) = when {
            justFinishedAll -> LudoEventType.PLAYER_FINISHED to "${player.name} খেলা শেষ করেছেন (${toBanglaDigit(updatedCurrent.finishRank ?: 1)}ম)! এখন ${nextPlayer.name}-এর পালা"
            capturedColor != null -> LudoEventType.CAPTURED to "কাটা! ${player.name} ${capturedColor!!.displayName}-এর গুটি কেটে বাড়তি চাল পেলেন!"
            reachedHome -> LudoEventType.REACHED_HOME to "দারুণ! ${player.name}-এর গুটি ঘরে পৌঁছেছে — বাড়তি চাল!"
            oldSteps == LudoToken.BASE_STEP -> LudoEventType.LEFT_BASE to "${player.name}-এর গুটি ঘরে নেমেছে — বাড়তি চাল!"
            rolledSix -> LudoEventType.EXTRA_TURN_SIX to "${player.name} ৬ পেয়েছেন — আবার চালুন!"
            else -> LudoEventType.MOVED to "${nextPlayer.name}-এর পালা — পাশা ঘোরান!"
        }

        return state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIdx,
            phase = TurnPhase.WAITING_FOR_ROLL,
            legalTokenIds = emptyList(),
            winnerOrder = newWinnerOrder,
            consecutiveSixes = if (gotExtraTurn && rolledSix) state.consecutiveSixes else 0,
            turnNumber = if (gotExtraTurn) state.turnNumber else state.turnNumber + 1,
            lastEvent = LudoEvent(
                type = eventType,
                message = eventMessage,
                actor = player.color,
                capturedColor = capturedColor,
                nonce = nonce,
            ),
        )
    }

    private fun findNextActivePlayerIndex(players: List<LudoPlayer>, currentIndex: Int): Int {
        for (offset in 1..players.size) {
            val candidate = (currentIndex + offset) % players.size
            if (!players[candidate].hasWon) return candidate
        }
        return currentIndex
    }

    private fun toBanglaDigit(value: Int): String = when (value) {
        1 -> "১"
        2 -> "২"
        3 -> "৩"
        4 -> "৪"
        5 -> "৫"
        6 -> "৬"
        else -> value.toString()
    }
}
