package com.example.features.ludo.domain

import kotlin.random.Random

/**
 * AI bot player choosing legal moves according to difficulty:
 * - EASY: random legal move
 * - MEDIUM: prioritizes finishing, capturing, leaving base on 6, advancing safely
 * - HARD: heuristic scoring evaluating captures, safe zones, threat avoidance, and home progress
 */
object LudoAi {

    fun chooseToken(
        state: LudoGameState,
        difficulty: BotDifficulty = state.config.botDifficulty,
        random: Random = Random.Default,
    ): Int {
        val legalIds = state.legalTokenIds
        require(legalIds.isNotEmpty()) { "No legal moves available for AI" }
        if (legalIds.size == 1) return legalIds.first()

        val dice = state.diceValue ?: return legalIds.first()
        val player = state.currentPlayer

        return when (difficulty) {
            BotDifficulty.EASY -> legalIds[random.nextInt(legalIds.size)]
            BotDifficulty.MEDIUM -> legalIds.maxBy { tokenId ->
                scoreMove(state, player, tokenId, dice, strategic = false)
            }
            BotDifficulty.HARD -> legalIds.maxBy { tokenId ->
                scoreMove(state, player, tokenId, dice, strategic = true)
            }
        }
    }

    private fun scoreMove(
        state: LudoGameState,
        player: LudoPlayer,
        tokenId: Int,
        dice: Int,
        strategic: Boolean,
    ): Int {
        val token = player.tokens.first { it.id == tokenId }
        val newSteps = if (token.isInBase) 0 else token.steps + dice
        val movedToken = token.copy(steps = newSteps)
        var score = 0

        // 1. Finishing home is highest reward
        if (movedToken.isFinished) {
            score += 1000
        }

        // 2. Entering home stretch (safe from capture!)
        if (!token.isOnHomeStretch && movedToken.isOnHomeStretch) {
            score += if (strategic) 450 else 280
        }

        // 3. Capturing an opponent token
        val destGlobal = movedToken.globalTrackIndex()
        if (destGlobal != null && !LudoBoardGeometry.isSafeGlobalIndex(destGlobal)) {
            val victim = state.players
                .filter { it.color != player.color }
                .flatMap { it.tokens }
                .filter { it.globalTrackIndex() == destGlobal }
                .maxByOrNull { it.steps }
            if (victim != null) {
                score += if (strategic) 750 + victim.steps * 6 else 650
            }
        }

        // 4. Leaving base on 6
        if (token.isInBase && dice == 6) {
            score += if (strategic) 380 else 320
        }

        // 5. Landing on a safe square (star or start)
        if (destGlobal != null && LudoBoardGeometry.isSafeGlobalIndex(destGlobal)) {
            score += if (strategic) 220 else 110
        }

        if (strategic) {
            val currentGlobal = token.globalTrackIndex()
            // 6. Leaving an unsafe square where an opponent is behind within 6 steps
            if (currentGlobal != null && !LudoBoardGeometry.isSafeGlobalIndex(currentGlobal)) {
                val dangerNow = countThreatsBehind(state, player.color, currentGlobal)
                if (dangerNow > 0) score += 260 + dangerNow * 40
            }
            // 7. Avoid moving onto a square where opponents are right behind within 6 steps
            if (destGlobal != null && !LudoBoardGeometry.isSafeGlobalIndex(destGlobal)) {
                val dangerAfter = countThreatsBehind(state, player.color, destGlobal)
                score -= dangerAfter * 140
            }
            // 8. Slight preference to advance leading tokens closer to home
            score += newSteps * 3
        } else {
            score += newSteps * 2
        }

        return score
    }

    private fun countThreatsBehind(
        state: LudoGameState,
        myColor: LudoColor,
        targetGlobal: Int,
    ): Int {
        var threats = 0
        for (p in state.players) {
            if (p.color == myColor) continue
            for (opp in p.tokens) {
                val oppIdx = opp.globalTrackIndex() ?: continue
                val dist = (targetGlobal - oppIdx + LudoBoardGeometry.TRACK_LENGTH) % LudoBoardGeometry.TRACK_LENGTH
                if (dist in 1..6) threats++
            }
        }
        return threats
    }
}
